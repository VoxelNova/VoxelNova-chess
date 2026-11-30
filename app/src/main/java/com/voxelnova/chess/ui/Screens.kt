package com.voxelnova.chess.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voxelnova.chess.BuildConfig
import com.voxelnova.chess.R
import com.voxelnova.chess.core.BLACK
import com.voxelnova.chess.core.Piece
import com.voxelnova.chess.core.WHITE
import com.voxelnova.chess.data.AppSettings
import com.voxelnova.chess.data.AppTheme
import com.voxelnova.chess.data.BoardTheme
import com.voxelnova.chess.data.Stats
import com.voxelnova.chess.engine.StockfishEngine
import com.voxelnova.chess.ui.theme.isAppDark
import com.voxelnova.chess.ui.theme.menuBackground
import com.voxelnova.chess.ui.theme.palette
import kotlin.math.roundToInt

// ---------------------------------------------------------------- Menu

@Composable
fun MenuScreen(
    settings: AppSettings,
    stats: Stats,
    continueInfo: String?,
    onContinue: () -> Unit,
    onPlayComputer: () -> Unit,
    onPlayFriend: () -> Unit,
    onSettings: () -> Unit,
    onAbout: () -> Unit,
) {
    val dark = isAppDark(settings.appTheme)
    Box(Modifier.fillMaxSize().background(menuBackground(dark))) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                IconButton(onClick = onSettings) { Icon(painterResource(R.drawable.ic_settings), stringResource(R.string.settings)) }
            }
            HeroBoard(settings.boardTheme, Modifier.widthIn(max = 260.dp).fillMaxWidth())
            Spacer(Modifier.height(20.dp))
            Text(stringResource(R.string.app_title), style = MaterialTheme.typography.displaySmall, textAlign = TextAlign.Center)
            Text(
                stringResource(R.string.app_tagline),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(28.dp))
            Column(Modifier.widthIn(max = 420.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (continueInfo != null) {
                    MenuCard(R.drawable.ic_play_arrow, stringResource(R.string.continue_game), continueInfo, primary = true, onClick = onContinue)
                }
                MenuCard(R.drawable.ic_smart_toy, stringResource(R.string.play_computer), stringResource(R.string.play_computer_sub),
                    primary = continueInfo == null, onClick = onPlayComputer)
                MenuCard(R.drawable.ic_people, stringResource(R.string.play_friend), stringResource(R.string.play_friend_sub), onClick = onPlayFriend)
                StatsCard(stats)
                TextButton(onClick = onAbout, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Icon(painterResource(R.drawable.ic_info), null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.about))
                }
            }
        }
    }
}

@Composable
private fun MenuCard(icon: Int, title: String, subtitle: String, primary: Boolean = false, onClick: () -> Unit) {
    val container = if (primary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh
    val content = if (primary) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = container,
        contentColor = content,
        shadowElevation = if (primary) 6.dp else 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(content.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) { Icon(painterResource(icon), null, Modifier.size(26.dp)) }
            Spacer(Modifier.width(14.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = content.copy(alpha = 0.75f))
            }
        }
    }
}

@Composable
private fun StatsCard(stats: Stats) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_bar_chart), null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.stats_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                StatItem(stats.wins.toString(), stringResource(R.string.stats_wins), Color(0xFF4CAF50))
                StatItem(stats.draws.toString(), stringResource(R.string.stats_draws), MaterialTheme.colorScheme.onSurfaceVariant)
                StatItem(stats.losses.toString(), stringResource(R.string.stats_losses), Color(0xFFE57373))
                StatItem(if (stats.bestLevelBeaten > 0) stats.bestLevelBeaten.toString() else "—",
                    stringResource(R.string.stats_best_level), MaterialTheme.colorScheme.tertiary)
            }
        }
    }
}

