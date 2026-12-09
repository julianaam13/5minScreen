package com.example.a5minscreen.user_int

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.a5minscreen.data.FilmeEntity
import com.example.a5minscreen.data.paraMovie
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Mensagem centrada para listas vazias
@Composable
fun Vazio(texto: String) {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(texto, color = Cores.TextoSuave, textAlign = TextAlign.Center)
    }
}

// Grelha de 3 colunas com cartazes (usada na Watchlist e nos Gostos do Perfil)
@Composable
fun GradeFilmes(filmes: List<FilmeEntity>, aoAbrir: (Int) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        items(filmes) { f ->
            MovieCard(f.paraMovie(), onClick = { aoAbrir(f.id) }, modifier = Modifier.fillMaxWidth())
        }
    }
}

// "2008-07-16" -> "2008"
fun anoDe(data: String?): String = data?.take(4) ?: ""
// Milissegundos -> texto. Ex.: formatarData(ts, "d MMM") -> "15 nov"

fun formatarData(ts: Long, padrao: String): String =
    SimpleDateFormat(padrao, Locale.forLanguageTag("pt-PT")).format(Date(ts))

// 5 estrelas que aceitam MEIAS estrelas. A nota vai de 0 a 10: cada ponto vale meia estrela
// (1 = ½ estrela, 2 = 1 estrela, 7 = 3 estrelas e meia, 10 = 5 estrelas).
// Se "aoEscolher" for null, são só para mostrar. Se não, tocar na METADE ESQUERDA de uma estrela
// dá meia estrela e na METADE DIREITA dá a estrela inteira.
@Composable
fun Estrelas(
    nota: Int,
    modifier: Modifier = Modifier,
    tamanho: Dp = 20.dp,
    aoEscolher: ((Int) -> Unit)? = null
) {
    Row(modifier) {
        for (i in 1..5) {
            val pontos = nota - (i - 1) * 2 // quantos pontos desta estrela estão cheios
            val fracao = when {
                pontos >= 2 -> 1f // estrela cheia
                pontos == 1 -> 0.5f // meia estrela
                else -> 0f // vazia
            }
            EstrelaMeia(fracao, tamanho, if (aoEscolher == null) null else { esquerda: Boolean ->
                aoEscolher(i * 2 - (if (esquerda) 1 else 0)) // esquerda: 2i-1 (meia); direita: 2i (inteira)
            })
        }
    }
}
// UMA estrela. "fracao" diz quanto está preenchida (0, 0.5 ou 1).
// Truque: desenha a estrela vazia por baixo e, por cima, a cheia CORTADA (clipRect) até à fração.
@Composable
private fun EstrelaMeia(fracao: Float, tamanho: Dp, aoTocar: ((Boolean) -> Unit)?) {
// rememberUpdatedState: o toque usa sempre a versão mais recente da função
    val aoTocarAtual by rememberUpdatedState(aoTocar)
    Box(
        Modifier
            .size(tamanho)
            .then(
                if (aoTocar != null) {
                    Modifier.pointerInput(Unit) {
                        detectTapGestures { ponto -> aoTocarAtual?.invoke(ponto.x < size.width / 2f) }
                    }
                } else Modifier
            )
    ) {
        Icon(
            Icons.Outlined.Star, contentDescription = null,
            tint = Cores.Contorno, modifier = Modifier.fillMaxSize()
        )
        if (fracao > 0f) {
            Icon(
                Icons.Filled.Star, contentDescription = null, tint = Cores.Verde,
                modifier = Modifier.fillMaxSize().drawWithContent {
                    clipRect(right = size.width * fracao) { this@drawWithContent.drawContent() }
                }
            )
        }
    }
}