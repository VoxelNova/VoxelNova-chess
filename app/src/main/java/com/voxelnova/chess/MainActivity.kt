package com.voxelnova.chess

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.voxelnova.chess.ui.AboutScreen
import com.voxelnova.chess.ui.GameScreen
import com.voxelnova.chess.ui.GameViewModel
import com.voxelnova.chess.ui.Mode
import com.voxelnova.chess.ui.MenuScreen
import com.voxelnova.chess.ui.NewGameScreen
import com.voxelnova.chess.ui.SettingsScreen
import com.voxelnova.chess.ui.theme.ChessTheme
import com.voxelnova.chess.ui.theme.isAppDark

class MainActivity : ComponentActivity() {
    private val vm: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings by vm.store.settings.collectAsStateWithLifecycle()
            ChessTheme(settings.appTheme) {
                val dark = isAppDark(settings.appTheme)
                val bg = MaterialTheme.colorScheme.background.toArgb()
                LaunchedEffect(dark) {
                    val style = if (dark) SystemBarStyle.dark(bg) else SystemBarStyle.light(bg, bg)
                    enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                }
                ChessApp(vm)
            }
        }
    }
}

private enum class Screen { MENU, NEW_GAME, GAME, SETTINGS, ABOUT }

@Composable
private fun ChessApp(vm: GameViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val settings by vm.store.settings.collectAsStateWithLifecycle()
    val stats by vm.store.stats.collectAsStateWithLifecycle()

    // Tiny back stack: list of screen names
    var stack by rememberSaveable { mutableStateOf(listOf(Screen.MENU.name)) }
    val screen = Screen.valueOf(stack.last())
    fun push(s: Screen) { stack = stack + s.name }
    fun pop() { if (stack.size > 1) stack = stack.dropLast(1) }
    fun startGame() { stack = listOf(Screen.MENU.name, Screen.GAME.name) }
    fun home() { stack = listOf(Screen.MENU.name) }

    BackHandler(enabled = stack.size > 1) { pop() }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        AnimatedContent(
            targetState = screen,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "screen",
        ) { s ->
            Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                when (s) {
                    Screen.MENU -> {
                        val continueInfo = if (vm.canContinue) {
                            val moveNo = (state.sanMoves.size + 1) / 2 + 1
                            if (state.settings.mode == Mode.COMPUTER)
                                stringResource(R.string.continue_info_computer, moveNo, state.settings.level)
                            else stringResource(R.string.continue_info_friend, moveNo)
                        } else null
                        MenuScreen(
                            settings = settings,
                            stats = stats,
                            continueInfo = continueInfo,
                            onContinue = { vm.resume(); startGame() },
                            onPlayComputer = { push(Screen.NEW_GAME) },
                            onPlayFriend = { vm.newGame(vm.lastSettings.copy(mode = Mode.FRIEND)); startGame() },
                            onSettings = { push(Screen.SETTINGS) },
                            onAbout = { push(Screen.ABOUT) },
                        )
                    }
                    Screen.NEW_GAME -> NewGameScreen(
                        initial = vm.lastSettings,
                        onStart = { vm.newGame(it); startGame() },
                        onBack = { pop() },
                    )
                    Screen.GAME -> GameScreen(
                        vm = vm,
                        state = state,
                        settings = settings,
                        onBack = { home() },
                        onNewGame = {
                            if (state.settings.mode == Mode.COMPUTER) push(Screen.NEW_GAME)
                            else vm.newGame(state.settings)
                        },
                        onSettings = { push(Screen.SETTINGS) },
                    )
                    Screen.SETTINGS -> SettingsScreen(
                        settings = settings,
                        onChange = { vm.store.update(it) },
                        onResetStats = { vm.store.resetStats() },
                        onBack = { pop() },
                    )
                    Screen.ABOUT -> AboutScreen(vm.engineName, onBack = { pop() })
                }
            }
        }
    }
}
