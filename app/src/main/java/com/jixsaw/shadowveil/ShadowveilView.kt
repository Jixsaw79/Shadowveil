package com.jixsaw.shadowveil

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

class ShadowveilView(context: Context) : View(context) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val worldW = 2700f
    private var mode = 0 // 0 title, 1 playing, 2 paused, 3 dead, 4 won
    private var px = 110f
    private var py = 350f
    private var vx = 0f
    private var vy = 0f
    private var camera = 0f
    private var hp = 3
    private var coins = 0
    private var checkpoint = 110f
    private var facing = 1
    private var grounded = true
    private var attackTime = 0f
    private var invuln = 0f
    private var elapsed = 0f
    private var last = 0L
    private var left = false
    private var right = false
    private var jump = false
    private var attack = false
    private val enemies = mutableListOf(Enemy(620f), Enemy(1050f), Enemy(1580f), Enemy(2050f))
    private val pickups = mutableListOf(700f, 1160f, 1480f, 1880f, 2260f)
    private val stars = List(90) { Pair(Random.nextFloat() * 960f, Random.nextFloat() * 300f) }

    private data class Enemy(var x: Float, var hp: Int = 2, var dir: Int = -1, var alive: Boolean = true, var hitFlash: Float = 0f)

    init { isFocusable = true }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val sx = width / 960f
        val sy = height / 540f
        canvas.save()
        canvas.scale(sx, sy)
        val now = System.nanoTime()
        val dt = if (last == 0L) 0f else min(0.033f, (now - last) / 1_000_000_000f)
        last = now
        if (mode == 1) update(dt)
        drawWorld(canvas)
        when (mode) {
            0 -> drawTitle(canvas)
            1 -> drawHud(canvas)
            2 -> { drawHud(canvas); drawPanel(canvas, "PAUSED", "Tap RESUME to continue", "RESUME") }
            3 -> drawPanel(canvas, "YOU HAVE FALLEN", "The veil claims another soul", "RETRY")
            4 -> drawPanel(canvas, "CHAPTER CLEARED", "You survived the Shattered Hollow", "PLAY AGAIN")
        }
        canvas.restore()
        postInvalidateDelayed(16)
    }

    private fun update(dt: Float) {
        elapsed += dt
        if (attackTime > 0f) attackTime -= dt
        if (invuln > 0f) invuln -= dt
        val accel = 850f
        vx = when { left && !right -> -220f; right && !left -> 220f; else -> 0f }
        if (vx != 0f) facing = if (vx > 0) 1 else -1
        if (jump && grounded) { vy = -520f; grounded = false }
        jump = false
        px = (px + vx * dt).coerceIn(35f, worldW - 80f)
        vy += 1250f * dt
        py += vy * dt
        if (py >= 350f) { py = 350f; vy = 0f; grounded = true }
        if (px > 1280f && checkpoint < 1200f) checkpoint = 1320f
        if (attack && attackTime <= 0f) {
            attackTime = 0.28f
            enemies.filter { it.alive && abs(it.x - (px + facing * 48f)) < 82f && abs(it.x - px) < 125f }
                .forEach { it.hp--; it.hitFlash = 0.18f; if (it.hp <= 0) { it.alive = false; coins += 2 } }
        }
        attack = false
        enemies.forEach { e ->
            if (e.alive) {
                if (abs(e.x - px) < 270f) e.x += e.dir * 42f * dt
                if (e.x < 560f || e.x > min(worldW - 150f, px + 420f)) e.dir *= -1
                if (abs(e.x - px) < 42f && abs(py - 350f) < 55f && invuln <= 0f) {
                    hp--; invuln = 1.1f; vx = -facing * 100f
                    if (hp <= 0) mode = 3
                }
                e.hitFlash = max(0f, e.hitFlash - dt)
            }
        }
        pickups.toList().forEach { x -> if (abs(px - x) < 34f) { coins++; pickups.remove(x) } }
        camera = (px - 340f).coerceIn(0f, worldW - 960f)
        if (px > 2500f) mode = 4
    }

    private fun color(c: Int) { p.color = c; p.style = Paint.Style.FILL }
    private fun rect(c: Canvas, x: Float, y: Float, w: Float, h: Float, col: Int) { color(col); c.drawRect(x, y, x + w, y + h, p) }
    private fun text(c: Canvas, s: String, x: Float, y: Float, size: Float, col: Int, align: Paint.Align = Paint.Align.LEFT) {
        color(col); p.typeface = android.graphics.Typeface.create("monospace", android.graphics.Typeface.BOLD); p.textSize = size; p.textAlign = align; c.drawText(s, x, y, p)
    }

    private fun drawWorld(c: Canvas) {
        rect(c, 0f, 0f, 960f, 540f, Color.rgb(10, 13, 25))
        stars.forEach { (x, y) -> rect(c, x, y, 2f, 2f, Color.rgb(105, 117, 150)) }
        // distant ruined skyline
        for (i in 0..12) {
            val x = i * 105f - (camera * 0.22f % 105f)
            rect(c, x, 220f + (i % 3) * 24f, 58f, 180f, Color.rgb(22, 28, 46))
            rect(c, x + 12f, 198f + (i % 3) * 24f, 7f, 26f, Color.rgb(34, 43, 65))
            rect(c, x + 35f, 240f + (i % 2) * 18f, 5f, 22f, Color.rgb(43, 47, 68))
        }
        // moon
        color(Color.rgb(90, 100, 125)); c.drawCircle(790f, 105f, 43f, p)
        color(Color.rgb(10, 13, 25)); c.drawCircle(810f, 91f, 39f, p)
        c.save(); c.translate(-camera, 0f)
        // ground and platforms
        rect(c, 0f, 405f, worldW, 135f, Color.rgb(29, 32, 43))
        rect(c, 0f, 405f, worldW, 8f, Color.rgb(93, 76, 83))
        for (i in 0..53) {
            val x = i * 52f
            rect(c, x, 425f + (i % 3) * 18f, 28f, 3f, Color.rgb(48, 48, 60))
            rect(c, x + 17f, 468f + (i % 2) * 13f, 15f, 2f, Color.rgb(56, 48, 59))
        }
        // floating ledges
        listOf(430f to 320f, 890f to 285f, 1360f to 325f, 1770f to 280f, 2150f to 315f).forEach { (x, y) ->
            rect(c, x, y, 150f, 13f, Color.rgb(65, 58, 75))
            rect(c, x, y, 150f, 3f, Color.rgb(140, 93, 105))
        }
        // spikes
        for (x in listOf(820f, 1240f, 1710f, 2130f)) {
            for (i in 0..3) {
                color(Color.rgb(164, 91, 104))
                val path = android.graphics.Path().apply { moveTo(x + i * 17f, 405f); lineTo(x + 8f + i * 17f, 378f); lineTo(x + 16f + i * 17f, 405f); close() }
                c.drawPath(path, p)
            }
        }
        // checkpoint
        rect(c, 1320f, 310f, 7f, 95f, Color.rgb(104, 67, 89))
        color(Color.rgb(215, 115, 145)); c.drawCircle(1323f, 306f, 10f, p)
        // coins
        pickups.forEach { x ->
            color(Color.rgb(245, 194, 91)); c.drawCircle(x, 365f, 9f, p)
            color(Color.rgb(255, 228, 151)); c.drawCircle(x - 2f, 362f, 3f, p)
        }
        // portal
        color(Color.rgb(85, 49, 119)); c.drawOval(RectF(2510f, 292f, 2590f, 410f), p)
        color(Color.rgb(166, 103, 213)); p.style = Paint.Style.STROKE; p.strokeWidth = 5f; c.drawOval(RectF(2518f, 300f, 2582f, 405f), p); p.style = Paint.Style.FILL
        // enemies
        enemies.filter { it.alive }.forEach { e ->
            val ex = e.x
            rect(c, ex - 15f, 367f, 30f, 38f, if (e.hitFlash > 0f) Color.WHITE else Color.rgb(112, 55, 75))
            rect(c, ex - 19f, 360f, 38f, 15f, Color.rgb(72, 40, 63))
            rect(c, ex - 8f, 373f, 5f, 5f, Color.rgb(255, 91, 107))
            rect(c, ex + 4f, 373f, 5f, 5f, Color.rgb(255, 91, 107))
            rect(c, ex - 12f, 400f, 9f, 7f, Color.rgb(35, 29, 43)); rect(c, ex + 4f, 400f, 9f, 7f, Color.rgb(35, 29, 43))
        }
        // hero
        if (invuln <= 0f || (elapsed * 12).toInt() % 2 == 0) {
            rect(c, px - 12f, py - 35f, 24f, 35f, Color.rgb(61, 91, 117))
            rect(c, px - 10f, py - 47f, 20f, 17f, Color.rgb(194, 169, 151))
            rect(c, px - 13f, py - 51f, 26f, 8f, Color.rgb(28, 25, 39))
            rect(c, px + facing * 3f, py - 41f, 4f, 4f, Color.rgb(231, 190, 128))
            rect(c, px - 10f, py - 3f, 8f, 8f, Color.rgb(24, 25, 38)); rect(c, px + 3f, py - 3f, 8f, 8f, Color.rgb(24, 25, 38))
            if (attackTime > 0f) {
                color(Color.rgb(210, 218, 226)); p.strokeWidth = 5f
                c.drawLine(px + facing * 13f, py - 24f, px + facing * 58f, py - 48f, p)
            }
        }
        c.restore()
        // subtle vignette bands
        rect(c, 0f, 0f, 960f, 5f, Color.rgb(5, 7, 15))
    }

    private fun drawHud(c: Canvas) {
        text(c, "SHATTERED HOLLOW", 28f, 35f, 17f, Color.rgb(203, 190, 197))
        text(c, "◆ $coins", 28f, 62f, 17f, Color.rgb(242, 195, 103))
        for (i in 0..2) text(c, if (i < hp) "♥" else "·", 865f + i * 25f, 38f, 24f, if (i < hp) Color.rgb(222, 91, 113) else Color.GRAY)
        button(c, 884f, 76f, 52f, 40f, "Ⅱ")
        // touch controls
        button(c, 30f, 435f, 66f, 66f, "◀")
        button(c, 108f, 435f, 66f, 66f, "▶")
        button(c, 770f, 435f, 72f, 66f, "JUMP")
        button(c, 860f, 435f, 72f, 66f, "HIT")
    }

    private fun button(c: Canvas, x: Float, y: Float, w: Float, h: Float, label: String) {
        color(Color.argb(165, 35, 39, 57)); c.drawRoundRect(RectF(x, y, x + w, y + h), 10f, 10f, p)
        p.style = Paint.Style.STROKE; p.strokeWidth = 2f; p.color = Color.rgb(119, 103, 130); c.drawRoundRect(RectF(x, y, x + w, y + h), 10f, 10f, p); p.style = Paint.Style.FILL
        text(c, label, x + w / 2f, y + h / 2f + 7f, if (label.length > 2) 13f else 23f, Color.rgb(222, 216, 224), Paint.Align.CENTER)
    }

    private fun drawTitle(c: Canvas) {
        color(Color.argb(190, 7, 9, 18)); c.drawRect(0f, 0f, 960f, 540f, p)
        text(c, "SHADOWVEIL", 480f, 205f, 58f, Color.rgb(215, 193, 205), Paint.Align.CENTER)
        text(c, "A KINGDOM LOST BENEATH THE VEIL", 480f, 246f, 16f, Color.rgb(150, 130, 151), Paint.Align.CENTER)
        button(c, 380f, 320f, 200f, 62f, "BEGIN")
        text(c, "MOVE  •  JUMP  •  STRIKE  •  SURVIVE", 480f, 435f, 14f, Color.rgb(129, 127, 151), Paint.Align.CENTER)
    }

    private fun drawPanel(c: Canvas, title: String, subtitle: String, action: String) {
        color(Color.argb(205, 6, 8, 17)); c.drawRect(0f, 0f, 960f, 540f, p)
        text(c, title, 480f, 220f, 35f, Color.rgb(218, 194, 205), Paint.Align.CENTER)
        text(c, subtitle, 480f, 260f, 15f, Color.rgb(156, 143, 160), Paint.Align.CENTER)
        button(c, 370f, 310f, 220f, 62f, action)
    }

    private fun reset() {
        px = 110f; py = 350f; vx = 0f; vy = 0f; camera = 0f; hp = 3; coins = 0; checkpoint = 110f
        enemies.clear(); enemies.addAll(listOf(Enemy(620f), Enemy(1050f), Enemy(1580f), Enemy(2050f)))
        pickups.clear(); pickups.addAll(listOf(700f, 1160f, 1480f, 1880f, 2260f))
        mode = 1
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val x = event.x * 960f / width
        val y = event.y * 540f / height
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                if (mode == 0 || mode == 3 || mode == 4) {
                    if (mode == 0) reset() else reset()
                } else if (mode == 2) mode = 1
                else if (x > 870f && y < 130f) mode = 2
                else if (y > 420f && x < 95f) left = true
                else if (y > 420f && x < 190f) right = true
                else if (y > 420f && x > 740f && x < 850f) jump = true
                else if (y > 420f && x >= 850f) attack = true
                else if (x < 110f) left = true else if (x < 210f) right = true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_CANCEL -> {
                left = false; right = false
            }
        }
        return true
    }
}
