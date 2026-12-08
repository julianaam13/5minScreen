package com.example.a5minscreen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Painel do Detalhe: botões Visto / Gosto / Watchlist + classificação por estrelas (com meias estrelas)
@Composable
fun PainelAcoes(d: FilmeDetalheApi, biblioteca: BibliotecaViewModel) {
    // NOVO: sem sessão, os dados guardados não pertencem a ninguém. Pede para entrar e pára aqui.
    val uid by biblioteca.uidAtual.collectAsState()
    if (uid == null) {
        Text(
            "Entra no separador Perfil para marcar como visto, dar gosto e classificar.",
            color = Color(0xFF99AABB), fontSize = 13.sp, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(20.dp)
        )
        return
    }

    val filme = remember(d.id) { d.paraEntity() }
    val fluxoGosto = remember(d.id) { biblioteca.existeFavorito(d.id, TIPO_GOSTO) }
    val fluxoWatch = remember(d.id) { biblioteca.existeFavorito(d.id, TIPO_WATCHLIST) }
    val fluxoVisto = remember(d.id) { biblioteca.visto(d.id) }

    val gostei by fluxoGosto.collectAsState(initial = false)
    val naWatchlist by fluxoWatch.collectAsState(initial = false)
    val visto by fluxoVisto.collectAsState(initial = null)
    val minhaNota = visto?.nota ?: 0                       // 0 a 10 (cada ponto = meia estrela)

    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF1F252C))
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Acao(
                if (visto != null) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
                "Visto", visto != null, Color(0xFF00E054)
            ) { biblioteca.alternarVisto(filme) }
            Acao(
                if (gostei) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                "Gosto", gostei, Color(0xFFFF8000)
            ) { biblioteca.alternarGosto(filme) }
            Acao(
                if (naWatchlist) Icons.Filled.Check else Icons.Filled.Add,
                "Watchlist", naWatchlist, Color(0xFF40BCF4)
            ) { biblioteca.alternarWatchlist(filme) }
        }

        Column(
            Modifier.fillMaxWidth().padding(top = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "A TUA CLASSIFICAÇÃO", color = Color(0xFF99AABB),
                fontSize = 12.sp, fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            Estrelas(
                nota = minhaNota, tamanho = 38.dp,
                aoEscolher = { nota -> biblioteca.classificar(filme, nota) }
            )
            // NOVO: a nota em número (10 pontos = 5 estrelas)
            Text(
                if (minhaNota == 0) "Sem nota" else "%.1f / 5".format(minhaNota / 2.0),
                color = Color.White, fontSize = 14.sp, modifier = Modifier.padding(top = 6.dp)
            )
            Text(
                "Metade esquerda da estrela = meia estrela. Toca na mesma nota para a remover.",
                color = Color(0xFF99AABB), fontSize = 11.sp, textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun Acao(icone: ImageVector, texto: String, ativo: Boolean, cor: Color, aoClicar: () -> Unit) {
    val corAtual = if (ativo) cor else Color(0xFF99AABB)
    Column(
        Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { aoClicar() }
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icone, contentDescription = texto, tint = corAtual, modifier = Modifier.size(30.dp))
        Text(texto, color = corAtual, fontSize = 12.sp)
    }
}