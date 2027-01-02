package com.example.a5minscreen.viewmodel

import androidx.lifecycle.ViewModel
import com.example.a5minscreen.data.Estado
import com.example.a5minscreen.data.FilmePessoaApi
import com.example.a5minscreen.data.PessoaApi
import com.example.a5minscreen.data.TmdbApi
import kotlinx.coroutines.flow.MutableStateFlow

// ViewModel do ecrã de um artista (ator/pessoa): dados da pessoa + os filmes em que entrou
class ArtistaViewModel : ViewModel() {
    private val api = TmdbApi.service
    val pessoa = MutableStateFlow<Estado<PessoaApi>>(Estado.Carregando)
    val filmes = MutableStateFlow<Estado<List<FilmePessoaApi>>>(Estado.Carregando)

    fun carregar(id: Int) {
        carregarEstado(pessoa) { api.pessoa(id) }
        carregarEstado(filmes) {
            api.filmesDaPessoa(id).cast.orEmpty()
                .filter { it.posterPath != null }          // só filmes com capa
                .distinctBy { it.id }                      // sem repetidos
                .sortedByDescending { it.popularity ?: 0.0 } // os mais conhecidos primeiro
        }
    }
}
