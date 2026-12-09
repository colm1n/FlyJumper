package com.example.flyjumper

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.core.content.ContextCompat
import kotlin.random.Random

class GameView(context: Context, attrs: AttributeSet?) : SurfaceView(context, attrs), SurfaceHolder.Callback {

    private var gameThread: GameThread? = null
    private var soundManager: SoundManager = SoundManager(context)
    private var screenWidth = 0f
    private var screenHeight = 0f
    private var groundHeight = 150f

    // Самолёт
    private var planeX = 0f
    private var planeY = 0f
    private var planeWidth = 240f
    private var planeHeight = 128f
    private var velocityY = 0f
    private val gravity = 1.2f
    private val jumpPower = -22f

    // Картинки
    private var planeNormal: Bitmap? = null
    private var planeUp: Bitmap? = null
    private var planeCrash: Bitmap? = null

    private var isCrashed = false

    // --- ДОМА ---
    private val houseCount = 4
    private val houseWidth = 200f
    private val houseSpacing = 900f
    private val gapHeight = 550f
    private val roofHeight = 40f

    private val houseX = FloatArray(houseCount)
    private val topHeights = FloatArray(houseCount)

    private var score = 0
    private var scrollSpeed = 8f
    private var isGameOver = false

    private var isPaused = false
    private var isGameStarted = false

    // Камешки на земле
    private val stones = mutableListOf<Pair<Float, Float>>()

    var onGameOver: ((Int) -> Unit)? = null

    // Кисти
    private val skyPaint = Paint()
    private val housePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val roofPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val groundPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val grassPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stonePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val scorePaint = Paint(Paint.ANTI_ALIAS_FLAG)

