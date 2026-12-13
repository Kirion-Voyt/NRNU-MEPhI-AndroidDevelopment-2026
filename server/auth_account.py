import getpass
import re
import sys
from contextlib import closing

import psycopg2
from argon2 import PasswordHasher


def main():
    login = sys.argv[1].strip().lower() if len(sys.argv) == 2 else ""
    if not re.fullmatch(r"[a-z0-9_.-]{1,100}", login):
        raise SystemExit("Usage: python3 auth_account.py LOGIN")
    password = getpass.getpass("Password (4 to 256 characters): ")
    if not 4 <= len(password) <= 256 or password != getpass.getpass("Repeat password: "):
        raise SystemExit("Password is too short, too long or does not match.")
    with closing(psycopg2.connect(dbname="leech")) as connection:
        with connection, connection.cursor() as cursor:
            cursor.execute(
                "INSERT INTO auth_accounts (login,password_hash) VALUES (%s,%s) "
                "ON CONFLICT (login) DO UPDATE SET password_hash=EXCLUDED.password_hash RETURNING id",
                (login, PasswordHasher().hash(password)),
            )
            account = cursor.fetchone()[0]
            cursor.execute("UPDATE auth_sessions SET revoked_at=now() WHERE account_id=%s AND revoked_at IS NULL",
                           (account,))
    print("Account saved.")


if __name__ == "__main__":
    main()
