package com.example.a5minscreen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

// ViewModel da Pesquisa: guarda os géneros, os resultados da pesquisa
// e os filmes da categoria que o utilizador abriu

class PesquisaViewModel : ViewModel() {
    private val api = TmdbApi.service
    val generos = MutableStateFlow<Estado<List<GeneroApi>>>(Estado.Carregando)
    // Começa em "Ok" com lista vazia: ainda ninguém pesquisou nada
    val resultados = MutableStateFlow<Estado<List<ResultadoMultiApi>>>(Estado.Ok(emptyList()))
    // null = nenhuma categoria aberta (mostra o "Explorar")
    val categoriaAberta = MutableStateFlow<Categoria?>(null)
    val filmesDaCategoria = MutableStateFlow<Estado<List<FilmeApi>>>(Estado.Carregando)
    // Guarda a pesquisa que está "à espera"; serve para a poder cancelar (ver pesquisar)
    private var jobPesquisa: Job? = null
    init { carregarGeneros() }
    fun carregarGeneros() {
        carregar(generos) { api.generos().genres } // GET genre/movie/list
    }

// DEBOUNCE: em vez de pedir à TMDB a cada letra escrita, espera 400 ms.
// Se o utilizador escrever outra letra nesse tempo, a espera anterior é CANCELADA e começa uma nova.
// Resultado: só se faz 1 pedido quando ele pára de escrever.

    fun pesquisar(texto: String) {
        jobPesquisa?.cancel() // cancela a pesquisa anterior (se existir)
        if (texto.isBlank()) {
            resultados.value = Estado.Ok(emptyList()) // caixa vazia = sem resultados
            return
        }
        resultados.value = Estado.Carregando // mostra já o spinner
        jobPesquisa = viewModelScope.launch {
            delay(400) // pausa SEM bloquear a app (é cancelável)
            val resultado: Estado<List<ResultadoMultiApi>> = try {
                Estado.Ok(api.pesquisar(texto.trim()).results) // GET search/multi?query=texto
            } catch (e: CancellationException) {
                throw e // foi cancelada: não é um erro
            } catch (e: Exception) {
                Estado.Erro(mensagemDeErro(e)) // função partilhada (Models.kt)
            }
            resultados.value = resultado
        }
    }

    // Abre uma categoria (ou fecha, se for null) e vai buscar os filmes dela
    fun abrirCategoria(categoria: Categoria?) {
        categoriaAberta.value = categoria
        if (categoria == null) return // fechar: não há nada para carregar
        carregar(filmesDaCategoria) {
    // when sobre uma sealed class: tem de cobrir TODAS as opções
            when (categoria) {
                Categoria.MelhoresNotas -> api.melhores().results
                Categoria.Populares -> api.populares().results
                Categoria.EmCartaz -> api.emCartaz().results
                Categoria.Brevemente -> api.brevemente().results
                is Categoria.Genero -> api.porGenero(categoria.id, "popularity.desc").results
            }
        }
    }

    // Igual ao do HomeViewModel: põe "A carregar", pede, guarda Ok ou Erro
    private fun <T> carregar(destino: MutableStateFlow<Estado<T>>, pedido: suspend () -> T) {
        destino.value = Estado.Carregando
        viewModelScope.launch {
            val resultado: Estado<T> = try {
                Estado.Ok(pedido())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Estado.Erro(mensagemDeErro(e))
            }
            destino.value = resultado
        }
    }
}