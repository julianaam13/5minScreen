package com.example.a5minscreen.navigation

import com.example.a5minscreen.R

sealed class Destino(val route: String, val icon: Int, val title: String) {  // molde de um ecrã: rota, ícone, texto
    object Home     : Destino("home",     R.drawable.baseline_home_24,   "Home")       // aba 1
    object Pesquisa   : Destino("pesquisa",   R.drawable.baseline_search_24, "Pesquisa")   // aba 2
    object Atividade : Destino("atividade", R.drawable.outline_checklist_24,   "Atividade")  // aba 3
    object Perfil  : Destino("perfil",  R.drawable.baseline_person_24, "Perfil")     // aba 4

    companion object {
        val toList = listOf(Home, Pesquisa, Atividade, Perfil)  // lista que a barra percorre para desenhar os botões
    }
}

// rota do ecrã de detalhe (fora da barra inf). {filmeId} é o argumento da rota
const val ROTA_DETALHE = "detalhe/{filmeId}"
fun rotaDetalhe(id: Int) = "detalhe/$id" // rotaDetalhe(155) -> "detalhe/155"

// rota do ecrã de uma pessoa (ator). {pessoaId} é o argumento da rota
const val ROTA_PESSOA = "pessoa/{pessoaId}"
fun rotaPessoa(id: Int) = "pessoa/$id"

// rota do ecrã dos filmes de um género (aberto a partir do Detalhe)
const val ROTA_GENERO = "genero/{generoId}/{nome}"
fun rotaGenero(id: Int, nome: String) = "genero/$id/${android.net.Uri.encode(nome)}"