@Composable
private fun StatItem(value: String, label: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineSmall, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Decorative mini board with a famous position for the menu. */
@Composable
private fun HeroBoard(theme: BoardTheme, modifier: Modifier) {
    val pal = theme.palette()
    val bitmaps = rememberPieceBitmaps()
    // Italian game after 1.e4 e5 2.Nf3 Nc6 3.Bc4 Bc5
    val pos = remember { com.voxelnova.chess.core.Position.fromFen("r1bqk1nr/pppp1ppp/2n5/2b1p3/2B1P3/5N2/PPPP1PPP/RNBQK2R w KQkq - 4 4") }
    Box(
        modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(16.dp))
            .border(BorderStroke(3.dp, pal.dark.copy(alpha = 0.6f)), RoundedCornerShape(16.dp)),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val c = size.width / 8f
            for (sq in 0 until 64) {
                val f = sq % 8; val r = sq / 8
                val tl = Offset(f * c, (7 - r) * c)
                drawRect(if ((f + r) % 2 == 1) pal.light else pal.dark, tl, Size(c, c))
                val p = pos[sq]
                val img = if (p != 0) bitmaps[p + 6] else null
                if (img != null) drawImage(
                    img, srcOffset = androidx.compose.ui.unit.IntOffset.Zero,
                    srcSize = androidx.compose.ui.unit.IntSize(img.width, img.height),
                    dstOffset = androidx.compose.ui.unit.IntOffset(tl.x.toInt(), tl.y.toInt()),
                    dstSize = androidx.compose.ui.unit.IntSize(c.toInt(), c.toInt()),
                    filterQuality = androidx.compose.ui.graphics.FilterQuality.High,
                )
            }
        }
    }
}

// ---------------------------------------------------------------- New game

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewGameScreen(initial: GameSettings, onStart: (GameSettings) -> Unit, onBack: () -> Unit) {
    var color by remember { mutableIntStateOf(initial.humanColor) }
    var level by remember { mutableFloatStateOf(initial.level.toFloat()) }
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.play_computer)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.back)) } },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent),
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 480.dp).fillMaxWidth()) {
                SectionTitle(stringResource(R.string.play_as))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ColorTile(WHITE, stringResource(R.string.white), color == WHITE, Modifier.weight(1f)) { color = WHITE }
                    ColorTile(0, stringResource(R.string.random), color == 0, Modifier.weight(1f)) { color = 0 }
                    ColorTile(BLACK, stringResource(R.string.black), color == BLACK, Modifier.weight(1f)) { color = BLACK }
                }
                Spacer(Modifier.height(28.dp))
                SectionTitle(stringResource(R.string.difficulty))
                val lv = level.roundToInt()
                Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.size(52.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(lv.toString(), color = MaterialTheme.colorScheme.onPrimary,
                                    style = MaterialTheme.typography.headlineSmall)
                            }
                            Spacer(Modifier.width(14.dp))
                            Column {
                                Text(stringResource(levelName(lv)), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(stringResource(levelDescription(lv)), style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Slider(
                            value = level,
                            onValueChange = { level = it },
                            valueRange = StockfishEngine.Level.MIN.toFloat()..StockfishEngine.Level.MAX.toFloat(),
                            steps = StockfishEngine.Level.MAX - StockfishEngine.Level.MIN - 1,
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(stringResource(R.string.level_name_beginner), style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(stringResource(R.string.level_name_master), style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Spacer(Modifier.height(32.dp))
                Button(
                    onClick = { onStart(GameSettings(Mode.COMPUTER, color, level.roundToInt())) },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Icon(painterResource(R.drawable.ic_play_arrow), null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.start), style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 10.dp, start = 4.dp))
}

@Composable
private fun ColorTile(color: Int, label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(2.dp, if (selected) MaterialTheme.colorScheme.primary else Color.Transparent),
        modifier = modifier,
    ) {
        Column(Modifier.padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (color == 0) Row {
                PieceImage(Piece.KING, 30.dp); PieceImage(-Piece.KING, 30.dp)
            } else PieceImage(Piece.KING * color, 48.dp)
            Spacer(Modifier.height(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

private fun levelDescription(level: Int): Int = when {
    level <= 2 -> R.string.level_beginner
    level <= 4 -> R.string.level_casual
    level <= 6 -> R.string.level_club
    level <= 8 -> R.string.level_strong
    else -> R.string.level_master
}

// ---------------------------------------------------------------- Settings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    onChange: ((AppSettings) -> AppSettings) -> Unit,
    onResetStats: () -> Unit,
    onBack: () -> Unit,
) {
    var confirmReset by remember { mutableStateOf(false) }
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.settings)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.back)) } },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent),
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 560.dp).fillMaxWidth()) {
                SectionTitle(stringResource(R.string.board_theme))
                val themes = BoardTheme.entries
                for (rowThemes in themes.chunked(3)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (t in rowThemes) {
                            ThemeTile(t, t == settings.boardTheme, Modifier.weight(1f)) { onChange { s -> s.copy(boardTheme = t) } }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
                Spacer(Modifier.height(12.dp))
                SectionTitle(stringResource(R.string.app_theme))
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    val opts = listOf(AppTheme.SYSTEM to R.string.theme_system, AppTheme.LIGHT to R.string.theme_light, AppTheme.DARK to R.string.theme_dark)
                    opts.forEachIndexed { i, (t, label) ->
                        SegmentedButton(
                            selected = settings.appTheme == t,
                            onClick = { onChange { s -> s.copy(appTheme = t) } },
                            shape = SegmentedButtonDefaults.itemShape(i, opts.size),
                        ) { Text(stringResource(label)) }
                    }
                }
                Spacer(Modifier.height(24.dp))
                SectionTitle(stringResource(R.string.gameplay))
                Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                    Column {
                        SwitchRow(R.drawable.ic_volume_up, R.string.setting_sound, settings.sound) { v -> onChange { it.copy(sound = v) } }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        SwitchRow(R.drawable.ic_vibration, R.string.setting_haptics, settings.haptics) { v -> onChange { it.copy(haptics = v) } }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        SwitchRow(R.drawable.ic_lightbulb, R.string.setting_legal, settings.showLegalMoves) { v -> onChange { it.copy(showLegalMoves = v) } }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        SwitchRow(R.drawable.ic_palette, R.string.setting_coords, settings.showCoordinates) { v -> onChange { it.copy(showCoordinates = v) } }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        SwitchRow(R.drawable.ic_play_arrow, R.string.setting_animations, settings.animations) { v -> onChange { it.copy(animations = v) } }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        SwitchRow(R.drawable.ic_swap_vert, R.string.setting_autoflip, settings.autoFlip) { v -> onChange { it.copy(autoFlip = v) } }
                    }
                }
                Spacer(Modifier.height(24.dp))
                OutlinedButton(onClick = { confirmReset = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.reset_stats))
                }
            }
        }
    }
    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            confirmButton = { TextButton(onClick = { confirmReset = false; onResetStats() }) { Text(stringResource(R.string.reset)) } },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text(stringResource(R.string.cancel)) } },
            title = { Text(stringResource(R.string.reset_stats_confirm)) },
        )
    }
}

