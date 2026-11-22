package com.example.a5minscreen

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

// Único sítio que fala com a base de dados. Monta também a Atividade.
const val TIPO_GOSTO = "GOSTO"
const val TIPO_WATCHLIST = "WATCHLIST"
// A atividade NÃO é uma tabela: é uma lista montada juntando as 3 formas de interação
enum class TipoAtividade { GOSTEI, WATCHLIST, VISTO }
data class Atividade(val filme: FilmeEntity, val tipo: TipoAtividade, val nota: Int?, val data: Long)

// REPOSITÓRIO: o único sítio que fala com a base de dados (como o MyRepository do stor).
// Os ecrãs nunca falam com os DAOs diretamente.

class Repositorio(db: AppDatabase) {
    private val filmeDao = db.filmeDao()
    private val favoritoDao = db.favoritoDao()
    private val vistoDao = db.filmeVistoDao()
    val gostos: Flow<List<FavoritoComFilme>> = favoritoDao.listar(TIPO_GOSTO)
    val watchlist: Flow<List<FavoritoComFilme>> = favoritoDao.listar(TIPO_WATCHLIST)
    val vistos: Flow<List<VistoComFilme>> = vistoDao.listar()
    // combine: junta 3 Flows num só. Sempre que QUALQUER um muda, este bloco corre outra vez.
    val atividade: Flow<List<Atividade>> = combine(gostos, watchlist, vistos) { g, w, v ->
        val lista =
            g.map { Atividade(it.filme, TipoAtividade.GOSTEI, null, it.favorito.data) } +
                    w.map { Atividade(it.filme, TipoAtividade.WATCHLIST, null, it.favorito.data) } +
                    v.map { Atividade(it.filme, TipoAtividade.VISTO, it.visto.nota, it.visto.data) }
        lista.sortedByDescending { it.data } // mais recente primeiro
    }
    fun existeFavorito(filmeId: Int, tipo: String): Flow<Boolean> = favoritoDao.existe(filmeId, tipo)
    fun visto(filmeId: Int): Flow<FilmeVistoEntity?> = vistoDao.observar(filmeId)
    // Se já existe, remove; se não existe, adiciona (botões de coração e de watchlist)
    suspend fun alternarFavorito(filme: FilmeEntity, tipo: String) {
        filmeDao.inserir(filme) // 1.º garante que o filme existe (chave estrangeira)
        if (favoritoDao.contar(filme.id, tipo) > 0) {
            favoritoDao.remover(filme.id, tipo)
        } else {
            val agora = System.currentTimeMillis()
            favoritoDao.inserir(FavoritoEntity(filmeId = filme.id, tipo = tipo, data = agora))
        }
    }

    suspend fun alternarVisto(filme: FilmeEntity) {
        filmeDao.inserir(filme)
        if (vistoDao.obter(filme.id) != null) {
            vistoDao.remover(filme.id)
        } else {
            vistoDao.guardar(FilmeVistoEntity(filme.id, null, System.currentTimeMillis()))
        }
    }
    // Classificar também marca como visto. Tocar na MESMA nota outra vez remove a nota.
    suspend fun classificar(filme: FilmeEntity, nota: Int) {
        filmeDao.inserir(filme)
        val atual = vistoDao.obter(filme.id)
        val novaNota = if (atual?.nota == nota) null else nota
        vistoDao.guardar(FilmeVistoEntity(filme.id, novaNota, System.currentTimeMillis()))
    }
}