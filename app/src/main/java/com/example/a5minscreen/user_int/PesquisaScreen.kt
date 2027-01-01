package com.example.a5minscreen.user_int

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.a5minscreen.data.Categoria
import com.example.a5minscreen.data.Constants
import com.example.a5minscreen.data.Estado
import com.example.a5minscreen.data.ResultadoMultiApi
import com.example.a5minscreen.data.paraMovie
import com.example.a5minscreen.viewmodel.PesquisaViewModel

// ECRÃ DE PESQUISA. Tem 3 "modos", conforme o que o utilizador fez:
// 1) caixa vazia + nada aberto -> EXPLORAR (categorias e géneros)
// 2) escreveu algo -> RESULTADOS (filmes ou pessoas)
// 3) tocou numa categoria -> GRELHA com os filmes dessa categoria

@Composable
fun SearchScreen(vm: PesquisaViewModel = viewModel(), aoAbrirFilme: (Int) -> Unit = {}) {
// rememberSaveable = como o remember, mas o texto sobrevive a rotações do ecrã
    var texto by rememberSaveable { mutableStateOf("") }
    val categoria by vm.categoriaAberta.collectAsState()

// Botão "voltar" do telemóvel: se há uma categoria aberta, fecha-a em vez de sair do ecrã
    BackHandler(enabled = categoria != null && texto.isBlank()) { vm.abrirCategoria(null) }
    Column(
        Modifier
            .fillMaxSize()
            .background(Cores.Fundo)
            .statusBarsPadding() // fica abaixo da barra de estado (modifiers, slide 17)
    ) {
        Text(
            "Pesquisa", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
        )
        CampoPesquisa(
            texto = texto,
            aoMudar = { novo -> texto = novo; vm.pesquisar(novo) }, // guarda a letra e agenda a pesquisa
            aoLimpar = { texto = ""; vm.pesquisar("") }
        )

// Cópia local: uma variável criada com "by" não permite smart cast, esta permite
        val categoriaAtual = categoria
        when {
            texto.isNotBlank() -> ResultadosPesquisa(vm, texto, aoAbrirFilme)
            categoriaAtual != null -> FilmesDaCategoria(vm, categoriaAtual, aoAbrirFilme)
            else -> Explorar(vm)
        }
    }
}
// A caixa de texto (OutlinedTextField: aparece nos apontamentos do stor)
@Composable
private fun CampoPesquisa(texto: String, aoMudar: (String) -> Unit, aoLimpar: () -> Unit) {
    val suave = Cores.TextoSuave
    OutlinedTextField(
        value = texto,
        onValueChange = aoMudar,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
        placeholder = { Text("Filmes, atores...") },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
            // o "X" só aparece quando há texto
            if (texto.isNotEmpty()) {
                IconButton(onClick = aoLimpar) { Icon(Icons.Filled.Close, contentDescription = "Limpar") }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(28.dp),
        // O fundo da app é escuro, por isso definimos as cores à mão
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White, unfocusedTextColor = Color.White,
            focusedBorderColor = Cores.Verde, unfocusedBorderColor = Cores.Contorno,
            cursorColor = Cores.Verde,
            focusedPlaceholderColor = suave, unfocusedPlaceholderColor = suave,
            focusedLeadingIconColor = suave, unfocusedLeadingIconColor = suave,
            focusedTrailingIconColor = suave, unfocusedTrailingIconColor = suave
        )
    )
}

