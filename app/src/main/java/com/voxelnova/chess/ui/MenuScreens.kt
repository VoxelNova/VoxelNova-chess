package com.voxelnova.chess.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voxelnova.chess.BuildConfig
import com.voxelnova.chess.R
import com.voxelnova.chess.core.BLACK
import com.voxelnova.chess.core.WHITE
import com.voxelnova.chess.engine.StockfishEngine
import kotlin.math.roundToInt

@Composable
fun MenuScreen(
    canContinue: Boolean,
    lastSettings: GameSettings,
    onContinue: () -> Unit,
    onNewGame: (GameSettings) -> Unit,
    onAbout: () -> Unit,
) {
    var dialogMode by remember { mutableStateOf<Mode?>(null) }
    Column(
        Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("♞︎", fontSize = 96.sp, color = MaterialTheme.colorScheme.primary)
        Text(
            stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(32.dp))
        val bw = Modifier.fillMaxWidth().widthIn(max = 360.dp).height(52.dp)
        if (canContinue) {
            Button(onClick = onContinue, modifier = bw) { Text(stringResource(R.string.continue_game)) }
            Spacer(Modifier.height(12.dp))
        }
        Button(onClick = { dialogMode = Mode.COMPUTER }, modifier = bw) { Text(stringResource(R.string.play_computer)) }
        Spacer(Modifier.height(12.dp))
        Button(onClick = { onNewGame(lastSettings.copy(mode = Mode.FRIEND)) }, modifier = bw) {
            Text(stringResource(R.string.play_friend))
        }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(onClick = onAbout, modifier = bw) { Text(stringResource(R.string.about)) }
    }
    if (dialogMode != null) {
        NewGameDialog(
            initial = lastSettings.copy(mode = Mode.COMPUTER),
            onStart = { dialogMode = null; onNewGame(it) },
            onDismiss = { dialogMode = null },
        )
    }
}

@Composable
fun NewGameDialog(initial: GameSettings, onStart: (GameSettings) -> Unit, onDismiss: () -> Unit) {
    var mode by remember { mutableStateOf(initial.mode) }
    var color by remember { mutableIntStateOf(initial.humanColor) }
    var level by remember { mutableFloatStateOf(initial.level.toFloat()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.new_game)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = mode == Mode.COMPUTER, onClick = { mode = Mode.COMPUTER },
                        label = { Text(stringResource(R.string.vs_computer)) })
                    FilterChip(selected = mode == Mode.FRIEND, onClick = { mode = Mode.FRIEND },
                        label = { Text(stringResource(R.string.vs_friend)) })
                }
                if (mode == Mode.COMPUTER) {
                    Text(stringResource(R.string.play_as), style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = color == WHITE, onClick = { color = WHITE },
                            label = { Text(stringResource(R.string.white)) })
                        FilterChip(selected = color == BLACK, onClick = { color = BLACK },
                            label = { Text(stringResource(R.string.black)) })
                        FilterChip(selected = color == 0, onClick = { color = 0 },
                            label = { Text(stringResource(R.string.random)) })
                    }
                    Text(
                        stringResource(R.string.level_n, level.roundToInt()),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Slider(
                        value = level,
                        onValueChange = { level = it },
                        valueRange = StockfishEngine.Level.MIN.toFloat()..StockfishEngine.Level.MAX.toFloat(),
                        steps = StockfishEngine.Level.MAX - StockfishEngine.Level.MIN - 1,
                    )
                    Text(
                        stringResource(levelDescription(level.roundToInt())),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onStart(GameSettings(mode, color, level.roundToInt())) }) {
                Text(stringResource(R.string.start))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

private fun levelDescription(level: Int): Int = when {
    level <= 2 -> R.string.level_beginner
    level <= 4 -> R.string.level_casual
    level <= 6 -> R.string.level_club
    level <= 8 -> R.string.level_strong
    else -> R.string.level_master
}

@Composable
fun AboutScreen(engineName: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val license = remember {
        try {
            context.assets.open("licenses/COPYING.txt").bufferedReader().use { it.readText() }
        } catch (e: Exception) {
            "GNU General Public License v3.0 — https://www.gnu.org/licenses/gpl-3.0.html"
        }
    }
    Column(Modifier.fillMaxSize().padding(20.dp).verticalScroll(rememberScrollState())) {
        Text(stringResource(R.string.about), style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(12.dp))
        Text("${stringResource(R.string.app_name)} ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.about_engine, engineName))
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.about_license))
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(BuildConfig.SOURCE_URL)))
            }) { Text(stringResource(R.string.source_code)) }
            OutlinedButton(onClick = {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://stockfishchess.org")))
            }) { Text("stockfishchess.org") }
        }
        Spacer(Modifier.height(16.dp))
        Button(onClick = onBack) { Text(stringResource(R.string.back)) }
        Spacer(Modifier.height(16.dp))
        Text(license, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
    }
}
