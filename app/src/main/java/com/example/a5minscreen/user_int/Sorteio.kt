package com.example.a5minscreen.user_int

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.a5minscreen.data.Constantes
import com.example.a5minscreen.data.FilmeEntity

// SORTEIO DA WATCHLIST: um botão que escolhe um filme ao acaso da lista e mostra-o numa janela.
@Composable
fun BotaoSorteio(filmes: List<FilmeEntity>, aoAbrir: (Int) -> Unit) {
    // o filme sorteado (null = janela fechada)
    var sorteado by remember { mutableStateOf<FilmeEntity?>(null) }

    Button(
        onClick = { sorteado = filmes.random() },
        colors = ButtonDefaults.buttonColors(containerColor = Cores.Verde, contentColor = Cores.Fundo),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)
    ) { Text("Sortear um filme para ver hoje", fontWeight = FontWeight.Bold) }

    val filme = sorteado
    if (filme != null) {
        AlertDialog(
            onDismissRequest = { sorteado = null },
            containerColor = Cores.Painel,
            title = { Text("Esta noite vês...", color = Color.White) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    AsyncImage(
                        model = Constantes.poster(filme.posterPath),
                        contentDescription = filme.titulo,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .width(140.dp)
                            .aspectRatio(2f / 3f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Cores.PainelClaro)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        filme.titulo, color = Color.White, fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(anoDe(filme.dataEstreia), color = Cores.TextoSuave)
                }
            },
            confirmButton = {
                TextButton(onClick = { sorteado = null; aoAbrir(filme.id) }) {
                    Text("Ver detalhe", color = Cores.Verde)
                }
            },
            dismissButton = {
                // "Outro": sorteia de novo, evitando repetir o mesmo (se houver mais do que um)
                TextButton(onClick = {
                    sorteado = filmes.filter { it.id != filme.id }.ifEmpty { filmes }.random()
                }) { Text("Outro", color = Cores.Laranja) }
            }
        )
    }
}
