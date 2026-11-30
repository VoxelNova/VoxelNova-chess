package com.voxelnova.chess.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.voxelnova.chess.core.BLACK
import com.voxelnova.chess.core.EndReason
import com.voxelnova.chess.core.Game
import com.voxelnova.chess.core.GameResult
import com.voxelnova.chess.core.Move
import com.voxelnova.chess.core.Piece
import com.voxelnova.chess.core.Position
import com.voxelnova.chess.core.WHITE
import com.voxelnova.chess.data.SettingsStore
import com.voxelnova.chess.engine.StockfishEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class Mode { COMPUTER, FRIEND }

data class GameSettings(
    val mode: Mode = Mode.COMPUTER,
    /** WHITE or BLACK — side played by the human in COMPUTER mode. */
    val humanColor: Int = WHITE,
    val level: Int = 3,
)

data class UiState(
    val position: Position,
    val settings: GameSettings,
    val sanMoves: List<String>,
    val lastMove: Move?,
    val selected: Int = -1,
    val targets: Set<Int> = emptySet(),
    val hint: Move? = null,
    val thinking: Boolean = false,
    val flipped: Boolean = false,
    val result: GameResult = GameResult.ONGOING,
    val endReason: EndReason = EndReason.NONE,
    val captured: List<Int> = emptyList(),
    val pendingPromotion: Pair<Int, Int>? = null,
    val engineError: Boolean = false,
    val canUndo: Boolean = false,
    val showGameOver: Boolean = false,
    val hasStarted: Boolean = false,
) {
    val humanToMove: Boolean
        get() = settings.mode == Mode.FRIEND || position.sideToMove == settings.humanColor

    /** The board accepts input from the player right now. */
    val interactive: Boolean
        get() = humanToMove && !thinking && result == GameResult.ONGOING && pendingPromotion == null
}

class GameViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = app.getSharedPreferences("game", Context.MODE_PRIVATE)
    private val engine = StockfishEngine(app)
    val store = SettingsStore(app)
    private var recordedAt = -1

    private var game = Game()
    private var settings = GameSettings()
    private var engineJob: Job? = null
    private var flipped = false

    private val _state = MutableStateFlow(buildState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    val engineName: String get() = engine.engineName

    init {
        restore()
    }

    /** True when there is a saved game that is not finished. */
    val canContinue: Boolean get() = game.moves.isNotEmpty() && !game.isOver

    fun newGame(newSettings: GameSettings) {
        engineJob?.cancel()
        settings = newSettings.let {
            if (it.mode == Mode.COMPUTER && it.humanColor == 0) it.copy(humanColor = if (Math.random() < 0.5) WHITE else BLACK)
            else it
        }
        game = Game()
        flipped = settings.mode == Mode.COMPUTER && settings.humanColor == BLACK
        publish(hasStarted = true)
        save()
        maybeEngineMove()
    }

    fun onSquareTapped(sq: Int) {
        val s = _state.value
        if (s.thinking || game.isOver || !s.humanToMove || s.pendingPromotion != null) return
        val pos = game.position
        val piece = pos[sq]

        if (s.selected >= 0 && sq in s.targets) {
            val from = s.selected
            val isPromotion = Piece.type(pos[from]) == Piece.PAWN && (sq < 8 || sq >= 56)
            if (isPromotion) {
                _state.value = s.copy(pendingPromotion = from to sq)
                return
            }
            makeHumanMove(Move(from, sq))
            return
        }
        if (piece != 0 && Piece.color(piece) == pos.sideToMove) {
            if (s.selected == sq) {
                _state.value = s.copy(selected = -1, targets = emptySet())
            } else {
                val targets = pos.legalMoves().filter { it.from == sq }.map { it.to }.toSet()
                _state.value = s.copy(selected = sq, targets = targets)
            }
        } else {
            _state.value = s.copy(selected = -1, targets = emptySet())
        }
    }

    /** Selects a piece (used when a drag starts). */
    fun select(sq: Int) {
        val s = _state.value
        if (!s.interactive) return
        val pos = game.position
        if (Piece.color(pos[sq]) != pos.sideToMove) return
        val targets = pos.legalMoves().filter { it.from == sq }.map { it.to }.toSet()
        _state.value = s.copy(selected = sq, targets = targets, hint = null)
    }

    /** A piece was dragged from [from] and dropped on [to]. */
    fun drop(from: Int, to: Int) {
        val s = _state.value
        if (!s.interactive) return
        val pos = game.position
        val legal = pos.legalMoves().filter { it.from == from && it.to == to }
        when {
            legal.isEmpty() -> _state.value = s.copy(selected = -1, targets = emptySet())
            legal.size > 1 -> _state.value = s.copy(pendingPromotion = from to to)
            else -> makeHumanMove(legal.first())
        }
    }

    fun choosePromotion(pieceType: Int?) {
        val p = _state.value.pendingPromotion ?: return
        if (pieceType == null) {
            _state.value = _state.value.copy(pendingPromotion = null, selected = -1, targets = emptySet())
            return
        }
        makeHumanMove(Move(p.first, p.second, pieceType))
    }

    private fun makeHumanMove(m: Move) {
        if (game.play(m)) {
            if (settings.mode == Mode.FRIEND && store.settings.value.autoFlip) {
                flipped = game.position.sideToMove == BLACK
            }
            publish()
            save()
            maybeEngineMove()
        }
    }

    private fun maybeEngineMove() {
        if (settings.mode != Mode.COMPUTER || game.isOver) return
        if (game.position.sideToMove == settings.humanColor) return
        engineJob?.cancel()
        engineJob = viewModelScope.launch {
            _state.value = _state.value.copy(thinking = true)
            delay(250) // let the human move render first
            val fen = game.startFen
            val moves = game.uciMoves()
            val best = if (engine.isAvailable) engine.bestMove(fen, moves, StockfishEngine.Level.of(settings.level)) else null
            if (best == null) {
                _state.value = _state.value.copy(thinking = false, engineError = true)
                return@launch
            }
            // Ignore stale answers (e.g. after undo/new game)
            if (game.uciMoves() == moves) {
                game.playUci(best)
                save()
            }
            publish()
        }
    }

    fun undo() {
        engineJob?.cancel()
        if (settings.mode == Mode.COMPUTER) {
            // Take back the computer's reply and the player's move.
            game.undo()
            while (game.moves.isNotEmpty() && game.position.sideToMove != settings.humanColor) game.undo()
            if (game.position.sideToMove != settings.humanColor) {
                publish(); save(); maybeEngineMove(); return
            }
        } else {
            game.undo()
        }
        publish()
        save()
    }

    fun hint() {
        val s = _state.value
        if (s.thinking || game.isOver || !s.humanToMove || !engine.isAvailable) return
        engineJob = viewModelScope.launch {
            _state.value = _state.value.copy(thinking = true)
            val moves = game.uciMoves()
            val best = engine.hint(game.startFen, moves)
            val m = best?.let { Move.fromUci(it) }
            _state.value = _state.value.copy(thinking = false, hint = if (game.uciMoves() == moves) m else null)
        }
    }

    fun flip() {
        flipped = !flipped
        _state.value = _state.value.copy(flipped = flipped)
    }

    fun resign() {
        if (game.isOver || game.moves.isEmpty()) return
        engineJob?.cancel()
        val color = if (settings.mode == Mode.COMPUTER) settings.humanColor else game.position.sideToMove
        game.resign(color)
        publish()
        save()
    }

    fun dismissGameOver() {
        _state.value = _state.value.copy(showGameOver = false)
    }

    fun dismissEngineError() {
        _state.value = _state.value.copy(engineError = false)
    }

    fun pgn(white: String, black: String): String = game.pgn(white, black)

    private fun publish(hasStarted: Boolean = _state.value.hasStarted) {
        val wasOver = _state.value.result != GameResult.ONGOING
        if (game.isOver && !wasOver && settings.mode == Mode.COMPUTER && recordedAt != game.moves.size) {
            recordedAt = game.moves.size
            val r = game.result
            val human = settings.humanColor
            val score = when {
                r == GameResult.DRAW -> 0
                (r == GameResult.WHITE_WINS) == (human == WHITE) -> 1
                else -> -1
            }
            store.recordGame(score, settings.level)
        }
        _state.value = buildState().copy(
            hasStarted = hasStarted,
            showGameOver = game.isOver && !wasOver,
        )
    }

    private fun buildState(): UiState = UiState(
        position = game.position,
        settings = settings,
        sanMoves = game.sanMoves.toList(),
        lastMove = game.lastMove,
        flipped = flipped,
        result = game.result,
        endReason = game.endReason,
        captured = game.capturedPieces(),
        canUndo = game.moves.isNotEmpty(),
    )

    // --- persistence -------------------------------------------------------

    private fun save() {
        prefs.edit()
            .putString(KEY_FEN, game.startFen)
            .putString(KEY_MOVES, game.uciMoves())
            .putString(KEY_MODE, settings.mode.name)
            .putInt(KEY_COLOR, settings.humanColor)
            .putInt(KEY_LEVEL, settings.level)
            .putBoolean(KEY_FLIPPED, flipped)
            .putBoolean(KEY_RESIGNED, game.endReason == EndReason.RESIGNATION)
            .apply()
    }

    private fun restore() {
        val fen = prefs.getString(KEY_FEN, null) ?: return
        try {
            settings = GameSettings(
                mode = Mode.valueOf(prefs.getString(KEY_MODE, Mode.COMPUTER.name)!!),
                humanColor = prefs.getInt(KEY_COLOR, WHITE),
                level = prefs.getInt(KEY_LEVEL, 3),
            )
            val g = Game(fen)
            prefs.getString(KEY_MOVES, "")!!.split(' ').filter { it.isNotBlank() }.forEach { g.playUci(it) }
            if (prefs.getBoolean(KEY_RESIGNED, false)) {
                g.resign(if (settings.mode == Mode.COMPUTER) settings.humanColor else g.position.sideToMove)
            }
            game = g
            flipped = prefs.getBoolean(KEY_FLIPPED, false)
            _state.value = buildState()
        } catch (e: Exception) {
            prefs.edit().clear().apply()
        }
    }

    /** Called when the game screen opens with "Continue". */
    fun resume() {
        publish(hasStarted = true)
        maybeEngineMove()
    }

    /** Last used settings for the "new game" dialog. */
    val lastSettings: GameSettings get() = settings

    override fun onCleared() {
        engineJob?.cancel()
        engine.stopProcess()
    }

    companion object {
        private const val KEY_FEN = "fen"
        private const val KEY_MOVES = "moves"
        private const val KEY_MODE = "mode"
        private const val KEY_COLOR = "color"
        private const val KEY_LEVEL = "level"
        private const val KEY_FLIPPED = "flipped"
        private const val KEY_RESIGNED = "resigned"
    }
}
