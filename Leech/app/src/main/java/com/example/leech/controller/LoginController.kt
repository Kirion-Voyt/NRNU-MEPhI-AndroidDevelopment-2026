package com.example.leech.controller

import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.leech.R
import com.example.leech.model.LoginForm

class LoginController(signedIn: Boolean = false) {
    var isSignedIn by mutableStateOf(signedIn)
        private set

    var form by mutableStateOf(LoginForm())
        private set

    @get:StringRes
    var message by mutableStateOf<Int?>(null)
        private set

    fun changeLogin(login: String) {
        form = form.copy(login = login)
        message = null
    }

    fun changePassword(password: String) {
        form = form.copy(password = password)
        message = null
    }

    fun submit() {
        when {
            !form.isComplete -> message = R.string.login_empty
            !form.matchesDemoAccount() -> message = R.string.login_invalid
            else -> {
                form = LoginForm()
                message = null
                isSignedIn = true
            }
        }
    }

    fun register() {
        message = R.string.registration_demo
    }
}
