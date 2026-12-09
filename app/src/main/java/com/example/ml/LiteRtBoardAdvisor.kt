package com.example.ml

import android.content.Context
import com.example.game.BOARD_SIZE
import com.example.game.FruitType
import com.example.game.NUM_FRUIT_TYPES
import com.example.game.Tile
import java.io.FileInputStream
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import kotlin.math.exp
import kotlin.random.Random
import org.tensorflow.lite.Interpreter

interface BoardAdvisor {
    val isLiteRtReady: Boolean

    fun sampleAdaptiveFruit(
        board: List<List<Tile>>,
        targetRow: Int,
        targetCol: Int,
        validMovesCount: Int,
        comboStep: Int,
        random: Random
    ): FruitType

    fun scoreBoardPlayability(
        board: List<List<Tile>>,
        validMovesCount: Int,
        comboStep: Int
    ): Float
}

class LiteRtBoardAdvisor(context: Context) : BoardAdvisor, AutoCloseable {

    private val interpreter: Interpreter?
    override val isLiteRtReady: Boolean
    val lastLoadError: String?

    init {
        var loaded: Interpreter? = null
        var err: String? = null
        try {
            val modelBuffer = loadModelFile(context, MODEL_FILENAME)
            val options = Interpreter.Options().apply {
                setNumThreads(2)
            }
            loaded = Interpreter(modelBuffer, options)
        } catch (t: Throwable) {
            err = "${t::class.java.simpleName}: ${t.message}"
            loaded = null
        }
        interpreter = loaded
        isLiteRtReady = loaded != null
        lastLoadError = err
    }

    override fun sampleAdaptiveFruit(
        board: List<List<Tile>>,
        targetRow: Int,
        targetCol: Int,
        validMovesCount: Int,
        comboStep: Int,
        random: Random
    ): FruitType {
        val features = extractBoardFeatures(board, validMovesCount, comboStep)
        val logits = runInference(features).copyOfRange(0, NUM_FRUIT_TYPES)

        // Subtle local anti-clump adjustment so refills never create monotonous vertical streaks
        if (targetRow + 1 < BOARD_SIZE) {
            val below = board[targetRow + 1][targetCol].fruit.ordinal
            logits[below] -= 0.25f
        }
        if (targetCol > 0) {
            val left = board[targetRow][targetCol - 1].fruit.ordinal
            logits[left] += 0.12f
        }

        val probs = softmax(logits, temperature = 0.85f)
        val roll = random.nextFloat()
        var cumulative = 0f
        for (i in probs.indices) {
            cumulative += probs[i]
            if (roll <= cumulative) {
                return FruitType.entries[i]
            }
        }
        return FruitType.entries[random.nextInt(NUM_FRUIT_TYPES)]
    }

    override fun scoreBoardPlayability(
        board: List<List<Tile>>,
        validMovesCount: Int,
        comboStep: Int
    ): Float {
        val features = extractBoardFeatures(board, validMovesCount, comboStep)
        val output = runInference(features)
        return output[7] + validMovesCount * 0.15f
    }

    @Synchronized
    fun runInference(features: FloatArray): FloatArray {
        val interp = interpreter
        if (interp != null) {
            try {
                val input = arrayOf(features)
                val output = Array(1) { FloatArray(8) }
                interp.run(input, output)
                return output[0]
            } catch (_: Throwable) {
                // Fall through to deterministic projection on unexpected runtime error
            }
        }
        // Fallback linear projection if interpreter failed to load in restricted environment
        val out = FloatArray(8)
        for (i in 0 until NUM_FRUIT_TYPES) {
            out[i] = (0.143f - features[i]) * 2.0f + features[7 + i] * 1.2f
        }
        out[7] = features[14] * 2.0f
        return out
    }

    fun extractBoardFeatures(
        board: List<List<Tile>>,
        validMovesCount: Int,
        comboStep: Int
    ): FloatArray {
        val features = FloatArray(16)
        val counts = IntArray(NUM_FRUIT_TYPES)
        val pairPressures = IntArray(NUM_FRUIT_TYPES)

        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                val idx = board[r][c].fruit.ordinal
                counts[idx]++
                if (c + 1 < BOARD_SIZE && board[r][c + 1].fruit.ordinal == idx) {
                    pairPressures[idx]++
                }
                if (r + 1 < BOARD_SIZE && board[r + 1][c].fruit.ordinal == idx) {
                    pairPressures[idx]++
                }
                if (c + 2 < BOARD_SIZE && board[r][c + 2].fruit.ordinal == idx) {
                    pairPressures[idx]++
                }
                if (r + 2 < BOARD_SIZE && board[r + 2][c].fruit.ordinal == idx) {
                    pairPressures[idx]++
                }
            }
        }

        val totalCells = (BOARD_SIZE * BOARD_SIZE).toFloat()
        for (i in 0 until NUM_FRUIT_TYPES) {
            features[i] = counts[i] / totalCells
            features[7 + i] = (pairPressures[i] / 32f).coerceIn(0f, 1f)
        }
        features[14] = (validMovesCount / 12f).coerceIn(0f, 1f)
        features[15] = (comboStep / 6f).coerceIn(0f, 1f)
        return features
    }

    private fun softmax(logits: FloatArray, temperature: Float): FloatArray {
        val scaled = FloatArray(logits.size)
        var maxVal = Float.NEGATIVE_INFINITY
        for (i in logits.indices) {
            scaled[i] = logits[i] / temperature
            if (scaled[i] > maxVal) maxVal = scaled[i]
        }
        var sum = 0f
        for (i in scaled.indices) {
            scaled[i] = exp((scaled[i] - maxVal).toDouble()).toFloat()
            sum += scaled[i]
        }
        if (sum > 0f) {
            for (i in scaled.indices) scaled[i] /= sum
        }
        return scaled
    }

    private fun loadModelFile(context: Context, assetPath: String): MappedByteBuffer {
        context.assets.openFd(assetPath).use { afd ->
            FileInputStream(afd.fileDescriptor).use { fis ->
                val channel = fis.channel
                return channel.map(
                    FileChannel.MapMode.READ_ONLY,
                    afd.startOffset,
                    afd.declaredLength
                )
            }
        }
    }

    override fun close() {
        interpreter?.close()
    }

    companion object {
        const val MODEL_FILENAME = "board_evaluator.tflite"
    }
}
