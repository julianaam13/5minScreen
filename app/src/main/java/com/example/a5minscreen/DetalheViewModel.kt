package com.example.a5minscreen

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow

// ViewModel do ecrã de detalhe: vai buscar UM filme (com elenco) à TMDB
class DetalheViewModel : ViewModel() {
    private val api = TmdbApi.service
    val detalhe = MutableStateFlow<Estado<FilmeDetalheApi>>(Estado.Carregando) // começa em "A carregar"
    fun carregar(id: Int) = carregarEstado(detalhe) { api.detalhe(id, "credits") }
}