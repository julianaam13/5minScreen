package com.example.a5minscreen.user_int

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import com.example.a5minscreen.data.Constants
import com.example.a5minscreen.data.Estado
import com.example.a5minscreen.data.FilmeApi
import com.example.a5minscreen.viewmodel.HomeViewModel
import kotlinx.coroutines.delay

// Modelo que a interface usa para desenhar um filme (o "id" servirá para abrir o detalhe mais tarde)
data class Movie(
    val id: Int,
    val title: String,
    val posterUrl: String,
    val rating: String
)

// Converte o filme da API (FilmeApi) no modelo da interface (Movie)
fun FilmeApi.paraMovie() = Movie(
    id = id,
    title = title,
    posterUrl = Constants.poster(posterPath) ?: "",  // junta "https://image.tmdb.org/t/p/w342" ao "/abc.jpg"
    rating = voteAverage
        ?.takeIf { it > 0 }     // "sem avalições se for = 0.0
        ?.let { "%.1f".format(it) }
        ?: "Sem avaliações"
)

// HOME SCREEN
@Composable
fun HomeScreen(vm: HomeViewModel = viewModel(), aoAbrirFilme: (Int) -> Unit = {}) {                      // viewModel() cria (ou reutiliza) o HomeViewModel
    val populares by vm.populares.collectAsState()                      // observa o estado: quando muda, o ecrã redesenha-se
    val melhores by vm.melhores.collectAsState()
    val emCartaz by vm.emCartaz.collectAsState()
    val brevemente by vm.brevemente.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cores.Fundo)
    ) {

        // Header
        Logotipo()

        // Conteúdo da Home
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(30.dp)
        ) {

            // Título da página
            // o filme mais popular em grande
            item { Destaque(populares, aoAbrirFilme) }

            // Filmes populares
            item {
                MovieSection(
                    title = "Filmes Populares",
                    estado = populares,
                    aoTentarDeNovo = vm::recarregar,
                    aoAbrirFilme = aoAbrirFilme
                )
            }

            // Melhores classificados
            item {
                MovieSection(
                    title = "Melhor Classificados",
                    estado = melhores,
                    aoTentarDeNovo = vm::recarregar,
                    aoAbrirFilme = aoAbrirFilme
                )
            }

            // Em Cartaz
            item {
                MovieSection(
                    title = "Em Cartaz",
                    estado = emCartaz,
                    aoTentarDeNovo = vm::recarregar,
                    aoAbrirFilme = aoAbrirFilme
                )
            }

            // Brevemente
            item {
                MovieSection(
                    title = "Brevemente nos Cinemas",
                    estado = brevemente,
                    aoTentarDeNovo = vm::recarregar,
                    aoAbrirFilme = aoAbrirFilme
                )
            }

        }
    }
}

// SECÇÃO DE FILMES: mostra spinner, erro ou a fila de cartazes conforme o estado
@Composable
fun MovieSection(
    title: String,
    estado: Estado<List<FilmeApi>>,
    aoTentarDeNovo: () -> Unit,
    aoAbrirFilme: (Int) -> Unit
) {

    Column(
        modifier = Modifier.fillMaxWidth()
    ) {

        // Título da secção
        Text(
            text = title,
            color = Color.White,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(
                start = 20.dp,
                bottom = 12.dp
            )
        )

        when (estado) {
            is Estado.Carregando -> Box(                                // a carregar: spinner
                modifier = Modifier.fillMaxWidth().height(185.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Cores.Verde)
            }

            is Estado.Erro -> Column(                                   // erro: mensagem + botão
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(estado.mensagem, color = Cores.TextoSuave, textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.height(8.dp))
                Button(onClick = aoTentarDeNovo) { Text("Tentar de novo") }
            }

            is Estado.Ok -> LazyRow(                                    // sucesso: lista horizontal de filmes
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(estado.dados) { filme ->
                    MovieCard(
                        movie = filme.paraMovie(),
                        modifier = Modifier.width(125.dp),
                        onClick = { aoAbrirFilme(filme.id) }
                    )
                }
            }
        }
    }
}

