package com.example.a5minscreen.user_int

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.a5minscreen.data.FilmeDetalheApi
import com.example.a5minscreen.data.TIPO_GOSTO
import com.example.a5minscreen.data.paraEntidade
import com.example.a5minscreen.viewmodel.AutenticacaoViewModel
import com.example.a5minscreen.viewmodel.BibliotecaViewModel
import com.example.a5minscreen.viewmodel.Critica
import com.example.a5minscreen.viewmodel.CriticasViewModel

// Pedido do painel de ações à secção Comunidade: "abre a edição da crítica com esta nota e este gosto"
data class PedidoEdicao(val nota: Int, val gosto: Boolean)

// SECÇÃO "COMUNIDADE" do Detalhe: média, formulário (só quando faz falta) e críticas.
@Composable
fun SeccaoComunidade(
    d: FilmeDetalheApi,
    biblioteca: BibliotecaViewModel,
    criticasVm: CriticasViewModel,          // partilhado com o PainelAcoes (criado no Detalhe)
    pedidoEdicao: PedidoEdicao?,            // != null: o painel pediu "editar crítica" com estes valores
    aoFecharEdicao: () -> Unit,
    modifier: Modifier = Modifier
) {
    val auth: AutenticacaoViewModel = viewModel()
    val utilizador by auth.utilizador.collectAsState()
    val estado by criticasVm.criticas.collectAsState()
    val aPublicar by criticasVm.aPublicar.collectAsState()
    val erro by criticasVm.erro.collectAsState()

    val fluxoVisto = remember(d.id) { biblioteca.visto(d.id) }
    val visto by fluxoVisto.collectAsState(initial = null)
    val minhaNota = visto?.nota ?: 0                          // 0 a 10 (meias estrelas)
    val conta = utilizador
    val fluxoGosto = remember(d.id) { biblioteca.existeFavorito(d.id, TIPO_GOSTO) }
    val gostei by fluxoGosto.collectAsState(initial = false)

    var aEditar by remember { mutableStateOf(false) }         // NOVO: modo "editar a minha crítica"
    var aConfirmarApagar by remember { mutableStateOf(false) }  // NOVO: janela "Excluir?"
    var aEscrever by remember { mutableStateOf(false) }

    val filme = remember(d.id) { d.paraEntidade() }

    // o painel de estrelas pediu para atualizar a crítica: abre o modo de edição
    LaunchedEffect(pedidoEdicao) { if (pedidoEdicao != null) aEditar = true }

    // quando a publicação TERMINA sem erro, fecha o modo de edição
    LaunchedEffect(aPublicar) {
        if (!aPublicar && erro == null) { aEditar = false; aEscrever = false; aoFecharEdicao() }
    }
    if (aConfirmarApagar) {
        AlertDialog(
            onDismissRequest = { aConfirmarApagar = false },
            title = { Text("Excluir crítica?") },
            text = { Text("A tua nota e a tua crítica deixam de ser públicas.") },
            confirmButton = {
                TextButton(onClick = { criticasVm.apagar(d.id); aConfirmarApagar = false }) {
                    Text("Excluir", color = Cores.Erro)
                }
            },
            dismissButton = { TextButton(onClick = { aConfirmarApagar = false }) { Text("Cancelar") } }
        )
    }

    Column(modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 20.dp)) {
        Text(
            "COMUNIDADE 5MINSCREEN", color = Cores.TextoSuave, fontSize = 12.sp,
            fontWeight = FontWeight.Bold, letterSpacing = 1.sp
        )
        MostrarEstado(estado, { criticasVm.ouvir(d.id) }) { lista ->
            val minha = lista.firstOrNull { it.uid == conta?.uid }
            val outras = lista.filter { it.uid != conta?.uid }

            ResumoNotas(lista)

            if (conta == null) {
                Text(
                    "Entra no separador Perfil para publicar a tua crítica.",
                    color = Cores.TextoSuave, fontSize = 13.sp
                )
            } else if (minha == null && visto == null) {
                // só se escreve crítica de filmes que já viste
                Text(
                    "Marca o filme como visto para poderes escrever uma crítica.",
                    color = Cores.TextoSuave, fontSize = 13.sp
                )
            } else if (minha == null && !aEscrever) {
                Button(
                    onClick = { aEscrever = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Cores.Verde, contentColor = Cores.Fundo
                    )
                ) { Text("Escrever crítica", fontWeight = FontWeight.Bold) }
            } else if (minha == null || aEditar) {
                val cancelar: () -> Unit = {
                    if (minha != null) aEditar = false else aEscrever = false
                    criticasVm.limparErro()
                    aoFecharEdicao()
                }
                FormularioCritica(
                    minha = minha,
                    // valores iniciais: os do painel (se veio de lá), senão os da crítica, senão os teus
                    notaInicial = pedidoEdicao?.nota ?: minha?.nota ?: minhaNota,
                    gostoInicial = pedidoEdicao?.gosto ?: minha?.gosto ?: gostei,
                    aPublicar = aPublicar, erro = erro,
                    aoPublicar = { nota, gosto, texto ->
                        // nota e gosto são os mesmos no diário e na crítica: se mudaram aqui, mudam lá também
                        if (nota != minhaNota) biblioteca.classificar(filme, if (nota == 0) minhaNota else nota)  // (mesma nota = remove)
                        if (gosto != gostei) biblioteca.alternarGosto(filme)
                        criticasVm.publicar(d.id, nota, gosto, texto, minha)
                    },
                    aoCancelar = cancelar
                )
            }

            // A MINHA crítica (com o menu ⋮) aparece primeiro; as dos outros a seguir
            if (minha != null && !aEditar) {
                CartaoCritica(
                    minha, eMinha = true,
                    aoEditar = { aEditar = true }, aoApagar = { aConfirmarApagar = true }
                )
            }
            outras.take(30).forEach { c -> CartaoCritica(c, eMinha = false, aoEditar = {}, aoApagar = {}) }
        }
    }
}

