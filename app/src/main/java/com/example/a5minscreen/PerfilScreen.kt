package com.example.a5minscreen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.material3.TextButton

// PERFIL: cabeçalho com números + 3 separadores (Diário, Watchlist, Gostos)
@Composable
fun ProfileScreen(
    biblioteca: BibliotecaViewModel = viewModel(),
    aoAbrirFilme: (Int) -> Unit = {},
    auth: AuthViewModel = viewModel()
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
    var aba by rememberSaveable { mutableIntStateOf(0) } // separador escolhido (0, 1 ou 2)
    Column(Modifier.fillMaxSize().background(BackgroundColor).statusBarsPadding()) {
        CabecalhoPerfil(conta, vistos.size, gostos.size, watchlist.size, aoSair = auth::sair)
        TabRow(
            selectedTabIndex = aba,
            containerColor = BackgroundColor,
            contentColor = Color(0xFF00E054) // cor do separador ativo e do traço
        ) {listOf("Diário", "Watchlist", "Gostos").forEachIndexed { i, titulo ->
            Tab(
                selected = aba == i,
                onClick = { aba = i },
                text = { Text(titulo) },
                unselectedContentColor = Color(0xFF99AABB)
            )
        }
        }
        when (aba) {
            0 ->
                if (vistos.isEmpty()) {
                    Vazio("O teu diário está vazio.\nMarca filmes como vistos para os veres aqui.")
                } else {
                    LazyColumn(Modifier.fillMaxSize()) {
                        items(vistos) { v -> LinhaDiario(v, aoAbrirFilme) }
                    }
                }
            1 ->
                if (watchlist.isEmpty()) Vazio("A tua watchlist está vazia.\nGuarda filmes para ver depois.")
                else GradeFilmes(watchlist.map { it.filme }, aoAbrirFilme)
            else ->
                if (gostos.isEmpty()) Vazio("Ainda não deste gosto a nenhum filme.")
                else GradeFilmes(gostos.map { it.filme }, aoAbrirFilme)
        }
    }
}
@Composable
private fun CabecalhoPerfil(conta: UtilizadorUi, vistos: Int, gostos: Int, watchlist: Int, aoSair: () -> Unit) {

    Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(80.dp).clip(CircleShape).background(Color(0xFF00E054)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.Person, contentDescription = null,
                tint = BackgroundColor, modifier = Modifier.size(46.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        Text( // o nome da conta (ou o texto antigo, se vazio)
            conta.nome.ifBlank { "O teu perfil" }, color = Color.White,
            fontSize = 20.sp, fontWeight = FontWeight.Bold
        )
        Text(conta.email, color = Color(0xFF99AABB), fontSize = 13.sp) // NOVO
        TextButton(onClick = aoSair) { Text("Sair", color = Color(0xFFFF8000)) }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Estatistica(vistos, "Filmes")
            Estatistica(gostos, "Gostos")
            Estatistica(watchlist, "Watchlist")
        }
    }
}
@Composable
private fun Estatistica(valor: Int, rotulo: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("$valor", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text(rotulo.uppercase(), color = Color(0xFF99AABB), fontSize = 11.sp)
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
            Text(formatarData(v.visto.data, "MMM").uppercase(), color = Color(0xFF99AABB), fontSize = 11.sp)
        }
        AsyncImage(
            model = Constants.poster(v.filme.posterPath),
            contentDescription = v.filme.titulo,
            contentScale = ContentScale.Crop,
            modifier = Modifier.width(48.dp)
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF2C3440))
        )
        Column(Modifier.weight(1f).padding(start = 14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                v.filme.titulo, color = Color.White, fontWeight = FontWeight.Bold,
                maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            Text(anoDe(v.filme.dataEstreia), color = Color(0xFF99AABB), fontSize = 12.sp)
            if (v.visto.nota != null) Estrelas(v.visto.nota, tamanho = 16.dp)
        }
    }
}