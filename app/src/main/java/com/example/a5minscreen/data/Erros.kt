package com.example.a5minscreen.data

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.database.DatabaseError
import retrofit2.HttpException
import java.io.IOException

fun mensagemDeErro(e: Exception): String = when (e) {
    is HttpException ->
        if (e.code() == 401)
            "API key inválida (401). Confirma a Constantes.API_KEY."
        else
            "Erro do servidor (${e.code()})."

    is IOException -> "Sem ligação à internet."

    else -> "Ocorreu um erro: ${e.message ?: "Erro desconhecido."}"
}

// erros do Firebase Authentication, traduzidos para frases em português.
fun mensagemDeErroAuth(e: Exception?): String = when (e) {

    is FirebaseAuthWeakPasswordException -> "A password é fraca. Usa pelo menos 6 caracteres."
    is FirebaseAuthUserCollisionException -> "Já existe uma conta com esse email."
    is FirebaseAuthInvalidUserException -> "Não existe nenhuma conta com esse email."

// Nas versões recentes, "password errada" e "conta inexistente" chegam as duas aqui
    is FirebaseAuthInvalidCredentialsException -> "Email ou password incorretos."
    is FirebaseNetworkException -> "Sem ligação à internet."
    else -> "Não foi possível concluir: ${e?.message ?: "erro desconhecido"}"
}

// erros da Realtime Database (o Firebase dá um código numérico, DatabaseError.code)
fun mensagemDeErroBD(e: DatabaseError): String = when (e.code) {
    DatabaseError.PERMISSION_DENIED ->
        "Sem permissão. Confirma se tens sessão iniciada e se as regras estão publicadas."
    DatabaseError.NETWORK_ERROR, DatabaseError.DISCONNECTED -> "Sem ligação à internet."
    else -> "Erro na base de dados: ${e.message}"
}