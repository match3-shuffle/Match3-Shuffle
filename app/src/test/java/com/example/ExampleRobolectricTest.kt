package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.export.OfflineHtmlExporter
import com.example.game.BOARD_SIZE
import com.example.game.BejeweledEngine
import com.example.ml.LiteRtBoardAdvisor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches Match3 Shuffle`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Match3 Shuffle", appName)
    }

    @Test
    fun `LiteRT model asset is valid TFL3 and evaluates 8x8 board`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val headerBytes = context.assets.open(LiteRtBoardAdvisor.MODEL_FILENAME).use { stream ->
            val bytes = stream.readBytes()
            assertTrue("Expected non-empty .tflite model", bytes.size > 1024)
            bytes.copyOfRange(4, 8).toString(Charsets.US_ASCII)
        }
        assertEquals("TFL3", headerBytes)

        val advisor = LiteRtBoardAdvisor(context)
        try {
            // Host Robolectric JVM lacks Android native libtensorflowlite_jni.so;
            // verify either LiteRT loaded or failed solely due to host JNI absence.
            if (!advisor.isLiteRtReady) {
                val err = advisor.lastLoadError.orEmpty()
                assertTrue(
                    "Unexpected LiteRT load error: $err",
                    err.contains("UnsatisfiedLinkError")
                )
            }
            val engine = BejeweledEngine()
            val board = engine.createInitialBoard(advisor)
            assertEquals(BOARD_SIZE, board.size)
            assertEquals(BOARD_SIZE, board[0].size)
            val score = advisor.scoreBoardPlayability(board, engine.findValidMoves(board).size, 1)
            assertTrue(score.isFinite())
        } finally {
            advisor.close()
        }
    }

    @Test
    fun `offline html exporter produces standalone single file`() {
        val html = OfflineHtmlExporter.buildOfflineHtml()
        assertTrue(html.contains("<!DOCTYPE html>"))
        assertTrue(html.contains("<title>Match3 Shuffle"))
        assertTrue(html.contains("id=\"shuffleBanner\""))
    }
}
