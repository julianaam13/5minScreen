package com.example.a5minscreen

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.BottomNavigation
import androidx.compose.material.BottomNavigationItem
import androidx.compose.material.Icon
import androidx.compose.material.Scaffold
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.a5minscreen.data.TmdbApi
import com.example.a5minscreen.navigation.Destino
import com.example.a5minscreen.navigation.ROTA_DETALHE
import com.example.a5minscreen.navigation.ROTA_GENERO
import com.example.a5minscreen.navigation.rotaGenero
import com.example.a5minscreen.navigation.ROTA_PESSOA
import com.example.a5minscreen.navigation.rotaPessoa
import com.example.a5minscreen.navigation.rotaDetalhe
import com.example.a5minscreen.ui.theme._5minScreenTheme
import com.example.a5minscreen.user_int.EcraAtividade
import com.example.a5minscreen.user_int.Cores
import com.example.a5minscreen.user_int.EcraDetalhe
import com.example.a5minscreen.user_int.EcraHome
import com.example.a5minscreen.user_int.EcraPerfil
import com.example.a5minscreen.user_int.EcraArtista
import com.example.a5minscreen.user_int.EcraGenero
import com.example.a5minscreen.user_int.EcraPesquisa
import com.example.a5minscreen.viewmodel.HomeViewModel
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.a5minscreen.viewmodel.AutenticacaoViewModel
import com.example.a5minscreen.viewmodel.BibliotecaViewModel
import com.example.a5minscreen.viewmodel.PesquisaViewModel

class MainActivity : ComponentActivity() {                   // a Activity: ponto de entrada da app
    override fun onCreate(savedInstanceState: Bundle?) {     // corre quando a app abre
        installSplashScreen()
        super.onCreate(savedInstanceState)                   // obrigatório: deixa o Android fazer a sua parte
        TmdbApi.iniciar(applicationContext)
        setContent {                                         // "aqui dentro está o interface em Compose"
            _5minScreenTheme {                               // o tema gerado pelo projeto (Theme.kt)
                MainProgram()                                // o nosso ecrã principal
            }
        }
    }
}

@Composable
fun MainProgram() {
    val navController = rememberNavController()
    // criados UMA vez: mudar de aba deixa de os recriar
    val homeVm: HomeViewModel = viewModel()
    val pesquisaVm: PesquisaViewModel = viewModel()
    val bibliotecaVm: BibliotecaViewModel = viewModel()
    val autVm: AutenticacaoViewModel = viewModel()

    Scaffold(
        backgroundColor = Cores.Fundo,
        bottomBar = {
            BarraNavegacao(navController, Destino.toList, aoTrocarAba = bibliotecaVm::reporFiltros)
        }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            NavegacaoApp(navController, homeVm, pesquisaVm, bibliotecaVm, autVm)
        }
    }
}

@Composable
fun NavegacaoApp(
    navController: NavHostController,
    homeVm: HomeViewModel,
    pesquisaVm: PesquisaViewModel,
    bibliotecaVm: BibliotecaViewModel,
    autVm: AutenticacaoViewModel
) {
    NavHost(
        navController = navController,
        startDestination = Destino.Home.route,
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None }
    ) {
        composable(Destino.Home.route) {
            EcraHome(
                vm = homeVm,
                aoAbrirFilme = { id ->
                    navController.navigate(rotaDetalhe(id))
                })
        }

        composable(Destino.Pesquisa.route) {
            EcraPesquisa(vm = pesquisaVm, aoAbrirFilme = { id -> navController.navigate(rotaDetalhe(id)) })
        }

        composable(Destino.Atividade.route) {
            EcraAtividade(biblioteca = bibliotecaVm, aoAbrirFilme = { id -> navController.navigate(rotaDetalhe(id)) })
        }
        composable(Destino.Perfil.route) {
            EcraPerfil(biblioteca = bibliotecaVm, auth = autVm, aoAbrirFilme = { id -> navController.navigate(rotaDetalhe(id)) })
        }

        // Ecrã de detalhe
        composable(
            route = ROTA_DETALHE,
            arguments = listOf(
                navArgument("filmeId") {
                    type = NavType.IntType
                }
            )
        ) { entrada ->
            EcraDetalhe(
                filmeId = entrada.arguments?.getInt("filmeId") ?: 0,
                biblioteca = bibliotecaVm,
                aoVoltar = {
                    navController.popBackStack()
                },
                aoAbrirPessoa = { id -> navController.navigate(rotaPessoa(id)) },
                // ecrã próprio de género, por cima do Detalhe: "voltar" regressa ao filme
                aoAbrirGenero = { id, nome -> navController.navigate(rotaGenero(id, nome)) }
            )
        }

        // Ecrã dos filmes de um género (vem do Detalhe)
        composable(
            route = ROTA_GENERO,
            arguments = listOf(
                navArgument("generoId") { type = NavType.IntType },
                navArgument("nome") { type = NavType.StringType }
            )
        ) { entrada ->
            EcraGenero(
                generoId = entrada.arguments?.getInt("generoId") ?: 0,
                // Uri.decode é inofensivo se o nome já vier descodificado
                nome = android.net.Uri.decode(entrada.arguments?.getString("nome") ?: ""),
                aoAbrirFilme = { id -> navController.navigate(rotaDetalhe(id)) },
                aoVoltar = { navController.popBackStack() }
            )
        }

        // Ecrã de uma pessoa (ator)
        composable(
            route = ROTA_PESSOA,
            arguments = listOf(navArgument("pessoaId") { type = NavType.IntType })
        ) { entrada ->
            EcraArtista(
                pessoaId = entrada.arguments?.getInt("pessoaId") ?: 0,
                aoVoltar = { navController.popBackStack() },
                aoAbrirFilme = { id -> navController.navigate(rotaDetalhe(id)) }
            )
        }
    }
}

@Composable
fun BarraNavegacao(
    navController: NavController,
    appItems: List<Destino>,
    aoTrocarAba: () -> Unit = {}
) {
    BottomNavigation(backgroundColor = Cores.Fundo, contentColor = Color.White) {
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute =
            backStackEntry?.destination?.route              // rota ativa (pode ser null)

        appItems.forEach { item ->                                          // repete para cada aba
            val selected =
                currentRoute == item.route                       // esta aba está ativa?
            val tint =
                if (selected) Color.White else Color.White.copy(0.4f) // ativa = branco; inativa = blur

            BottomNavigationItem(
                icon = {
                    Icon(
                        painterResource(item.icon),
                        item.title,
                        tint = tint
                    ) },  // ícone (item.title = descrição para leitores de ecrã)
                label = {
                    Text(
                        item.title,
                        fontSize = 12.sp,
                        color = tint
                    ) },          // texto por baixo do ícone
                selected = selected,
                onClick = {
                    if (!selected) {                       // tocar na aba em que já estás não faz nada
                        aoTrocarAba()                      // trocar de aba repõe os filtros do diário
                        navController.navigate(item.route) {
                            // volta até à Home e apaga tudo o que estava por cima (detalhe, pesquisa...).
                            popUpTo(Destino.Home.route) {
                                inclusive = item.route == Destino.Home.route
                            }
                        }
                    }
                }
            )
        }
    }
}