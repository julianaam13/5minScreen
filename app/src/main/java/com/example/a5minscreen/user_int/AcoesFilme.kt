package com.example.a5minscreen.user_int

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.a5minscreen.data.FilmeDetalheApi
import com.example.a5minscreen.data.Estado
import com.example.a5minscreen.data.TIPO_GOSTO
import com.example.a5minscreen.data.TIPO_WATCHLIST
import com.example.a5minscreen.data.paraEntidade
import com.example.a5minscreen.viewmodel.BibliotecaViewModel
import com.example.a5minscreen.viewmodel.CriticasViewModel

// Painel do Detalhe: botões Visto / Gosto / Watchlist + classificação por estrelas (com meias estrelas)
@Composable
fun PainelAcoes(
    d: FilmeDetalheApi,
    biblioteca: BibliotecaViewModel,
    criticasVm: CriticasViewModel,
    aoEditarCritica: (PedidoEdicao) -> Unit   // pede à secção Comunidade para abrir "Editar crítica" com estes valores
) {
    // NOVO: sem sessão, os dados guardados não pertencem a ninguém. Pede para entrar e pára aqui.
    val uid by biblioteca.uidAtual.collectAsState()
    if (uid == null) {
        Text(
            "Entra no separador Perfil para marcar como visto, dar gosto e classificar.",
            color = Cores.TextoSuave, fontSize = 13.sp, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(20.dp)
        )
        return
    }

    val filme = remember(d.id) { d.paraEntidade() }
    val fluxoGosto = remember(d.id) { biblioteca.existeFavorito(d.id, TIPO_GOSTO) }
    val fluxoWatch = remember(d.id) { biblioteca.existeFavorito(d.id, TIPO_WATCHLIST) }
    val fluxoVisto = remember(d.id) { biblioteca.visto(d.id) }

    val gostei by fluxoGosto.collectAsState(initial = false)
    val naWatchlist by fluxoWatch.collectAsState(initial = false)
    val visto by fluxoVisto.collectAsState(initial = null)
    val minhaNota = visto?.nota ?: 0                       // 0 a 10 (cada ponto = meia estrela)

    // a minha crítica PÚBLICA deste filme (se existir): decide que avisos aparecem
    val estadoCriticas by criticasVm.criticas.collectAsState()
    val minhaCritica = when (val e = estadoCriticas) {
        is Estado.Ok -> e.dados.firstOrNull { it.uid == uid }
        else -> null
    }

    var aConfirmarNaoVisto by remember { mutableStateOf(false) }   // janela "Tens a certeza?" ao tirar o visto
    // mudança de nota/gosto que precisa de confirmação (só quando já há crítica pública)
    var pedidoPendente by remember { mutableStateOf<PedidoEdicao?>(null) }

    if (aConfirmarNaoVisto) {
        // o que vai sair junto com o "visto" (só o que existir)
        val vaiSair = buildList {
            if (minhaNota > 0) add("a tua nota")
            if (gostei) add("o teu gosto")
            if (minhaCritica != null) add("a tua crítica pública")
        }
        Confirmacao(
            titulo = "Marcar como não visto?",
            texto = if (vaiSair.isEmpty()) "Este filme deixa de aparecer no teu diário."
            else "Tens a certeza? Vai sair ${juntar(vaiSair)}.",
            textoConfirmar = "Sim, remover",
            aoConfirmar = {
                biblioteca.alternarVisto(filme)
                if (minhaCritica != null) criticasVm.apagar(d.id)
                aConfirmarNaoVisto = false
            },
            aoCancelar = { aConfirmarNaoVisto = false }
        )
    }

    pedidoPendente?.let { pedido ->
        // o que vai mudar na crítica pública (só o que mudou)
        val mudancas = buildList {
            if (pedido.nota != minhaNota) add(if (pedido.nota == 0) "sem estrelas" else textoNota(pedido.nota))
            if (pedido.gosto != gostei) add(if (pedido.gosto) "com o teu gosto" else "sem o teu gosto")
        }
        Confirmacao(
            titulo = "Atualizar a crítica pública?",
            texto = "Tens uma crítica publicada. Queres atualizá-la também (${juntar(mudancas)})? " +
                    "Vai abrir a edição da crítica para guardares.",
            textoConfirmar = "Atualizar",
            corConfirmar = Cores.Verde,
            aoConfirmar = { aoEditarCritica(pedido); pedidoPendente = null },
            aoCancelar = { pedidoPendente = null }
        )
    }

    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Cores.Painel)
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Acao(
                if (visto != null) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
                "Visto", visto != null, Cores.Verde
            ) {
                // tirar o "visto" pede confirmação; marcar como visto faz-se logo
                if (visto != null) aConfirmarNaoVisto = true else biblioteca.alternarVisto(filme)
            }
            Acao(
                if (gostei) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                "Gosto", gostei, Cores.Laranja
            ) {
                // com crítica pública, o gosto também é público: pergunta antes de mudar
                if (minhaCritica != null) pedidoPendente = PedidoEdicao(minhaNota, !gostei)
                else biblioteca.alternarGosto(filme)
            }
            Acao(
                if (naWatchlist) Icons.Filled.Check else Icons.Filled.Add,
                "Watchlist", naWatchlist, Cores.Azul
            ) { biblioteca.alternarWatchlist(filme) }
        }

        Column(
            Modifier.fillMaxWidth().padding(top = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "A TUA CLASSIFICAÇÃO", color = Cores.TextoSuave,
                fontSize = 12.sp, fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            Estrelas(
                nota = minhaNota, tamanho = 38.dp,
                aoEscolher = { nota ->
                    if (minhaCritica == null) {
                        biblioteca.classificar(filme, nota)                           // sem crítica pública: direto
                    } else {
                        // tocar na mesma nota = tirá-la (0). Com crítica pública, pergunta antes
                        pedidoPendente = PedidoEdicao(if (nota == minhaNota) 0 else nota, gostei)
                    }
                }
            )
            // NOVO: a nota em número (10 pontos = 5 estrelas)
            Text(
                if (minhaNota == 0) "Sem nota" else "%.1f / 5".format(minhaNota / 2.0),
                color = Color.White, fontSize = 14.sp, modifier = Modifier.padding(top = 6.dp)
            )
            Text(
                "Metade esquerda da estrela = meia estrela. Toca na mesma nota para a remover.",
                color = Cores.TextoSuave, fontSize = 11.sp, textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun Acao(icone: ImageVector, texto: String, ativo: Boolean, cor: Color, aoClicar: () -> Unit) {
    val corAtual = if (ativo) cor else Cores.TextoSuave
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

// "7" (pontos) -> "3.5 estrelas"
private fun textoNota(pontos: Int) = "%.1f estrelas".format(pontos / 2.0)

// ["a", "b", "c"] -> "a, b e c"
private fun juntar(itens: List<String>): String =
    if (itens.size <= 1) itens.firstOrNull().orEmpty()
    else itens.dropLast(1).joinToString(", ") + " e " + itens.last()

// Janela "Tens a certeza?" com os botões Cancelar / confirmar
@Composable
private fun Confirmacao(
    titulo: String, texto: String, textoConfirmar: String,
    aoConfirmar: () -> Unit, aoCancelar: () -> Unit,
    corConfirmar: Color = Cores.Erro
) {
    AlertDialog(
        onDismissRequest = aoCancelar,
        containerColor = Cores.Painel,
        title = { Text(titulo, color = Color.White) },
        text = { Text(texto, color = Cores.TextoSuave) },
        confirmButton = { TextButton(onClick = aoConfirmar) { Text(textoConfirmar, color = corConfirmar) } },
        dismissButton = { TextButton(onClick = aoCancelar) { Text("Cancelar", color = Cores.TextoSuave) } }
    )
}