@Composable
private fun ThemeTile(theme: BoardTheme, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val pal = theme.palette()
    Column(
        modifier.clip(RoundedCornerShape(14.dp))
            .border(2.dp, if (selected) MaterialTheme.colorScheme.primary else Color.Transparent, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Canvas(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(8.dp))) {
            val c = size.width / 4f
            for (f in 0..3) for (r in 0..3) {
                drawRect(if ((f + r) % 2 == 0) pal.light else pal.dark, Offset(f * c, r * c), Size(c, c))
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(stringResource(pal.nameRes), style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
    }
}

@Composable
private fun SwitchRow(icon: Int, label: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(14.dp))
        Text(stringResource(label), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

// ---------------------------------------------------------------- About

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(engineName: String, onBack: () -> Unit) {
    val context = LocalContext.current
    var showLicense by remember { mutableStateOf(false) }
    val license = remember {
        try {
            context.assets.open("licenses/COPYING.txt").bufferedReader().use { it.readText() }
        } catch (e: Exception) {
            "GNU General Public License v3.0 — https://www.gnu.org/licenses/gpl-3.0.html"
        }
    }
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.about)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.back)) } },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent),
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(painterResource(R.drawable.app_logo), null, Modifier.size(96.dp).clip(RoundedCornerShape(24.dp)))
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.app_title), style = MaterialTheme.typography.headlineMedium)
            Text(stringResource(R.string.version_n, BuildConfig.VERSION_NAME), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(20.dp))
            Column(Modifier.widthIn(max = 560.dp)) {
                Text(stringResource(R.string.about_engine, engineName), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.about_license), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.about_pieces), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.about_privacy), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(BuildConfig.SOURCE_URL)))
                    }) { Text(stringResource(R.string.source_code)) }
                    OutlinedButton(onClick = { showLicense = !showLicense }) { Text(stringResource(R.string.license)) }
                }
                if (showLicense) {
                    Spacer(Modifier.height(16.dp))
                    Text(license, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                }
            }
        }
    }
}
