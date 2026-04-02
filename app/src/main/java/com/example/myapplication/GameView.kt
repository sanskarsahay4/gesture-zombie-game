package com.example.myapplication

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.hypot

class GameView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val paint = Paint().apply {
        isAntiAlias = true
        setShadowLayer(5f, 0f, 0f, Color.BLACK)
    }

    enum class GameState {
        START, PLAYING, GAME_OVER
    }

    private var gameState = GameState.START
    private var gameStartTime = 0L

    // Player at center
    private var playerX = 0f
    private var playerY = 0f
    private var playerHealth = 100
    private var score = 0
    private var lastScoreTime = 0L
    private var lastDamageTime = 0L

    private val zombies = mutableListOf<Zombie>()
    private var lastSpawnTime = 0L
    private var lastHitTime = 0L

    private val baseSpeed = 2f
    var currentGesture: String = "NONE"

    init {
        // Required for shadow layer to work on some devices
        setLayerType(LAYER_TYPE_SOFTWARE, null)
        resetGame()
    }

    fun resetGame() {
        zombies.clear()
        zombies.add(Zombie(100f, 100f))
        playerHealth = 100
        score = 0
        gameStartTime = System.currentTimeMillis()
        lastSpawnTime = System.currentTimeMillis()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        // Set player position (center)
        playerX = width / 2f
        playerY = height / 2f

        // Background dim
        canvas.drawColor(Color.argb(50, 0, 0, 0))

        when (gameState) {
            GameState.START -> {
                drawStartScreen(canvas)
            }

            GameState.PLAYING -> {
                drawGame(canvas)
            }

            GameState.GAME_OVER -> {
                drawGameOverScreen(canvas)
            }
        }

        // Reset for next frame
        paint.textAlign = Paint.Align.LEFT
        invalidate()
    }

    private fun drawStartScreen(canvas: Canvas) {
        paint.color = Color.WHITE
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = 80f
        canvas.drawText("ZOMBIE SURVIVAL", width / 2f, height / 2f, paint)

        paint.textSize = 40f
        canvas.drawText("Show PALM ✋ to Start", width / 2f, height / 2f + 100, paint)
        canvas.drawText("Hold gesture for 0.5 sec", width / 2f, height / 2f + 180, paint)

        if (currentGesture == "PALM") {
            resetGame()
            gameState = GameState.PLAYING
        }
    }

    private fun drawGameOverScreen(canvas: Canvas) {
        paint.color = Color.RED
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = 80f
        canvas.drawText("GAME OVER", width / 2f, height / 2f, paint)

        paint.color = Color.WHITE
        paint.textSize = 50f
        canvas.drawText("Final Score: $score", width / 2f, height / 2f + 80, paint)

        paint.textSize = 40f
        canvas.drawText("Show PALM ✋ to Restart", width / 2f, height / 2f + 160, paint)

        if (currentGesture == "PALM") {
            resetGame()
            gameState = GameState.PLAYING
        }
    }

    private fun drawGame(canvas: Canvas) {
        val currentTime = System.currentTimeMillis()
        val elapsed = (currentTime - gameStartTime) / 1000

        // Difficulty Scaling
        val spawnDelay = maxOf(1000L, 3000L - elapsed * 50)
        val dynamicSpeed = baseSpeed + (elapsed * 0.05f)

        // Spawn Zombies Over Time
        if (currentTime - lastSpawnTime > spawnDelay) {
            zombies.add(
                Zombie(
                    if ((0..1).random() == 0) 0f else width.toFloat(),
                    (0..height).random().toFloat()
                )
            )
            lastSpawnTime = currentTime
        }

        // Shield Logic
        val shieldActive = currentGesture == "PALM"

        // Damage + Move + Remove Zombies
        val iterator = zombies.iterator()
        while (iterator.hasNext()) {
            val zombie = iterator.next()

            // Move zombie toward player
            val angle = atan2(playerY - zombie.y, playerX - zombie.x).toDouble()
            zombie.x += (cos(angle) * dynamicSpeed).toFloat()
            zombie.y += (sin(angle) * dynamicSpeed).toFloat()

            // Collision detection (Player takes damage)
            val distance = hypot(
                (playerX - zombie.x).toDouble(),
                (playerY - zombie.y).toDouble()
            )
            if (distance < 80 && !shieldActive) {
                playerHealth -= 1
                lastDamageTime = currentTime
            }

            // Damage zombie with FIST gesture (SHOOT)
            if (currentGesture == "FIST" && currentTime - lastHitTime > 300) {
                zombie.health -= 25
                zombie.hitTime = currentTime
                lastHitTime = currentTime
                
                // Visual Bullet/Laser Effect
                paint.color = Color.YELLOW
                paint.strokeWidth = 8f
                canvas.drawLine(playerX, playerY, zombie.x, zombie.y, paint)
            }
            
            // Special Attack with TWO gesture
            if (currentGesture == "TWO") {
                zombie.health -= 1
            }

            // Death
            if (zombie.health <= 0) {
                iterator.remove()
                score += 10
                lastScoreTime = currentTime
            }
        }
        
        // Special Attack Visuals
        if (currentGesture == "TWO") {
            paint.color = Color.MAGENTA
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 5f
            canvas.drawCircle(playerX, playerY, 150f, paint)
            paint.style = Paint.Style.FILL // Reset
        }

        // Draw zombies
        zombies.forEach { zombie ->
            if (currentTime - zombie.hitTime < 100) {
                paint.color = Color.RED
                canvas.drawColor(Color.argb(40, 255, 0, 0)) // Screen flash on hit
            } else {
                paint.color = Color.GREEN
            }
            canvas.drawCircle(zombie.x, zombie.y, 40f, paint)
            
            paint.color = Color.RED
            canvas.drawRect(zombie.x - 20, zombie.y - 60, zombie.x + 20, zombie.y - 50, paint)
            paint.color = Color.GREEN
            canvas.drawRect(zombie.x - 20, zombie.y - 60, zombie.x - 20 + (zombie.health / 100f * 40), zombie.y - 50, paint)
        }

        if (shieldActive) {
            val pulse = (sin(currentTime / 100.0) * 10).toFloat()
            paint.color = Color.argb(100, 0, 255, 255)
            canvas.drawCircle(playerX, playerY, 80f + pulse, paint)
        }

        // Player damage feedback
        if (currentTime - lastDamageTime < 200) {
            paint.color = Color.RED
            canvas.drawCircle(playerX, playerY, 50f, paint)
        } else {
            paint.color = Color.BLUE
            canvas.drawCircle(playerX, playerY, 30f, paint)
        }

        // UI
        paint.color = Color.WHITE
        paint.textSize = 40f
        paint.textAlign = Paint.Align.LEFT
        canvas.drawText("Health: $playerHealth", 50f, 100f, paint)
        canvas.drawText("Score: $score", 50f, 160f, paint)
        
        if (currentTime - lastScoreTime < 500) {
            paint.color = Color.YELLOW
            paint.textSize = 50f
            canvas.drawText("+10", playerX + 40, playerY - 80, paint)
        }

        if (playerHealth <= 0) {
            gameState = GameState.GAME_OVER
        }
    }
}
