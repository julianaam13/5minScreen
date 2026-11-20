package com.example.a5minscreen

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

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

    // lista de géneros ("Ação", "Drama"...) com os respetivos ids
    @GET("genre/movie/list")
    suspend fun generos(): GenerosResponse

    // filmes de um género. with_genres=28 -> só filmes de ação
    @GET("discover/movie")
    suspend fun porGenero(
        @Query("with_genres") genero: Int,
        @Query("sort_by") ordem: String // "popularity.desc" = mais populares primeiro
    ): FilmesResponse

    // pesquisa por texto em filmes, séries e pessoas ao mesmo tempo
    @GET("search/multi")
    suspend fun pesquisar(@Query("query") texto: String): MultiResponse
}

// Cria o Retrofit UMA só vez e reaproveita-o
// (object = singleton; by lazy = só cria na 1.ª utilização)
object TmdbApi {
    val service: TmdbService by lazy {
        val cliente = OkHttpClient.Builder()
            .addInterceptor { chain ->                            // interceptor: mexe em TODOS os pedidos antes de saírem
                val url = chain.request().url.newBuilder()
                    .addQueryParameter("api_key", Constants.API_KEY)   // acrescenta ?api_key=...
                    .addQueryParameter("language", Constants.IDIOMA)   // acrescenta &language=pt-PT
                    .addQueryParameter("region", "PT")                 // acrescenta region=PT
                    .build()
                chain.proceed(chain.request().newBuilder().url(url).build())  // envia o pedido já com os parâmetros
            }
            .build()

        Retrofit.Builder()
            .baseUrl(Constants.BASE_URL)                          // endereço base
            .client(cliente)                                      // usa o cliente com o interceptor
            .addConverterFactory(GsonConverterFactory.create())   // converte JSON -> classes Kotlin
            .build()
            .create(TmdbService::class.java)                      // Retrofit implementa a interface
    }
}
