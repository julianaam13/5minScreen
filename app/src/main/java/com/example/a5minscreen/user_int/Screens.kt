
package com.example.a5minscreen.user_int

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.a5minscreen.data.Constants
import com.example.a5minscreen.data.Estado
import com.example.a5minscreen.data.FilmeApi
import com.example.a5minscreen.viewmodel.HomeViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Modelo que a interface usa para desenhar um filme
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
    posterUrl = Constants.poster(posterPath) ?: "",
    rating = voteAverage
        ?.takeIf { it > 0 }
        ?.let { "%.1f".format(it) }
        ?: "Sem avaliações"
)

// HOME SCREEN
@Composable
fun HomeScreen(
    vm: HomeViewModel = viewModel(),
    aoAbrirFilme: (Int) -> Unit = {}
) {
    val populares by vm.populares.collectAsState()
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

            // Filme em destaque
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

            // Em cartaz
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

// SECÇÃO DE FILMES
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
            is Estado.Carregando -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(185.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Cores.Verde)
            }

            is Estado.Erro -> Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    estado.mensagem,
                    color = Cores.TextoSuave,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Button(onClick = aoTentarDeNovo) {
                    Text("Tentar de novo")
                }
            }

            is Estado.Ok -> LazyRow(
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
        modifier = modifier.clickable { onClick() }
    ) {

        AsyncImage(
            model = movie.posterUrl,
            contentDescription = movie.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(8.dp))
                .background(Cores.PainelClaro)
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = movie.title,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Text(
            text = "★ ${movie.rating}",
            color = Cores.Estrela,
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

// LOGÓTIPO
@Composable
fun Logotipo() {
    Row(
        Modifier
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Text(
            "5min",
            color = Cores.Verde,
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold
        )

        Text(
            "Screen",
            color = Color.White,
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

// Quantos votos um filme precisa para a nota contar no destaque
private const val MIN_VOTOS = 300

// Escolhe os 5 filmes com melhor classificação
private fun escolherDestaques(lista: List<FilmeApi>): List<FilmeApi> {
    val comImagem = lista.filter { it.backdropPath != null }
    val fiaveis = comImagem.filter { (it.voteCount ?: 0) >= MIN_VOTOS }
    val base = if (fiaveis.size >= 5) fiaveis else comImagem

    return base
        .sortedByDescending { it.voteAverage ?: 0.0 }
        .take(5)
}

// DESTAQUE: slideshow com avanço automático
@Composable
private fun Destaque(
    estado: Estado<List<FilmeApi>>,
    aoAbrir: (Int) -> Unit
) {
    if (estado !is Estado.Ok) return

    val destaques = remember(estado.dados) {
        escolherDestaques(estado.dados)
    }

    if (destaques.isEmpty()) return

    // Estado do slideshow
    val pagina = rememberPagerState(
        pageCount = { destaques.size }
    )

    // Escopo para executar as animações das setas
    val escopo = rememberCoroutineScope()

    // Avanço automático a cada 4,5 segundos
    LaunchedEffect(destaques.size) {
        while (true) {
            delay(4500)

            if (!pagina.isScrollInProgress) {
                val proximaPagina =
                    (pagina.currentPage + 1) % destaques.size

                pagina.animateScrollToPage(proximaPagina)
            }
        }
    }

    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 10f)
    ) {
        HorizontalPager(
            state = pagina,
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxSize()
        ) { i ->
            Slide(destaques[i], aoAbrir)
        }

        // Seta para o slide anterior
        SetaSlide(
            Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            Alignment.CenterStart
        ) {
            escopo.launch {
                pagina.animateScrollToPage(
                    (pagina.currentPage - 1 + destaques.size) % destaques.size
                )
            }
        }

        // Seta para o slide seguinte
        SetaSlide(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            Alignment.CenterEnd
        ) {
            escopo.launch {
                pagina.animateScrollToPage(
                    (pagina.currentPage + 1) % destaques.size
                )
            }
        }

        // Indicadores da página atual
        Indicadores(
            total = destaques.size,
            atual = pagina.currentPage,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp)
        )
    }
}

// UM SLIDE: imagem de fundo, degradê e texto
@Composable
private fun Slide(
    filme: FilmeApi,
    aoAbrir: (Int) -> Unit
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Cores.PainelClaro)
            .clickable { aoAbrir(filme.id) }
    ) {
        AsyncImage(
            model = Constants.fundo(filme.backdropPath),
            contentDescription = filme.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Cores.Fundo
                        )
                    )
                )
        )

        Column(
            Modifier
                .align(Alignment.BottomStart)
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    top = 20.dp,
                    bottom = 34.dp
                )
        ) {
            Text(
                "EM DESTAQUE",
                color = Cores.Verde,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )

            Text(
                filme.title,
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            val nota = filme.voteAverage
                ?.takeIf { it > 0 }
                ?.let { "★ " + "%.1f".format(it) }
                ?: ""

            Text(
                "$nota  ${filme.releaseDate?.take(4) ?: ""}",
                color = Cores.TextoSuave,
                fontSize = 14.sp
            )
        }
    }
}

// SETAS DO SLIDESHOW
@Composable
private fun BoxScope.SetaSlide(
    icone: ImageVector,
    posicao: Alignment,
    aoClicar: () -> Unit
) {
    IconButton(
        onClick = aoClicar,
        modifier = Modifier
            .align(posicao)
            .padding(8.dp)
            .background(
                Color.Black.copy(alpha = 0.35f),
                CircleShape
            )
    ) {
        Icon(
            imageVector = icone,
            contentDescription = null,
            tint = Color.White
        )
    }
}

// INDICADORES DO SLIDESHOW
@Composable
private fun Indicadores(
    total: Int,
    atual: Int,
    modifier: Modifier = Modifier
) {
    Row(modifier) {
        repeat(total) { i ->
            val largura by animateDpAsState(
                if (i == atual) 20.dp else 6.dp,
                label = "ponto"
            )

            Box(
                Modifier
                    .padding(horizontal = 3.dp)
                    .width(largura)
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (i == atual) Cores.Verde
                        else Color.White.copy(alpha = 0.4f)
                    )
            )
        }
    }
}