// Média das notas da comunidade 5minScreen (a nota vai de 1 a 10, por isso divide por 2 para dar estrelas)
@Composable
private fun ResumoNotas(lista: List<Critica>) {
    // só entram na média as críticas que têm estrelas (nota 0 = sem estrelas)
    val comNota = lista.filter { it.nota > 0 }
    Row(Modifier.padding(top = 10.dp, bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        if (comNota.isEmpty()) {
            Text("Ainda sem notas. Sê o primeiro!", color = Cores.TextoSuave, fontSize = 14.sp)
        } else {
            val media = comNota.map { it.nota }.average() / 2      // ALTERADO: ÷ 2
            Icon(
                Icons.Filled.Star, contentDescription = null,
                tint = Cores.Estrela, modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text("%.1f".format(media), color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(
                "  / 5  ·  ${comNota.size} ${if (comNota.size == 1) "nota" else "notas"}",
                color = Cores.TextoSuave, fontSize = 13.sp
            )
        }
    }
}

@Composable
private fun FormularioCritica(
    minha: Critica?,
    notaInicial: Int,
    gostoInicial: Boolean,
    aPublicar: Boolean,
    erro: String?,
    aoPublicar: (Int, Boolean, String) -> Unit,
    aoCancelar: (() -> Unit)?
) {
    var texto by remember(minha?.texto) { mutableStateOf(minha?.texto.orEmpty()) }
    var nota by remember(notaInicial) { mutableStateOf(notaInicial) }       // 0 a 10, editável aqui (0 = sem estrelas)
    var gosto by remember(gostoInicial) { mutableStateOf(gostoInicial) }
    val suave = Cores.TextoSuave
    // ao editar, "Guardar" só fica ativo se mudou alguma coisa
    val mudou = minha == null || nota != minha.nota || gosto != minha.gosto || texto.trim() != minha.texto
    // uma crítica tem de ter algo: estrelas, gosto ou texto
    val vazia = nota == 0 && !gosto && texto.isBlank()

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Cores.Painel)
            .padding(14.dp)
    ) {
        Text(
            if (minha == null) "Publica a tua crítica" else "Editar a tua crítica",
            color = Color.White, fontWeight = FontWeight.Bold
        )
        Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("A tua nota:  ", color = suave, fontSize = 13.sp)
            // estrelas editáveis (metade esquerda = meia estrela; tocar na mesma nota tira-a)
            Estrelas(nota, tamanho = 28.dp, aoEscolher = { nota = if (nota == it) 0 else it })
            Spacer(Modifier.width(12.dp))
            // coração: "gosto"
            IconButton(onClick = { gosto = !gosto }) {
                Icon(
                    if (gosto) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = "Gosto",
                    tint = if (gosto) Cores.Laranja else suave
                )
            }
        }
        if (vazia) {
            Text(
                "Dá estrelas, gosto ou escreve algo para publicar.",
                color = Cores.Laranja, fontSize = 12.sp, modifier = Modifier.padding(bottom = 8.dp)
            )
        }
        OutlinedTextField(
            value = texto,
            onValueChange = { if (it.length <= 500) texto = it },
            placeholder = { Text("Escreve a tua crítica (opcional)") },
            minLines = 2,
            maxLines = 5,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                focusedBorderColor = Cores.Verde, unfocusedBorderColor = Cores.Contorno,
                cursorColor = Cores.Verde,
                focusedPlaceholderColor = suave, unfocusedPlaceholderColor = suave
            )
        )
        erro?.let {
            Text(it, color = Cores.Erro, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
        }
        Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(
                onClick = { aoPublicar(nota, gosto, texto) },
                enabled = !aPublicar && !vazia && mudou,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Cores.Verde, contentColor = Cores.Fundo
                )
            ) {
                if (aPublicar) {
                    CircularProgressIndicator(Modifier.size(18.dp), color = Cores.Fundo, strokeWidth = 2.dp)
                } else {
                    Text(if (minha == null) "Publicar" else "Guardar", fontWeight = FontWeight.Bold)
                }
            }
            if (aoCancelar != null) {
                TextButton(onClick = aoCancelar) { Text("Cancelar", color = suave) }
            }
        }
    }
}

