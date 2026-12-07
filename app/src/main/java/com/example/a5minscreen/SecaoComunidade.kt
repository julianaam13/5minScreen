package com.example.a5minscreen
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
// SECÇÃO "COMUNIDADE" do Detalhe: média das notas, formulário para publicar e críticas dos outros.
@Composable
fun SecaoComunidade(d: FilmeDetalheApi, biblioteca: BibliotecaViewModel) {
    val criticasVm: CriticasViewModel = viewModel()
    val auth: AuthViewModel = viewModel()
    val utilizador by auth.utilizador.collectAsState()
    val estado by criticasVm.criticas.collectAsState()
    val aPublicar by criticasVm.aPublicar.collectAsState()
    val erro by criticasVm.erro.collectAsState()
// As estrelas que o utilizador deu (guardadas no Room) são a nota que vai ser publicada
    val fluxoVisto = remember(d.id) { biblioteca.visto(d.id) }
    val visto by fluxoVisto.collectAsState(initial = null)
    val minhaNota = visto?.nota ?: 0
    val conta = utilizador // cópia local (permite smart cast)
    LaunchedEffect(d.id) { criticasVm.ouvir(d.id) } // liga o ouvinte ao entrar no Detalhe
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 20.dp)) {
        Text(
            "COMUNIDADE", color = Color(0xFF99AABB), fontSize = 12.sp,
            fontWeight = FontWeight.Bold, letterSpacing = 1.sp
        )
        MostrarEstado(estado, { criticasVm.ouvir(d.id) }) { lista ->
            val minha = lista.firstOrNull { it.uid == conta?.uid } // a minha crítica (se já publiquei)
            ResumoNotas(lista)
            if (conta == null) {
                Text(
                    "Entra no separador Perfil para publicar a tua crítica.",
                    color = Color(0xFF99AABB), fontSize = 13.sp
                )
            } else {
                FormularioCritica(
                    minha = minha, minhaNota = minhaNota, aPublicar = aPublicar, erro = erro,
                    aoPublicar = { texto -> criticasVm.publicar(d.id, minhaNota, texto) },
                    aoApagar = { criticasVm.apagar(d.id) }
                )
            }
// Só as 30 mais recentes (esta secção está dentro de um ecrã com scroll, não pode ser uma Lazy)
            lista.take(30).forEach { c -> CartaoCritica(c, eMinha = c.uid == conta?.uid) }
        }
    }
}
// Média das notas da comunidade
@Composable
private fun ResumoNotas(lista: List<Critica>) {
    Row(Modifier.padding(top = 10.dp, bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        if (lista.isEmpty()) {
            Text("Ainda sem notas. Sê o primeiro!", color = Color(0xFF99AABB), fontSize = 14.sp)
        } else {
            val media = lista.map { it.nota }.average() // soma das notas a dividir pelo número de notas
            Icon(
                Icons.Filled.Star, contentDescription = null,
                tint = Color(0xFFFFD166), modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text("%.1f".format(media), color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(
                " (${lista.size} ${if (lista.size == 1) "nota" else "notas"})",
                color = Color(0xFF99AABB), fontSize = 13.sp
            )
        }
    }
}
// Caixa para escrever e publicar. Só aparece com sessão iniciada.
@Composable
private fun FormularioCritica(
    minha: Critica?,
    minhaNota: Int,
    aPublicar: Boolean,
    erro: String?,
    aoPublicar: (String) -> Unit,
    aoApagar: () -> Unit
) {
// remember(minha?.texto): se a crítica publicada mudar, o campo volta a preencher-se com ela
    var texto by remember(minha?.texto) { mutableStateOf(minha?.texto.orEmpty()) }
    val suave = Color(0xFF99AABB)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF1F252C))
            .padding(14.dp)
    ) {
        Text(
            if (minha == null) "Publica a tua crítica" else "A tua crítica",
            color = Color.White, fontWeight = FontWeight.Bold
        )
        Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("A tua nota: ", color = suave, fontSize = 13.sp)
            Estrelas(minhaNota, tamanho = 18.dp)
        }
        if (minhaNota == 0) {
            Text(
                "Dá estrelas ao filme (no painel acima) para poderes publicar.",
                color = Color(0xFFFF8000), fontSize = 12.sp, modifier = Modifier.padding(bottom = 8.dp)
            )
        }
        OutlinedTextField(
            value = texto,
            onValueChange = { if (it.length <= 500) texto = it }, // máx. 500 caracteres (as regras exigem)
            placeholder = { Text("Escreve a tua crítica (opcional)") },
            minLines = 2,
            maxLines = 5,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                focusedBorderColor = Color(0xFF00E054), unfocusedBorderColor = Color(0xFF3F4A57),
                cursorColor = Color(0xFF00E054),
                focusedPlaceholderColor = suave, unfocusedPlaceholderColor = suave
            )
        )
        erro?.let {
            Text(it, color = Color(0xFFFF6B6B), fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
        }
        Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(
                onClick = { aoPublicar(texto) },
                enabled = !aPublicar && minhaNota in 1..5, // sem estrelas não se publica
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF00E054), contentColor = BackgroundColor
                )
            ) {
                if (aPublicar) {
                    CircularProgressIndicator(Modifier.size(18.dp), color = BackgroundColor, strokeWidth = 2.dp)
                } else {
                    Text(if (minha == null) "Publicar" else "Atualizar", fontWeight = FontWeight.Bold)
                }
            }
            if (minha != null) {
                TextButton(onClick = aoApagar) { Text("Apagar", color = Color(0xFFFF8000)) }
            }
        }
    }
}
// Uma crítica de um utilizador (nome, estrelas, texto e data)
@Composable
private fun CartaoCritica(c: Critica, eMinha: Boolean) {
    Column(Modifier.fillMaxWidth().padding(top = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (eMinha) "${c.nome} (tu)" else c.nome,
                color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f)
            )
            Estrelas(c.nota, tamanho = 15.dp)
        }
        if (c.texto.isNotBlank()) {
            Text(c.texto, color = Color.White, fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp))
        }
        Text(
            formatarData(c.data, "d MMM yyyy"), color = Color(0xFF99AABB),
            fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp)
        )
        Spacer(Modifier.height(14.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF2C3440)))
    }
}