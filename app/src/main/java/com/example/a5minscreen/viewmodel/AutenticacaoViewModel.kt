package com.example.a5minscreen.viewmodel

import android.util.Patterns
import androidx.lifecycle.ViewModel
import com.example.a5minscreen.data.mensagemDeErroAuth
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.MutableStateFlow

data class UtilizadorUi(val uid: String, val nome: String, val email: String)
// ViewModel da autenticação: registo, entrar e sair, usando o Firebase Authentication
class AutenticacaoViewModel : ViewModel() {

    // Firebase.auth = o "porteiro" do Firebase
    private val auth = Firebase.auth

    // Quem está com sessão iniciada. O Firebase GUARDA a sessão: auth.currentUser continua preenchido se fechar
    val utilizador = MutableStateFlow(auth.currentUser?.paraUi())
    val aProcessar = MutableStateFlow(false) // true enquanto espera pela resposta do Firebase
    val erro = MutableStateFlow<String?>(null) // mensagem para mostrar (null = sem erro)

    private val ouvinteSessao = FirebaseAuth.AuthStateListener { fa ->
        utilizador.value = fa.currentUser?.paraUi()
    }
    init { auth.addAuthStateListener(ouvinteSessao) }
    override fun onCleared() { auth.removeAuthStateListener(ouvinteSessao) }
    fun entrar(email: String, password: String) {

        // Validamos ANTES de falar com o Firebase (poupa um pedido à internet)
        if (!emailValido(email)) { erro.value = "O email não é válido."; return }
        if (!passwordValida(password)) { erro.value = "A password tem de ter pelo menos 6 caracteres."; return }
        iniciar()

        // addOnCompleteListener: o Firebase chama este bloco quando TERMINAR (sucesso ou falha)
        auth.signInWithEmailAndPassword(email.trim(), password).addOnCompleteListener { tarefa ->
            if (tarefa.isSuccessful) concluir() else falhar(tarefa.exception)
        }
    }

    fun registar(nome: String, email: String, password: String) {
        if (nome.isBlank()) { erro.value = "Escreve o teu nome."; return }
        if (!emailValido(email)) { erro.value = "O email não é válido."; return }
        if (!passwordValida(password)) { erro.value = "A password tem de ter pelo menos 6 caracteres."; return }
        iniciar()
        auth.createUserWithEmailAndPassword(email.trim(), password).addOnCompleteListener { tarefa ->
            if (!tarefa.isSuccessful) {
                falhar(tarefa.exception)
                return@addOnCompleteListener // sai deste bloco (a conta não foi criada)
            }

            // A conta existe, mas ainda não tem NOME. O Firebase guarda o nome no "perfil" do utilizador.
            val pedido = UserProfileChangeRequest.Builder().setDisplayName(nome.trim()).build()
            val utilizadorFirebase = auth.currentUser
            if (utilizadorFirebase == null) {
                concluir()
            } else {
                utilizadorFirebase.updateProfile(pedido).addOnCompleteListener { concluir() }
            }
        }
    }

    fun sair() {
        auth.signOut() // termina a sessão
        utilizador.value = null // o Perfil volta ao ecrã de entrar
    }

    fun limparErro() { erro.value = null }

    //  funções pequenas para não repetir código
    private fun iniciar() { erro.value = null; aProcessar.value = true }
    private fun concluir() {
        utilizador.value = auth.currentUser?.paraUi() // atualiza quem está com sessão
        aProcessar.value = false
    }
    private fun falhar(e: Exception?) {
        erro.value = mensagemDeErroAuth(e) // Erros.kt
        aProcessar.value = false
    }
}

// Converte o FirebaseUser (do Firebase) no UtilizadorUi (da interface)
private fun FirebaseUser.paraUi() = UtilizadorUi(uid, displayName.orEmpty(), email.orEmpty())
fun emailValido(email: String): Boolean =
    Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()
fun passwordValida(password: String): Boolean = password.length >= 6 // o Firebase exige no mínimo 6