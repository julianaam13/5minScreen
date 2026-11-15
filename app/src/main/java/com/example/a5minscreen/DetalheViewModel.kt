package com.example.a5minscreen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

// ViewModel do ecrã de detalhe: vai buscar UM filme (com elenco) à TMDB
class DetalheViewModel : ViewModel() {
    private val api = TmdbApi.service
    val detalhe = MutableStateFlow<Estado<FilmeDetalheApi>>(Estado.Carregando) // começa em "A carregar"
    fun carregar(id: Int) { // chamada pelo ecrã ao abrir (e no "Tentar de novo")
        detalhe.value = Estado.Carregando
        viewModelScope.launch {
            val resultado: Estado<FilmeDetalheApi> = try {
                Estado.Ok(api.detalhe(id, "credits")) // GET movie/{id}?append_to_response=credits
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Estado.Erro(mensagemDeErro(e))
            }
            detalhe.value = resultado
        }
    }
}