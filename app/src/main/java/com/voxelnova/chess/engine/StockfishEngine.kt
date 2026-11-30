package com.voxelnova.chess.engine

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter

/**
 * Runs the Stockfish binary (packaged as lib/<abi>/libstockfish.so, built from source in CI)
 * as a separate process and talks to it over the UCI protocol.
 *
 * Android only allows executing files from the app's nativeLibraryDir, which is why the
 * executable is shipped as a "library" and native libs are extracted (useLegacyPackaging).
 */
class StockfishEngine(private val context: Context) {

    private var process: Process? = null
    private var input: BufferedWriter? = null
    private var output: BufferedReader? = null
    private val mutex = Mutex()

    var engineName: String = "Stockfish"
        private set

    val binary: File get() = File(context.applicationInfo.nativeLibraryDir, "libstockfish.so")

    val isAvailable: Boolean get() = binary.exists()

    private fun send(cmd: String) {
        val w = input ?: throw IllegalStateException("Engine not started")
        w.write(cmd)
        w.write("\n")
        w.flush()
    }

    private fun readUntil(prefix: String): String {
        val r = output ?: throw IllegalStateException("Engine not started")
        while (true) {
            val line = r.readLine() ?: throw IllegalStateException("Engine process ended")
            if (line.startsWith("id name ")) engineName = line.removePrefix("id name ").trim()
            if (line.startsWith(prefix)) return line
        }
    }

    private fun startIfNeeded() {
        if (process?.isAlive == true) return
        val p = ProcessBuilder(binary.absolutePath)
            .redirectErrorStream(true)
            .start()
        process = p
        input = BufferedWriter(OutputStreamWriter(p.outputStream))
        output = BufferedReader(InputStreamReader(p.inputStream))
        send("uci")
        readUntil("uciok")
        val cores = Runtime.getRuntime().availableProcessors()
        send("setoption name Threads value ${(cores - 1).coerceIn(1, 4)}")
        send("setoption name Hash value 64")
        send("isready")
        readUntil("readyok")
    }

    /**
     * Asks the engine for a move.
     * @param fen start position of the game
     * @param moves moves played since [fen], in UCI notation separated by spaces
     * @return best move in UCI notation (e.g. "e2e4", "e7e8q") or null
     */
    suspend fun bestMove(fen: String, moves: String, level: Level): String? = withContext(Dispatchers.IO) {
        mutex.withLock {
            try {
                startIfNeeded()
                send("setoption name Skill Level value ${level.skill}")
                send("ucinewgame")
                send("isready")
                readUntil("readyok")
                send(positionCommand(fen, moves))
                send("go depth ${level.depth} movetime ${level.moveTimeMs}")
                val line = readUntil("bestmove")
                line.split(" ").getOrNull(1)?.takeIf { it != "(none)" }
            } catch (e: Exception) {
                Log.e(TAG, "Engine error", e)
                stopProcess()
                null
            }
        }
    }

    /** Strong, quick suggestion for the player (hint). */
    suspend fun hint(fen: String, moves: String): String? = bestMove(fen, moves, Level.HINT)

    private fun positionCommand(fen: String, moves: String): String {
        val base = "position fen $fen"
        return if (moves.isBlank()) base else "$base moves $moves"
    }

    fun stopProcess() {
        try { input?.let { it.write("quit\n"); it.flush() } } catch (_: Exception) {}
        process?.destroy()
        process = null
        input = null
        output = null
    }

    /** Difficulty: Stockfish "Skill Level" 0..20 plus depth and time limits. */
    data class Level(val skill: Int, val depth: Int, val moveTimeMs: Int) {
        companion object {
            const val MIN = 1
            const val MAX = 10

            val HINT = Level(20, 18, 800)

            fun of(level: Int): Level = when (level.coerceIn(MIN, MAX)) {
                1 -> Level(0, 1, 50)
                2 -> Level(1, 2, 100)
                3 -> Level(3, 3, 150)
                4 -> Level(5, 5, 200)
                5 -> Level(8, 7, 300)
                6 -> Level(11, 9, 400)
                7 -> Level(14, 12, 600)
                8 -> Level(17, 16, 900)
                9 -> Level(20, 20, 1500)
                else -> Level(20, 30, 3000)
            }
        }
    }

    companion object {
        private const val TAG = "StockfishEngine"
    }
}
