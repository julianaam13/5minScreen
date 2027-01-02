package com.example.a5minscreen.user_int

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.a5minscreen.data.Constantes
import com.example.a5minscreen.data.Estado
import com.example.a5minscreen.data.FilmeApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// CARROSSEL "EM DESTAQUE" da Home (slideshow com avanço automático)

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
fun Destaque(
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
            model = Constantes.fundo(filme.backdropPath),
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
