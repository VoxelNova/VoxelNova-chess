package com.voxelnova.chess

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.voxelnova.chess.ui.AboutScreen
import com.voxelnova.chess.ui.GameScreen
import com.voxelnova.chess.ui.GameViewModel
import com.voxelnova.chess.ui.MenuScreen

class MainActivity : ComponentActivity() {
    private val vm: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ChessTheme {
                ChessApp(vm)
            }
        }
    }
}

private enum class Screen { MENU, GAME, ABOUT }

@Composable
private fun ChessApp(vm: GameViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    var screen by rememberSaveable { mutableStateOf(Screen.MENU) }

    BackHandler(enabled = screen != Screen.MENU) { screen = Screen.MENU }

    Scaffold(Modifier.fillMaxSize()) { padding ->
        val m = Modifier.padding(padding)
        when (screen) {
            Screen.MENU -> androidx.compose.foundation.layout.Box(m) {
                MenuScreen(
                    canContinue = vm.canContinue,
                    lastSettings = vm.lastSettings,
                    onContinue = { vm.resume(); screen = Screen.GAME },
                    onNewGame = { vm.newGame(it); screen = Screen.GAME },
                    onAbout = { screen = Screen.ABOUT },
                )
            }
            Screen.GAME -> androidx.compose.foundation.layout.Box(m) {
                GameScreen(vm, state, onMenu = { screen = Screen.MENU })
            }
            Screen.ABOUT -> androidx.compose.foundation.layout.Box(m) {
                AboutScreen(vm.engineName, onBack = { screen = Screen.MENU })
            }
        }
    }
}

@Composable
fun ChessTheme(content: @Composable () -> Unit) {
    val brown = Color(0xFF8B5A2B)
    val scheme = if (isSystemInDarkTheme()) {
        darkColorScheme(primary = Color(0xFFE0B07A), secondary = Color(0xFFC8A27A))
    } else {
        lightColorScheme(primary = brown, secondary = Color(0xFF6D4C41))
    }
    MaterialTheme(colorScheme = scheme, content = content)
}