// Uma crítica. Se for a MINHA, mostra o menu de três pontos (Editar / Excluir).
@Composable
private fun CartaoCritica(c: Critica, eMinha: Boolean, aoEditar: () -> Unit, aoApagar: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (eMinha) "${c.nome} (tu)" else c.nome,
                color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f)
            )
            if (c.gosto) {
                Icon(
                    Icons.Filled.Favorite, contentDescription = "Gosto",
                    tint = Cores.Laranja, modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            if (c.nota > 0) Estrelas(c.nota, tamanho = 15.dp)
            if (eMinha) MenuCritica(aoEditar, aoApagar)
        }
        if (c.texto.isNotBlank()) {
            Text(c.texto, color = Color.White, fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp))
        }
        Text(
            formatarData(c.data, "d MMM yyyy") + if (c.editadaEm > 0) " · editada" else "",
            color = Cores.TextoSuave,
            fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp)
        )
        Spacer(Modifier.height(14.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(Cores.PainelClaro))
    }
}

// Os três pontinhos (⋮) com um menu que abre por cima
@Composable
private fun MenuCritica(aoEditar: () -> Unit, aoApagar: () -> Unit) {
    var aberto by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { aberto = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = "Opções", tint = Cores.TextoSuave)
        }
        DropdownMenu(expanded = aberto, onDismissRequest = { aberto = false }) {
            DropdownMenuItem(text = { Text("Editar") }, onClick = { aberto = false; aoEditar() })
            DropdownMenuItem(text = { Text("Excluir") }, onClick = { aberto = false; aoApagar() })
        }
    }
}