import hashlib
import json
import secrets
import ssl
import threading
import time
import uuid
from collections import OrderedDict
from contextlib import closing
from datetime import datetime, timedelta, timezone
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

import jwt
import psycopg2
from argon2 import PasswordHasher
from argon2.exceptions import VerificationError

ISSUER = "leech"
AUDIENCE = "leech-android"
ACCESS_SECONDS = 15 * 60
REFRESH_SECONDS = 10 * 60
DIRECTORY = Path("/etc/leech-auth")
PASSWORDS = PasswordHasher()
DUMMY_HASH = PASSWORDS.hash(secrets.token_urlsafe(32))
ATTEMPTS = OrderedDict()
ATTEMPTS_LOCK = threading.Lock()


def allowed_attempt(ip, login):
    now = time.monotonic()
    with ATTEMPTS_LOCK:
        ip_key = ("ip", ip)
        login_key = ("login", login)
        for key, limit in ((ip_key, 30), (login_key, 8)):
            start, count = ATTEMPTS.get(key, (now, 0))
            if now - start >= 60:
                start, count = now, 0
            if count >= limit:
                return False
            ATTEMPTS[key] = (start, count + 1)
            ATTEMPTS.move_to_end(key)
        while len(ATTEMPTS) > 4096:
            ATTEMPTS.popitem(last=False)
        return True


def token_hash(token):
    return hashlib.sha256(token.encode()).hexdigest()


def issue(cursor, account_id, session_id, key):
    now = datetime.now(timezone.utc)
    refresh = secrets.token_urlsafe(32)
    cursor.execute(
        "INSERT INTO auth_refresh_tokens (token_hash, session_id, expires_at) VALUES (%s,%s,%s)",
        (token_hash(refresh), session_id, now + timedelta(seconds=REFRESH_SECONDS)),
    )
    access = jwt.encode(
        {"sub": str(account_id), "sid": session_id, "iss": ISSUER, "aud": AUDIENCE,
         "iat": now, "exp": now + timedelta(seconds=ACCESS_SECONDS)},
        key, algorithm="HS256",
    )
    return {"access_token": access, "refresh_token": refresh, "expires_in": ACCESS_SECONDS,
            "refresh_expires_in": REFRESH_SECONDS, "token_type": "Bearer"}


