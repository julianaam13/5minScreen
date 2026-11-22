package com.example.a5minscreen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Mensagem centrada para listas vazias
@Composable
fun Vazio(texto: String) {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(texto, color = Color(0xFF99AABB), textAlign = TextAlign.Center)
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
// 5 estrelas. Se "aoEscolher" for null, são só para mostrar; se não, cada estrela é clicável.

@Composable
fun Estrelas(
    nota: Int,
    modifier: Modifier = Modifier,
    tamanho: Dp = 20.dp,
    aoEscolher: ((Int) -> Unit)? = null
) {
    Row(modifier) {
        for (i in 1..5) {
            val cheia = i <= nota // estrelas até à nota ficam preenchidas
            Icon(
                imageVector = if (cheia) Icons.Filled.Star else Icons.Outlined.Star,
                contentDescription = "$i estrelas",
                tint = if (cheia) Color(0xFF00E054) else Color(0xFF3F4A57),
                modifier = Modifier
                    .size(tamanho)
                    .then(if (aoEscolher != null) Modifier.clickable { aoEscolher(i) } else Modifier)
            )
        }
    }
}