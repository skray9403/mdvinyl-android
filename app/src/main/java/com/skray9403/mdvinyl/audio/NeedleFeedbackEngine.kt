package com.skray9403.mdvinyl.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.skray9403.mdvinyl.R
import org.json.JSONArray
import kotlin.math.roundToInt

class NeedleFeedbackEngine(private val context: Context) {
    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(2)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val needleSoundId: Int = soundPool.load(context, R.raw.needle_effect, 1)
    private val ahapTimings: LongArray
    private val ahapAmplitudes: IntArray

    init {
        val pairs = loadAhapCurve(context)
        if (pairs.size >= 2) {
            val tList = ArrayList<Long>(pairs.size)
            val aList = ArrayList<Int>(pairs.size)
            var prevMs = 0L
            for ((ms, value) in pairs) {
                val delta = (ms - prevMs).coerceAtLeast(12L)
                tList.add(delta)
                aList.add((value.coerceIn(0f, 1f) * 255f).roundToInt().coerceIn(0, 255))
                prevMs = ms
            }
            ahapTimings = tList.toLongArray()
            ahapAmplitudes = aList.toIntArray()
        } else {
            ahapTimings = longArrayOf(0L, 45L, 90L, 120L, 260L)
            ahapAmplitudes = intArrayOf(0, 140, 80, 45, 25)
        }
    }

    fun playNeedleDrop(playAudio: Boolean = true, playHaptics: Boolean = true) {
        if (playAudio) {
            soundPool.play(needleSoundId, 0.75f, 0.75f, 1, 0, 1.0f)
        }
        if (playHaptics) {
            val vibrator = getVibrator() ?: return
            if (!vibrator.hasVibrator()) return
            try {
                if (vibrator.hasAmplitudeControl()) {
                    vibrator.vibrate(VibrationEffect.createWaveform(ahapTimings, ahapAmplitudes, -1))
                } else {
                    vibrator.vibrate(VibrationEffect.createOneShot(45L, VibrationEffect.DEFAULT_AMPLITUDE))
                }
            } catch (_: Throwable) {
            }
        }
    }

    fun playGrooveTick() {
        val vibrator = getVibrator() ?: return
        if (!vibrator.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
            } else {
                vibrator.vibrate(VibrationEffect.createOneShot(12L, 60))
            }
        } catch (_: Throwable) {
        }
    }

    fun release() {
        soundPool.release()
    }

    private fun getVibrator(): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private fun loadAhapCurve(context: Context): List<Pair<Long, Float>> {
        return try {
            val raw = context.assets.open("needle_ahap.json").bufferedReader().use { it.readText() }
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val pair = arr.getJSONArray(i)
                pair.getLong(0) to pair.getDouble(1).toFloat()
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }
}
