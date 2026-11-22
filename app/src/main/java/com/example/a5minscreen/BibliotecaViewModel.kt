package com.example.a5minscreen

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// Expõe os dados ao ecrã e executa as ações dos botões.

// ViewModel da "biblioteca" do utilizador: gostos, watchlist, diário e atividade.
// AndroidViewModel (e não ViewModel) porque precisa do Application para abrir a base de dados.
class BibliotecaViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = Repositorio(AppDatabase.getInstance(application))

    // stateIn converte o Flow da base de dados num StateFlow que o ecrã consegue observar.
    // WhileSubscribed(5000): continua a ouvir 5 s depois do ecrã sair (evita recarregar numa rotação).
    // emptyList() = valor inicial, enquanto a base de dados ainda não respondeu.

    val gostos =
        repo.gostos.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val watchlist =
        repo.watchlist.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val vistos =
        repo.vistos.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val atividade =
        repo.atividade.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Estado de UM filme (usado nos botões do Detalhe)
    fun existeFavorito(id: Int, tipo: String) = repo.existeFavorito(id, tipo)

    fun visto(id: Int) = repo.visto(id)

    // Ações. As funções do repositório são "suspend", por isso correm dentro de uma coroutine.
    fun alternarGosto(filme: FilmeEntity) =
        viewModelScope.launch { repo.alternarFavorito(filme, TIPO_GOSTO) }

    fun alternarWatchlist(filme: FilmeEntity) =
        viewModelScope.launch { repo.alternarFavorito(filme, TIPO_WATCHLIST) }

    fun alternarVisto(filme: FilmeEntity) = viewModelScope.launch { repo.alternarVisto(filme) }

    fun classificar(filme: FilmeEntity, nota: Int) =
        viewModelScope.launch { repo.classificar(filme, nota) }
}