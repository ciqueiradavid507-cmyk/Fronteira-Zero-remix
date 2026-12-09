package com.example.ui.auth

data class EmailAuthFormErrors(
    val displayName: String? = null,
    val email: String? = null,
    val password: String? = null,
    val passwordConfirmation: String? = null
) {
    val isValid: Boolean
        get() = displayName == null && email == null && password == null && passwordConfirmation == null
}

private val emailPattern = Regex("^[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}$", RegexOption.IGNORE_CASE)

fun validateEmailAuthForm(
    displayName: String,
    email: String,
    password: String,
    passwordConfirmation: String,
    creatingAccount: Boolean
): EmailAuthFormErrors {
    val cleanName = displayName.trim()
    val cleanEmail = email.trim()

    return EmailAuthFormErrors(
        displayName = if (creatingAccount && cleanName.length !in 2..20) {
            "Informe um nome de operador entre 2 e 20 caracteres."
        } else {
            null
        },
        email = when {
            cleanEmail.isBlank() -> "Informe seu e-mail."
            !emailPattern.matches(cleanEmail) -> "Digite um endereço de e-mail válido."
            else -> null
        },
        password = when {
            password.isBlank() -> "Informe sua senha."
            creatingAccount && password.length < 8 -> "Use uma senha com pelo menos 8 caracteres."
            else -> null
        },
        passwordConfirmation = when {
            !creatingAccount -> null
            passwordConfirmation.isBlank() -> "Confirme sua senha."
            passwordConfirmation != password -> "As senhas não coincidem."
            else -> null
        }
    )
}
