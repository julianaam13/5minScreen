package com.example.a5minscreen.user_int

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.a5minscreen.data.Atividade
import com.example.a5minscreen.data.Constantes
import com.example.a5minscreen.data.TipoAtividade
import com.example.a5minscreen.viewmodel.BibliotecaViewModel

// ATIVIDADE: tudo o que fizeste, numa lista vertical, do mais recente para o mais antigo
@Composable
fun EcraAtividade(
    biblioteca: BibliotecaViewModel = viewModel(),
    aoAbrirFilme: (Int) -> Unit = {}
) {
    val itens by biblioteca.atividade.collectAsState()
    val uid by biblioteca.uidAtual.collectAsState()
    Column(Modifier.fillMaxSize().background(Cores.Fundo).statusBarsPadding()) {
        Text(
            "Atividade", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
        )

        if (uid == null) {
            Vazio("Entra no separador Perfil para ver a tua atividade.")

        } else if (itens.isEmpty()) {
            Vazio("Ainda não fizeste nada.\nAbre um filme e marca-o como visto, dá-lhe um gosto ou nota.")

        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                items(itens) { a -> ItemAtividade(a, aoAbrirFilme) }
            }
        }
    }
}
@Composable
private fun ItemAtividade(a: Atividade, aoAbrir: (Int) -> Unit) {
// Triple = 3 valores juntos. O "val (a, b, c) =" separa-os logo em 3 variáveis.
    val (icone, cor, texto) = when (a.tipo) {
        TipoAtividade.GOSTEI -> Triple(Icons.Filled.Favorite, Cores.Laranja, "Gostaste de")
        TipoAtividade.WATCHLIST -> Triple(
            Icons.Filled.Add,
            Cores.Azul,
            "Adicionaste à watchlist"
        )

        TipoAtividade.VISTO ->
            if (a.nota != null) Triple(Icons.Filled.Star, Cores.Verde, "Classificaste")
            else Triple(Icons.Filled.CheckCircle, Cores.Verde, "Viste")
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { aoAbrir(a.filme.id) } // clickable ANTES do padding: toda a linha é clicável
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = Constantes.poster(a.filme.posterPath),
            contentDescription = a.filme.titulo, contentScale = ContentScale.Crop,
            modifier = Modifier
                .width(52.dp)
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(6.dp))
                .background(Cores.PainelClaro)
        )
        Column(
            Modifier.weight(1f).padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icone, contentDescription = null, tint = cor, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(texto, color = cor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            Text(
                a.filme.titulo, color = Color.White, fontWeight = FontWeight.Bold,
                maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            Text(anoDe(a.filme.dataEstreia), color = Cores.TextoSuave, fontSize = 12.sp)
            if (a.nota != null) Estrelas(a.nota, tamanho = 16.dp)
        }
        Text(formatarData(a.data, "d MMM"), color = Cores.TextoSuave, fontSize = 12.sp)
    }
}