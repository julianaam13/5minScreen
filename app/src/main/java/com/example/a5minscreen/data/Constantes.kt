package com.example.a5minscreen.data

import com.example.a5minscreen.BuildConfig

// Constantes da app: endereço da API, chave e construção dos URLs das imagens

object Constantes {
    const val BASE_URL = "https://api.themoviedb.org/3/"      // endereço base da TMDB (termina sempre em "/")
    const val API_KEY = BuildConfig.TMDB_API_KEY
    const val IDIOMA = "pt-PT"

    private const val IMG = "https://image.tmdb.org/t/p/"      // a TMDB devolve só "/abc.jpg": é preciso juntar isto à frente
    fun poster(path: String?): String? = path?.let { "${IMG}w342$it" }   // capa de tamanho médio
    fun fundo(path: String?): String? = path?.let { "${IMG}w780$it" }    // imagem larga (backdrop)
    fun logo(path: String?): String? = path?.let { "${IMG}w92$it" }       // logótipo de plataforma
    fun perfil(path: String?): String? = path?.let { "${IMG}w185$it" }   // foto de ator

}
