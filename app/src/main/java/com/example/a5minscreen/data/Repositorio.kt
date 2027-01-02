package com.example.a5minscreen.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

const val TIPO_GOSTO = "GOSTO"
const val TIPO_WATCHLIST = "WATCHLIST"

// Como ordenar o diário (filmes vistos)
enum class OrdemVistos { RECENTES, MELHOR_NOTA }

enum class TipoAtividade { GOSTEI, WATCHLIST, VISTO }
data class Atividade(val filme: FilmeEntity, val tipo: TipoAtividade, val nota: Int?, val data: Long)

// REPOSITÓRIO. ALTERADO: todas as funções recebem o uid da conta, para cada conta ver só os SEUS dados.
class Repositorio(db: AppDatabase) {
    private val filmeDao = db.filmeDao()
    private val favoritoDao = db.favoritoDao()
    private val vistoDao = db.filmeVistoDao()

    // ALTERADO: deixaram de ser valores fixos e passaram a ser funções (precisam do uid)
    fun gostos(uid: String): Flow<List<FavoritoComFilme>> = favoritoDao.listar(uid, TIPO_GOSTO)
    fun watchlist(uid: String): Flow<List<FavoritoComFilme>> = favoritoDao.listar(uid, TIPO_WATCHLIST)
    fun vistos(uid: String): Flow<List<VistoComFilme>> = vistoDao.listar(uid)
    fun vistosOrdenados(uid: String, ordem: OrdemVistos, minimo: Int): Flow<List<VistoComFilme>> =
        if (ordem == OrdemVistos.MELHOR_NOTA) vistoDao.listarPorNotaFiltrado(uid, minimo)
        else vistoDao.listarFiltrado(uid, minimo)
    fun mediaNotas(uid: String): Flow<Double?> = vistoDao.mediaNotas(uid)

    fun atividade(uid: String): Flow<List<Atividade>> =
        combine(gostos(uid), watchlist(uid), vistos(uid)) { g, w, v ->
            val lista =
                g.map { Atividade(it.filme, TipoAtividade.GOSTEI, null, it.favorito.data) } +
                        w.map { Atividade(it.filme, TipoAtividade.WATCHLIST, null, it.favorito.data) } +
                        v.map { Atividade(it.filme, TipoAtividade.VISTO, it.visto.nota, it.visto.data) }
            lista.sortedByDescending { it.data }
        }

    fun existeFavorito(uid: String, filmeId: Int, tipo: String): Flow<Boolean> =
        favoritoDao.existe(uid, filmeId, tipo)

    fun visto(uid: String, filmeId: Int): Flow<FilmeVistoEntity?> = vistoDao.observar(uid, filmeId)

    suspend fun alternarFavorito(uid: String, filme: FilmeEntity, tipo: String) {
        filmeDao.inserir(filme)
        if (favoritoDao.contar(uid, filme.id, tipo) > 0) {
            favoritoDao.remover(uid, filme.id, tipo)
        } else {
            val agora = System.currentTimeMillis()
            favoritoDao.inserir(
                FavoritoEntity(
                    uid = uid,
                    filmeId = filme.id,
                    tipo = tipo,
                    data = agora
                )
            )
            if (tipo == TIPO_GOSTO) {
                // dar "gosto" também marca como visto (se ainda não estiver), sem mexer na nota
                if (vistoDao.obter(uid, filme.id) == null) {
                    vistoDao.guardar(FilmeVistoEntity(uid, filme.id, null, agora))
                }
                // e, como já viste o filme, sai da watchlist
                favoritoDao.remover(uid, filme.id, TIPO_WATCHLIST)
            }
        }
    }

    suspend fun alternarVisto(uid: String, filme: FilmeEntity) {
        filmeDao.inserir(filme)
        if (vistoDao.obter(uid, filme.id) != null) {
            // "não visto": sai o visto (e com ele a nota) e também o gosto
            vistoDao.remover(uid, filme.id)
            favoritoDao.remover(uid, filme.id, TIPO_GOSTO)
        } else {
            vistoDao.guardar(FilmeVistoEntity(uid, filme.id, null, System.currentTimeMillis()))
            // marcar como visto tira o filme da watchlist
            favoritoDao.remover(uid, filme.id, TIPO_WATCHLIST)
        }
    }

    // nota: 1 a 10 (meias estrelas). Tocar na MESMA nota outra vez remove a nota.
    suspend fun classificar(uid: String, filme: FilmeEntity, nota: Int) {
        filmeDao.inserir(filme)
        val atual = vistoDao.obter(uid, filme.id)
        val novaNota = if (atual?.nota == nota) null else nota
        vistoDao.guardar(FilmeVistoEntity(uid, filme.id, novaNota, System.currentTimeMillis()))
        // dar uma nota também tira o filme da watchlist (já o viste)
        if (novaNota != null) favoritoDao.remover(uid, filme.id, TIPO_WATCHLIST)
    }
}