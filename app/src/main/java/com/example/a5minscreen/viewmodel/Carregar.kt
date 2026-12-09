package com.example.a5minscreen.viewmodel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.a5minscreen.data.Estado
import com.example.a5minscreen.data.mensagemDeErro
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

// FUNÇÃO PARTILHADA por todos os ViewModels que falam com a internet (antes havia 3 cópias iguais).
// "fun <T> ViewModel.carregarEstado(...)" é uma EXTENSÃO: acrescenta esta função a qualquer ViewModel,
// como se fosse dele. Por isso, lá dentro, já podemos usar o viewModelScope.
// destino = o StateFlow onde guardar o resultado
// pedido = o que fazer (a chamada à internet), escrito entre chavetas na hora de usar
fun <T> ViewModel.carregarEstado(destino: MutableStateFlow<Estado<T>>, pedido: suspend () -> T) {
    destino.value = Estado.Carregando // 1.º: o ecrã mostra a rodinha
    viewModelScope.launch { // 2.º: trabalha em 2.º plano
        val resultado: Estado<T> = try {
            Estado.Ok(pedido()) // correu bem
        } catch (e: CancellationException) {
            throw e // cancelar não é um erro: deixa passar
        } catch (e: Exception) {
            Estado.Erro(mensagemDeErro(e)) // correu mal: guarda a frase (ErrorHandler.kt)
        }
        destino.value = resultado // 3.º: o ecrã atualiza-se sozinho
    }
}