package com.example.a5minscreen.data

import android.content.Context
import okhttp3.Cache
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.io.File

// Interface Retrofit: cada função = um pedido HTTP
interface TmdbService {
    @GET("movie/popular")                                        // GET https://api.themoviedb.org/3/movie/popular
    suspend fun populares(): FilmesResponse                      // suspend = corre numa coroutine, sem bloquear a app
    @GET("movie/top_rated")
    suspend fun melhores(): FilmesResponse

    @GET("movie/now_playing")
    suspend fun emCartaz(): FilmesResponse

    @GET("movie/upcoming")
    suspend fun brevemente(): FilmesResponse

    // append_to_response=credits pede o elenco no mesmo pedido (1 pedido em vez de 2)
    @GET("movie/{id}")
    suspend fun detalhe(@Path("id") id: Int, @Query("append_to_response") extra: String): FilmeDetalheApi

    // em que plataformas (Netflix, Disney+...) se pode ver este filme, por país
    @GET("movie/{id}/watch/providers")
    suspend fun ondeVer(@Path("id") id: Int): PlataformasResponse

    // dados de um ator/realizador
    @GET("person/{id}")
    suspend fun pessoa(@Path("id") id: Int): PessoaApi

    // filmes em que essa pessoa entrou
    @GET("person/{id}/movie_credits")
    suspend fun filmesDaPessoa(@Path("id") id: Int): CreditosPessoaApi

    // lista de géneros ("Ação", "Drama"...) com os respetivos ids
    @GET("genre/movie/list")
    suspend fun generos(): GenerosResponse

    // filmes de um género. with_genres=28 -> só filmes de ação
    @GET("discover/movie")
    suspend fun porGenero(
        @Query("with_genres") genero: Int,
        @Query("sort_by") ordem: String, // "popularity.desc" = mais populares primeiro
        @Query("page") pagina: Int
    ): FilmesResponse

    // pesquisa por texto em filmes, séries e pessoas ao mesmo tempo
    @GET("search/multi")
    suspend fun pesquisar(@Query("query") texto: String): MultiResponse

    // qualquer lista com PÁGINA. lista = "popular", "top_rated", "now_playing" ou "upcoming".
    @GET("movie/{lista}")
    suspend fun listaPagina(@Path("lista") lista: String, @Query("page") pagina: Int): FilmesResponse
}

// Cria o Retrofit UMA só vez e reaproveita-o
// (object = singleton; by lazy = só cria na 1.ª utilização)
object TmdbApi {
    //onde guardar a cache (preenchido no arranque da app, no MainActivity)

    private var pastaCache: File? = null
    fun iniciar(contexto: Context) {
        pastaCache = contexto.applicationContext.cacheDir
    }
    val service: TmdbService by lazy {
        val cliente = OkHttpClient.Builder()
            //cache de 10 MB. Um pedido igual a outro recente vem do telemóvel.
            .cache(pastaCache?.let { Cache(File(it, "http_tmdb"), 10L * 1024 * 1024) })
            .addInterceptor { chain ->                         // interceptor: mexe em TODOS os pedidos antes de saírem
                val url = chain.request().url.newBuilder()
                    .addQueryParameter("api_key", Constantes.API_KEY)   // acrescenta ?api_key=...
                    .addQueryParameter("language", Constantes.IDIOMA)   // acrescenta &language=pt-PT
                    .addQueryParameter("region", "PT")                 // acrescenta region=PT
                    .build()
                chain.proceed(chain.request().newBuilder().url(url).build())
            }
            //guarda cada resposta 10 minutos
            .addNetworkInterceptor { chain ->
                chain.proceed(chain.request()).newBuilder()
                    .header("Cache-Control", "public, max-age=600")
                    .removeHeader("Pragma")
                    .build()
            }
            .build()

        Retrofit.Builder()
            .baseUrl(Constantes.BASE_URL)                          // endereço base
            .client(cliente)                                      // usa o cliente com o interceptor
            .addConverterFactory(GsonConverterFactory.create())   // converte JSON -> classes Kotlin
            .build()
            .create(TmdbService::class.java)                      // Retrofit implementa a interface
    }
}
