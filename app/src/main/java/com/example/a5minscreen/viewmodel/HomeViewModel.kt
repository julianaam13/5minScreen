package com.example.a5minscreen.viewmodel

import androidx.lifecycle.ViewModel
import com.example.a5minscreen.data.Estado
import com.example.a5minscreen.data.FilmeApi
import com.example.a5minscreen.data.TmdbApi
import kotlinx.coroutines.flow.MutableStateFlow

// ViewModel da Home: vai buscar os filmes à TMDB e guarda-os. Sobrevive a rotações do ecrã.
class HomeViewModel : ViewModel() {
    private val api = TmdbApi.service        // o Retrofit criado no TmdbService.kt

    // Cada secção da Home tem o seu estado (começa em "A carregar")
    val populares = MutableStateFlow<Estado<List<FilmeApi>>>(Estado.Carregando)
    val melhores = MutableStateFlow<Estado<List<FilmeApi>>>(Estado.Carregando)
    val emCartaz = MutableStateFlow<Estado<List<FilmeApi>>>(Estado.Carregando)
    val brevemente = MutableStateFlow<Estado<List<FilmeApi>>>(Estado.Carregando)

    init {
        recarregar()
    }       // ao criar o ViewModel, já pede os dados

    fun recarregar() {                                     // também é chamada pelo botão "Tentar de novo"
        carregarEstado(populares) { api.populares().results }     // GET movie/popular  -> lista de filmes
        carregarEstado(melhores) { api.melhores().results }       // GET movie/top_rated
        carregarEstado(emCartaz) { api.emCartaz().results }       // GET movie/now_playing
        carregarEstado(brevemente) { api.brevemente().results }   // GET movie/upcoming
    }
}
