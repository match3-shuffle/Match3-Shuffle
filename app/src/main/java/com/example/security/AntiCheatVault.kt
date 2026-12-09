package com.example.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.Tile
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec
import kotlinx.coroutines.flow.first

private val Context.vaultDataStore by preferencesDataStore(name = "match3_shuffle_vault")

data class VerifiedStats(
    val highScore: Long,
    val bestCombo: Int,
    val totalShuffles: Int,
    val integrityValid: Boolean,
    val tamperedResetOccurred: Boolean
)

class SessionIntegrityGuard {
    private val sessionSecret = ByteArray(32).apply {
        SecureRandom().nextBytes(this)
    }
    private val sessionId = java.util.UUID.randomUUID().toString()
    private var moveIndex = 0L
    private var verifiedScore = 0L
    private var chainMac: String = computeHmac("INIT|$sessionId|0|0")

    fun resetSession(initialBoard: List<List<Tile>>) {
        moveIndex = 0L
        verifiedScore = 0L
        val hash = boardFingerprint(initialBoard)
        chainMac = computeHmac("RESET|$sessionId|$hash|0")
    }

    fun commitVerifiedStep(
        board: List<List<Tile>>,
        deltaScore: Long,
        expectedTotalScore: Long
    ): Boolean {
        if (deltaScore < 0L || deltaScore > MAX_SINGLE_STEP_SCORE) return false
        if (verifiedScore + deltaScore != expectedTotalScore) return false

        moveIndex++
        verifiedScore = expectedTotalScore
        val boardHash = boardFingerprint(board)
        chainMac = computeHmac("$chainMac|$moveIndex|$boardHash|$deltaScore|$verifiedScore")
        return chainMac.isNotEmpty()
    }

    fun currentVerifiedScore(): Long = verifiedScore

    fun boardFingerprint(board: List<List<Tile>>): String {
        val sb = StringBuilder(board.size * 16)
        for (row in board) {
            for (tile in row) {
                sb.append(tile.fruit.ordinal)
                sb.append(':')
                sb.append(tile.special.ordinal)
                sb.append(',')
            }
        }
        return computeHmac(sb.toString()).take(16)
    }

    private fun computeHmac(payload: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(sessionSecret, "HmacSHA256"))
        return mac.doFinal(payload.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val MAX_SINGLE_STEP_SCORE = 1_000_000L
    }
}

class AntiCheatVault(private val context: Context) {

    private val highScoreKey = longPreferencesKey("high_score")
    private val bestComboKey = intPreferencesKey("best_combo")
    private val totalShufflesKey = intPreferencesKey("total_shuffles")
    private val signatureKey = stringPreferencesKey("integrity_hmac")

    suspend fun loadVerifiedStats(): VerifiedStats {
        val prefs = context.vaultDataStore.data.first()
        val storedHigh = prefs[highScoreKey] ?: 0L
        val storedCombo = prefs[bestComboKey] ?: 0
        val storedShuffles = prefs[totalShufflesKey] ?: 0
        val storedSig = prefs[signatureKey]

        if (storedHigh == 0L && storedCombo == 0 && storedShuffles == 0 && storedSig == null) {
            return VerifiedStats(0L, 0, 0, integrityValid = true, tamperedResetOccurred = false)
        }

        val expectedSig = signPayload(storedHigh, storedCombo, storedShuffles)
        return if (storedSig != null && constantTimeEquals(storedSig, expectedSig) && storedHigh >= 0L) {
            VerifiedStats(
                highScore = storedHigh,
                bestCombo = storedCombo,
                totalShuffles = storedShuffles,
                integrityValid = true,
                tamperedResetOccurred = false
            )
        } else {
            // Tampering detected -> purge compromised record
            saveVerifiedStats(0L, 0, 0)
            VerifiedStats(
                highScore = 0L,
                bestCombo = 0,
                totalShuffles = 0,
                integrityValid = false,
                tamperedResetOccurred = true
            )
        }
    }

    suspend fun saveVerifiedStats(highScore: Long, bestCombo: Int, totalShuffles: Int) {
        val safeHigh = highScore.coerceAtLeast(0L)
        val safeCombo = bestCombo.coerceAtLeast(0)
        val safeShuffles = totalShuffles.coerceAtLeast(0)
        val sig = signPayload(safeHigh, safeCombo, safeShuffles)
        context.vaultDataStore.edit { prefs ->
            prefs[highScoreKey] = safeHigh
            prefs[bestComboKey] = safeCombo
            prefs[totalShufflesKey] = safeShuffles
            prefs[signatureKey] = sig
        }
    }

    private fun signPayload(highScore: Long, bestCombo: Int, totalShuffles: Int): String {
        val payload = "M3S_V1|$highScore|$bestCombo|$totalShuffles"
        val key = getOrCreateSigningKey()
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(key)
        val digest = mac.doFinal(payload.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun getOrCreateSigningKey(): SecretKey {
        return try {
            val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
            if (existing != null) return existing

            val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_HMAC_SHA256, "AndroidKeyStore")
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY
            ).build()
            keyGen.init(spec)
            keyGen.generateKey()
        } catch (_: Throwable) {
            // Deterministic app-package fallback in JVM/Robolectric test environments without Keystore daemon
            val fallbackSeed = "Match3Shuffle:${context.packageName}:VaultKeyV1"
                .toByteArray(Charsets.UTF_8)
            SecretKeySpec(fallbackSeed, "HmacSHA256")
        }
    }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var diff = 0
        for (i in a.indices) {
            diff = diff or (a[i].code xor b[i].code)
        }
        return diff == 0
    }

    companion object {
        private const val KEY_ALIAS = "match3_shuffle_hmac_key"
    }
}
