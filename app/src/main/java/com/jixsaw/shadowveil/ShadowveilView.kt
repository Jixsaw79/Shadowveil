package com.jixsaw.shadowveil

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Rect
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

class ShadowveilView(context: Context) : View(context) {
    companion object {
        private const val W = 960f
        private const val H = 540f
        private const val WORLD = 6200f
        private const val FLOOR = 430f
        private const val MENU = 0
        private const val PLAYING = 1
        private const val PAUSED = 2
        private const val HOW_TO = 3
        private const val SETTINGS = 4
        private const val CREDITS = 5
        private const val DEAD = 6
        private const val WON = 7
        private const val LEVEL_SELECT = 8
        private const val LEFT = 1
        private const val RIGHT = 2
        private const val JUMP = 3
        private const val ATTACK = 4
    }

    private val paint = Paint().apply { isAntiAlias = false; isFilterBitmap = false; style = Paint.Style.FILL }
    private val knightBitmap by lazy { BitmapFactory.decodeStream(context.assets.open("knight.webp")) }
    private val smooth = Paint(Paint.ANTI_ALIAS_FLAG)
    private val random = Random(79)
    private var state = MENU
    private var currentLevel = 0
    private var unlockedLevel = 0
    private val levelNames = listOf("SHATTERED HOLLOW", "WRAITHWOOD", "ELDERGROVE", "THE FORGOTTEN SHRINE")
    private val bossNames = listOf("THE HOLLOW WARDEN", "THE ROOTBOUND COLOSSUS", "THE PALE MATRIARCH", "THE ONI SHOGUN")
    private val bossMaxHp = listOf(22, 26, 30, 34)
    private var previousFrame = 0L
    private var elapsed = 0f
    private var camera = 0f
    private var playerX = 150f
    private var playerY = FLOOR
    private var previousY = FLOOR
    private var velocityY = 0f
    private var facing = 1
    private var health = 5
    private var souls = 0
    private var checkpointX = 150f
    private var grounded = true
    private var jumpQueued = false
    private var attackTimer = 0f
    private var attackCooldown = 0f
    private var hurtTimer = 0f
    private var moveLeft = false
    private var moveRight = false
    private var soundOn = true
    private var shake = 0f
    private var menuSelection = 0
    private var lastWidth = 0
    private var lastHeight = 0
    private val pointers = mutableMapOf<Int, Int>()
    private val stars = List(115) { Pair(random.nextFloat() * 1500f, random.nextFloat() * 280f) }
    private val platforms = listOf(
        Platform(520f, 352f, 150f), Platform(920f, 315f, 155f),
        Platform(1330f, 350f, 170f), Platform(1850f, 310f, 170f),
        Platform(2310f,350f,170f), Platform(2780f,315f,170f), Platform(3220f,345f,180f), Platform(3650f,300f,170f), Platform(4070f,340f,190f), Platform(4510f,292f,180f), Platform(4930f,335f,190f), Platform(5350f,300f,170f)
    )
    private val spikes = listOf(790f,1120f,1640f,2160f,2630f,3100f,3520f,3900f,4380f,4770f,5200f,5520f)
    private val enemies = mutableListOf<Enemy>()
    private val hitThisSwing = mutableSetOf<Float>()
    private val pickups = mutableListOf<Pickup>()

    private data class Platform(val x: Float, val top: Float, val width: Float)
    private data class Enemy(
        var x: Float, val home: Float, var hp: Int = 3, var direction: Int = -1,
        var alive: Boolean = true, var hitFlash: Float = 0f, var attackFlash: Float = 0f, val kind: Int = 0, val boss: Boolean = false, var cooldown: Float = 0.8f
    )
    private data class Projectile(var x: Float, var y: Float, var vx: Float, var vy: Float, var alive: Boolean = true)
    private val projectiles = mutableListOf<Projectile>()
    private data class Pickup(val x: Float, var taken: Boolean = false)

    init {
        isFocusable = true
        resetWorld()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        lastWidth = w
        lastHeight = h
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width == 0 || height == 0) return
        val now = System.nanoTime()
        val dt = if (previousFrame == 0L) 0f else ((now - previousFrame) / 1_000_000_000f).coerceIn(0f, 0.033f)
        previousFrame = now
        elapsed += dt
        if (state == PLAYING) update(dt)