// CARTAZ DE FILME
@Composable
fun MovieCard(
    movie: Movie,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {

    Column(
        modifier = modifier         // o tamanho vem do parâmetro (a Home continua a dar 125 dp)
            .clickable { onClick() }
    ) {

        // Cartaz
        AsyncImage(
            model = movie.posterUrl,
            contentDescription = movie.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)                          // a altura acompanha a largura (cartaz 2:3)
                .clip(RoundedCornerShape(8.dp))
                .background(Cores.PainelClaro)                 // cor de fundo enquanto a imagem não chega
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Nome do filme
        Text(
            text = movie.title,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        // Classificação
        Text(
            text = "★ ${movie.rating}",
            color = Cores.Estrela,
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

// LOGÓTIPO "5min" (verde) + "Screen" (branco). Já respeita a barra de estado,
// por isso deixa de ser preciso o espaço fixo de 55 dp.
@Composable
fun Logotipo() {
    Row(Modifier.statusBarsPadding().padding(horizontal = 20.dp, vertical = 16.dp)) {
        Text("5min", color = Cores.Verde, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
        Text("Screen", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
    }
}

// Quantos votos um filme precisa para a sua nota contar no destaque
private const val MIN_VOTOS = 300

// Os 5 filmes do destaque: entre os populares, os de nota mais alta (com imagem e votos suficientes)
private fun escolherDestaques(lista: List<FilmeApi>): List<FilmeApi> {
    val comImagem = lista.filter { it.backdropPath != null }
    val fiaveis = comImagem.filter { (it.voteCount ?: 0) >= MIN_VOTOS }
    val base = if (fiaveis.size >= 5) fiaveis else comImagem      // se houver poucos, usa os que há
    return base.sortedByDescending { it.voteAverage ?: 0.0 }.take(5)
}

// DESTAQUE: um slideshow (HorizontalPager) com os 5 melhores, que avança sozinho
@Composable
private fun Destaque(estado: Estado<List<FilmeApi>>, aoAbrir: (Int) -> Unit) {
    if (estado !is Estado.Ok) return
    val destaques = remember(estado.dados) { escolherDestaques(estado.dados) }
    if (destaques.isEmpty()) return

    // O "estado" do slideshow: sabe em que página está e se está a ser arrastado
    val pagina = rememberPagerState(pageCount = { destaques.size })

    // AVANÇO AUTOMÁTICO: espera 4,5 s e passa à seguinte (volta ao 1.º no fim).
    // Se estás a arrastar, não faz nada. Quando páras, a espera recomeça.
    LaunchedEffect(destaques.size) {
        while (true) {
            delay(4500)

            if (!pagina.isScrollInProgress) {
                val proximaPagina = (pagina.currentPage + 1) % destaques.size
                pagina.animateScrollToPage(proximaPagina)
            }
        }
    }

    Box(Modifier.fillMaxWidth().aspectRatio(16f / 10f)) {
        HorizontalPager(
            state = pagina,
            beyondViewportPageCount = 1,                  // já prepara o slide seguinte (sem piscar)
            modifier = Modifier.fillMaxSize()
        ) { i -> Slide(destaques[i], aoAbrir) }

        Indicadores(
            total = destaques.size, atual = pagina.currentPage,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp)
        )
    }
}

// UM slide: imagem de fundo, degradê e texto
@Composable
private fun Slide(filme: FilmeApi, aoAbrir: (Int) -> Unit) {
    Box(Modifier.fillMaxSize().background(Cores.PainelClaro).clickable { aoAbrir(filme.id) }) {
        AsyncImage(
            model = Constants.fundo(filme.backdropPath), contentDescription = filme.title,
            contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(colors = listOf(Color.Transparent, Cores.Fundo))
            )
        )
        Column(
            Modifier.align(Alignment.BottomStart)
                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 34.dp)
        ) {
            Text(
                "EM DESTAQUE", color = Cores.Verde, fontSize = 12.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 1.sp
            )
            Text(
                filme.title, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold,
                maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            val nota = filme.voteAverage?.takeIf { it > 0 }?.let { "★ " + "%.1f".format(it) } ?: ""
            Text("$nota  ${filme.releaseDate?.take(4) ?: ""}", color = Cores.TextoSuave, fontSize = 14.sp)
        }
    }
}

// Os pontinhos em baixo: o da página atual fica comprido e verde
@Composable
private fun Indicadores(total: Int, atual: Int, modifier: Modifier = Modifier) {
    Row(modifier) {
        repeat(total) { i ->
            val largura by animateDpAsState(if (i == atual) 20.dp else 6.dp, label = "ponto")
            Box(
                Modifier
                    .padding(horizontal = 3.dp)
                    .width(largura)
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (i == atual) Cores.Verde else Color.White.copy(alpha = 0.4f))
            )
        }
    }
}