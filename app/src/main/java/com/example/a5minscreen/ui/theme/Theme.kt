package com.example.a5minscreen.ui.theme
import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.a5minscreen.user_int.Cores
// O tema do Material 3 passa a usar a NOSSA paleta. Assim, tudo o que não tem cor definida à mão
// (janelas de diálogo, menus, botões...) já sai com o aspeto da app, e não com o do telemóvel.
private val Esquema = darkColorScheme(
    primary = Cores.Verde, onPrimary = Cores.Fundo,
    secondary = Cores.Laranja, onSecondary = Cores.Fundo,
    tertiary = Cores.Azul, onTertiary = Cores.Fundo,
    background = Cores.Fundo, onBackground = Cores.TextoClaro,
    surface = Cores.Painel, onSurface = Cores.TextoClaro,
    surfaceVariant = Cores.PainelClaro, onSurfaceVariant = Cores.TextoSuave,
    outline = Cores.Contorno
)
// A app é sempre escura: sem modo claro e sem cores dinâmicas do telemóvel.
@Composable
fun _5minScreenTheme(content: @Composable () -> Unit) {
// Com fundo escuro, os ícones das barras do sistema (hora, bateria...) têm de ser CLAROS.
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect { // corre depois de cada desenho, fora do Compose
            val janela = (view.context as Activity).window
            val controlo = WindowCompat.getInsetsController(janela, view)
            controlo.isAppearanceLightStatusBars = false // barra de estado: ícones claros
            controlo.isAppearanceLightNavigationBars = false // barra de navegação: ícones claros
        }
    }
    MaterialTheme(colorScheme = Esquema, typography = Typography, content = content)
}