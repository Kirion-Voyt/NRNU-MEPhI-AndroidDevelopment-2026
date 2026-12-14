package com.example.leech.model

data class LoginForm(
    val login: String = "",
    val password: String = ""
) {
    val isComplete: Boolean
        get() = login.isNotBlank() && password.isNotBlank()

}
