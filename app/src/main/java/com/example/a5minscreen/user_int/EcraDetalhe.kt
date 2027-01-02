package com.example.a5minscreen.user_int

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import com.example.a5minscreen.viewmodel.CriticasViewModel
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.a5minscreen.data.Constantes
import com.example.a5minscreen.data.Estado
import com.example.a5minscreen.data.FilmeDetalheApi
import com.example.a5minscreen.data.PlataformaApi
import com.example.a5minscreen.data.PlataformasPais
import com.example.a5minscreen.viewmodel.BibliotecaViewModel
import com.example.a5minscreen.viewmodel.DetalheViewModel

// ECRÃ DE DETALHE:
// imagem de fundo, capa, título, ano/duração, realizador,
// nota, sinopse, géneros e elenco

@Composable
fun EcraDetalhe(
    filmeId: Int, // chega pela rota (detalhe/{filmeId})
    aoVoltar: () -> Unit,
    aoAbrirPessoa: (Int) -> Unit = {},
    aoAbrirGenero: (Int, String) -> Unit = { _, _ -> },
    biblioteca: BibliotecaViewModel = viewModel(),  // os dados guardados no Room
    vm: DetalheViewModel = viewModel()
) {
    // Corre ao entrar no ecrã e novamente se o ID mudar
    LaunchedEffect(filmeId) {
        vm.carregar(filmeId)
        vm.carregarOndeVer(filmeId)
    }

    val estado by vm.detalhe.collectAsState()
    val ondeVer by vm.ondeVer.collectAsState()

    Box(
        Modifier
            .fillMaxSize()
            .background(Cores.Fundo)
    ) {
        when (val e = estado) {
            is Estado.Carregando -> {
                Box(
                    Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = Cores.Verde
                    )
                }
            }

            is Estado.Erro -> {
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        e.mensagem,
                        color = Cores.TextoSuave,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(8.dp))

                    Button(
                        onClick = { vm.carregar(filmeId) }
                    ) {
                        Text("Tentar de novo")
                    }
                }
            }

            is Estado.Ok -> ConteudoDetalhe(e.dados, biblioteca, ondeVer, aoAbrirPessoa, aoAbrirGenero)
        }

        // Botão "voltar" por cima de tudo
        IconButton(
            onClick = aoVoltar,
            modifier = Modifier
                .statusBarsPadding()
                .padding(8.dp)
                .background(
                    Color.Black.copy(alpha = 0.55f),
                    CircleShape
                )
        ) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Voltar",
                tint = Color.White
            )
        }
    }
}

