package com.example.a5minscreen

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

// TABELA 1: filmes

// Uma cópia dos dados do filme, guardada no telemóvel.
// Serve para o Perfil e a Atividade mostrarem os filmes SEM ir outra vez à internet.
// @Entity = "esta classe é uma tabela"; cada propriedade é uma coluna.
@Entity(tableName = "filmes")
data class FilmeEntity(
    @PrimaryKey val id: Int, // o id da TMDB serve de chave primária (não se repete)
    val titulo: String,
    val sinopse: String?,
    val posterPath: String?,
    val backdropPath: String?,
    val dataEstreia: String?,
    val notaTmdb: Double?
)

// TABELA 2: favoritos
// Uma linha por cada "gosto" ou "watchlist". A coluna "tipo" diz qual dos dois é.
@Entity(
    tableName = "favoritos",
    // CHAVE ESTRANGEIRA: filmeId tem de existir na tabela filmes.
    // CASCADE: se o filme for apagado, os favoritos dele apagam-se também.
    foreignKeys = [ForeignKey(
        entity = FilmeEntity::class, parentColumns = ["id"],
        childColumns = ["filmeId"], onDelete = ForeignKey.CASCADE
    )],
    // unique = true: o mesmo filme não pode ter dois "gostos" nem duas "watchlists"
    indices = [Index(value = ["filmeId", "tipo"], unique = true)]
)

data class FavoritoEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0, // o Room inventa o id (1, 2, 3...)
    val filmeId: Int,
    val tipo: String, // "GOSTO" ou "WATCHLIST"
    val data: Long // quando foi marcado (milissegundos)
)

// TABELA 3: filmes_vistos (o diário)
// Uma linha por filme visto. nota = 1 a 5 estrelas, ou null (visto, mas sem nota).
@Entity(
    tableName = "filmes_vistos",
    foreignKeys = [ForeignKey(
        entity = FilmeEntity::class, parentColumns = ["id"],
        childColumns = ["filmeId"], onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("filmeId")]
)

data class FilmeVistoEntity(
    @PrimaryKey val filmeId: Int, // um filme só pode estar "visto" uma vez
    val nota: Int?,
    val data: Long
)

// Juntar tabelas (tipo um JOIN)
// @Embedded = "traz os campos desta classe para aqui"
// @Relation = "e vai buscar o filme correspondente, ligando filmeId ao id"
data class FavoritoComFilme(
    @Embedded val favorito: FavoritoEntity,
    @Relation(parentColumn = "filmeId", entityColumn = "id") val filme: FilmeEntity
)

data class VistoComFilme(
    @Embedded val visto: FilmeVistoEntity,
    @Relation(parentColumn = "filmeId", entityColumn = "id") val filme: FilmeEntity
)

// DAOs: as operações sobre cada tabela
// DAO = "Data Access Object". Escreves só a interface; o Room gera o código.
@Dao
interface FilmeDao {
    // IGNORE e não REPLACE! O REPLACE apagava o filme e, por causa do CASCADE,
    // apagava também os gostos e o diário dele. Com IGNORE, se já existe, não faz nada.
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun inserir(filme: FilmeEntity)
}
@Dao
interface FavoritoDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun inserir(favorito: FavoritoEntity)
    @Query("DELETE FROM favoritos WHERE filmeId = :filmeId AND tipo = :tipo")
    suspend fun remover(filmeId: Int, tipo: String)
    @Query("SELECT COUNT(*) FROM favoritos WHERE filmeId = :filmeId AND tipo = :tipo")
    suspend fun contar(filmeId: Int, tipo: String): Int
    // Devolve um Flow: a UI é avisada SOZINHA sempre que o valor muda na base de dados
    @Query("SELECT EXISTS(SELECT 1 FROM favoritos WHERE filmeId = :filmeId AND tipo = :tipo)")
    fun existe(filmeId: Int, tipo: String): Flow<Boolean>
    // @Transaction: necessário quando há @Relation (o Room faz 2 consultas e quer que sejam atómicas)
    @Transaction
    @Query("SELECT * FROM favoritos WHERE tipo = :tipo ORDER BY data DESC")
    fun listar(tipo: String): Flow<List<FavoritoComFilme>>
}

@Dao
interface FilmeVistoDao {
    // REPLACE aqui é de propósito: serve para ATUALIZAR a nota de um filme já visto
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(visto: FilmeVistoEntity)
    @Query("DELETE FROM filmes_vistos WHERE filmeId = :filmeId")
    suspend fun remover(filmeId: Int)
    @Query("SELECT * FROM filmes_vistos WHERE filmeId = :filmeId")
    suspend fun obter(filmeId: Int): FilmeVistoEntity? // uma leitura só (sem Flow)
    @Query("SELECT * FROM filmes_vistos WHERE filmeId = :filmeId")
    fun observar(filmeId: Int): Flow<FilmeVistoEntity?> // acompanha as mudanças
    @Transaction
    @Query("SELECT * FROM filmes_vistos ORDER BY data DESC")
    fun listar(): Flow<List<VistoComFilme>>
}

// ===================== A base de dados =====================
@Database(
    entities = [FilmeEntity::class, FavoritoEntity::class, FilmeVistoEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun filmeDao(): FilmeDao
    abstract fun favoritoDao(): FavoritoDao
    abstract fun filmeVistoDao(): FilmeVistoDao
    // SINGLETON (como no exemplo do stor): só existe UMA base de dados em toda a app
    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null
        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) { // synchronized: evita criar duas ao mesmo tempo
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext, AppDatabase::class.java, "cinema_database"
                ).build().also { INSTANCE = it }
            }
    }
}

// Conversões entre modelos
// Do filme da API (detalhe) para a linha da tabela filmes
fun FilmeDetalheApi.paraEntity() = FilmeEntity(
    id, title, overview, posterPath, backdropPath, releaseDate, voteAverage
)

// Da linha da tabela para o modelo que o MovieCard sabe desenhar
fun FilmeEntity.paraMovie() = Movie(
    id = id,
    title = titulo,
    posterUrl = Constants.poster(posterPath) ?: "",
    rating = notaTmdb?.takeIf { it > 0 }?.let { "%.1f".format(it) } ?: "Sem avaliações"
)