// Modo 1 : Explorar
// FlowRow = fila que muda de linha sozinha quando já não cabe mais nada (ideal para "etiquetas")
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Explorar(vm: PesquisaViewModel) {
    val generos by vm.generos.collectAsState()
    val categorias = listOf<Categoria>(
        Categoria.MelhoresNotas, Categoria.Populares, Categoria.EmCartaz, Categoria.Brevemente
    )
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item { TituloSecao("Explorar") }
        items(categorias) { c -> LinhaCategoria(c.titulo) { vm.abrirCategoria(c) } }
        item { TituloSecao("Géneros", topo = 24.dp) }
        item {
            MostrarEstado(generos, vm::carregarGeneros) { lista ->
                FlowRow(
                    Modifier.padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    lista.forEach { g ->
                        Etiqueta(g.name, selecionada = false) {
                            vm.abrirCategoria(Categoria.Genero(g.id, g.name))
                        }
                    }
                }
            }
        }
    }
}
@Composable
private fun TituloSecao(texto: String, topo: Dp = 8.dp) {
    Text(
        texto, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = topo, bottom = 12.dp)
    )
}
// Uma linha clicável tipo "Populares >"
// ORDEM DOS MODIFIERS: clip -> background -> clickable -> padding (o padding fica DENTRO da área clicável)
@Composable
private fun LinhaCategoria(titulo: String, aoClicar: () -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Cores.Painel)
            .clickable { aoClicar() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(titulo, color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null,
            tint = Cores.TextoSuave
        )
    }
}
// Etiqueta arredondada (usada nos géneros e nos filtros Filmes/Pessoas)
@Composable
private fun Etiqueta(texto: String, selecionada: Boolean, aoClicar: () -> Unit) {
    Text(
        texto,
        color = if (selecionada) Cores.Fundo else Color.White,
        fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selecionada) Cores.Verde else Cores.PainelClaro)
            .clickable { aoClicar() }
            .padding(horizontal = 14.dp, vertical = 8.dp)
    )
}
// modo 3: filmes de uma categoria (grelha de 3 colunas)
@Composable
private fun FilmesDaCategoria(vm: PesquisaViewModel, categoria: Categoria, aoAbrirFilme: (Int) -> Unit) {

    val filmes by vm.filmesDaCategoria.collectAsState()
    val temMais by vm.temMais.collectAsState()
    val aCarregarMais by vm.aCarregarMais.collectAsState()

    Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { vm.abrirCategoria(null) }) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar", tint = Color.White)
        }
        Text(categoria.titulo, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
    }
    MostrarEstado(filmes, { vm.abrirCategoria(categoria) }) { lista ->

        //sabe até onde já se arrastou
        val grelha = rememberLazyGridState()

        // enquanto há mais páginas, esconde os filmes que deixariam uma linha incompleta
        val visiveis = if (temMais) lista.dropLast(lista.size % 3) else lista

        //"perto do fim" = o último filme visível está a menos de 9 do fim da lista
        val pertoDoFim by remember {
            derivedStateOf {
                val ultimo = grelha.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                ultimo >= grelha.layoutInfo.totalItemsCount - 9
            }
        }

        //ao chegar perto do fim (ou quando a lista cresce), pede a página seguinte
        LaunchedEffect(pertoDoFim, lista.size) { if (pertoDoFim) vm.carregarMais() }
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            state = grelha, // NOVO
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(visiveis) { f -> // ALTERADO: visiveis em vez de lista
                MovieCard(
                    f.paraMovie(),
                    onClick = { aoAbrirFilme(f.id) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
// NOVO: rodinha no fim, ocupando a linha toda, enquanto carrega a página seguinte
            if (aCarregarMais) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Cores.Verde)
                    }
                }
            }
        }
    }
}
// Modo 2 : Resultados da Pesquisa
@Composable
private fun ResultadosPesquisa(vm: PesquisaViewModel, texto: String, aoAbrirFilme: (Int) -> Unit) {
    val estado by vm.resultados.collectAsState()
    var filtro by rememberSaveable { mutableIntStateOf(0) } // 0 = Filmes, 1 = Pessoas
    Row(
        Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Etiqueta("Filmes", selecionada = filtro == 0) { filtro = 0 }
        Etiqueta("Pessoas", selecionada = filtro == 1) { filtro = 1 }
    }
    MostrarEstado(estado, { vm.pesquisar(texto) }) { lista ->
// A TMDB mistura tudo; ficamos só com o tipo escolhido no filtro
        val tipo = if (filtro == 0) "movie" else "person"
        val filtrados = lista.filter { it.mediaType == tipo }
        if (filtrados.isEmpty()) {
            Text(
                "Sem resultados para \"$texto\".", color = Cores.TextoSuave,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(32.dp)
            )
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                items(filtrados) { r ->
                    if (tipo == "movie") LinhaFilme(r) { aoAbrirFilme(r.id) } else LinhaPessoa(r)
                }
            }
        }
    }
}
@Composable
private fun LinhaFilme(r: ResultadoMultiApi, aoClicar: () -> Unit) {

    // "  8.5" só se houver nota; ?.takeIf evita mostrar 0.0
    val nota = r.voteAverage?.takeIf { it > 0 }?.let { " ★ " + "%.1f".format(it) } ?: ""
    Row(
        Modifier.fillMaxWidth().clickable { aoClicar() }.padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = Constants.poster(r.posterPath),
            contentDescription = r.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .width(56.dp)
                .aspectRatio(2f / 3f) // altura calculada: 2 de largura para 3 de altura
                .clip(RoundedCornerShape(6.dp))
                .background(Cores.PainelClaro)
        )
        Column(Modifier.padding(start = 14.dp)) {
            Text(
                r.title ?: "", color = Color.White, fontWeight = FontWeight.Bold,
                maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            Text("${r.releaseDate?.take(4) ?: ""}$nota", color = Cores.TextoSuave, fontSize = 13.sp)
        }
    }
}
// Pessoas (atores, realizadores...). Por agora não abrem nada: só mostram foto e nome.
@Composable
private fun LinhaPessoa(r: ResultadoMultiApi) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(56.dp).clip(CircleShape).background(Cores.PainelClaro), contentAlignment = Alignment.Center) {
            val foto = Constants.perfil(r.profilePath)
            if (foto != null) {
                AsyncImage(
                    model = foto, contentDescription = r.name,
                    contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(Icons.Filled.Person, contentDescription = null, tint = Cores.TextoSuave)
            }
        }
        Column(Modifier.padding(start = 14.dp)) {
            Text(r.name ?: "", color = Color.White, fontWeight = FontWeight.Bold)
            Text(nomeDoDepartamento(r.departamento), color = Cores.TextoSuave, fontSize = 13.sp)
        }
    }
}
// A TMDB devolve o departamento em inglês; traduzimos os mais comuns
private fun nomeDoDepartamento(d: String?): String = when (d) {
    "Acting" -> "Ator / Atriz"
    "Directing" -> "Realização"
    "Writing" -> "Argumento"
    "Production" -> "Produção"
    else -> d ?: ""
}
// -- Componente reutilizável: spinner / erro / conteúdo --
// <T> = "genérico": funciona para qualquer tipo de dados (lista de filmes, de géneros, etc.)
// "conteudo" é uma função que recebe os dados quando o estado é Ok
@Composable
fun <T> MostrarEstado(
    estado: Estado<T>,
    aoTentarDeNovo: () -> Unit,
    conteudo: @Composable (T) -> Unit) {
    when (estado) {
        is Estado.Carregando -> Box(
            Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center
        ) { CircularProgressIndicator(color = Cores.Verde) }
        is Estado.Erro -> Column(
            Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(estado.mensagem, color = Cores.TextoSuave, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Button(onClick = aoTentarDeNovo) { Text("Tentar de novo") }
        }
        is Estado.Ok -> conteudo(estado.dados)
    }
}
