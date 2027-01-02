package com.example.a5minscreen.user_int

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.a5minscreen.data.Estado
import com.example.a5minscreen.data.FilmeApi
import com.example.a5minscreen.data.paraFilme
import com.example.a5minscreen.viewmodel.HomeViewModel

// HOME SCREEN
@Composable
fun EcraHome(
    vm: HomeViewModel = viewModel(),
    aoAbrirFilme: (Int) -> Unit = {}
) {
    val populares by vm.populares.collectAsState()
    val melhores by vm.melhores.collectAsState()
    val emCartaz by vm.emCartaz.collectAsState()
    val brevemente by vm.brevemente.collectAsState()

    val secoes = listOf(
        "Filmes Populares" to populares,
        "Melhor Classificados" to melhores,
        "Em Cartaz" to emCartaz,
        "Brevemente nos Cinemas" to brevemente
    )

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

            // As 4 secções (mesmo desenho, só muda o título e a lista)
            items(secoes) { (titulo, estado) ->
                SeccaoFilmes(
                    title = titulo,
                    estado = estado,
                    aoTentarDeNovo = vm::recarregar,
                    aoAbrirFilme = aoAbrirFilme
                )
            }
        }
    }
}

// SECÇÃO DE FILMES
@Composable
fun SeccaoFilmes(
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
                    CartaoFilme(
                        filme = filme.paraFilme(),
                        modifier = Modifier.width(125.dp),
                        onClick = { aoAbrirFilme(filme.id) }
                    )
                }
            }
        }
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
