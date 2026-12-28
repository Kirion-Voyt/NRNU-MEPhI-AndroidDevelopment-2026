package com.example.leech.controller

import android.app.Application
import android.os.SystemClock
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.leech.R
import com.example.leech.model.AuthApi
import com.example.leech.model.AuthRejected
import com.example.leech.model.AuthTokens
import com.example.leech.model.LoginForm
import com.example.leech.model.RefreshTokenStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class LoginController(application: Application) : AndroidViewModel(application) {
    private val api = AuthApi()
    private val store = RefreshTokenStore(application)
    private val sessionLock = Mutex()
    private var refreshJob: Job? = null
    private var accessToken by mutableStateOf<String?>(null)
    private var accessDeadline = 0L

    val isSignedIn: Boolean get() = accessToken != null
    var busy by mutableStateOf(true)
        private set
    var form by mutableStateOf(LoginForm())
        private set

    @get:StringRes
    var message by mutableStateOf<Int?>(null)
        private set

    init {
        viewModelScope.launch {
            try {
                refreshSession()
            } finally {
                busy = false
            }
        }
    }

    fun changeLogin(login: String) {
        form = form.copy(login = login)
        message = null
    }

    fun changePassword(password: String) {
        form = form.copy(password = password)
        message = null
    }

    fun submit() {
        if (busy) return
        val credentials = form
        if (!credentials.isComplete) {
            message = R.string.login_empty
            return
        }
        refreshJob?.cancel()
        busy = true
        message = null
        viewModelScope.launch {
            try {
                sessionLock.withLock { accept { api.login(credentials) } }
                form = LoginForm()
            } catch (error: AuthRejected) {
                message = if (error.status == 429) R.string.login_try_later else R.string.login_invalid
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                message = R.string.login_connection_error
            } finally {
                busy = false
            }
        }
    }

    private suspend fun accept(request: () -> AuthTokens) {
        val tokens = withContext(Dispatchers.IO + NonCancellable) {
            request().also { store.save(it.refresh) }
        }
        accessToken = tokens.access
        accessDeadline = SystemClock.elapsedRealtime() + tokens.expiresInSeconds * 1000

        message = null
        val earlierExpiry = minOf(tokens.expiresInSeconds, tokens.refreshExpiresInSeconds)
        scheduleRefresh((earlierExpiry - 60).coerceAtLeast(1) * 1000)
    }

    private fun scheduleRefresh(waitMillis: Long) {
        refreshJob = viewModelScope.launch {
            delay(waitMillis)
            refreshSession()
        }
    }

    private suspend fun refreshSession() = sessionLock.withLock {
        try {
            val refresh = withContext(Dispatchers.IO) { store.load() } ?: return@withLock
            accept { api.refresh(refresh) }
        } catch (_: AuthRejected) {
            withContext(Dispatchers.IO) { store.clear() }
            accessToken = null

            message = R.string.login_session_expired
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            if (SystemClock.elapsedRealtime() >= accessDeadline) {
                accessToken = null

                message = R.string.login_connection_error
            }
            scheduleRefresh(15_000)
        }
    }

    fun logout(onComplete: () -> Unit) {
        if (busy) return
        busy = true
        refreshJob?.cancel()
        viewModelScope.launch {
            sessionLock.withLock {
                withContext(Dispatchers.IO) {
                    val token = store.load()
                    try {
                        if (token != null) api.logout(token)
                    } catch (_: Exception) {
                        // Local logout remains available when the server cannot be reached.
                    } finally {
                        store.clear()
                    }
                }
                accessToken = null

            }
            busy = false
            onComplete()
        }
    }

    fun register() {
        message = R.string.registration_demo
    }
}
