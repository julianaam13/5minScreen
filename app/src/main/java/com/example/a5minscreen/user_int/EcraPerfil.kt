package com.example.a5minscreen.user_int

import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.IconButton
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import com.example.a5minscreen.data.Constantes
import com.example.a5minscreen.data.OrdemVistos
import com.example.a5minscreen.data.VistoComFilme
import com.example.a5minscreen.viewmodel.AutenticacaoViewModel
import com.example.a5minscreen.viewmodel.BibliotecaViewModel
import com.example.a5minscreen.viewmodel.UtilizadorUi

// PERFIL: cabeçalho com números + 3 separadores (Diário, Watchlist, Gostos)
@Composable
fun EcraPerfil(
    biblioteca: BibliotecaViewModel = viewModel(),
    aoAbrirFilme: (Int) -> Unit = {},
    auth: AutenticacaoViewModel = viewModel()
) {
    // sem sessão iniciada, o Perfil mostra o ecrã de entrar / criar conta
    val utilizador by auth.utilizador.collectAsState()
    val conta = utilizador // cópia local (permite o smart cast)
    if (conta == null) {
        EcraAutenticacao(auth)
        return // não desenha o resto do Perfil
    }

    val vistos by biblioteca.vistos.collectAsState()
    val gostos by biblioteca.gostos.collectAsState()
    val watchlist by biblioteca.watchlist.collectAsState()
    val media by biblioteca.mediaNotas.collectAsState()
    val diario by biblioteca.vistosOrdenados.collectAsState() // diário já ordenado
    val ordem by biblioteca.ordemVistos.collectAsState()
    val notaMinima by biblioteca.notaMinima.collectAsState()
    var aba by rememberSaveable { mutableIntStateOf(0) } // separador escolhido (0, 1 ou 2)
    Column(Modifier.fillMaxSize().background(Cores.Fundo).statusBarsPadding()) {
        CabecalhoPerfil(conta, vistos.size, gostos.size, watchlist.size, media, aoSair = auth::sair)
        TabRow(
            selectedTabIndex = aba,
            containerColor = Cores.Fundo,
            contentColor = Cores.Verde // cor do separador ativo e do traço
        ) {listOf("Diário", "Watchlist", "Gostos").forEachIndexed { i, titulo ->
            Tab(
                selected = aba == i,
                onClick = { aba = i },
                text = { Text(titulo) },
                unselectedContentColor = Cores.TextoSuave
            )
        }
        }
        when (aba) {
            0 ->
                if (vistos.isEmpty()) {
                    Vazio("O teu diário está vazio.\nMarca filmes como vistos para os veres aqui.")
                } else {
                    Column {
                        // Ordem à esquerda e o botão de filtro (funil) à direita, na mesma linha
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OpcaoFiltro("Mais recentes", ordem == OrdemVistos.RECENTES) {
                                biblioteca.ordemVistos.value = OrdemVistos.RECENTES
                            }
                            OpcaoFiltro("Melhor nota", ordem == OrdemVistos.MELHOR_NOTA) {
                                biblioteca.ordemVistos.value = OrdemVistos.MELHOR_NOTA
                            }
                            Spacer(Modifier.weight(1f)) // empurra o funil para a direita
                            MenuFiltroNota(notaMinima) { biblioteca.notaMinima.value = it }
                        }
                        if (diario.isEmpty()) {
                            Vazio("Nenhum filme com esta nota.")
                        } else {
                            LazyColumn(Modifier.fillMaxSize()) {
                                items(diario) { v -> LinhaDiario(v, aoAbrirFilme) }
                            }
                        }
                    }
                }
            1 ->
                if (watchlist.isEmpty()) Vazio("A tua watchlist está vazia.\nGuarda filmes para ver depois.")
                else Column {
                    BotaoSorteio(watchlist.map { it.filme }, aoAbrirFilme)
                    GradeFilmes(watchlist.map { it.filme }, aoAbrirFilme)
                }
            else ->
                if (gostos.isEmpty()) Vazio("Ainda não deste gosto a nenhum filme.")
                else GradeFilmes(gostos.map { it.filme }, aoAbrirFilme)
        }
    }
}
@Composable
private fun CabecalhoPerfil(
    conta: UtilizadorUi, vistos: Int, gostos: Int, watchlist: Int, media: Double?, aoSair: () -> Unit
) {

    Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(80.dp).clip(CircleShape).background(Cores.Verde),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.Person, contentDescription = null,
                tint = Cores.Fundo, modifier = Modifier.size(46.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        Text( // o nome da conta (ou o texto antigo, se vazio)
            conta.nome.ifBlank { "O teu perfil" }, color = Color.White,
            fontSize = 20.sp, fontWeight = FontWeight.Bold
        )
        Text(conta.email, color = Cores.TextoSuave, fontSize = 13.sp) // NOVO
        TextButton(onClick = aoSair) { Text("Sair", color = Cores.Laranja) }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Estatistica("$vistos", "Filmes")
            // a nota vai de 1 a 10 (meias estrelas): dividimos por 2 para mostrar em estrelas
            Estatistica(media?.let { "%.1f★".format(it / 2) } ?: "—", "Média")
            Estatistica("$gostos", "Gostos")
            Estatistica("$watchlist", "Watchlist")
        }
    }
}
@Composable
private fun Estatistica(valor: String, rotulo: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(valor, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text(rotulo.uppercase(), color = Cores.TextoSuave, fontSize = 11.sp)
    }
}
// Uma linha do diário: dia | capa | título, ano e estrelas
@Composable
private fun LinhaDiario(v: VistoComFilme, aoAbrir: (Int) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { aoAbrir(v.filme.id) }
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.width(44.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                formatarData(v.visto.data, "d"), color = Color.White,
                fontSize = 20.sp, fontWeight = FontWeight.Bold
            )
            Text(formatarData(v.visto.data, "MMM").uppercase(), color = Cores.TextoSuave, fontSize = 11.sp)
        }
        AsyncImage(
            model = Constantes.poster(v.filme.posterPath),
            contentDescription = v.filme.titulo,
            contentScale = ContentScale.Crop,
            modifier = Modifier.width(48.dp)
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(6.dp))
                .background(Cores.PainelClaro)
        )
        Column(Modifier.weight(1f).padding(start = 14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                v.filme.titulo, color = Color.White, fontWeight = FontWeight.Bold,
                maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            Text(anoDe(v.filme.dataEstreia), color = Cores.TextoSuave, fontSize = 12.sp)
            if (v.visto.nota != null) Estrelas(v.visto.nota, tamanho = 16.dp)
        }
    }
}

