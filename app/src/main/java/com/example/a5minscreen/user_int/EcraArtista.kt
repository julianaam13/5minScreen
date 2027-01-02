package com.example.a5minscreen.user_int

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.a5minscreen.data.Constantes
import com.example.a5minscreen.data.Estado
import com.example.a5minscreen.data.FilmePessoaApi
import com.example.a5minscreen.data.PessoaApi
import com.example.a5minscreen.viewmodel.ArtistaViewModel

// ECRÃ DE UM ARTISTA (ator): foto, nome e os filmes em que entrou. Tocar num filme abre o detalhe.
@Composable
fun EcraArtista(
    pessoaId: Int,
    aoVoltar: () -> Unit,
    aoAbrirFilme: (Int) -> Unit,
    vm: ArtistaViewModel = viewModel()
) {
    LaunchedEffect(pessoaId) { vm.carregar(pessoaId) }
    val pessoa by vm.pessoa.collectAsState()
    val filmes by vm.filmes.collectAsState()

    Box(Modifier.fillMaxSize().background(Cores.Fundo)) {
        when (val p = pessoa) {
            is Estado.Carregando -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Cores.Verde)
            }
            is Estado.Erro -> Column(
                Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(p.mensagem, color = Cores.TextoSuave, textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Button(onClick = { vm.carregar(pessoaId) }) { Text("Tentar de novo") }
            }
            is Estado.Ok -> ConteudoArtista(p.dados, filmes, aoAbrirFilme)
        }

        // Botão "voltar" por cima de tudo (igual ao do detalhe)
        IconButton(
            onClick = aoVoltar,
            modifier = Modifier
                .statusBarsPadding()
                .padding(8.dp)
                .background(Color.Black.copy(alpha = 0.55f), CircleShape)
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar", tint = Color.White)
        }
    }
}

@Composable
private fun ConteudoArtista(
    p: PessoaApi,
    filmes: Estado<List<FilmePessoaApi>>,
    aoAbrirFilme: (Int) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 56.dp, bottom = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Cabeçalho: ocupa a linha toda
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.size(120.dp).clip(CircleShape).background(Cores.PainelClaro),
                    contentAlignment = Alignment.Center
                ) {
                    val foto = Constantes.perfil(p.profilePath)
                    if (foto != null) {
                        AsyncImage(
                            model = foto, contentDescription = p.name,
                            contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(Icons.Filled.Person, contentDescription = null, tint = Cores.TextoSuave)
                    }
                }
                Text(
                    p.name, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center, modifier = Modifier.padding(top = 10.dp)
                )
                val dep = p.departamento?.let { nomeDoDepartamento(it) }.orEmpty()
                if (dep.isNotBlank()) Text(dep, color = Cores.TextoSuave, fontSize = 13.sp)
                if (!p.biography.isNullOrBlank()) {
                    Text(
                        p.biography, color = Color.White, fontSize = 13.sp,
                        maxLines = 6, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
                Text(
                    "Filmes", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 4.dp)
                )
            }
        }

        when (filmes) {
            is Estado.Carregando -> item(span = { GridItemSpan(maxLineSpan) }) {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Cores.Verde)
                }
            }
            is Estado.Erro -> item(span = { GridItemSpan(maxLineSpan) }) {
                Text(filmes.mensagem, color = Cores.TextoSuave, textAlign = TextAlign.Center)
            }
            is Estado.Ok -> {
                if (filmes.dados.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text("Sem filmes para mostrar.", color = Cores.TextoSuave)
                    }
                }
                items(filmes.dados) { f -> FilmeDoArtista(f) { aoAbrirFilme(f.id) } }
            }
        }
    }
}

// Capa + título + ano de um filme da pessoa
@Composable
private fun FilmeDoArtista(f: FilmePessoaApi, aoClicar: () -> Unit) {
    Column(Modifier.clickable { aoClicar() }) {
        AsyncImage(
            model = Constantes.poster(f.posterPath),
            contentDescription = f.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(8.dp))
                .background(Cores.PainelClaro)
        )
        Text(
            f.title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
            maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp)
        )
        Text(anoDe(f.releaseDate), color = Cores.TextoSuave, fontSize = 11.sp)
    }
}
