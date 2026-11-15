package com.example.a5minscreen

import retrofit2.HttpException
import java.io.IOException

fun mensagemDeErro(e: Exception): String = when (e) {
    is HttpException ->
        if (e.code() == 401)
            "API key inválida (401). Confirma a Constants.API_KEY."
        else
            "Erro do servidor (${e.code()})."

    is IOException -> "Sem ligação à internet."

    else -> "Ocorreu um erro: ${e.message ?: "Erro desconhecido."}"
}