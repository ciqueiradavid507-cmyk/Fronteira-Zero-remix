package com.example.ui.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EmailAuthValidationTest {
    @Test
    fun validRegistrationHasNoErrors() {
        val errors = validateEmailAuthForm(
            displayName = "Vulture",
            email = "vulture@example.com",
            password = "strongPass123",
            passwordConfirmation = "strongPass123",
            creatingAccount = true
        )

        assertTrue(errors.isValid)
    }

    @Test
    fun registrationRequiresValidNameEmailAndPasswordConfirmation() {
        val errors = validateEmailAuthForm(
            displayName = "V",
            email = "not-an-email",
            password = "short",
            passwordConfirmation = "different",
            creatingAccount = true
        )

        assertEquals("Informe um nome de operador entre 2 e 20 caracteres.", errors.displayName)
        assertEquals("Digite um endereço de e-mail válido.", errors.email)
        assertEquals("Use uma senha com pelo menos 8 caracteres.", errors.password)
        assertEquals("As senhas não coincidem.", errors.passwordConfirmation)
    }

    @Test
    fun signInDoesNotRequireRegistrationOnlyFieldsOrNewPasswordLength() {
        val errors = validateEmailAuthForm(
            displayName = "",
            email = "vulture@example.com",
            password = "legacy1",
            passwordConfirmation = "",
            creatingAccount = false
        )

        assertTrue(errors.isValid)
    }

    @Test
    fun emailIsTrimmedBeforeValidation() {
        val errors = validateEmailAuthForm(
            displayName = "Vulture",
            email = "  vulture@example.com  ",
            password = "strongPass123",
            passwordConfirmation = "strongPass123",
            creatingAccount = true
        )

        assertTrue(errors.isValid)
    }
}
