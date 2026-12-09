package com.example.flyjumper

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool

class SoundManager(context: Context) {

    private val soundPool: SoundPool
    private val jumpSoundId: Int
    private val crashSoundId: Int

    // Флаг, чтобы можно было легко выключить звук (например, если пользователь захочет)
    var isSoundEnabled = true

    init {
        // Настраиваем SoundPool на 2 потока (чтобы звуки могли накладываться)
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        soundPool = SoundPool.Builder()
            .setMaxStreams(2)
            .setAudioAttributes(audioAttributes)
            .build()

        // Загружаем звуки из res/raw
        jumpSoundId = soundPool.load(context, R.raw.jump, 1)
        crashSoundId = soundPool.load(context, R.raw.crash, 1)
    }

    fun playJump() {
        if (isSoundEnabled) {
            soundPool.play(jumpSoundId, 1f, 1f, 0, 0, 1f)
        }
    }

    fun playCrash() {
        if (isSoundEnabled) {
            soundPool.play(crashSoundId, 1f, 1f, 0, 0, 1f)
        }
    }
}