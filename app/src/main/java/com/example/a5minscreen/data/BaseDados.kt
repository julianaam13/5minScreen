package com.example.a5minscreen.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

// ============ TABELA 1: filmes (cópia dos dados da TMDB; é igual para toda a gente) ============
@Entity(tableName = "filmes")
data class FilmeEntity(
    @PrimaryKey val id: Int,
    val titulo: String,
    val sinopse: String?,
    val posterPath: String?,
    val backdropPath: String?,
    val dataEstreia: String?,
    val notaTmdb: Double?
)

// ===================== TABELA 2: favoritos (gostos e watchlist) =====================
@Entity(
    tableName = "favoritos",
    foreignKeys = [ForeignKey(
        entity = FilmeEntity::class, parentColumns = ["id"],
        childColumns = ["filmeId"], onDelete = ForeignKey.CASCADE
    )],
    // ALTERADO: a unicidade agora inclui o uid. Cada CONTA pode ter o seu gosto e a sua watchlist por filme.
    indices = [Index(value = ["uid", "filmeId", "tipo"], unique = true), Index("filmeId")]
)
data class FavoritoEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val uid: String,                         // NOVO: de que conta é esta linha (o uid do Firebase)
    val filmeId: Int,
    val tipo: String,                        // "GOSTO" ou "WATCHLIST"
    val data: Long
)

// ===================== TABELA 3: filmes_vistos (o diário de cada conta) =====================
// ALTERADO: a chave primária passa a ser (uid, filmeId): cada conta tem o SEU diário.
// A nota vai de 1 a 10 (cada ponto = meia estrela). null = visto, sem nota.
@Entity(
    tableName = "filmes_vistos",
    primaryKeys = ["uid", "filmeId"],
    foreignKeys = [ForeignKey(
        entity = FilmeEntity::class, parentColumns = ["id"],
        childColumns = ["filmeId"], onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("filmeId")]
)
data class FilmeVistoEntity(
    val uid: String,                         // NOVO
    val filmeId: Int,
    val nota: Int?,
    val data: Long
)

data class FavoritoComFilme(
    @Embedded val favorito: FavoritoEntity,
    @Relation(parentColumn = "filmeId", entityColumn = "id") val filme: FilmeEntity
)

data class VistoComFilme(
    @Embedded val visto: FilmeVistoEntity,
    @Relation(parentColumn = "filmeId", entityColumn = "id") val filme: FilmeEntity
)

// ===================== DAOs: TODAS as consultas passam a filtrar pelo uid =====================
@Dao
interface FilmeDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun inserir(filme: FilmeEntity)
}

@Dao
interface FavoritoDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun inserir(favorito: FavoritoEntity)

    @Query("DELETE FROM favoritos WHERE uid = :uid AND filmeId = :filmeId AND tipo = :tipo")
    suspend fun remover(uid: String, filmeId: Int, tipo: String)

    @Query("SELECT COUNT(*) FROM favoritos WHERE uid = :uid AND filmeId = :filmeId AND tipo = :tipo")
    suspend fun contar(uid: String, filmeId: Int, tipo: String): Int

    @Query(
        "SELECT EXISTS(SELECT 1 FROM favoritos WHERE uid = :uid AND filmeId = :filmeId AND tipo = :tipo)"
    )
    fun existe(uid: String, filmeId: Int, tipo: String): Flow<Boolean>

    @Transaction
    @Query("SELECT * FROM favoritos WHERE uid = :uid AND tipo = :tipo ORDER BY data DESC")
    fun listar(uid: String, tipo: String): Flow<List<FavoritoComFilme>>
}

@Dao
interface FilmeVistoDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(visto: FilmeVistoEntity)

    @Query("DELETE FROM filmes_vistos WHERE uid = :uid AND filmeId = :filmeId")
    suspend fun remover(uid: String, filmeId: Int)

    @Query("SELECT * FROM filmes_vistos WHERE uid = :uid AND filmeId = :filmeId")
    suspend fun obter(uid: String, filmeId: Int): FilmeVistoEntity?

    @Query("SELECT * FROM filmes_vistos WHERE uid = :uid AND filmeId = :filmeId")
    fun observar(uid: String, filmeId: Int): Flow<FilmeVistoEntity?>

    @Transaction
    @Query("SELECT * FROM filmes_vistos WHERE uid = :uid ORDER BY data DESC")
    fun listar(uid: String): Flow<List<VistoComFilme>>

    // Mesmo diário, mas com as MELHORES NOTAS primeiro (sem nota fica no fim) e, em empate, o mais recente.
    @Transaction
    @Query("SELECT * FROM filmes_vistos WHERE uid = :uid ORDER BY nota DESC, data DESC")
    fun listarPorNota(uid: String): Flow<List<VistoComFilme>>

    // Diário FILTRADO por nota mínima. minimo = 0 -> todos (incluindo os sem nota); 8 -> 4 estrelas ou mais; 10 -> 5 estrelas.
    @Transaction
    @Query("SELECT * FROM filmes_vistos WHERE uid = :uid AND (:minimo = 0 OR nota >= :minimo) ORDER BY data DESC")
    fun listarFiltrado(uid: String, minimo: Int): Flow<List<VistoComFilme>>

    @Transaction
    @Query("SELECT * FROM filmes_vistos WHERE uid = :uid AND (:minimo = 0 OR nota >= :minimo) ORDER BY nota DESC, data DESC")
    fun listarPorNotaFiltrado(uid: String, minimo: Int): Flow<List<VistoComFilme>>

    // AVG = média. Só conta os filmes com nota (nota IS NOT NULL). Sem notas devolve null.
    @Query("SELECT AVG(nota) FROM filmes_vistos WHERE uid = :uid AND nota IS NOT NULL")
    fun mediaNotas(uid: String): Flow<Double?>
}

// ===================== A base de dados =====================
// ALTERADO: version = 2 (as tabelas mudaram) e fallbackToDestructiveMigration:
// em vez de rebentar, a app APAGA a base de dados antiga e cria uma nova. Os dados de teste perdem-se.
@Database(
    entities = [FilmeEntity::class, FavoritoEntity::class, FilmeVistoEntity::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun filmeDao(): FilmeDao
    abstract fun favoritoDao(): FavoritoDao
    abstract fun filmeVistoDao(): FilmeVistoDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext, AppDatabase::class.java, "cinema_database"
                )
                    .fallbackToDestructiveMigration(true)     // NOVO (true = apaga todas as tabelas)
                    .build().also { INSTANCE = it }
            }
    }
}

// ===================== Conversões entre modelos =====================
fun FilmeDetalheApi.paraEntidade() = FilmeEntity(
    id, title, overview, posterPath, backdropPath, releaseDate, voteAverage
)

fun FilmeEntity.paraFilme() = Filme(
    id = id,
    title = titulo,
    posterUrl = Constantes.poster(posterPath) ?: "",
    rating = notaTmdb?.takeIf { it > 0 }?.let { "%.1f".format(it) } ?: "Sem avaliações"
)