        val scale = min(width / W, height / H)
        val offsetX = (width - W * scale) / 2f
        val offsetY = (height - H * scale) / 2f
        canvas.save()
        canvas.translate(offsetX, offsetY)
        canvas.scale(scale, scale)
        drawBackdrop(canvas)
        if (state == PLAYING || state == PAUSED || state == DEAD || state == WON) {
            drawLevel(canvas)
            drawPlayer(canvas)
            drawHud(canvas)
        }
        when (state) {
            MENU -> drawMainMenu(canvas)
            LEVEL_SELECT -> drawLevelSelect(canvas)
            HOW_TO -> drawInfoPanel(canvas, "HOW TO PLAY", listOf("MOVE  -  LEFT / RIGHT", "JUMP  -  CLEAR GAPS AND SPIKES", "STRIKE  -  FACE AN ENEMY AND ATTACK", "COLLECT LOST SOULS TO SCORE", "REACH THE GATE AT THE END"), "BACK")
            SETTINGS -> drawSettings(canvas)
            CREDITS -> drawInfoPanel(canvas, "THE MAKING OF SHADOWVEIL", listOf("A DARK-FANTASY SIDE-SCROLLER", "BUILT WITH KOTLIN AND ANDROID CANVAS", "NO GAME ENGINE REQUIRED", "ART AND CODE: JIXSAW"), "BACK")
            PAUSED -> drawPauseMenu(canvas)
            DEAD -> drawEndPanel(canvas, "YOU HAVE FALLEN", "The darkness has claimed another soul.", "RETRY")
            WON -> drawEndPanel(canvas, "THE VEIL IS BROKEN", "${levelNames[currentLevel]} is behind you.", "PLAY AGAIN")
        }
        canvas.restore()
        postInvalidateOnAnimation()
    }

    private fun c(value: Int) { paint.color = value; paint.style = Paint.Style.FILL }
    private fun rgb(r: Int, g: Int, b: Int) = Color.rgb(r, g, b)
    private fun rect(canvas: Canvas, x: Float, y: Float, w: Float, h: Float, color: Int) {
        c(color); canvas.drawRect(x, y, x + w, y + h, paint)
    }
    private fun roundRect(canvas: Canvas, x: Float, y: Float, w: Float, h: Float, radius: Float, color: Int, stroke: Boolean = false, sw: Float = 1f) {
        c(color)
        if (stroke) { paint.style = Paint.Style.STROKE; paint.strokeWidth = sw }
        canvas.drawRoundRect(RectF(x, y, x + w, y + h), radius, radius, paint)
        paint.style = Paint.Style.FILL
    }
    private fun circle(canvas: Canvas, x: Float, y: Float, radius: Float, color: Int) {
        c(color); canvas.drawCircle(x, y, radius, paint)
    }
    private fun line(canvas: Canvas, x1: Float, y1: Float, x2: Float, y2: Float, color: Int, width: Float) {
        c(color); paint.strokeWidth = width; paint.strokeCap = Paint.Cap.ROUND
        canvas.drawLine(x1, y1, x2, y2, paint)
    }
    private fun polygon(canvas: Canvas, points: FloatArray, color: Int) {
        c(color)
        val path = Path()
        path.moveTo(points[0], points[1])
        var i = 2
        while (i < points.size) { path.lineTo(points[i], points[i + 1]); i += 2 }
        path.close()
        canvas.drawPath(path, paint)
    }
    private fun label(canvas: Canvas, value: String, x: Float, y: Float, size: Float, color: Int, align: Paint.Align = Paint.Align.LEFT, bold: Boolean = true) {
        smooth.color = color
        smooth.textSize = size
        smooth.textAlign = align
        smooth.typeface = Typeface.create(if (bold) "serif" else "sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
        canvas.drawText(value, x, y, smooth)
    }

    private fun drawBackdrop(canvas: Canvas) {
        if (currentLevel != 0) { drawRegionBackdrop(canvas); return }
        rect(canvas, 0f, 0f, W, H, rgb(8, 10, 20))
        // Distant moon and its restrained halo.
        for (r in 5 downTo 1) circle(canvas, 765f, 118f, 57f + r * 13f, Color.argb(7, 151, 161, 193))
        circle(canvas, 765f, 118f, 54f, rgb(170, 174, 188))
        circle(canvas, 783f, 105f, 49f, rgb(8, 10, 20))
        circle(canvas, 743f, 96f, 2f, rgb(111, 119, 143))
        circle(canvas, 752f, 130f, 3f, rgb(111, 119, 143))
        stars.forEachIndexed { index, star ->
            val x = (star.first - camera * 0.08f) % 1500f
            val sx = if (x < 0f) x + 1500f else x
            val twinkle = if ((elapsed * 2f + index) % 4f > 2f) 150 else 105
            rect(canvas, sx, star.second, if (index % 7 == 0) 3f else 2f, if (index % 7 == 0) 3f else 2f, rgb(twinkle, twinkle, twinkle + 12))
        }
        // Layered mountain silhouettes.
        drawMountainLayer(canvas, 300f, 0.12f, rgb(18, 22, 37), 165f)
        drawMountainLayer(canvas, 350f, 0.22f, rgb(22, 25, 40), 115f)
        // Gothic city skyline, offset for parallax.
        canvas.save()
        canvas.translate(-(camera * 0.30f % 520f), 0f)
        for (i in -1..4) drawCastle(canvas, i * 520f + 270f, 0f, 0.78f + (i % 2) * 0.12f)
        canvas.restore()
        // Distant mist bands.
        for (i in 0..3) {
            val x = ((i * 290f - camera * 0.17f) % 1250f)
            roundRect(canvas, if (x < -260f) x + 1250f else x, 330f + i * 21f, 280f, 7f, 4f, Color.argb(18, 144, 147, 168))
        }
    }


    private fun drawRegionBackdrop(canvas: Canvas) {
        val base = when (currentLevel) { 1 -> rgb(7, 17, 22); 2 -> rgb(15, 9, 29); else -> rgb(12, 8, 25) }
        rect(canvas, 0f, 0f, W, H, base)
        val moon = when (currentLevel) { 1 -> rgb(135, 171, 163); 2 -> rgb(232, 190, 102); else -> rgb(190, 153, 213) }
        for (r in 4 downTo 1) circle(canvas, 760f, 118f, 58f + r * 16f, Color.argb(8, 190, 139, 210))
        circle(canvas, 760f, 118f, 57f, moon)
        circle(canvas, 781f, 103f, 52f, base)
        stars.forEach { star ->
            val x = (star.first - camera * 0.07f) % 1500f
            rect(canvas, if (x < 0f) x + 1500f else x, star.second, 2f, 2f, rgb(145, 143, 174))
        }
        for (layer in 0..2) {
            val shift = (camera * (0.10f + layer * 0.10f)) % 360f
            for (i in -1..4) {
                val x = i * 360f - shift
                if (currentLevel == 3) {
                    val col = if (layer == 0) rgb(24,16,39) else if (layer == 1) rgb(31,20,48) else rgb(42,27,57)
                    polygon(canvas, floatArrayOf(x,430f,x+35f,205f+layer*28f,x+75f,430f,x+105f,250f,x+160f,430f), col)
                    for (tier in 0..2) {
                        val yy = 250f + tier * 48f + layer * 12f
                        polygon(canvas, floatArrayOf(x+125f,yy,x+205f,yy-25f,x+285f,yy,x+270f,yy+8f,x+140f,yy+8f), col)
                    }
                } else {
                    val col = if (currentLevel == 1) {
                        if (layer == 0) rgb(12,31,34) else if (layer == 1) rgb(17,43,43) else rgb(25,55,51)
                    } else {
                        if (layer == 0) rgb(30,17,51) else if (layer == 1) rgb(47,23,66) else rgb(62,31,76)
                    }
                    val treeH = 155f + (i % 3) * 38f + layer * 25f
                    rect(canvas, x+100f, 430f-treeH*0.45f, 18f, treeH*0.45f, col)
                    polygon(canvas, floatArrayOf(x+109f,430f-treeH,x+28f,430f-treeH*0.30f,x+188f,430f-treeH*0.30f), col)
                    polygon(canvas, floatArrayOf(x+109f,430f-treeH*0.78f,x+5f,430f-treeH*0.10f,x+215f,430f-treeH*0.10f), col)
                    if (currentLevel == 2 && layer == 2) {
                        circle(canvas,x+65f,300f,22f,rgb(104,42,99))
                        circle(canvas,x+153f,326f,27f,rgb(119,47,105))
                    }
                }
            }
        }
        for (i in 0..12) {
            val x = (i * 91f - camera * 0.42f) % 1100f
            val sx = if (x < 0f) x + 1100f else x
            if (currentLevel == 3) {
                rect(canvas,sx,350f+(i%3)*19f,8f,18f,rgb(91,54,103))
                rect(canvas,sx+2f,354f+(i%3)*19f,4f,9f,rgb(218,150,105))
            } else circle(canvas,sx,300f+(i%5)*23f,2.5f,if(currentLevel==1) rgb(120,225,190) else rgb(238,151,210))
        }
    }

    private fun drawMountainLayer(canvas: Canvas, base: Float, speed: Float, color: Int, height: Float) {
        val shift = (camera * speed) % 360f
        for (i in -1..4) {
            val x = i * 360f - shift
            polygon(canvas, floatArrayOf(x, base + 145f, x + 125f, base - height, x + 250f, base + 35f, x + 360f, base - height * 0.35f, x + 440f, base + 145f), color)
        }
    }

    private fun drawCastle(canvas: Canvas, x: Float, y: Float, scale: Float) {
        canvas.save()
        canvas.translate(x, y)
        canvas.scale(scale, scale)
        val stone = rgb(25, 27, 42)
        val edge = rgb(40, 40, 57)
        rect(canvas, -100f, 250f, 205f, 180f, stone)
        rect(canvas, -78f, 208f, 42f, 222f, stone)
        rect(canvas, 35f, 180f, 55f, 250f, stone)
        polygon(canvas, floatArrayOf(-84f, 210f, -57f, 153f, -30f, 210f), edge)
        polygon(canvas, floatArrayOf(30f, 182f, 62f, 112f, 94f, 182f), edge)
        polygon(canvas, floatArrayOf(-105f, 254f, -82f, 223f, -59f, 254f), edge)
        rect(canvas, -70f, 280f, 9f, 34f, rgb(112, 70, 82))
        rect(canvas, 48f, 225f, 10f, 37f, rgb(126, 76, 87))
        rect(canvas, -7f, 315f, 24f, 62f, rgb(12, 14, 26))
        rect(canvas, -1f, 319f, 5f, 10f, rgb(180, 105, 111))
        canvas.restore()
    }

    private fun drawLevel(canvas: Canvas) {
        canvas.save()
        canvas.translate(-camera, 0f)
        when (currentLevel) {
            1 -> for (i in 0..10) { val x=i*330f+80f; rect(canvas,x,300f,15f,130f,rgb(23,42,42)); circle(canvas,x+6f,292f,44f,rgb(18,48,45)); circle(canvas,x-19f,319f,31f,rgb(20,56,49)); circle(canvas,x+29f,324f,35f,rgb(17,45,44)) }
            2 -> for (i in 0..15) { val x=i*230f+45f; circle(canvas,x,405f,23f,rgb(73,34,78)); circle(canvas,x+19f,394f,17f,rgb(105,42,91)); rect(canvas,x+4f,400f,3f,30f,rgb(62,43,73)) }
            3 -> for (i in 0..11) { val x=i*300f+50f; rect(canvas,x,350f,12f,80f,rgb(47,31,62)); rect(canvas,x-8f,346f,28f,6f,rgb(83,54,91)); rect(canvas,x-4f,368f,20f,3f,rgb(108,69,107)) }
        }
        // Far broken walls and tombstones.
        for (i in 0..17) {
            val x = i * 215f + 45f
            rect(canvas, x, 376f, 5f, 54f, rgb(38, 38, 51))
            rect(canvas, x - 12f, 376f, 29f, 5f, rgb(49, 45, 59))
            rect(canvas, x + 4f, 394f, 2f, 13f, rgb(82, 66, 80))
        }
        // Ground with layered stonework.
        val ground = when (currentLevel) { 1 -> rgb(20,34,34); 2 -> rgb(35,24,43); 3 -> rgb(31,23,39); else -> rgb(24,24,34) }
        val edge = when (currentLevel) { 1 -> rgb(67,91,76); 2 -> rgb(113,67,111); 3 -> rgb(100,72,112); else -> rgb(77,62,75) }
        rect(canvas, 0f, FLOOR, WORLD, H - FLOOR, ground)
        rect(canvas, 0f, FLOOR, WORLD, 7f, edge)
        rect(canvas, 0f, FLOOR + 7f, WORLD, 4f, rgb(43,39,52))
        for (i in 0..95) {
            val x = i * 39f
            rect(canvas, x, 451f + (i % 3) * 22f, 25f, 3f, rgb(43 + i % 8, 40, 51))
            rect(canvas, x + 14f, 477f + (i % 2) * 18f, 13f, 2f, rgb(50, 43, 54))
            if (i % 4 == 0) rect(canvas, x + 5f, 439f, 2f, 8f, rgb(62, 48, 61))
        }
        // Broken pillars and hanging roots.
        for (x in listOf(350f, 1010f, 1510f, 2020f, 2520f, 3020f)) {
            rect(canvas, x, 300f, 18f, 130f, rgb(32, 31, 45))
            rect(canvas, x - 5f, 296f, 28f, 7f, rgb(57, 49, 63))
            rect(canvas, x + 4f, 319f, 3f, 48f, rgb(46, 42, 56))
            line(canvas, x + 5f, 301f, x - 7f, 342f, rgb(47, 43, 55), 2f)
        }
        // Platforms with stone lips and undersides.
        platforms.forEach { platform ->
            rect(canvas, platform.x, platform.top, platform.width, 14f, rgb(64, 56, 68))
            rect(canvas, platform.x, platform.top, platform.width, 4f, rgb(129, 91, 99))
            rect(canvas, platform.x + 12f, platform.top + 14f, platform.width - 24f, 8f, rgb(34, 32, 45))
            for (i in 0..3) rect(canvas, platform.x + 18f + i * 34f, platform.top + 7f, 2f, 4f, rgb(91, 72, 83))
        }
        // Spiked floor traps.
        spikes.forEach { x ->
            for (i in 0..4) {
                polygon(canvas, floatArrayOf(x + i * 15f, FLOOR + 1f, x + 7.5f + i * 15f, FLOOR - 26f, x + 15f + i * 15f, FLOOR + 1f), rgb(139, 92, 105))
                line(canvas, x + 7.5f + i * 15f, FLOOR - 21f, x + 7.5f + i * 15f, FLOOR - 4f, rgb(194, 140, 145), 1f)
            }
        }
        // Rotating pendulum saws: visible teeth and a moving vertical arc.
        for (i in 0..5) {
            val sx=1180f+i*850f
            val sy=260f+kotlin.math.sin(elapsed*2.6f+i)*17f
            line(canvas,sx,205f,sx,sy-22f,rgb(83,72,83),3f)
            circle(canvas,sx,sy,22f,rgb(59,48,62))
            circle(canvas,sx,sy,13f,rgb(145,111,126))
            for(a in 0..7) {
                val angle=elapsed*4f+a*0.785f
                line(canvas,sx+kotlin.math.cos(angle)*10f,sy+kotlin.math.sin(angle)*10f,sx+kotlin.math.cos(angle)*29f,sy+kotlin.math.sin(angle)*29f,rgb(211,186,193),4f)
            }
        }
        // Checkpoint obelisk.
        rect(canvas, 1710f, 332f, 9f, 98f, rgb(74, 48, 70))
        polygon(canvas, floatArrayOf(1704f, 337f, 1714f, 316f, 1725f, 337f), rgb(111, 69, 92))
        for (r in 3 downTo 1) circle(canvas, 1714f, 316f, 8f + r * 5f, Color.argb(13, 221, 105, 155))
        circle(canvas, 1714f, 316f, 7f, rgb(218, 113, 157))
        label(canvas, "CHECKPOINT", 1714f, 300f, 10f, rgb(173, 130, 154), Paint.Align.CENTER)
        // Soul fragments.
        pickups.filter { !it.taken }.forEachIndexed { index, item ->
            val bob = kotlin.math.sin(elapsed * 3f + index) * 5f
            canvas.save()
            canvas.rotate(45f, item.x, 375f + bob)
            rect(canvas, item.x - 6f, 369f + bob, 12f, 12f, rgb(227, 182, 118))
            rect(canvas, item.x - 2f, 373f + bob, 4f, 4f, rgb(255, 230, 174))
            canvas.restore()
            circle(canvas, item.x, 375f + bob, 14f, Color.argb(18, 245, 193, 129))
        }
        // Ancient gate at the end of the route.
        for (r in 3 downTo 1) {
            c(Color.argb(12, 172, 111, 220))
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 7f
            canvas.drawOval(RectF(5900f - r * 5f, 276f - r * 5f, 5995f + r * 5f, 433f + r * 5f), paint)
            paint.style = Paint.Style.FILL
        }
        c(rgb(64, 42, 91)); canvas.drawOval(RectF(5900f, 276f, 5995f, 433f), paint)
        c(rgb(18, 16, 31)); canvas.drawOval(RectF(5912f, 287f, 5983f, 422f), paint)
        line(canvas, 5918f, 407f, 5978f, 301f, rgb(139, 96, 182), 3f)
        line(canvas, 5977f, 407f, 5920f, 302f, rgb(139, 96, 182), 2f)
        // Enemy patrols.
        enemies.filter { it.alive }.forEach { if (it.boss) drawLevelBoss(canvas, it) else drawHumanEnemy(canvas, it) }
        projectiles.forEach { shot ->
            circle(canvas,shot.x,shot.y,11f,Color.argb(65,245,70,110))
            circle(canvas,shot.x,shot.y,5f,rgb(244,92,125))
        }
        canvas.restore()
    }

    private fun drawLevelBoss(canvas: Canvas, e: Enemy) {
        when (currentLevel) {
            0 -> drawWraith(canvas, e)
            1 -> drawRootboundBoss(canvas, e)
            2 -> drawMatriarchBoss(canvas, e)
            else -> drawOniBoss(canvas, e)
        }
    }

    private fun drawRootboundBoss(canvas: Canvas, e: Enemy) {
        val x=e.x; val pulse=kotlin.math.sin(elapsed*3f)*4f
        canvas.save(); canvas.translate(x,0f)
        c(Color.argb(120,0,0,0)); canvas.drawOval(RectF(-62f,410f,62f,420f),paint)
        line(canvas,-25f,365f,-49f,405f,rgb(67,57,48),18f); line(canvas,28f,365f,51f,405f,rgb(67,57,48),18f)
        polygon(canvas,floatArrayOf(-48f,350f,-36f,318f,-20f,300f,18f,298f,42f,325f,49f,375f,20f,394f,-34f,389f),rgb(65,70,52))
        polygon(canvas,floatArrayOf(-31f,333f,-20f,309f,9f,307f,30f,331f,22f,370f,-22f,374f),rgb(91,83,58))
        line(canvas,-26f,330f,-51f,286f,rgb(83,69,48),10f); line(canvas,-51f,286f,-66f,268f,rgb(83,69,48),6f)
        line(canvas,27f,330f,52f,282f,rgb(83,69,48),10f); line(canvas,52f,282f,72f,261f,rgb(83,69,48),6f)
        line(canvas,-8f,312f,-19f,275f,rgb(91,74,49),7f); line(canvas,12f,311f,25f,270f,rgb(91,74,49),7f)
        circle(canvas,0f,350f+pulse,15f,rgb(29,110,83)); circle(canvas,0f,350f+pulse,7f,rgb(119,255,177))
        circle(canvas,-14f,326f,4f,rgb(137,255,174)); circle(canvas,15f,326f,4f,rgb(137,255,174))
        for(i in 0..4) line(canvas,-30f+i*14f,378f,-25f+i*14f,394f,rgb(39,52,43),3f)
        canvas.restore()
    }

    private fun drawMatriarchBoss(canvas: Canvas, e: Enemy) {
        val x=e.x; val hover=kotlin.math.sin(elapsed*3.2f)*9f
        canvas.save(); canvas.translate(x,hover)
        c(Color.argb(100,0,0,0)); canvas.drawOval(RectF(-52f,414f,52f,422f),paint)
        for(side in listOf(-1f,1f)) {
            line(canvas,side*20f,350f,side*48f,377f,rgb(72,49,83),9f)
            line(canvas,side*48f,377f,side*67f,406f,rgb(120,85,137),5f)
            line(canvas,side*17f,365f,side*45f,400f,rgb(72,49,83),7f)
            polygon(canvas,floatArrayOf(side*44f,398f,side*79f,409f,side*53f,414f),rgb(202,164,211))
        }
        polygon(canvas,floatArrayOf(-30f,355f,-40f,320f,-22f,298f,0f,290f,24f,301f,40f,326f,28f,367f,0f,385f),rgb(59,42,76))
        polygon(canvas,floatArrayOf(-21f,323f,-15f,304f,0f,299f,16f,306f,23f,327f,9f,348f,-12f,346f),rgb(128,82,132))
        polygon(canvas,floatArrayOf(-26f,308f,-45f,275f,-18f,289f,0f,262f,18f,289f,44f,273f,25f,312f),rgb(84,55,105))
        circle(canvas,-8f,322f,4f,rgb(255,193,102)); circle(canvas,9f,322f,4f,rgb(255,193,102))
        polygon(canvas,floatArrayOf(-13f,340f,0f,350f,14f,340f,7f,360f,-7f,360f),rgb(35,24,43))
        for(i in 0..3) line(canvas,-25f+i*16f,365f,-18f+i*16f,390f,rgb(161,120,173),3f)
        canvas.restore()
    }

    private fun drawOniBoss(canvas: Canvas, e: Enemy) {
        val x=e.x; val swing=if(e.attackFlash>0f) kotlin.math.sin(elapsed*24f)*16f else 0f
        canvas.save(); canvas.translate(x,0f)
        c(Color.argb(120,0,0,0)); canvas.drawOval(RectF(-48f,410f,51f,420f),paint)
        line(canvas,-18f,365f,-25f,405f,rgb(54,39,43),15f); line(canvas,18f,365f,28f,405f,rgb(54,39,43),15f)
        polygon(canvas,floatArrayOf(-34f,325f,-28f,304f,27f,304f,39f,339f,29f,382f,-29f,382f),rgb(60,43,49))
        polygon(canvas,floatArrayOf(-27f,318f,-19f,309f,20f,309f,29f,338f,19f,365f,-20f,365f),rgb(109,67,65))
        for(i in 0..3) line(canvas,-23f+i*14f,323f,-19f+i*14f,365f,rgb(42,34,43),4f)
        polygon(canvas,floatArrayOf(-24f,309f,-35f,282f,-13f,294f,-8f,268f,8f,268f,15f,294f,34f,278f,25f,311f),rgb(74,55,65))
        polygon(canvas,floatArrayOf(-17f,310f,-12f,293f,12f,293f,20f,313f,14f,337f,-15f,337f),rgb(38,31,41))
        circle(canvas,-8f,318f,4f,rgb(255,83,78)); circle(canvas,9f,318f,4f,rgb(255,83,78))
        line(canvas,24f,337f,42f,365f,rgb(70,49,54),11f); line(canvas,40f,365f,82f,378f+swing,rgb(94,76,81),7f)
        polygon(canvas,floatArrayOf(76f,371f,116f,380f,76f,389f),rgb(184,170,174))
        line(canvas,-25f,338f,-45f,370f,rgb(64,45,51),10f)
        canvas.restore()
    }

    private fun drawHumanEnemy(canvas: Canvas, e: Enemy) {
        val x=e.x
        val stride=kotlin.math.sin(elapsed*9f+e.home)*7f
        val dir=if(e.direction==0) -1 else e.direction
        val body=when(e.kind){0->rgb(65,42,58);1->rgb(39,57,68);2->rgb(77,37,48);else->rgb(74,68,58)}
        val trim=when(e.kind){0->rgb(153,72,91);1->rgb(80,173,190);2->rgb(205,68,103);else->rgb(190,155,93)}
        canvas.save(); canvas.translate(x,0f); canvas.scale(dir.toFloat(),1f)
        c(Color.argb(110,0,0,0)); canvas.drawOval(RectF(-23f,408f,25f,416f),paint)
        line(canvas,-8f,378f,-12f+stride,404f,body,11f); line(canvas,-12f+stride,404f,-22f+stride,407f,rgb(27,24,34),8f)
        line(canvas,9f,378f,14f-stride,402f,body,11f); line(canvas,14f-stride,402f,24f-stride,407f,rgb(27,24,34),8f)
        polygon(canvas,floatArrayOf(-17f,337f,12f,331f,23f,350f,17f,384f,-15f,384f,-23f,353f),body)
        polygon(canvas,floatArrayOf(-13f,341f,9f,338f,16f,357f,8f,376f,-11f,376f,-18f,354f),trim)
        line(canvas,-8f,344f,0f,369f,rgb(31,28,39),3f); line(canvas,7f,344f,0f,369f,rgb(31,28,39),3f)
        rect(canvas,-16f,378f,31f,5f,rgb(27,24,33)); circle(canvas,1f,380f,3f,trim)
        circle(canvas,-19f,345f,10f,trim)
        val attacking = e.attackFlash > 0f
        val attackPhase = if (attacking) (1f - e.attackFlash / 0.82f).coerceIn(0f, 1f) else 0f
        if (e.kind == 1) {
            // Archer visibly raises and draws its bow before releasing a bolt.
            val draw = if (attacking) 12f * kotlin.math.sin(attackPhase * Math.PI.toFloat()).coerceAtLeast(0f) else 0f
            line(canvas,17f,347f,28f,362f,body,9f)
            line(canvas,28f,362f,43f,365f+draw,body,6f)
            line(canvas,43f,345f,43f,385f,trim,3f)
            line(canvas,43f,345f,54f,365f,trim,2f)
            line(canvas,54f,365f,43f,385f,trim,2f)
            line(canvas,31f,365f,55f-draw,365f, rgb(207,190,171),2f)
        } else if (e.kind == 2) {
            // Assassin winds the hooked blade back, then cuts across the player.
            val reach = if (attacking) 23f + attackPhase * 20f else 0f
            line(canvas,17f,347f,27f,360f,body,9f)
            line(canvas,27f,360f,42f+reach,365f-attackPhase*13f,body,7f)
            polygon(canvas,floatArrayOf(39f+reach,359f-attackPhase*13f,62f+reach,350f-attackPhase*13f,53f+reach,372f,38f+reach,372f),trim)
            if (attacking) {
                c(Color.argb(165,220,95,133)); paint.style=Paint.Style.STROKE; paint.strokeWidth=3f
                canvas.drawArc(RectF(22f,326f,91f,397f),205f-attackPhase*75f,85f,false,paint); paint.style=Paint.Style.FILL
            }
        } else {
            // Melee/heavy monsters raise a visible blade and sweep it forward.
            val lift = if (attacking) 28f * kotlin.math.sin(attackPhase * Math.PI.toFloat()).coerceAtLeast(0f) else 0f
            line(canvas,17f,347f,27f,360f,body,9f)
            line(canvas,27f,360f,39f+lift,374f-lift,body,8f)
            line(canvas,39f+lift,374f-lift,59f+lift,378f-lift,trim,4f)
            line(canvas,59f+lift,378f-lift,70f+lift,368f-lift, rgb(207,197,201),3f)
            if (attacking) {
                c(Color.argb(190,218,222,239)); paint.style=Paint.Style.STROKE; paint.strokeWidth=3.5f
                canvas.drawArc(RectF(22f,320f,100f,404f),205f-attackPhase*80f,90f,false,paint); paint.style=Paint.Style.FILL
            }
        }
        polygon(canvas,floatArrayOf(-17f,334f,-12f,309f,2f,302f,19f,315f,17f,337f,0f,345f),if(e.kind==2) rgb(39,25,38) else rgb(49,45,57))
        polygon(canvas,floatArrayOf(-9f,318f,4f,312f,14f,320f,10f,331f,-6f,332f),rgb(17,17,25))
        rect(canvas,3f,320f,8f,3f,if(e.hitFlash>0f) Color.WHITE else trim)
        if(e.kind==3){ polygon(canvas,floatArrayOf(-18f,340f,-28f,319f,-20f,315f,-7f,340f),trim); polygon(canvas,floatArrayOf(13f,340f,24f,318f,31f,322f,19f,344f),trim) }
        if(e.hitFlash>0f) circle(canvas,0f,340f,31f,Color.argb(45,255,255,255))
        canvas.restore()
        if(e.hp<3) for(i in 0 until e.hp) rect(canvas,x-12f+i*11f,292f,7f,4f,rgb(233,104,133))
    }

    private fun drawWraith(canvas: Canvas, enemy: Enemy) {
        val x = enemy.x
        val phase = elapsed * 8.5f + enemy.home * 0.01f
        val stride = kotlin.math.sin(phase) * 7f
        val bodyBob = kotlin.math.abs(kotlin.math.sin(phase)) * 4f
        val lunge = if (enemy.attackFlash > 0f) 13f else 0f
        val eye = if (enemy.hitFlash > 0f) rgb(255,245,235) else rgb(174,91,255)
        val facingDir = if (enemy.direction == 0) -1 else enemy.direction
        canvas.save()
        canvas.translate(x, 0f)
        canvas.scale(facingDir.toFloat(), 1f)
        // Ground shadow and a large, low predator silhouette.
        c(Color.argb(115,0,0,0)); canvas.drawOval(RectF(-45f,408f,48f,417f),paint)
        for (i in 0..3) {
            val bx = -27f + i * 17f
            polygon(canvas,floatArrayOf(bx-9f,340f+bodyBob,bx-20f,316f,bx-5f,325f,bx+5f,300f+((i%2)*8),bx+9f,341f+bodyBob),rgb(47+i*3,39+i*2,63+i*3))
        }
        // Rear haunch, ribbed torso and plated shoulder.
        circle(canvas,-20f-lunge,365f+bodyBob,25f,rgb(49,43,64))
        polygon(canvas,floatArrayOf(-39f-lunge,353f+bodyBob,-24f,331f+bodyBob,10f,324f+bodyBob,34f,339f+bodyBob,39f,367f+bodyBob,20f,389f,-18f,389f),if(enemy.hitFlash>0f) rgb(180,158,194) else rgb(67,58,82))
        polygon(canvas,floatArrayOf(-5f,342f+bodyBob,16f,330f+bodyBob,39f,346f+bodyBob,32f,376f,8f,386f,-8f,368f),rgb(92,79,112))
        for(i in 0..3) line(canvas,-19f+i*13f,343f+bodyBob,-12f+i*13f,378f,rgb(35,30,48),3f)
        // Long neck and snarling skull.
        polygon(canvas,floatArrayOf(18f,351f+bodyBob,31f,328f+bodyBob,48f,319f+bodyBob,59f,331f+bodyBob,52f,356f+bodyBob,35f,371f+bodyBob),rgb(75,66,94))
        polygon(canvas,floatArrayOf(42f,332f+bodyBob,56f,315f+bodyBob,75f,319f+bodyBob,88f,337f+bodyBob,78f,354f+bodyBob,54f,359f+bodyBob),rgb(112,101,132))
        polygon(canvas,floatArrayOf(59f,339f+bodyBob,82f,337f+bodyBob,94f,347f+bodyBob,82f,359f+bodyBob,61f,354f+bodyBob),rgb(24,21,37))
        rect(canvas,69f,337f+bodyBob,11f,5f,eye)
        polygon(canvas,floatArrayOf(78f,351f+bodyBob,99f,350f+bodyBob,88f,363f+bodyBob,73f,359f+bodyBob),rgb(31,25,43))
        for(i in 0..3) polygon(canvas,floatArrayOf(76f+i*5f,354f+bodyBob,80f+i*5f,354f+bodyBob,79f+i*5f,362f+bodyBob),rgb(220,208,210))
        // Four articulated limbs: alternating fore/hind steps.
        val frontStep = stride
        line(canvas,24f,371f+bodyBob,35f+frontStep,393f,rgb(82,72,101),11f)
        line(canvas,35f+frontStep,393f,49f+frontStep,405f,rgb(55,47,72),8f)
        line(canvas,49f+frontStep,405f,59f+frontStep,406f,rgb(177,157,190),3f)
        line(canvas,-22f,374f+bodyBob,-34f-stride,395f,rgb(77,66,96),10f)
        line(canvas,-34f-stride,395f,-43f-stride,406f,rgb(53,45,68),8f)
        line(canvas,-43f-stride,406f,-54f-stride,407f,rgb(177,157,190),3f)
        line(canvas,-29f,365f+bodyBob,-42f+stride,390f,rgb(71,61,88),9f)
        line(canvas,-42f+stride,390f,-48f+stride,405f,rgb(49,42,64),7f)
        // Whipping spined tail.
        line(canvas,-35f,354f+bodyBob,-57f,342f+stride,rgb(75,61,94),6f)
        line(canvas,-57f,342f+stride,-76f,328f+stride,rgb(94,76,116),3f)
        canvas.restore()
        if (enemy.hp < 3) for(i in 0 until enemy.hp) rect(canvas,x-12f+i*11f,294f,7f,4f,rgb(229,105,130))
    }

    private fun drawPlayer(canvas: Canvas) {
        canvas.save()
        canvas.translate(-camera, 0f)
        if (hurtTimer <= 0f || (elapsed * 14f).toInt() % 2 == 0) {
            val x = playerX
            val y = playerY
            val bitmap = knightBitmap
            if (bitmap != null) {
                val frame = when {
                    attackTimer > 0f -> 6
                    !grounded -> 5
                    moveLeft || moveRight -> 1 + ((elapsed * 10f).toInt() % 4)
                    else -> 0
                }
                val source = Rect(frame * 64, 0, (frame + 1) * 64, 64)
                val bob = if (grounded && !moveLeft && !moveRight) kotlin.math.sin(elapsed * 2.8f) * 1.5f else 0f
                val destination = RectF(x - 43f, y - 91f + bob, x + 43f, y + 3f + bob)
                canvas.save()
                if (facing < 0) canvas.scale(-1f, 1f, x, y)
                canvas.drawBitmap(bitmap, source, destination, paint)
                canvas.restore()
            }
            c(Color.argb(90, 0, 0, 0))
            canvas.drawOval(RectF(x - 22f, y - 5f, x + 22f, y + 2f), paint)
            if (attackTimer > 0f) {
                val swing = (1f - attackTimer / 0.42f).coerceIn(0f, 1f)
                c(Color.argb(175, 211, 224, 246))
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 3.5f
                canvas.drawArc(RectF(x - 62f, y - 105f, x + 62f, y + 18f),
                    if (facing > 0) 205f else -25f, 90f + swing * 40f, false, paint)
                paint.style = Paint.Style.FILL
            }
        }
        canvas.restore()
    }

    private fun drawHud(canvas: Canvas) {
        roundRect(canvas, 20f, 18f, 235f, 58f, 8f, Color.argb(185, 12, 13, 25))
        label(canvas, levelNames[currentLevel], 36f, 42f, 15f, rgb(211, 194, 200))
        label(canvas, "SOULS  " + souls, 36f, 62f, 12f, rgb(225, 185, 122), bold = false)
        enemies.firstOrNull { it.boss && it.alive }?.let { boss ->
            roundRect(canvas,330f,18f,300f,12f,5f,rgb(44,28,39))
            roundRect(canvas,330f,18f,300f*(boss.hp.toFloat()/bossMaxHp[currentLevel]).coerceIn(0f,1f),12f,5f,rgb(190,54,91))
            label(canvas,bossNames[currentLevel],480f,14f,10f,rgb(221,174,188),Paint.Align.CENTER)
        }
        for (i in 0 until 5) {
            val col = if (i < health) rgb(207, 76, 105) else rgb(61, 53, 67)
            circle(canvas, 822f + i * 24f, 38f, 8f, col)
            circle(canvas, 818f + i * 24f, 34f, 5f, col)
        }
        menuButton(canvas, 888f, 20f, 50f, 42f, "Ⅱ")
        // Direction controls.
        controlButton(canvas, 28f, 445f, 68f, 68f, "◀")
        controlButton(canvas, 105f, 445f, 68f, 68f, "▶")
        controlButton(canvas, 760f, 445f, 78f, 68f, "JUMP")
        controlButton(canvas, 850f, 445f, 82f, 68f, "STRIKE")
    }

    private fun menuButton(canvas: Canvas, x: Float, y: Float, w: Float, h: Float, text: String) {
        roundRect(canvas, x, y, w, h, 7f, rgb(42, 34, 49), true, 2f)
        label(canvas, text, x + w / 2f, y + h / 2f + 7f, 19f, rgb(220, 204, 210), Paint.Align.CENTER)
    }

    private fun controlButton(canvas: Canvas, x: Float, y: Float, w: Float, h: Float, text: String) {
        roundRect(canvas, x, y, w, h, 10f, Color.argb(175, 27, 27, 42))
        roundRect(canvas, x, y, w, h, 10f, Color.argb(150, 133, 103, 126), true, 2f)
        label(canvas, text, x + w / 2f, y + h / 2f + 7f, if (text.length > 2) 13f else 25f, rgb(225, 211, 217), Paint.Align.CENTER)
    }

    private fun drawMainMenu(canvas: Canvas) {
        // Menu foreground framing.
        rect(canvas, 0f, 0f, W, H, Color.argb(95, 4, 5, 13))
        polygon(canvas, floatArrayOf(0f, 0f, 210f, 0f, 110f, 540f, 0f, 540f), Color.argb(75, 3, 4, 11))
        polygon(canvas, floatArrayOf(960f, 0f, 760f, 0f, 860f, 540f, 960f, 540f), Color.argb(75, 3, 4, 11))
        label(canvas, "A KINGDOM LOST BENEATH THE VEIL", 480f, 112f, 15f, rgb(165, 143, 160), Paint.Align.CENTER, false)
        label(canvas, "SHADOWVEIL", 480f, 185f, 64f, rgb(225, 211, 216), Paint.Align.CENTER)
        line(canvas, 332f, 207f, 628f, 207f, rgb(126, 88, 111), 2f)
        label(canvas, "THE SHATTERED HOLLOW", 480f, 236f, 16f, rgb(196, 154, 166), Paint.Align.CENTER)
        menuButton(canvas, 365f, 278f, 230f, 48f, "NEW JOURNEY")
        menuButton(canvas, 365f, 337f, 230f, 42f, "LEVEL SELECT")
        menuButton(canvas, 365f, 390f, 108f, 40f, "HOW TO PLAY")
        menuButton(canvas, 487f, 390f, 108f, 40f, "SETTINGS")
        menuButton(canvas, 365f, 438f, 230f, 36f, "CREDITS")
        label(canvas, "FOUR REGIONS. ONE WORLD LEFT TO SAVE.", 480f, 478f, 12f, rgb(120, 111, 133), Paint.Align.CENTER, false)
        label(canvas, "v0.4  -  ANDROID", 480f, 510f, 10f, rgb(82, 81, 101), Paint.Align.CENTER, false)
    }


    private fun drawLevelSelect(canvas: Canvas) {
        rect(canvas,0f,0f,W,H,Color.argb(210,4,5,13))
        roundRect(canvas,170f,58f,620f,424f,12f,rgb(18,17,30),true,2f)
        label(canvas,"CHOOSE YOUR DESCENT",480f,108f,29f,rgb(222,204,211),Paint.Align.CENTER)
        line(canvas,275f,128f,685f,128f,rgb(111,74,96),2f)
        val subtitles=listOf("Ruined kingdom beneath a blood moon","The forest remembers every trespass","Where old magic blooms in the dark","A forgotten shrine beyond the veil")
        for(i in 0..3) {
            val y=153f+i*67f
            val open=i<=unlockedLevel
            roundRect(canvas,235f,y,490f,54f,7f,if(open) rgb(39,31,49) else rgb(24,23,34),true,1.5f)
            label(canvas,if(open) "0${i+1}  ${levelNames[i]}" else "0${i+1}  LOCKED",260f,y+23f,15f,if(open) rgb(225,207,214) else rgb(101,94,111))
            label(canvas,subtitles[i],260f,y+42f,10f,rgb(145,130,151),bold=false)
            if(open) label(canvas,"ENTER",682f,y+32f,11f,rgb(213,174,130),Paint.Align.RIGHT)
        }
        menuButton(canvas,390f,432f,180f,35f,"BACK")
    }

    private fun panel(canvas: Canvas, title: String, subtitle: String, action: String, secondary: String? = null) {
        rect(canvas, 0f, 0f, W, H, Color.argb(205, 4, 5, 13))
        roundRect(canvas, 260f, 110f, 440f, 330f, 12f, rgb(18, 17, 30), true, 2f)
        line(canvas, 315f, 176f, 645f, 176f, rgb(111, 74, 96), 2f)
        label(canvas, title, 480f, 157f, 31f, rgb(222, 204, 211), Paint.Align.CENTER)
        label(canvas, subtitle, 480f, 208f, 14f, rgb(165, 148, 166), Paint.Align.CENTER, false)
        menuButton(canvas, 360f, 255f, 240f, 48f, action)
        if (secondary != null) menuButton(canvas, 360f, 316f, 240f, 42f, secondary)
    }

    private fun drawPauseMenu(canvas: Canvas) {
        panel(canvas, "PAUSED", "The Hollow waits in silence.", "RESUME", "RESTART")
        label(canvas, "Tap outside the panel to return to the game", 480f, 390f, 11f, rgb(116, 109, 129), Paint.Align.CENTER, false)
    }

    private fun drawEndPanel(canvas: Canvas, title: String, subtitle: String, action: String) {
        panel(canvas, title, subtitle, if (state == WON && currentLevel < levelNames.lastIndex) "NEXT LEVEL" else action, "MAIN MENU")
        label(canvas, if (state == WON) "${bossNames[currentLevel]} DEFEATED  -  SOULS  $souls" else "SOULS COLLECTED  " + souls, 480f, 389f, 12f, rgb(207, 173, 126), Paint.Align.CENTER, false)
    }

    private fun drawInfoPanel(canvas: Canvas, title: String, lines: List<String>, action: String) {
        rect(canvas, 0f, 0f, W, H, Color.argb(210, 4, 5, 13))
        roundRect(canvas, 240f, 75f, 480f, 390f, 12f, rgb(18, 17, 30), true, 2f)
        label(canvas, title, 480f, 130f, 27f, rgb(222, 204, 211), Paint.Align.CENTER)
        line(canvas, 310f, 151f, 650f, 151f, rgb(111, 74, 96), 2f)
        lines.forEachIndexed { i, lineText ->
            label(canvas, lineText, 480f, 202f + i * 37f, 14f, rgb(178, 164, 180), Paint.Align.CENTER, false)
        }
        menuButton(canvas, 380f, 400f, 200f, 42f, action)
    }

    private fun drawSettings(canvas: Canvas) {
        rect(canvas, 0f, 0f, W, H, Color.argb(210, 4, 5, 13))
        roundRect(canvas, 260f, 110f, 440f, 320f, 12f, rgb(18, 17, 30), true, 2f)
        label(canvas, "SETTINGS", 480f, 163f, 30f, rgb(222, 204, 211), Paint.Align.CENTER)
        line(canvas, 325f, 183f, 635f, 183f, rgb(111, 74, 96), 2f)
        menuButton(canvas, 350f, 225f, 260f, 48f, if (soundOn) "SOUND  :  ON" else "SOUND  :  OFF")
        menuButton(canvas, 380f, 330f, 200f, 45f, "BACK")
        label(canvas, "VISUAL EFFECTS ARE ALWAYS ENABLED", 480f, 305f, 10f, rgb(117, 111, 130), Paint.Align.CENTER, false)
    }

    private fun resetWorld() {
        playerX = 150f
        playerY = FLOOR
        previousY = FLOOR
        velocityY = 0f
        facing = 1
        health = 5
        souls = 0
        checkpointX = 150f
        camera = 0f
        grounded = true
        attackTimer = 0f
        attackCooldown = 0f
        hurtTimer = 0f
        shake = 0f
        enemies.clear()
        hitThisSwing.clear()
        enemies.addAll(listOf(Enemy(620f,620f,kind=0), Enemy(1080f,1080f,kind=1), Enemy(1510f,1510f,kind=2), Enemy(1940f,1940f,kind=0), Enemy(2390f,2390f,kind=3), Enemy(2820f,2820f,kind=1), Enemy(3370f,3370f,kind=2), Enemy(3790f,3790f,kind=0), Enemy(4210f,4210f,kind=3), Enemy(4650f,4650f,kind=1), Enemy(5080f,5080f,kind=2), Enemy(5480f,5480f,kind=0), Enemy(5740f,5740f,hp=bossMaxHp[currentLevel],kind=4,boss=true)))
        projectiles.clear()
        pickups.clear()
        listOf(430f,730f,1050f,1450f,1760f,2140f,2470f,2890f,3300f,3650f,4020f,4410f,4820f,5260f).forEach { pickups.add(Pickup(it)) }
        pointers.clear()
        moveLeft = false
        moveRight = false
        jumpQueued = false
    }

    private fun startGame() {
        resetWorld()
        state = PLAYING
        previousFrame = 0L
    }

    private fun update(dt: Float) {
        if (attackTimer > 0f) attackTimer = max(0f, attackTimer - dt)
        if (attackCooldown > 0f) attackCooldown = max(0f, attackCooldown - dt)
        if (hurtTimer > 0f) hurtTimer = max(0f, hurtTimer - dt)
        if (shake > 0f) shake = max(0f, shake - dt * 18f)

        val speed = if (moveLeft.xor(moveRight)) 205f else 0f
        if (moveLeft && !moveRight) facing = -1
        if (moveRight && !moveLeft) facing = 1
        val oldFoot = playerY
        previousY = playerY
        if (jumpQueued && grounded) {
            velocityY = -555f
            grounded = false
        }
        jumpQueued = false
        playerX = (playerX + (if (moveLeft) -speed else if (moveRight) speed else 0f) * dt).coerceIn(25f, WORLD - 80f)
        velocityY += 1450f * dt
        playerY += velocityY * dt
        grounded = false

        if (playerY >= FLOOR) {
            playerY = FLOOR
            velocityY = 0f
            grounded = true
        }
        platforms.forEach { platform ->
            val within = playerX + 12f > platform.x && playerX - 12f < platform.x + platform.width
            if (within && velocityY >= 0f && oldFoot <= platform.top && playerY >= platform.top) {
                playerY = platform.top
                velocityY = 0f
                grounded = true
            }
        }
        for(i in 0..5) {
            val sx=1180f+i*850f
            val sy=260f+kotlin.math.sin(elapsed*2.6f+i)*17f
            if(abs(playerX-sx)<34f && abs((playerY-48f)-sy)<38f && hurtTimer<=0f) damagePlayer(1)
        }
        // Spike collisions punish careless landings.
        val onSpikes = spikes.any { playerX + 13f > it && playerX - 13f < it + 75f && playerY >= FLOOR - 2f }
        if (onSpikes && hurtTimer <= 0f) damagePlayer(2)

        if (playerX > 1670f && checkpointX < 1000f) {
            checkpointX = 1710f
        }
        if (playerX > 1710f && checkpointX > 1000f) {
            // The checkpoint becomes active once the player passes its marker.
            checkpointX = 1710f
        }

        if (attackTimer > 0.16f && attackTimer < 0.34f) {
            enemies.filter { it.alive && !hitThisSwing.contains(it.home) && abs(it.x - (playerX + facing * 55f)) < 82f && abs(it.x - playerX) < 112f }
                .forEach { enemy ->
                    hitThisSwing.add(enemy.home)
                    enemy.hp -= 1
                    enemy.hitFlash = 0.16f
                    enemy.x += facing * 16f
                    if (enemy.hp <= 0) { enemy.alive = false; souls += 3 }
                }
        }
        enemies.forEach { enemy ->
            if (!enemy.alive) return@forEach
            enemy.hitFlash = max(0f, enemy.hitFlash - dt)
            enemy.attackFlash = max(0f, enemy.attackFlash - dt)
            val distance = abs(enemy.x - playerX)
            enemy.cooldown = max(0f, enemy.cooldown - dt)
            if (enemy.kind == 1 && distance < 430f && distance > 150f && enemy.cooldown <= 0f) {
                enemy.attackFlash = 0.52f
                projectiles.add(Projectile(enemy.x, 350f, if (playerX < enemy.x) -245f else 245f, 0f))
                enemy.cooldown = 1.65f
            }
            if (enemy.kind == 2 && distance < 280f && enemy.cooldown <= 0f) { enemy.attackFlash = 0.58f; enemy.cooldown = 1.35f }
            if (enemy.boss && enemy.cooldown <= 0f) {
                val dir = if (playerX < enemy.x) -1f else 1f
                when (currentLevel) {
                    0 -> if (distance < 520f && distance > 150f) {
                        enemy.attackFlash = 0.62f
                        projectiles.add(Projectile(enemy.x, 340f, dir * 315f, -35f))
                    }
                    1 -> if (distance < 620f) {
                        enemy.attackFlash = 0.82f
                        projectiles.add(Projectile(enemy.x, FLOOR - 22f, dir * 285f, 0f))
                    }
                    2 -> if (distance < 650f) {
                        enemy.attackFlash = 0.72f
                        for (offset in listOf(-78f, 0f, 78f)) projectiles.add(Projectile(playerX + offset, 210f, 0f, 260f))
                    }
                    else -> if (distance < 560f) {
                        enemy.attackFlash = 0.68f
                        projectiles.add(Projectile(enemy.x, 300f, dir * 330f, -100f))
                        projectiles.add(Projectile(enemy.x, 350f, dir * 330f, 0f))
                        projectiles.add(Projectile(enemy.x, 400f, dir * 330f, 100f))
                    }
                }
                enemy.cooldown = when (currentLevel) { 0 -> 1.35f; 1 -> 1.8f; 2 -> 2.0f; else -> 1.45f }
            }
            if (distance < 310f) {
                enemy.direction = if (playerX < enemy.x) -1 else 1
                if (distance < 145f && enemy.attackFlash <= 0f) enemy.attackFlash = if (enemy.boss) 0.82f else 0.72f
                if (enemy.attackFlash > 0f) {
                    enemy.attackFlash = max(0f, enemy.attackFlash - dt)
                    if (enemy.attackFlash < 0.28f) enemy.x += enemy.direction * 92f * dt
                } else enemy.x += enemy.direction * 48f * dt
            } else {
                enemy.x += enemy.direction * 22f * dt
                if (enemy.x < enemy.home - 105f || enemy.x > enemy.home + 105f) enemy.direction *= -1
            }
            if (distance < (if (enemy.boss) 112f else 58f) && abs(playerY - FLOOR) < 85f && hurtTimer <= 0f && enemy.attackFlash < 0.20f) damagePlayer(if (enemy.boss) 2 else 1)
        }
        projectiles.forEach { shot ->
            shot.x += shot.vx * dt; shot.y += shot.vy * dt
            if (abs(shot.x-playerX)<31f && abs(shot.y-(playerY-42f))<46f && hurtTimer<=0f) { damagePlayer(1); shot.alive=false }
            if (shot.x < camera-80f || shot.x > camera+W+80f) shot.alive=false
        }
        projectiles.removeAll { !it.alive }
        pickups.filter { !it.taken && abs(playerX - it.x) < 24f && abs(playerY - FLOOR) < 100f }.forEach {
            it.taken = true
            souls += 1
        }
        camera = (playerX - 330f).coerceIn(0f, WORLD - W)
        if (playerX >= 6040f && enemies.none { it.boss && it.alive }) { unlockedLevel = max(unlockedLevel, min(currentLevel + 1, levelNames.lastIndex)); state = WON }
    }

    private fun retryFromCheckpoint() {
        if (checkpointX <= 150f) { startGame(); return }
        playerX = checkpointX + 42f
        playerY = FLOOR
        previousY = FLOOR
        velocityY = 0f
        health = 5
        hurtTimer = 0f
        attackTimer = 0f
        attackCooldown = 0f
        hitThisSwing.clear()
        camera = (playerX - 330f).coerceIn(0f, WORLD - W)
        pointers.clear()
        moveLeft = false
        moveRight = false
        state = PLAYING
        previousFrame = 0L
    }

    private fun damagePlayer(amount: Int) {
        health -= amount
        hurtTimer = 1.15f
        shake = 4f
        velocityY = -190f
        if (health <= 0) {
            health = 0
            state = DEAD
        }
    }

    private fun touchRole(x: Float, y: Float): Int {
        if (y >= 435f && x < 98f) return LEFT
        if (y >= 435f && x < 180f) return RIGHT
        if (y >= 435f && x in 745f..845f) return JUMP
        if (y >= 435f && x >= 845f) return ATTACK
        return 0
    }

    private fun handleMenuTap(x: Float, y: Float) {
        when (state) {
            MENU -> when {
                y in 265f..330f && x in 340f..620f -> startGame()
                y in 330f..383f && x in 340f..620f -> state = LEVEL_SELECT
                y in 385f..435f && x in 350f..480f -> state = HOW_TO
                y in 385f..435f && x in 480f..610f -> state = SETTINGS
                y in 435f..485f && x in 340f..620f -> state = CREDITS
            }
            LEVEL_SELECT -> {
                if (y > 425f) state = MENU else if (x in 220f..740f) {
                    val selected = ((y - 153f) / 67f).toInt().coerceIn(0, 3)
                    if (selected <= unlockedLevel) { currentLevel = selected; startGame() }
                }
            }
            HOW_TO, CREDITS -> if (y > 385f) state = MENU
            SETTINGS -> when {
                y in 215f..285f -> soundOn = !soundOn
                y > 315f -> state = MENU
            }
            PAUSED -> when {
                y in 245f..310f -> state = PLAYING
                y in 310f..370f -> startGame()
                else -> state = PLAYING
            }
            DEAD -> when {
                y in 245f..310f -> retryFromCheckpoint()
                y in 310f..370f -> { resetWorld(); state = MENU }
            }
            WON -> when {
                y in 245f..310f -> { if (currentLevel < levelNames.lastIndex) { currentLevel += 1; startGame() } else { currentLevel = 0; resetWorld(); state = MENU } }
                y in 310f..370f -> { currentLevel = 0; resetWorld(); state = MENU }
            }
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val scale = min(width / W, height / H)
        if (scale <= 0f) return true
        val offsetX = (width - W * scale) / 2f
        val offsetY = (height - H * scale) / 2f
        fun gameX(index: Int) = ((event.getX(index) - offsetX) / scale).coerceIn(0f, W)
        fun gameY(index: Int) = ((event.getY(index) - offsetY) / scale).coerceIn(0f, H)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val index = event.actionIndex
                val id = event.getPointerId(index)
                val x = gameX(index)
                val y = gameY(index)
                when (state) {
                    MENU, HOW_TO, SETTINGS, CREDITS, PAUSED, DEAD, WON, LEVEL_SELECT -> { }
                    PLAYING -> {
                        if (x > 875f && y < 90f) {
                            state = PAUSED
                            pointers.clear()
                            moveLeft = false
                            moveRight = false
                        } else {
                            val role = touchRole(x, y)
                            if (role != 0) {
                                pointers[id] = role
                                refreshMovement()
                                if (role == JUMP) jumpQueued = true
                                if (role == ATTACK && attackCooldown <= 0f) {
                                    attackTimer = 0.42f
                                    attackCooldown = 0.48f
                                    hitThisSwing.clear()
                                }
                            }
                        }
                    }
                }
            }
            MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_UP -> {
                val index = event.actionIndex
                if (state != PLAYING) handleMenuTap(gameX(index), gameY(index))
                pointers.remove(event.getPointerId(index))
                refreshMovement()
            }
            MotionEvent.ACTION_CANCEL -> {
                pointers.clear()
                refreshMovement()
            }
        }
        return true
    }

    private fun refreshMovement() {
        moveLeft = pointers.values.contains(LEFT)
        moveRight = pointers.values.contains(RIGHT)
    }
}