// Um botão de texto que fica verde quando está ativo (usado na ordem e no filtro do Diário)
@Composable
private fun OpcaoFiltro(texto: String, ativo: Boolean, aoClicar: () -> Unit) {
    TextButton(onClick = aoClicar) {
        Text(texto, color = if (ativo) Cores.Verde else Cores.TextoSuave)
    }
}

// O botão do funil: abre uma lista com as notas a filtrar. Fica verde quando há um filtro ativo.
@Composable
private fun MenuFiltroNota(notaMinima: Int, aoEscolher: (Int) -> Unit) {
    var aberto by remember { mutableStateOf(false) }
    // (texto, nota mínima): a nota vai de 1 a 10, por isso 10 = 5 estrelas, 8 = 4 estrelas, 6 = 3 estrelas
    val opcoes = listOf(
        "Todas as notas" to 0,
        "5 estrelas" to 10,
        "4 estrelas ou mais" to 8,
        "3 estrelas ou mais" to 6
    )
    Box {
        IconButton(onClick = { aberto = true }) {
            Icon(
                IconeFiltro, contentDescription = "Filtrar por nota",
                tint = if (notaMinima != 0) Cores.Verde else Cores.TextoSuave
            )
        }
        DropdownMenu(expanded = aberto, onDismissRequest = { aberto = false }) {
            opcoes.forEach { (texto, minimo) ->
                DropdownMenuItem(
                    text = { Text(texto) },
                    onClick = { aoEscolher(minimo); aberto = false },
                    trailingIcon = {
                        if (notaMinima == minimo) Icon(Icons.Filled.Check, contentDescription = null, tint = Cores.Verde)
                    }
                )
            }
        }
    }
}

// O desenho do funil (o ícone "filtrar"). Desenhado à mão para não precisar de mais bibliotecas.
private val IconeFiltro: ImageVector = ImageVector.Builder(
    name = "Filtro", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f
).apply {
    path(fill = SolidColor(Color.Black)) {
        moveTo(10f, 18f); horizontalLineToRelative(4f); verticalLineToRelative(-2f); horizontalLineToRelative(-4f); close()
        moveTo(3f, 6f); verticalLineToRelative(2f); horizontalLineToRelative(18f); verticalLineTo(6f); close()
        moveTo(6f, 13f); horizontalLineToRelative(12f); verticalLineToRelative(-2f); horizontalLineTo(6f); close()
    }
}.build()