class AuthHandler(BaseHTTPRequestHandler):
    def do_POST(self):
        if self.path not in ("/auth/login", "/auth/refresh", "/auth/logout"):
            self.reply(404, {"error": "not_found"})
            return
        try:
            length = int(self.headers.get("Content-Length", "0"))
            if not 0 < length <= 4096:
                raise ValueError
            data = json.loads(self.rfile.read(length))
            if not isinstance(data, dict):
                raise ValueError
        except (ValueError, UnicodeError):
            self.reply(400, {"error": "invalid_request"})
            return
        try:
            with closing(psycopg2.connect(dbname="leech", connect_timeout=3)) as connection:
                with connection, connection.cursor() as cursor:
                    if self.path == "/auth/login":
                        status, response = self.login(cursor, data)
                    else:
                        status, response = self.refresh(cursor, data, self.path == "/auth/logout")
            self.reply(status, response)
        except psycopg2.Error:
            self.reply(503, {"error": "unavailable"})

    def login(self, cursor, data):
        login, password = data.get("login"), data.get("password")
        if not isinstance(login, str) or not isinstance(password, str):
            return 400, {"error": "invalid_request"}
        login = login.strip().lower()
        if not 0 < len(login) <= 100 or not 0 < len(password) <= 256:
            return 400, {"error": "invalid_request"}
        if not allowed_attempt(self.client_address[0], login):
            return 429, {"error": "try_later"}
        cursor.execute("SELECT id, password_hash FROM auth_accounts WHERE login = %s", (login,))
        account = cursor.fetchone()
        try:
            valid = PASSWORDS.verify(account[1] if account else DUMMY_HASH, password)
        except VerificationError:
            valid = False
        if not account or not valid:
            return 401, {"error": "invalid_credentials"}
        session = str(uuid.uuid4())
        cursor.execute("INSERT INTO auth_sessions (id, account_id) VALUES (%s,%s)", (session, account[0]))
        return 200, issue(cursor, account[0], session, self.server.jwt_key)

    def refresh(self, cursor, data, logout):
        refresh = data.get("refresh_token")
        if not isinstance(refresh, str) or len(refresh) != 43:
            return 400, {"error": "invalid_request"}
        digest = token_hash(refresh)
        cursor.execute("SELECT session_id FROM auth_refresh_tokens WHERE token_hash = %s", (digest,))
        found = cursor.fetchone()
        if not found:
            return 401, {"error": "invalid_refresh"}
        session = found[0]
        cursor.execute("SELECT account_id, revoked_at FROM auth_sessions WHERE id = %s FOR UPDATE", (session,))
        account, revoked = cursor.fetchone()
        cursor.execute("SELECT used_at, expires_at <= now() FROM auth_refresh_tokens WHERE token_hash = %s", (digest,))
        used, expired = cursor.fetchone()
        if revoked or expired:
            return 401, {"error": "invalid_refresh"}
        if logout or used:
            cursor.execute("UPDATE auth_sessions SET revoked_at = now() WHERE id = %s", (session,))
            return (200, {"status": "ok"}) if logout else (401, {"error": "invalid_refresh"})
        cursor.execute("UPDATE auth_refresh_tokens SET used_at = now() WHERE token_hash = %s", (digest,))
        return 200, issue(cursor, account, session, self.server.jwt_key)

    def do_GET(self):
        if self.path != "/auth/me":
            self.reply(404, {"error": "not_found"})
            return
        scheme, _, token = self.headers.get("Authorization", "").partition(" ")
        try:
            if scheme != "Bearer" or len(token) > 2048:
                raise ValueError
            claims = jwt.decode(token, self.server.jwt_key, algorithms=["HS256"],
                                issuer=ISSUER, audience=AUDIENCE,
                                options={"require": ["sub", "sid", "exp", "iat"]})
            session = str(uuid.UUID(claims["sid"]))
            account = int(claims["sub"])
        except (jwt.InvalidTokenError, ValueError, TypeError):
            self.reply(401, {"error": "invalid_access"})
            return
        try:
            with closing(psycopg2.connect(dbname="leech", connect_timeout=3)) as connection:
                with connection.cursor() as cursor:
                    cursor.execute(
                        "SELECT login FROM auth_accounts JOIN auth_sessions ON account_id = auth_accounts.id "
                        "WHERE auth_sessions.id = %s AND account_id = %s AND revoked_at IS NULL",
                        (session, account),
                    )
                    user = cursor.fetchone()
            self.reply(200, {"login": user[0]}) if user else self.reply(401, {"error": "invalid_access"})
        except psycopg2.Error:
            self.reply(503, {"error": "unavailable"})

    def setup(self):
        super().setup()
        self.connection.settimeout(8)

    def reply(self, status, data):
        body = json.dumps(data).encode()
        self.send_response(status)
        self.send_header("Content-Type", "application/json")
        self.send_header("Cache-Control", "no-store")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)


if __name__ == "__main__":
    with ThreadingHTTPServer(("0.0.0.0", 8443), AuthHandler) as server:
        server.jwt_key = (DIRECTORY / "jwt.key").read_bytes()
        tls = ssl.SSLContext(ssl.PROTOCOL_TLS_SERVER)
        tls.minimum_version = ssl.TLSVersion.TLSv1_2
        tls.load_cert_chain(DIRECTORY / "server.crt", DIRECTORY / "server.key")
        server.socket = tls.wrap_socket(server.socket, server_side=True)
        server.serve_forever()

