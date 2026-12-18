package com.example.snakegame

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.MotionEvent
import kotlin.math.abs

class GameView(context: Context, attrs: AttributeSet?) : GameSurface(context, attrs) {
    private val gridSize = 20
    private val snake = mutableListOf<Int>()
    private var direction = Direction.RIGHT
    private var nextDirection = Direction.RIGHT
    private var food = 0
    private var elapsed = 0L
    private var score = 0
    private var gameOver = false
    private var gameWin = false
    private var startX = 0f
    private var startY = 0f

    init {
        resetGame()
    }

    fun resetGame() {
        synchronized(lock) {
            val center = gridSize / 2 * gridSize + gridSize / 2
            snake.clear()
            snake.addAll(listOf(center, center - 1, center - 2))
            direction = Direction.RIGHT
            nextDirection = direction
            score = 0
            elapsed = 0
            gameOver = false
            gameWin = false
            placeFood()
        }
    }

    private fun placeFood() {
        val occupied = snake.toSet()
        val free = (0 until gridSize * gridSize).filterNot { it in occupied }
        food = free.randomOrNull() ?: -1
        gameWin = food == -1
    }

    override fun update(delta: Long) {
        if (gameOver || gameWin) return
        elapsed += delta
        if (elapsed < 185L) return
        elapsed -= 185L
        direction = nextDirection
        val x = snake.first() % gridSize + direction.dx
        val y = snake.first() / gridSize + direction.dy
        val head = y * gridSize + x
        if (x !in 0 until gridSize || y !in 0 until gridSize ||
            head in snake && head != snake.last()
        ) {
            gameOver = true
            return
        }
        snake.add(0, head)
        if (head == food) {
            score++
            placeFood()
        } else {
            snake.removeAt(snake.lastIndex)
        }
    }

    override fun render(canvas: Canvas) {
        canvas.drawColor(0xFF091932.toInt())
        val cell = field.width() / gridSize
        paint.style = Paint.Style.FILL
        paint.color = 0xFF102644.toInt()
        canvas.drawRect(field, paint)
        paint.color = 0x669DAFC4
        paint.strokeWidth = unit
        for (index in 1 until gridSize) {
            val x = field.left + index * cell
            val y = field.top + index * cell
            canvas.drawLine(x, field.top, x, field.bottom, paint)
            canvas.drawLine(field.left, y, field.right, y, paint)
        }
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f * unit
        paint.color = 0xFF55D8FF.toInt()
        canvas.drawRect(field, paint)
        paint.style = Paint.Style.FILL
        snake.forEachIndexed { index, position ->
            val x = field.left + position % gridSize * cell
            val y = field.top + position / gridSize * cell
            val gap = cell * 0.06f
            paint.color = if (index == 0) 0xFFB4FA53.toInt() else 0xFF25CA73.toInt()
            canvas.drawRoundRect(x + gap, y + gap, x + cell - gap, y + cell - gap,
                cell * 0.22f, cell * 0.22f, paint)
            if (index == 0) {
                paint.color = 0xFF123629.toInt()
                for (side in listOf(-1, 1)) {
                    val eyeX = x + cell * (0.5f + direction.dx * 0.19f + direction.dy * side * 0.19f)
                    val eyeY = y + cell * (0.5f + direction.dy * 0.19f + direction.dx * side * 0.19f)
                    canvas.drawCircle(eyeX, eyeY, cell * 0.08f, paint)
                }
            }
        }
        if (food >= 0) {
            paint.color = 0xFFFF435A.toInt()
            canvas.drawCircle(field.left + (food % gridSize + 0.5f) * cell,
                field.top + (food / gridSize + 0.5f) * cell, cell * 0.43f, paint)
        }
        paint.setShadowLayer(5f, 0f, 3f, Color.BLACK)
        label(canvas, "Счёт: $score", w / 2f, field.top - 37f * unit, 25f * unit)
        paint.clearShadowLayer()
        if (gameOver) message(canvas, "GAME OVER", 0xFFFF475B.toInt())
        if (gameWin) message(canvas, "ПОБЕДА!", 0xFFB4FA53.toInt())
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                startX = event.x
                startY = event.y
            }
            MotionEvent.ACTION_UP -> {
                val dx = event.x - startX
                val dy = event.y - startY
                if (maxOf(abs(dx), abs(dy)) < 14f * density) return true
                val turn = if (abs(dx) > abs(dy)) {
                    if (dx > 0) Direction.RIGHT else Direction.LEFT
                } else {
                    if (dy > 0) Direction.DOWN else Direction.UP
                }
                synchronized(lock) {
                    if (turn.dx * direction.dx + turn.dy * direction.dy == 0) nextDirection = turn
                }
            }
        }
        return true
    }
}
