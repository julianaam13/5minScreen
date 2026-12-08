package com.example.a5minscreen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

// ViewModel da Pesquisa: géneros, resultados, e os filmes de uma categoria COM PÁGINAS.
class PesquisaViewModel : ViewModel() {
    private val api = TmdbApi.service

    val generos = MutableStateFlow<Estado<List<GeneroApi>>>(Estado.Carregando)
    val resultados = MutableStateFlow<Estado<List<ResultadoMultiApi>>>(Estado.Ok(emptyList()))
    val categoriaAberta = MutableStateFlow<Categoria?>(null)
    val filmesDaCategoria = MutableStateFlow<Estado<List<FilmeApi>>>(Estado.Carregando)

    // NOVO: controlo das páginas. A TMDB devolve 20 filmes por página.
    val temMais = MutableStateFlow(false)           // ainda há mais páginas para carregar?
    val aCarregarMais = MutableStateFlow(false)     // true enquanto vai buscar a página seguinte
    private var paginaAtual = 0
    private var totalPaginas = 1

    private var jobPesquisa: Job? = null
    private var jobCategoria: Job? = null           // NOVO: para cancelar se trocares de categoria

    init { carregarGeneros() }

    fun carregarGeneros() {
        carregar(generos) { api.generos().genres }
    }

    fun pesquisar(texto: String) {
        jobPesquisa?.cancel()
        if (texto.isBlank()) {
            resultados.value = Estado.Ok(emptyList())
            return
        }
        resultados.value = Estado.Carregando
        jobPesquisa = viewModelScope.launch {
            delay(400)
            val resultado: Estado<List<ResultadoMultiApi>> = try {
                Estado.Ok(api.pesquisar(texto.trim()).results)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Estado.Erro(mensagemDeErro(e))
            }
            resultados.value = resultado
        }
    }

    // ALTERADO: abre a categoria e carrega só a PÁGINA 1.
    fun abrirCategoria(categoria: Categoria?) {
        jobCategoria?.cancel()                       // abandona qualquer pedido da categoria anterior
        categoriaAberta.value = categoria
        paginaAtual = 0
        totalPaginas = 1
        temMais.value = false
        aCarregarMais.value = false
        if (categoria == null) return

        filmesDaCategoria.value = Estado.Carregando
        jobCategoria = viewModelScope.launch {
            val resultado: Estado<List<FilmeApi>> = try {
                val resposta = pedirPagina(categoria, 1)
                paginaAtual = 1
                totalPaginas = resposta.totalPages
                temMais.value = paginaAtual < totalPaginas
                Estado.Ok(resposta.results)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Estado.Erro(mensagemDeErro(e))
            }
            filmesDaCategoria.value = resultado
        }
    }

    // NOVO: carrega a página SEGUINTE e junta-a à lista (o ecrã chama isto quando chegas ao fim).
    fun carregarMais() {
        val categoria = categoriaAberta.value ?: return
        val atual = filmesDaCategoria.value
        if (atual !is Estado.Ok) return                          // só depois da 1.ª página
        if (aCarregarMais.value || paginaAtual >= totalPaginas) return   // já a carregar, ou não há mais

        aCarregarMais.value = true
        jobCategoria = viewModelScope.launch {
            try {
                val resposta = pedirPagina(categoria, paginaAtual + 1)
                paginaAtual += 1
                totalPaginas = resposta.totalPages
                temMais.value = paginaAtual < totalPaginas
                // distinctBy: a TMDB às vezes repete um filme entre páginas; assim não aparece 2 vezes
                filmesDaCategoria.value = Estado.Ok((atual.dados + resposta.results).distinctBy { it.id })
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Falhou: não estraga a lista. O utilizador pode arrastar outra vez.
            }
            aCarregarMais.value = false
        }
    }

    // Escolhe o pedido certo para a categoria e a página
    private suspend fun pedirPagina(categoria: Categoria, pagina: Int): FilmesResponse = when (categoria) {
        Categoria.MelhoresNotas -> api.listaPagina("top_rated", pagina)
        Categoria.Populares -> api.listaPagina("popular", pagina)
        Categoria.EmCartaz -> api.listaPagina("now_playing", pagina)
        Categoria.Brevemente -> api.listaPagina("upcoming", pagina)
        is Categoria.Genero -> api.porGenero(categoria.id, "popularity.desc", pagina)
    }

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