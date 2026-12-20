package com.example.leech.viewmodel

import android.app.Application
import android.os.SystemClock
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class LoginUiState(
    val signedIn: Boolean = false,
    val busy: Boolean = true,
    val form: LoginForm = LoginForm(),
    val message: Int? = null
)

class LoginViewModel(application: Application) : AndroidViewModel(application) {
    private val api = AuthApi()
    private val store = RefreshTokenStore(application)
    private val sessionLock = Mutex()
    private var refreshJob: Job? = null
    private var accessDeadline = 0L
    private val _state = MutableStateFlow(LoginUiState())
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                refreshSession()
            } finally {
                _state.value = _state.value.copy(busy = false)
            }
        }
    }

    fun changeLogin(login: String) {
        _state.value = _state.value.copy(form = _state.value.form.copy(login = login))
        _state.value = _state.value.copy(message = null)
    }

    fun changePassword(password: String) {
        _state.value = _state.value.copy(form = _state.value.form.copy(password = password))
        _state.value = _state.value.copy(message = null)
    }

    fun submit() {
        if (_state.value.busy) return
        val credentials = _state.value.form
        if (!credentials.isComplete) {
            _state.value = _state.value.copy(message = R.string.login_empty)
            return
        }
        refreshJob?.cancel()
        _state.value = _state.value.copy(busy = true)
        _state.value = _state.value.copy(message = null)
        viewModelScope.launch {
            try {
                sessionLock.withLock { accept { api.login(credentials) } }
                _state.value = _state.value.copy(form = LoginForm())
            } catch (error: AuthRejected) {
                _state.value = _state.value.copy(message = if (error.status == 429) R.string.login_try_later else R.string.login_invalid)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _state.value = _state.value.copy(message = R.string.login_connection_error)
            } finally {
                _state.value = _state.value.copy(busy = false)
            }
        }
    }

    private suspend fun accept(request: () -> AuthTokens) {
        val tokens = withContext(Dispatchers.IO + NonCancellable) {
            request().also { store.save(it.refresh) }
        }
        _state.value = _state.value.copy(signedIn = true)
        accessDeadline = SystemClock.elapsedRealtime() + tokens.expiresInSeconds * 1000

        _state.value = _state.value.copy(message = null)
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
            _state.value = _state.value.copy(signedIn = false)
            _state.value = _state.value.copy(message = R.string.login_session_expired)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            if (SystemClock.elapsedRealtime() >= accessDeadline) {
                _state.value = _state.value.copy(signedIn = false)
                _state.value = _state.value.copy(message = R.string.login_connection_error)
            }
            scheduleRefresh(15_000)
        }
    }

    fun logout(onComplete: () -> Unit) {
        if (_state.value.busy) return
        _state.value = _state.value.copy(busy = true)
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
                _state.value = _state.value.copy(signedIn = false)
            }
            _state.value = _state.value.copy(busy = false)
            onComplete()
        }
    }

    fun register() {
        _state.value = _state.value.copy(message = R.string.registration_demo)
    }
}
