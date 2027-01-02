package com.example.a5minscreen.viewmodel
import androidx.lifecycle.ViewModel
import com.example.a5minscreen.data.Estado
import com.example.a5minscreen.data.mensagemDeErroBD
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.IgnoreExtraProperties
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.flow.MutableStateFlow
// Uma crítica PÚBLICA. Todos os campos têm valor por defeito: o Firebase precisa de criar o
// objeto "vazio" e depois preenchê-lo (igual à classe Pessoa do material do stor).
// @IgnoreExtraProperties: se na base de dados houver campos a mais, o Firebase ignora-os.
@IgnoreExtraProperties
data class Critica(
    val uid: String = "", // quem escreveu (o id da conta do Firebase Authentication)
    val nome: String = "", // nome mostrado (copiado do perfil na altura de publicar)
    val nota: Int = 0, // 0 = sem estrelas; 1 a 10 (cada ponto = meia estrela)
    val gosto: Boolean = false, // deu "gosto" (coração) ao filme
    val texto: String = "", // a crítica (pode ser vazia)
    val data: Long = 0L, // quando foi publicada (milissegundos). Não muda quando editas.
    val editadaEm: Long = 0L // 0 = nunca editada; senão, quando foi editada pela última vez
)
// ViewModel das críticas: LÊ as críticas de um filme em tempo real e PUBLICA / APAGA a do utilizador.
class CriticasViewModel : ViewModel() {
    private val db = FirebaseDatabase.getInstance() // a ligação à Realtime Database
    val criticas = MutableStateFlow<Estado<List<Critica>>>(Estado.Carregando)
    val aPublicar = MutableStateFlow(false) // true enquanto espera pela confirmação
    val erro = MutableStateFlow<String?>(null) // mensagem de erro (null = sem erro)
    // Guardamos a referência e o ouvinte para os podermos REMOVER mais tarde
    private var referenciaAtual: DatabaseReference? = null
    private var ouvinteAtual: ValueEventListener? = null
    // Começa a "ouvir" as críticas de um filme. Fica ligado: sempre que alguém publica,
// apaga ou altera uma crítica, o onDataChange corre outra vez, em todos os telemóveis.
    fun ouvir(filmeId: Int) {
        parar() // pára de ouvir o filme anterior (se houver)
        criticas.value = Estado.Carregando
        val ref = db.getReference("criticas/$filmeId") // o caminho na árvore JSON
        val ouvinte = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
// snapshot.children = um filho por utilizador (a chave é o uid)
                val lista = snapshot.children
                    .mapNotNull { filho -> filho.getValue(Critica::class.java) } // JSON -> Critica
                    .sortedByDescending { it.data } // mais recentes primeiro
                criticas.value = Estado.Ok(lista)
            }
            override fun onCancelled(error: DatabaseError) {
                criticas.value = Estado.Erro(mensagemDeErroBD(error)) // Erros.kt
            }
        }
        ref.addValueEventListener(ouvinte)
        referenciaAtual = ref
        ouvinteAtual = ouvinte
    }

    // Publica (ou atualiza) a crítica do utilizador com sessão iniciada.
    // "original" = a crítica que já existe (se for uma edição): mantém a data e marca como editada.
    fun publicar(filmeId: Int, nota: Int, gosto: Boolean, texto: String, original: Critica? = null) {
        val utilizador = FirebaseAuth.getInstance().currentUser
        if (utilizador == null) { erro.value = "Entra na tua conta para publicar."; return }
        if (nota !in 0..10) { erro.value = "Nota inválida."; return }
        // uma crítica tem de ter ALGO: estrelas, gosto ou texto (qualquer um chega)
        if (nota == 0 && !gosto && texto.isBlank()) {
            erro.value = "Dá estrelas, gosto ou escreve algo para publicar."; return
        }
        val nome = utilizador.displayName.orEmpty().ifBlank { "Anónimo" }
        val agora = System.currentTimeMillis()
        val critica = Critica(
            uid = utilizador.uid, nome = nome, nota = nota, gosto = gosto, texto = texto.trim(),
            data = original?.data?.takeIf { it > 0 } ?: agora,   // editar não volta a pôr a crítica como "nova"
            editadaEm = if (original != null) agora else 0L
        )
        erro.value = null
        aPublicar.value = true
// O caminho termina no uid: cada utilizador só tem UMA crítica por filme (publicar de novo atualiza)
        db.getReference("criticas/$filmeId/${utilizador.uid}")
            .setValue(critica, DatabaseReference.CompletionListener { erroBD, _ ->
                aPublicar.value = false
                if (erroBD != null) erro.value = mensagemDeErroBD(erroBD)
            })
    }

    // Apaga a crítica do utilizador neste filme
    fun apagar(filmeId: Int) {
        val utilizador = FirebaseAuth.getInstance().currentUser ?: return
        db.getReference("criticas/$filmeId/${utilizador.uid}")
            .removeValue(DatabaseReference.CompletionListener { erroBD, _ ->
                if (erroBD != null) erro.value = mensagemDeErroBD(erroBD)
            })
    }
    fun limparErro() { erro.value = null }
    // Remove o ouvinte (como o removeEventListener no onStop do material do stor).
// Sem isto, o ouvinte continuava vivo e a gastar rede depois de sair do ecrã.
    private fun parar() {
        val ouvinte = ouvinteAtual
        if (ouvinte != null) referenciaAtual?.removeEventListener(ouvinte)
        ouvinteAtual = null
        referenciaAtual = null
    }
    // O ViewModel vai ser destruído (o ecrã saiu de vez): pára de ouvir
    override fun onCleared() { parar() }
}