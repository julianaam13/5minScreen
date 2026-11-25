package com.example.a5minscreen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
// ECRÃ DE ENTRAR / CRIAR CONTA. Aparece dentro do separador Perfil quando não há sessão.
@Composable
fun EcraAutenticacao(auth: AuthViewModel) {
// registo = false -> "Entrar"; registo = true -> "Criar conta" (o mesmo ecrã serve para os dois)
    var registo by rememberSaveable { mutableStateOf(false) }
    var nome by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
// remember (e não rememberSaveable): assim a password não fica guardada
    var password by remember { mutableStateOf("") }
    val aProcessar by auth.aProcessar.collectAsState()
    val erro by auth.erro.collectAsState()
    Column(
        Modifier
            .fillMaxSize()
            .background(BackgroundColor)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState()) // com o teclado aberto o ecrã não cabe: scroll
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.size(72.dp).clip(CircleShape).background(Color(0xFF00E054)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.Person, contentDescription = null,
                tint = BackgroundColor, modifier = Modifier.size(42.dp)
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            if (registo) "Cria a tua conta" else "Entra no 5minScreen",
            color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold
        )
        Text(
            "Com conta podes publicar notas e críticas visíveis a todos.",
            color = SecondaryText, fontSize = 13.sp, textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp, bottom = 20.dp)
        )
        if (registo) { // o nome só é pedido no registo
            CampoTexto(nome, { nome = it }, "Nome", KeyboardType.Text, ImeAction.Next)
        }
        CampoTexto(email, { email = it }, "Email", KeyboardType.Email, ImeAction.Next)
        CampoTexto(password, { password = it }, "Password", KeyboardType.Password, ImeAction.Done, true)

        // erro?.let { ... } só corre se erro NÃO for null
        erro?.let {
            Text(
                it, color = Color(0xFFFF6B6B), fontSize = 13.sp, textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = {
                if (registo) auth.registar(nome, email, password) else auth.entrar(email, password)
            },
            enabled = !aProcessar, // desativado enquanto espera (evita cliques repetidos)
            modifier = Modifier.fillMaxWidth().height(50.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF00E054), contentColor = BackgroundColor
            )
        ) {
            if (aProcessar) {
                CircularProgressIndicator(Modifier.size(22.dp), color = BackgroundColor, strokeWidth = 2.dp)
            } else {
                Text(if (registo) "Criar conta" else "Entrar", fontWeight = FontWeight.Bold)
            }
        }
        TextButton(onClick = { registo = !registo; auth.limparErro() }) {
            Text(
                if (registo) "Já tens conta? Entrar" else "Ainda não tens conta? Criar conta",
                color = Color(0xFF40BCF4)
            )
        }
    }
}
// Uma caixa de texto com o estilo escuro da app. O último parâmetro esconde o texto (password).
@Composable
private fun CampoTexto(
    valor: String,
    aoMudar: (String) -> Unit,
    etiqueta: String,
    teclado: KeyboardType,
    acao: ImeAction,
    escondido: Boolean = false
) {
    val suave = Color(0xFF99AABB)
    OutlinedTextField(
        value = valor,
        onValueChange = aoMudar,
        label = { Text(etiqueta) },
        singleLine = true,
        visualTransformation = if (escondido) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions.Default.copy(keyboardType = teclado, imeAction = acao),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White, unfocusedTextColor = Color.White,
            focusedBorderColor = Color(0xFF00E054), unfocusedBorderColor = Color(0xFF3F4A57),
            focusedLabelColor = Color(0xFF00E054), unfocusedLabelColor = suave,
            cursorColor = Color(0xFF00E054)
        )
    )
}