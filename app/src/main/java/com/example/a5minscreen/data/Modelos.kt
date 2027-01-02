package com.example.a5minscreen.data

// liga o nome do JSON ("poster_path") ao nome Kotlin ("posterPath")
import com.google.gson.annotations.SerializedName

// Estado de um pedido à internet: a UI mostra spinner, erro ou dados conforme o caso
sealed class Estado<out T> {
    object Carregando : Estado<Nothing>()                        // pedido a decorrer
    data class Ok<T>(val dados: T) : Estado<T>()                 // pedido concluído, com os dados
    data class Erro(val mensagem: String) : Estado<Nothing>()    // pedido falhou
}

// Um filme tal como vem no JSON da TMDB
// O @SerializedName permite associar os nomes que vêm no JSON aos nomes utilizados no Kotlin.
data class FilmeApi(
    val id: Int,                                                // "id"
    val title: String,                                          // "title"
    val overview: String?,                                      // "overview" (sinopse)
    @SerializedName("poster_path") val posterPath: String?,     // "poster_path": só "/abc.jpg", pode vir null
    @SerializedName("backdrop_path") val backdropPath: String?, // "backdrop_path": imagem larga
    @SerializedName("release_date") val releaseDate: String?,   // "release_date": "ano-mes-dia"
    @SerializedName("vote_average") val voteAverage: Double?,
    @SerializedName("vote_count") val voteCount: Int?         // nº de votos
)

// A resposta completa de uma lista: o JSON tem "results": [ {filme}, {filme}, ... ]
data class FilmesResponse(
    val results: List<FilmeApi>,
    val page: Int = 1,                                              // esta página
    @SerializedName("total_pages") val totalPages: Int = 1   // quantas existem
)

// GET movie/{id}?append_to_response=credits devolve o filme COM o elenco e a equipa
data class GeneroApi(val id: Int, val name: String) // ex.: 28 -> "Ação"
data class PessoaElencoApi( // um ator do cast
    val id: Int,
    val name: String, // nome do ator
    val character: String?, // personagem que interpreta
    @SerializedName("profile_path") val profilePath: String? // foto
)
data class EquipaApi(val name: String, val job: String?) // equipa técnica
// ===== Ator: GET person/{id} e person/{id}/movie_credits =====
data class PessoaApi(
    val id: Int,
    val name: String,
    val biography: String?,                                   // pode vir vazia em português
    @SerializedName("profile_path") val profilePath: String?,
    @SerializedName("known_for_department") val departamento: String?
)
data class FilmePessoaApi(                                    // um filme em que a pessoa entrou
    val id: Int,
    val title: String,
    @SerializedName("poster_path") val posterPath: String?,
    @SerializedName("release_date") val releaseDate: String?,
    val popularity: Double?
)
data class CreditosPessoaApi(val cast: List<FilmePessoaApi>?) // filmes como ator

data class CreditosApi(val cast: List<PessoaElencoApi>?, val crew: List<EquipaApi>?)

data class FilmeDetalheApi( // o filme com toda a informação
    val id: Int,
    val title: String,
    val overview: String?, // sinopse
    val tagline: String?, // frase de marketing
    val runtime: Int?, // duração em minutos
    @SerializedName("poster_path") val posterPath: String?,
    @SerializedName("backdrop_path") val backdropPath: String?,
    @SerializedName("release_date") val releaseDate: String?,
    @SerializedName("vote_average") val voteAverage: Double?,
    @SerializedName("vote_count") val voteCount: Int?,
    val genres: List<GeneroApi>?, // lista de géneros
    val credits: CreditosApi? // cast e equipa (por causa do append_to_response)
)

// Pesquisa:

// Resposta de genre/movie/list: {"genres":[{"id":28,"name":"Ação"}, ...]}
data class GenerosResponse(val genres: List<GeneroApi>)
// search/multi devolve filmes, séries e pessoas
// O campo media_type diz de que tipo é cada resultado: "movie", "tv" ou "person".
data class ResultadoMultiApi(
    val id: Int,
    @SerializedName("media_type") val mediaType: String?, // "movie" | "tv" | "person"
    val title: String?, // só existe nos filmes
    val name: String?, // só existe nas pessoas (e séries)
    @SerializedName("poster_path") val posterPath: String?, // capa (filmes)
    @SerializedName("profile_path") val profilePath: String?, // foto (pessoas)
    @SerializedName("release_date") val releaseDate: String?, // data de estreia (filmes)
    @SerializedName("vote_average") val voteAverage: Double?, // nota (filmes)
    @SerializedName("known_for_department") val departamento: String? // "Acting", "Directing"...
)
// A resposta de uma pesquisa: lista de resultados
data class MultiResponse(val results: List<ResultadoMultiApi>)
// As opções do "Explorar".
// sealed class = lista FECHADA de opções (como o Estado): o compilador sabe todas as que existem.
sealed class Categoria(val titulo: String) {
    object MelhoresNotas : Categoria("Mais bem classificados")
    object Populares : Categoria("Populares")
    object EmCartaz : Categoria("Em cartaz")
    object Brevemente : Categoria("Brevemente")

    // Um género é uma categoria que LEVA DADOS (o id que se envia à TMDB), por isso é data class
    data class Genero(val id: Int, val nome: String) : Categoria(nome)
}

// ===== "Onde ver": GET movie/{id}/watch/providers =====
// A resposta agrupa por país: {"results": {"PT": {"flatrate": [...], "rent": [...], "buy": [...]}, "ES": {...}}}
data class PlataformaApi(
    @SerializedName("provider_name") val nome: String,   // ex.: "Netflix"
    @SerializedName("logo_path") val logoPath: String?
)
data class PlataformasPais(
    val flatrate: List<PlataformaApi>?,   // incluído na subscrição
    val rent: List<PlataformaApi>?,       // alugar
    val buy: List<PlataformaApi>?         // comprar
)
data class PlataformasResponse(val results: Map<String, PlataformasPais>?)

// ===== Modelo que a interface usa para desenhar um filme =====
// (vive na camada data: os dados NÃO devem importar nada do ecrã)
data class Filme(
    val id: Int,
    val title: String,
    val posterUrl: String,
    val rating: String
)

// Converte o filme da API (FilmeApi) no modelo da interface (Filme)
fun FilmeApi.paraFilme() = Filme(
    id = id,
    title = title,
    posterUrl = Constantes.poster(posterPath) ?: "",
    rating = voteAverage
        ?.takeIf { it > 0 }
        ?.let { "%.1f".format(it) }
        ?: "Sem avaliações"
)