    init {
        holder.addCallback(this)
        isFocusable = true

        // Цвета домов и крыш
        housePaint.color = Color.parseColor("#9E9E9E") // Серый дом
        roofPaint.color = Color.parseColor("#212121")  // Черная крыша

        groundPaint.color = ContextCompat.getColor(context, R.color.groundColor)
        grassPaint.color = Color.parseColor("#4CAF50") // Зеленая трава
        stonePaint.color = Color.parseColor("#757575") // Темно-серые камешки

        scorePaint.color = Color.WHITE
        scorePaint.textSize = 120f
        scorePaint.textAlign = Paint.Align.CENTER
        scorePaint.setShadowLayer(10f, 5f, 5f, Color.BLACK)

        val skyTop = ContextCompat.getColor(context, R.color.skyTop)
        val skyBottom = ContextCompat.getColor(context, R.color.skyBottom)
        skyPaint.shader = LinearGradient(0f, 0f, 0f, 1000f, skyTop, skyBottom, Shader.TileMode.CLAMP)

        planeNormal = BitmapFactory.decodeResource(resources, R.drawable.plane_normal)
        planeUp = BitmapFactory.decodeResource(resources, R.drawable.plane_up)
        planeCrash = BitmapFactory.decodeResource(resources, R.drawable.plane_crash)
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        screenWidth = width.toFloat()
        screenHeight = height.toFloat()

        planeX = screenWidth / 4f
        planeY = screenHeight / 2f - planeHeight / 2f

        for (i in 0 until houseCount) {
            houseX[i] = screenWidth + i * houseSpacing
            topHeights[i] = generateRandomHeight()
        }

        // Генерируем камешки на земле
        stones.clear()
        for (i in 0 until 15) {
            val x = Random.nextFloat() * screenWidth
            val y = screenHeight - groundHeight + 40f + Random.nextFloat() * 50f
            stones.add(Pair(x, y))
        }

        gameThread = GameThread()
        gameThread?.setRunning(true)
        gameThread?.start()
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {}
    override fun surfaceDestroyed(holder: SurfaceHolder) {
        gameThread?.setRunning(false)
        gameThread?.join()
    }

    override fun onTouchEvent(event: MotionEvent?): Boolean {
        if (event?.action == MotionEvent.ACTION_DOWN) {
            if (isPaused) return true

            if (!isGameStarted) {
                isGameStarted = true
                velocityY = jumpPower
                soundManager.playJump()
            } else if (!isGameOver) {
                velocityY = jumpPower
                soundManager.playJump()
            }
            return true
        }
        return super.onTouchEvent(event)
    }

    fun pauseGame() { isPaused = true }
    fun resumeGame() { isPaused = false }

    private inner class GameThread : Thread() {
        private var running = false
        fun setRunning(running: Boolean) { this.running = running }
        override fun run() {
            while (running) {
                if (!isGameOver && isGameStarted && !isPaused) {
                    update()
                }
                draw()
                try {
                    sleep(16)
                } catch (e: InterruptedException) {
                    e.printStackTrace()
                }
            }
        }
    }

    private fun update() {
        velocityY += gravity
        planeY += velocityY

        // Двигаем дома
        for (i in 0 until houseCount) {
            houseX[i] -= scrollSpeed

            if (houseX[i] + houseWidth < 0) {
                var maxX = 0f
                for (j in 0 until houseCount) {
                    if (houseX[j] > maxX) maxX = houseX[j]
                }
                houseX[i] = maxX + houseSpacing
                topHeights[i] = generateRandomHeight()
                increaseScore()
            }
        }

        // Двигаем камешки
        for (i in stones.indices) {
            val (x, y) = stones[i]
            var newX = x - scrollSpeed
            if (newX < -20f) {
                newX = screenWidth + Random.nextFloat() * 100f
            }
            stones[i] = Pair(newX, y)
        }

        checkCollisions()
    }

    private fun generateRandomHeight(): Float {
        val minTop = 100f
        val maxTop = screenHeight - groundHeight - gapHeight - 100f
        if (maxTop <= minTop) return minTop
        return Random.nextFloat() * (maxTop - minTop) + minTop
    }

    private fun increaseScore() {
        score++
        if (score % 20 == 0) {
            scrollSpeed += 0.1f
        }
    }

    private fun checkCollisions() {
        val planeRect = RectF(planeX, planeY, planeX + planeWidth, planeY + planeHeight)

        if (planeY + planeHeight >= screenHeight - groundHeight || planeY <= 0) {
            triggerCrash()
            return
        }

        for (i in 0 until houseCount) {
            val topHouse = RectF(houseX[i], 0f, houseX[i] + houseWidth, topHeights[i])
            val bottomHouse = RectF(houseX[i], topHeights[i] + gapHeight, houseX[i] + houseWidth, screenHeight - groundHeight)

            if (RectF.intersects(planeRect, topHouse) || RectF.intersects(planeRect, bottomHouse)) {
                triggerCrash()
                return
            }
        }
    }

    private fun triggerCrash() {
        if (isGameOver) return
        isGameOver = true
        isCrashed = true

        soundManager.playCrash()

        postDelayed({
            onGameOver?.invoke(score)
        }, 500)
    }

    private fun draw() {
        val canvas = holder.lockCanvas() ?: return
        try {
            canvas.drawRect(0f, 0f, screenWidth, screenHeight, skyPaint)

            for (i in 0 until houseCount) {
                // ВЕРХНИЙ ДОМ
                val topHouseRect = RectF(houseX[i], 0f, houseX[i] + houseWidth, topHeights[i])
                val topRoofRect = RectF(houseX[i] - 10f, topHeights[i] - roofHeight, houseX[i] + houseWidth + 10f, topHeights[i])
                canvas.drawRect(topHouseRect, housePaint)
                canvas.drawRect(topRoofRect, roofPaint)

                // НИЖНИЙ ДОМ
                val bottomTop = topHeights[i] + gapHeight
                val bottomHouseRect = RectF(houseX[i], bottomTop, houseX[i] + houseWidth, screenHeight - groundHeight)
                val bottomRoofRect = RectF(houseX[i] - 10f, bottomTop, houseX[i] + houseWidth + 10f, bottomTop + roofHeight)
                canvas.drawRect(bottomHouseRect, housePaint)
                canvas.drawRect(bottomRoofRect, roofPaint)
            }

            // ЗЕМЛЯ И ТРАВА
            canvas.drawRect(0f, screenHeight - groundHeight, screenWidth, screenHeight, groundPaint)
            canvas.drawRect(0f, screenHeight - groundHeight, screenWidth, screenHeight - groundHeight + 20f, grassPaint)

            // КАМЕШКИ НА ЗЕМЛЕ
            for (stone in stones) {
                canvas.drawCircle(stone.first, stone.second, 15f, stonePaint)
                canvas.drawCircle(stone.first + 10f, stone.second + 5f, 8f, stonePaint)
            }

            // Отрисовка самолета
            val currentBitmap: Bitmap? = when {
                isCrashed -> planeCrash
                velocityY < 0 -> planeUp
                else -> planeNormal
            }

            if (currentBitmap != null) {
                canvas.save()
                var angle = (velocityY / 40f) * 45f
                if (angle > 45f) angle = 45f
                if (angle < -20f) angle = -20f

                val centerX = planeX + planeWidth / 2f
                val centerY = planeY + planeHeight / 2f

                if (isCrashed) {
                    canvas.rotate(0f, centerX, centerY)
                } else {
                    canvas.rotate(angle, centerX, centerY)
                }

                val destRect = if (isCrashed) {
                    RectF(planeX - 20f, planeY - 20f, planeX + planeWidth + 20f, planeY + planeHeight + 20f)
                } else {
                    RectF(planeX, planeY, planeX + planeWidth, planeY + planeHeight)
                }

                val srcRect = Rect(0, 0, currentBitmap.width, currentBitmap.height)
                canvas.drawBitmap(currentBitmap, srcRect, destRect, null)
                canvas.restore()
            } else {
                val planePath = Path()
                planePath.moveTo(planeX, planeY + planeHeight / 2f)
                planePath.lineTo(planeX + planeWidth, planeY)
                planePath.lineTo(planeX + planeWidth, planeY + planeHeight)
                planePath.close()
                canvas.drawPath(planePath, Paint().apply { color = ContextCompat.getColor(context, R.color.planeColor) })
            }

            canvas.drawText("$score", screenWidth / 2f, 200f, scorePaint)

        } finally {
            holder.unlockCanvasAndPost(canvas)
        }
    }
}