@Composable
private fun ConteudoDetalhe(
    d: FilmeDetalheApi,
    biblioteca: BibliotecaViewModel,
    ondeVer: Estado<PlataformasPais?>,
    aoAbrirPessoa: (Int) -> Unit,
    aoAbrirGenero: (Int, String) -> Unit
) {

    // Procura o realizador na equipa
    val realizador = d.credits?.crew
        ?.firstOrNull { it.job == "Director" }
        ?.name

    // Só os 15 primeiros atores
    val elenco = d.credits?.cast.orEmpty().take(15)

    val duracao = d.runtime
        ?.takeIf { it > 0 }
        ?.let { "$it min" }

    // "2008-07-16" -> "2008"
    val ano = d.releaseDate
        ?.take(4)
        ?.takeIf { it.isNotBlank() }

    // Exemplo: "2008 · 152 min"
    val infos = listOfNotNull(ano, duracao)
        .joinToString(" · ")

    val nota = d.voteAverage?.takeIf { it > 0 }

    // Críticas públicas: UM ViewModel para o painel de estrelas e para a secção Comunidade
    val criticasVm: CriticasViewModel = viewModel()
    LaunchedEffect(d.id) { criticasVm.ouvir(d.id) }
    // != null quando o painel pede "editar a crítica" com nota/gosto novos (ver PainelAcoes)
    var pedidoEdicao by remember(d.id) { mutableStateOf<PedidoEdicao?>(null) }
    var posicaoComunidade by remember { mutableIntStateOf(0) }
    val scroll = rememberScrollState()
    // quando o pedido chega, desce até à secção Comunidade para o formulário ficar à vista
    LaunchedEffect(pedidoEdicao) {
        if (pedidoEdicao != null) {
            delay(150)
            scroll.animateScrollTo(posicaoComunidade)
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(bottom = 32.dp)
    ) {

        // ---- Imagem de fundo com degradê para o fundo escuro ----

        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
        ) {
            val fundo = Constantes.fundo(d.backdropPath)

            if (fundo != null) {
                AsyncImage(
                    model = fundo,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Cores.Fundo
                            )
                        )
                    )
            )
        }

        // ---- Capa + título + informações ----

        Row(
            Modifier.padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AsyncImage(
                model = Constantes.poster(d.posterPath),
                contentDescription = d.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(110.dp)
                    .height(165.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Cores.PainelClaro)
            )

            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    d.title,
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )

                if (infos.isNotEmpty()) {
                    Text(
                        infos,
                        color = Cores.TextoSuave,
                        fontSize = 14.sp
                    )
                }

                if (realizador != null) {
                    Text(
                        "Realização: $realizador",
                        color = Cores.TextoSuave,
                        fontSize = 13.sp
                    )
                }

                if (nota != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.Star,
                            contentDescription = null,
                            tint = Cores.Estrela,
                            modifier = Modifier.size(18.dp)
                        )

                        Spacer(Modifier.width(4.dp))

                        Text(
                            "%.1f".format(nota),
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            " TMDB · ${d.voteCount ?: 0} votos",
                            color = Cores.TextoSuave,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        // Visto / Gosto / Watchlist e classificação (guardados no Room)
        PainelAcoes(d, biblioteca, criticasVm) { pedido -> pedidoEdicao = pedido }

        // Frase de marketing

        if (!d.tagline.isNullOrBlank()) {
            Text(
                d.tagline.uppercase(),
                color = Cores.TextoSuave,
                fontSize = 12.sp,
                fontStyle = FontStyle.Italic,
                modifier = Modifier.padding(
                    start = 20.dp,
                    end = 20.dp,
                    top = 24.dp
                )
            )
        }

        // Sinopse

        Text(
            text = if (d.overview.isNullOrBlank()) {
                "Sem sinopse disponível."
            } else {
                d.overview
            },
            color = Color.White,
            fontSize = 15.sp,
            modifier = Modifier.padding(
                horizontal = 20.dp,
                vertical = 8.dp
            )
        )

        // ---- Géneros (fila com scroll horizontal) ----

        val generos = d.genres.orEmpty()

        if (generos.isNotEmpty()) {
            Row(
                Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                generos.forEach { g ->
                    Text(
                        g.name,
                        color = Color.White,
                        fontSize = 12.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Cores.PainelClaro)
                            .clickable { aoAbrirGenero(g.id, g.name) }   // abre os filmes deste género
                            .padding(
                                horizontal = 12.dp,
                                vertical = 6.dp
                            )
                    )
                }
            }
        }

        // ---- Onde ver (só aparece se houver dados) ----
        OndeVer(ondeVer)

        // ---- Elenco ----

        if (elenco.isNotEmpty()) {
            Text(
                "Elenco",
                color = Color.White,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(
                    start = 20.dp,
                    top = 20.dp,
                    bottom = 12.dp
                )
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(elenco) { p ->
                    Column(
                        Modifier.width(80.dp).clickable { aoAbrirPessoa(p.id) },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(Cores.PainelClaro),
                            contentAlignment = Alignment.Center
                        ) {
                            val foto = Constantes.perfil(p.profilePath)

                            if (foto != null) {
                                AsyncImage(
                                    model = foto,
                                    contentDescription = p.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    Icons.Filled.Person,
                                    contentDescription = null,
                                    tint = Cores.TextoSuave
                                )
                            }
                        }

                        Text(
                            p.name,
                            color = Color.White,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            minLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 4.dp)
                        )

                        Text(
                            p.character ?: "",
                            color = Cores.TextoSuave,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        // média da comunidade, formulário e críticas dos outros utilizadores
        SeccaoComunidade(
            d, biblioteca, criticasVm,
            pedidoEdicao = pedidoEdicao,
            aoFecharEdicao = { pedidoEdicao = null },
            modifier = Modifier.onGloballyPositioned { posicaoComunidade = it.positionInParent().y.toInt() }
        )
    }
}

// ONDE VER: logótipos das plataformas em Portugal. Se a lista falhar ou vier vazia, não mostra nada.
@Composable
private fun OndeVer(estado: Estado<PlataformasPais?>) {
    val pais = if (estado is Estado.Ok) estado.dados else null
    if (pais == null) return
    val subscricao = pais.flatrate.orEmpty()
    // alugar e comprar juntos, sem repetir a mesma plataforma
    val alugarComprar = (pais.rent.orEmpty() + pais.buy.orEmpty()).distinctBy { it.nome }
    if (subscricao.isEmpty() && alugarComprar.isEmpty()) return

    Text(
        "Onde ver",
        color = Color.White,
        fontSize = 19.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 20.dp, top = 20.dp, bottom = 12.dp)
    )
    if (subscricao.isNotEmpty()) LinhaPlataformas("Em subscrição", subscricao)
    if (alugarComprar.isNotEmpty()) LinhaPlataformas("Alugar ou comprar", alugarComprar)
}

@Composable
private fun LinhaPlataformas(titulo: String, lista: List<PlataformaApi>) {
    Text(
        titulo,
        color = Cores.TextoSuave,
        fontSize = 13.sp,
        modifier = Modifier.padding(start = 20.dp, bottom = 6.dp)
    )
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.padding(bottom = 10.dp)
    ) {
        items(lista) { p ->
            AsyncImage(
                model = Constantes.logo(p.logoPath),
                contentDescription = p.nome,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Cores.PainelClaro)
            )
        }
    }
}
