package com.example.a5minscreen.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.a5minscreen.data.AppDatabase
import com.example.a5minscreen.data.Atividade
import com.example.a5minscreen.data.FavoritoComFilme
import com.example.a5minscreen.data.FilmeEntity
import com.example.a5minscreen.data.FilmeVistoEntity
import com.example.a5minscreen.data.OrdemVistos
import com.example.a5minscreen.data.Repositorio
import com.example.a5minscreen.data.TIPO_GOSTO
import com.example.a5minscreen.data.TIPO_WATCHLIST
import com.example.a5minscreen.data.VistoComFilme
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// ViewModel da biblioteca do utilizador (gostos, vistos, watchlist, atividade).
// ALTERADO: tudo é lido e gravado PARA A CONTA COM SESSÃO. Quando alguém sai ou entra com outra conta,
// as listas mudam sozinhas.
@OptIn(ExperimentalCoroutinesApi::class)
class BibliotecaViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = Repositorio(AppDatabase.getInstance(application))
    private val auth = FirebaseAuth.getInstance()

    // NOVO: o uid da conta com sessão (null = ninguém). Muda sozinho quando se entra ou se sai.
    val uidAtual = MutableStateFlow(auth.currentUser?.uid)
    private val ouvinteSessao = FirebaseAuth.AuthStateListener { fa -> uidAtual.value = fa.currentUser?.uid }

    init { auth.addAuthStateListener(ouvinteSessao) }                 // começa a escutar a sessão
    override fun onCleared() { auth.removeAuthStateListener(ouvinteSessao) }

    // flatMapLatest: sempre que o uid muda, ABANDONA a leitura anterior e começa a da conta nova.
    // Sem sessão (uid == null) devolve listas vazias.
    val gostos = uidAtual
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList<FavoritoComFilme>()) else repo.gostos(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val watchlist = uidAtual
        .flatMapLatest { uid ->
            if (uid == null) flowOf(emptyList<FavoritoComFilme>()) else repo.watchlist(uid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val vistos = uidAtual
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList<VistoComFilme>()) else repo.vistos(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Ordem escolhida para o diário (o ecrã muda-a; a lista refaz-se sozinha)
    val ordemVistos = MutableStateFlow(OrdemVistos.RECENTES)

    // O diário JÁ ORDENADO pela base de dados (ORDER BY no DAO), conforme a conta e a ordem
    // Filtro do diário: nota mínima (0 = todos, 8 = 4 estrelas ou mais, 10 = 5 estrelas)
    val notaMinima = MutableStateFlow(0)

    // Volta à ordem e ao filtro iniciais do diário
    fun reporFiltros() {
        notaMinima.value = 0
        ordemVistos.value = OrdemVistos.RECENTES
    }

    // Se a conta muda (entrar, sair, trocar de conta), os filtros voltam ao início.
    // (drop(1) ignora o valor inicial; este init tem de ficar DEPOIS das linhas acima)
    init {
        viewModelScope.launch { uidAtual.drop(1).collect { reporFiltros() } }
    }

    val vistosOrdenados = combine(uidAtual, ordemVistos, notaMinima) { uid, ordem, minimo -> Triple(uid, ordem, minimo) }
        .flatMapLatest { (uid, ordem, minimo) ->
            if (uid == null) flowOf(emptyList<VistoComFilme>()) else repo.vistosOrdenados(uid, ordem, minimo)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Média das tuas notas (1 a 10 = meias estrelas). null = ainda não classificaste nada.
    val mediaNotas = uidAtual
        .flatMapLatest { uid -> if (uid == null) flowOf<Double?>(null) else repo.mediaNotas(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val atividade = uidAtual
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList<Atividade>()) else repo.atividade(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Estado de UM filme (botões do Detalhe), também ligado à conta atual
    fun existeFavorito(id: Int, tipo: String): Flow<Boolean> =
        uidAtual.flatMapLatest { uid -> if (uid == null) flowOf(false) else repo.existeFavorito(uid, id, tipo) }

    fun visto(id: Int): Flow<FilmeVistoEntity?> =
        uidAtual.flatMapLatest { uid ->
            if (uid == null) flowOf<FilmeVistoEntity?>(null) else repo.visto(uid, id)
        }

    // Ações: sem sessão não fazem nada (o ecrã nem mostra os botões)
    fun alternarGosto(filme: FilmeEntity) {
        val uid = uidAtual.value ?: return
        viewModelScope.launch { repo.alternarFavorito(uid, filme, TIPO_GOSTO) }
    }

    fun alternarWatchlist(filme: FilmeEntity) {
        val uid = uidAtual.value ?: return
        viewModelScope.launch { repo.alternarFavorito(uid, filme, TIPO_WATCHLIST) }
    }

    fun alternarVisto(filme: FilmeEntity) {
        val uid = uidAtual.value ?: return
        viewModelScope.launch { repo.alternarVisto(uid, filme) }
    }

    fun classificar(filme: FilmeEntity, nota: Int) {
        val uid = uidAtual.value ?: return
        viewModelScope.launch { repo.classificar(uid, filme, nota) }
    }
}