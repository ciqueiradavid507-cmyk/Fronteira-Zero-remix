package com.example.ui.auth

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

fun submitEmailPasswordAuth(
    displayName: String,
    email: String,
    password: String,
    creatingAccount: Boolean,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope
) {
    scope.launch {
        try {
            val auth = Firebase.auth
            val user = if (creatingAccount) {
                auth.createUserWithEmailAndPassword(email.trim(), password).await().user
            } else {
                auth.signInWithEmailAndPassword(email.trim(), password).await().user
            } ?: throw IllegalStateException("Não foi possível concluir a autenticação.")

            if (creatingAccount) {
                try {
                    user.updateProfile(
                        UserProfileChangeRequest.Builder()
                            .setDisplayName(displayName.trim())
                            .build()
                    ).await()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    // A conta já existe neste ponto; preserve a sessão se o metadado do perfil falhar.
                    Log.w("EmailAuth", "Conta criada, mas não foi possível salvar o nome do operador.", error)
                }
            }
            onAuthSuccess()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            onAuthError(error.toEmailAuthMessage(creatingAccount))
        }
    }
}

private fun Exception.toEmailAuthMessage(creatingAccount: Boolean): String {
    val code = (this as? FirebaseAuthException)?.errorCode
    return when (code) {
        "ERROR_EMAIL_ALREADY_IN_USE", "ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL" ->
            "Este e-mail já está associado a uma conta. Entre com a senha ou com o Google."
        "ERROR_INVALID_EMAIL" -> "O endereço de e-mail é inválido."
        "ERROR_WEAK_PASSWORD" -> "Escolha uma senha mais forte, com pelo menos 8 caracteres."
        "ERROR_USER_NOT_FOUND", "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL", "ERROR_INVALID_LOGIN_CREDENTIALS" ->
            "E-mail ou senha incorretos. Confira os dados e tente novamente."
        "ERROR_OPERATION_NOT_ALLOWED" ->
            "O acesso por e-mail ainda não está ativado no Firebase deste app."
        "ERROR_TOO_MANY_REQUESTS" -> "Muitas tentativas. Aguarde um pouco antes de tentar novamente."
        "ERROR_NETWORK_REQUEST_FAILED" -> "Sem conexão com a internet. Verifique sua rede e tente novamente."
        else -> localizedMessage?.takeIf { it.isNotBlank() }
            ?: if (creatingAccount) "Não foi possível criar a conta. Tente novamente." else "Não foi possível entrar. Tente novamente."
    }
}
