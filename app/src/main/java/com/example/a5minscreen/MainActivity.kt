package com.example.a5minscreen

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import com.example.a5minscreen.navigation.Destination
import com.example.a5minscreen.navigation.ROTA_DETALHE
import com.example.a5minscreen.navigation.rotaDetalhe
import com.example.a5minscreen.ui.theme._5minScreenTheme
import com.example.a5minscreen.user_int.ActivityScreen
import com.example.a5minscreen.user_int.Cores
import com.example.a5minscreen.user_int.DetalheScreen
import com.example.a5minscreen.user_int.HomeScreen
import com.example.a5minscreen.user_int.ProfileScreen
import com.example.a5minscreen.user_int.SearchScreen
import com.example.a5minscreen.viewmodel.HomeViewModel
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen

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
    val homeVm: HomeViewModel = viewModel() // um só HomeViewModel para toda a app

    Scaffold(
        bottomBar = {
            BottomNavigationBar(navController, Destination.toList)
        }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            AppNavigation(navController, homeVm)
        }
    }
}

@Composable
fun AppNavigation(navController: NavHostController, homeVm: HomeViewModel) {
    NavHost(
        navController = navController,
        startDestination = Destination.Home.route
    ) {
        composable(Destination.Home.route) {
            HomeScreen(
                vm = homeVm,
                aoAbrirFilme = { id ->
                    navController.navigate(rotaDetalhe(id))
                })
        }

        composable(Destination.Search.route) {
            SearchScreen(aoAbrirFilme = { id -> navController.navigate(rotaDetalhe(id)) })
        }

        composable(Destination.Activity.route) {
            ActivityScreen(aoAbrirFilme = { id -> navController.navigate(rotaDetalhe(id)) })
        }
        composable(Destination.Profile.route) {
            ProfileScreen(aoAbrirFilme = { id -> navController.navigate(rotaDetalhe(id)) })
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
            DetalheScreen(
                filmeId = entrada.arguments?.getInt("filmeId") ?: 0,
                aoVoltar = {
                    navController.popBackStack()
                }
            )
        }
    }
}

@Composable
fun BottomNavigationBar(navController: NavController, appItems: List<Destination>) {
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
                    navController.navigate(item.route) {
                        // volta até à Home e apaga tudo o que estava por cima (detalhe, pesquisa...).
                        // Se tocas na Home, apaga também a própria Home e cria-a de novo ("como nova").
                        popUpTo(Destination.Home.route) {
                            inclusive = item.route == Destination.Home.route
                        }
                    }
                }
            )
        }
    }
}