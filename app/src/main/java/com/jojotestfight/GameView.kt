package com.jojotestfight

import android.content.Context
import android.graphics.*
import android.media.AudioAttributes
import android.media.SoundPool
import android.view.MotionEvent
import android.view.View
import kotlin.math.*
import kotlin.random.Random


data class Joint(
    var x: Float = 0f,
    var y: Float = 0f,
    var targetX: Float = 0f,
    var targetY: Float = 0f
) {
    fun smooth(dt: Float) {
        val k = min(1f, dt * 14f)
        x += (targetX - x) * k
        y += (targetY - y) * k
    }
}

data class BodyPose(
    val head: Joint = Joint(),
    val neck: Joint = Joint(),
    val chest: Joint = Joint(),
    val hip: Joint = Joint(),

    val leftShoulder: Joint = Joint(),
    val leftElbow: Joint = Joint(),
    val leftHand: Joint = Joint(),

    val rightShoulder: Joint = Joint(),
    val rightElbow: Joint = Joint(),
    val rightHand: Joint = Joint(),

    val leftKnee: Joint = Joint(),
    val leftFoot: Joint = Joint(),

    val rightKnee: Joint = Joint(),
    val rightFoot: Joint = Joint(),

    var tilt: Float = 0f,
    var headTilt: Float = 0f,
    var walkPhase: Float = 0f
) {
    fun smooth(dt: Float) {
        head.smooth(dt)
        neck.smooth(dt)
        chest.smooth(dt)
        hip.smooth(dt)

        leftShoulder.smooth(dt)
        leftElbow.smooth(dt)
        leftHand.smooth(dt)

        rightShoulder.smooth(dt)
        rightElbow.smooth(dt)
        rightHand.smooth(dt)

        leftKnee.smooth(dt)
        leftFoot.smooth(dt)

        rightKnee.smooth(dt)
        rightFoot.smooth(dt)
    }
}

data class Fighter(
    val name: String, val stand: String, val part: String,
    val accent: Int, val hair: Int, val coat: Int, val skills: List<String>
)

class GameView(ctx: Context) : View(ctx) {
    enum class Screen { MENU, SELECT, FIGHT }
    private var screen = Screen.MENU
    private var selected = 0
    private var enemy = 1

    private var hp1 = 100f
    private var hp2 = 100f
    private var energy = 100f
    private var playerX = .30f
private var playerVelocity = 0f
private var enemyVelocity = 0f
private var playerMoveSmooth = 0f
private var enemyMoveSmooth = 0f
private var animationTime = 0f
    private var enemyX = .70f
    private var playerAttack = 0L
    private var enemyAttack = 0L
    private var hitFlash = 0L
    private var specialFlash = 0L
    private var result: String? = null
    private var message = ""
    private var messageUntil = 0L
    private var lastFrame = System.currentTimeMillis()

    private var joyActive = false
    private var joyPointer = -1
    private var joyX = .14f
    private var joyY = .82f
    private var joyDx = 0f
    private var joyDy = 0f

    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val title = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }

    private val soundPool: SoundPool
    private val sPunch: Int
    private val sHit: Int
    private val sSpecial: Int
    private val sWin: Int

    private val fighters = listOf(
        Fighter("JOTARO", "STAR PLATINUM", "PART 3", 0xFF4D63D8.toInt(), 0xFF17223A.toInt(), 0xFF3949AB.toInt(), listOf("ORA ORA", "STAR FINGER", "TIME STOP")),
        Fighter("DIO", "THE WORLD", "PART 3", 0xFFFFB52E.toInt(), 0xFF24151C.toInt(), 0xFF6D245A.toInt(), listOf("MUDA MUDA", "KNIVES", "TIME STOP")),
        Fighter("JOSEPH", "HERMIT PURPLE", "PART 3", 0xFF7E57C2.toInt(), 0xFF5D4037.toInt(), 0xFF2E7D32.toInt(), listOf("HAMON", "GRAB", "ESCAPE")),
        Fighter("POLNAREFF", "SILVER CHARIOT", "PART 3", 0xFFB8C2CE.toInt(), 0xFFCFD8DC.toInt(), 0xFF546E7A.toInt(), listOf("SLASH", "RAPID SLASH", "COUNTER")),
        Fighter("KAKYOIN", "HIEROPHANT GREEN", "PART 3", 0xFF22A47A.toInt(), 0xFFB71C1C.toInt(), 0xFF00695C.toInt(), listOf("EMERALD", "BARRIER", "TRAP")),
        Fighter("AVDOL", "MAGICIANS RED", "PART 3", 0xFFE53935.toInt(), 0xFF1A1111.toInt(), 0xFF7B1FA2.toInt(), listOf("CROSS FIRE", "FLAME", "ERUPTION")),
        Fighter("IGGY", "THE FOOL", "PART 3", 0xFF8D6E63.toInt(), 0xFF4E342E.toInt(), 0xFF795548.toInt(), listOf("SAND", "DASH", "BURROW")),
        Fighter("JOSUKE", "CRAZY DIAMOND", "PART 4", 0xFFE91E63.toInt(), 0xFF263238.toInt(), 0xFF1565C0.toInt(), listOf("DORA", "HEAL", "RESTORE")),
        Fighter("OKUYASU", "THE HAND", "PART 4", 0xFF7E57C2.toInt(), 0xFF212121.toInt(), 0xFF512DA8.toInt(), listOf("ERASE", "SLASH", "TELEPORT")),
        Fighter("KOICHI", "ECHOES", "PART 4", 0xFF43A047.toInt(), 0xFF263238.toInt(), 0xFF00897B.toInt(), listOf("ACT 1", "ACT 2", "ACT 3")),
        Fighter("ROHAN", "HEAVENS DOOR", "PART 4", 0xFF00838F.toInt(), 0xFF212121.toInt(), 0xFF7B1FA2.toInt(), listOf("READ", "WRITE", "FREEZE")),
        Fighter("GIORNO", "GOLD EXPERIENCE", "PART 5", 0xFFFFB300.toInt(), 0xFF5D3A00.toInt(), 0xFFFFC107.toInt(), listOf("MUDA", "LIFE", "HEAL")),
        Fighter("BRUNO", "STICKY FINGERS", "PART 5", 0xFF00ACC1.toInt(), 0xFF263238.toInt(), 0xFF00838F.toInt(), listOf("ZIPPER", "TRAP", "TELEPORT")),
        Fighter("DIAVOLO", "KING CRIMSON", "PART 5", 0xFFB71C1C.toInt(), 0xFF4A1010.toInt(), 0xFF8E2430.toInt(), listOf("ERASE TIME", "EPISTAPH", "COUNTER")),
        Fighter("MISTA", "SEX PISTOLS", "PART 5", 0xFF6D4C41.toInt(), 0xFF4E342E.toInt(), 0xFF795548.toInt(), listOf("SHOOT", "TRICK SHOT", "RICOCHET")),
        Fighter("NARANCIA", "AEROSMITH", "PART 5", 0xFF5E35B1.toInt(), 0xFF263238.toInt(), 0xFF512DA8.toInt(), listOf("BOMB", "GUNFIRE", "RADAR")),
        Fighter("JOLYNE", "STONE FREE", "PART 6", 0xFF00BCD4.toInt(), 0xFF263238.toInt(), 0xFF00838F.toInt(), listOf("ORA", "STRING", "TRAP")),
        Fighter("ERMES", "KISS", "PART 6", 0xFFFF7043.toInt(), 0xFF3E2723.toInt(), 0xFFEF6C00.toInt(), listOf("STICKER", "DUPLICATE", "SLAM")),
        Fighter("WEATHER", "WEATHER REPORT", "PART 6", 0xFF78909C.toInt(), 0xFF263238.toInt(), 0xFF455A64.toInt(), listOf("WIND", "RAIN", "LIGHTNING")),
        Fighter("PUCCI", "WHITESNAKE", "PART 6", 0xFF9C27B0.toInt(), 0xFF4527A0.toInt(), 0xFF6A1B9A.toInt(), listOf("DISC", "ILLUSION", "TELEPORT"))
    )

    init {
        val aa = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder().setAudioAttributes(aa).setMaxStreams(6).build()
        sPunch = soundPool.load(ctx, R.raw.punch, 1)
        sHit = soundPool.load(ctx, R.raw.hit, 1)
        sSpecial = soundPool.load(ctx, R.raw.special, 1)
        sWin = soundPool.load(ctx, R.raw.win, 1)
        isFocusable = true
    }

    override fun onDetachedFromWindow() {
        soundPool.release()
        super.onDetachedFromWindow()
    }

    override fun onDraw(c: Canvas) {
        val now = System.currentTimeMillis()
        val dt = min(0.05f, (now - lastFrame) / 1000f)
        lastFrame = now
        when (screen) {
            Screen.MENU -> drawMenu(c)
            Screen.SELECT -> drawSelect(c)
            Screen.FIGHT -> {
                updateMovementPhysics(dt)
                updateAI(dt, now)
                drawFight(c, now)
            }
        }
        if (messageUntil > now) {
            panel(c, width * .28f, height * .16f, width * .72f, height * .25f, 0xDD111820.toInt(), 18f)
            text(c, message, width / 2f, height * .22f, 24f, Color.WHITE)
        }
        postInvalidateDelayed(16)
    }

    
private fun drawMenu(c: Canvas) {
    val w = width.toFloat()
    val h = height.toFloat()

    // Dark cinematic menu background
    p.shader = LinearGradient(
        0f, 0f, 0f, h,
        0xFF101B3D.toInt(),
        0xFF05070F.toInt(),
        Shader.TileMode.CLAMP
    )
    c.drawRect(0f, 0f, w, h, p)
    p.shader = null

    // Decorative circles
    p.color = 0x221E88E5.toInt()
    c.drawCircle(w * .15f, h * .25f, h * .18f, p)
    c.drawCircle(w * .85f, h * .70f, h * .22f, p)

    text(c, "JOJO", w * .5f, h * .19f, h * .105f, 0xFFFFD54F.toInt())
    text(c, "TEST FIGHT", w * .5f, h * .29f, h * .065f, Color.WHITE)

    panel(c, w*.22f, h*.34f, w*.78f, h*.46f, 0xDD263238.toInt(), 22f)
    text(c, "START FIGHT", w*.5f, h*.415f, 22f, Color.WHITE)

    panel(c, w*.22f, h*.49f, w*.78f, h*.61f, 0xDD37474F.toInt(), 22f)
    text(c, "SELECT FIGHTER", w*.5f, h*.565f, 22f, Color.WHITE)

    text(c, "PARTS 3 • 4 • 5 • 6", w*.5f, h*.73f, 14f, 0xFF90A4AE.toInt())
    text(c, "ANDROID FIGHTING ARENA", w*.5f, h*.91f, 12f, 0xFF607D8B.toInt())
}

private fun drawSelect(c: Canvas) {
    val w = width.toFloat()
    val h = height.toFloat()

    p.color = 0xFF080D18.toInt()
    c.drawRect(0f, 0f, w, h, p)

    text(c, "SELECT FIGHTER", w*.5f, h*.055f, 25f, Color.WHITE)

    val cols = 4
    val rows = (fighters.size + cols - 1) / cols
    val cw = w / cols
    val ch = h * .14f

    for (i in fighters.indices) {
        val col = i % cols
        val row = i / cols

        val l = col * cw + 6f
        val t = h*.085f + row*ch + 5f
        val r = l + cw - 12f
        val b = t + ch - 10f

        val selectedCard = i == selected

        panel(
            c,
            l, t, r, b,
            if (selectedCard) 0xFF455A64.toInt()
            else 0xFF17212B.toInt(),
            12f
        )

        val f = fighters[i]
        val cx = (l+r)/2f
        val cy = t + ch*.48f

        drawMiniCharacter(c, cx, cy, ch*.075f, f, selectedCard)

        text(c, f.name, cx, t+ch*.78f, 12f, Color.WHITE)
        text(c, f.stand, cx, t+ch*.93f, 8f, 0xFFB0BEC5.toInt())
    }

    text(
        c,
        "TAP A CARD TO SELECT",
        w*.5f,
        h*.985f,
        13f,
        0xFFB0BEC5.toInt()
    )
}

private fun arenaBackground(c: Canvas) {
    val w = width.toFloat()
    val h = height.toFloat()

    // Sky
    p.shader = LinearGradient(
        0f, 0f, 0f, h,
        0xFF101B3D.toInt(),
        0xFF05070F.toInt(),
        Shader.TileMode.CLAMP
    )
    c.drawRect(0f, 0f, w, h, p)
    p.shader = null

    // Moon
    p.color = 0xFFE8EDF7.toInt()
    c.drawCircle(w * 0.82f, h * 0.16f, h * 0.055f, p)

    // Distant city
    p.color = 0xFF111827.toInt()
    for (i in 0..12) {
        val bw = w * 0.065f
        val bh = h * (0.08f + (i % 4) * 0.035f)
        val x = i * w * 0.085f
        c.drawRect(x, h * 0.58f - bh, x + bw, h * 0.58f, p)
    }

    // Arena floor
    p.color = 0xFF202936.toInt()
    c.drawRect(0f, h * 0.58f, w, h, p)

    // Floor perspective lines
    p.strokeWidth = 3f
    p.color = 0xFF344454.toInt()
    for (i in 0..8) {
        val x = w * i / 8f
        c.drawLine(w * 0.5f, h * 0.58f, x, h, p)
    }

    for (i in 0..5) {
        val y = h * (0.64f + i * 0.07f)
        c.drawLine(0f, y, w, y, p)
    }

    // Center arena circle
    p.style = Paint.Style.STROKE
    p.strokeWidth = 5f
    p.color = 0xFF455A64.toInt()
    c.drawCircle(w * 0.5f, h * 0.78f, h * 0.22f, p)
    p.style = Paint.Style.FILL

    // Center line
    p.color = 0xFF607D8B.toInt()
    p.strokeWidth = 3f
    c.drawLine(w * 0.5f, h * 0.58f, w * 0.5f, h, p)

    // Arena lights
    p.color = 0xFF90CAF9.toInt()
    for (i in 0..5) {
        c.drawCircle(w * (0.08f + i * 0.17f), h * 0.60f, 5f, p)
    }
}
private fun drawFight(c: Canvas, now: Long) {
        arenaBackground(c)
        val a = fighters[selected]; val b = fighters[enemy]
        text(c, a.name, width*.18f, height*.055f, 19f, Color.WHITE)
        text(c, b.name, width*.82f, height*.055f, 19f, Color.WHITE)
        healthBar(c, width*.04f, height*.075f, width*.42f, height*.102f, hp1, a.accent)
        healthBar(c, width*.58f, height*.075f, width*.96f, height*.102f, hp2, b.accent)
        text(c, "ENERGY", width*.5f, height*.077f, 10f, 0xFFB0BEC5.toInt())
        healthBar(c, width*.41f, height*.092f, width*.59f, height*.105f, energy, 0xFF00BCD4.toInt())

        val shake = if (hitFlash > now) sin(now*.12)*7f else 0.0
        drawFighter(c, width*playerX + shake.toFloat(), height*.70f, a, false, now)
        drawFighter(c, width*enemyX, height*.70f, b, true, now)

        // joystick
        val baseX = width*.14f; val baseY = height*.80f
        p.color = 0x553A4650; c.drawCircle(baseX, baseY, height*.105f, p)
        p.color = 0x886B7B86.toInt(); c.drawCircle(baseX, baseY, height*.072f, p)
        p.color = 0xFFB0BEC5.toInt(); c.drawCircle(baseX + joyDx*height*.05f, baseY + joyDy*height*.05f, height*.038f, p)
        text(c, "MOVE", baseX, baseY+height*.14f, 11f, 0xFFB0BEC5.toInt())

        // attack cluster on right
        button(c, width*.70f, height*.76f, width*.80f, height*.88f, "ATK", 0xFF263238.toInt())
        button(c, width*.82f, height*.76f, width*.92f, height*.88f, "DASH", 0xFF37474F.toInt())
        button(c, width*.70f, height*.90f, width*.80f, height*.99f, "SKILL", a.accent)
        button(c, width*.82f, height*.90f, width*.92f, height*.99f, "ULT", 0xFFB71C1C.toInt())

        if (specialFlash > now) {
            p.color = 0x66FFFFFF; c.drawCircle(width*.5f, height*.52f, height*.18f + ((specialFlash-now)%180), p)
        }

        if (result != null) {
            p.color = 0xCC000000.toInt(); c.drawRect(0f,0f,width.toFloat(),height.toFloat(),p)
            text(c, result!!, width/2f, height*.40f, 56f, Color.WHITE)
            text(c, "TAP TO REMATCH", width/2f, height*.55f, 20f, 0xFF6EE7F2.toInt())
        }
    }

    

private fun updateMovementPhysics(dt: Float) {
    animationTime += dt

    // Плавное затухание скорости
    playerVelocity *= 0.86f
    enemyVelocity *= 0.86f

    // Плавное движение
    playerMoveSmooth +=
        (playerVelocity - playerMoveSmooth) *
        min(1f, dt * 10f)

    enemyMoveSmooth +=
        (enemyVelocity - enemyMoveSmooth) *
        min(1f, dt * 10f)

    // Ограничения арены
    playerX = playerX.coerceIn(0.12f, 0.62f)
    enemyX = enemyX.coerceIn(0.38f, 0.88f)
}

private fun updateAI(dt: Float, now: Long) {
    if (result != null) return

    val distance = abs(enemyX - playerX)

    // Keep the AI inside its side of the arena.
    enemyX = enemyX.coerceIn(.58f, .92f)

    // Different behaviour depending on health.
    val hpRatio = hp2 / 100f

    // Low health = more defensive movement.
    if (hpRatio < .30f) {
        if (distance < .25f) {
            enemyX += if (enemyX > playerX) .035f * dt else -.035f * dt
        } else {
            enemyX += sign(playerX - enemyX) * .055f * dt
        }
    } else {
        // Normal pursuit.
        if (distance > .20f) {
            enemyX += sign(playerX - enemyX) * .085f * dt
        } else if (distance < .10f) {
            // Sometimes step back instead of standing directly on player.
            if ((now / 500L) % 3L == 0L) {
                enemyX += sign(enemyX - playerX) * .045f * dt
            }
        }
    }

    // Small unpredictable movement.
    enemyX += sin(now / 380.0).toFloat() * .004f

    enemyX = enemyX.coerceIn(.58f, .92f)

    // AI attack timer.
    if (now > enemyAttack) {
        if (distance < .30f) {
            val roll = Random.nextInt(100)

            when {
                // Strong attack
                roll < 55 -> {
                    val damage = Random.nextInt(7, 13)
                    hp1 = max(0f, hp1 - damage)
                    enemyAttack = now + Random.nextLong(650, 1150)
                    hitFlash = now + 150
                    soundPool.play(sHit, .8f, .8f, 1, 0, 1f)
                    show("ENEMY ATTACK!", 300)
                }

                // Special attack
                roll < 82 -> {
                    val damage = Random.nextInt(12, 20)
                    hp1 = max(0f, hp1 - damage)
                    enemyAttack = now + Random.nextLong(1100, 1800)
                    specialFlash = now + 300
                    hitFlash = now + 180
                    soundPool.play(sSpecial, .9f, .9f, 1, 0, .9f)
                    show(fighters[enemy].skills[1], 500)
                }

                // Heavy attack / ultimate
                else -> {
                    val damage = Random.nextInt(18, 27)
                    hp1 = max(0f, hp1 - damage)
                    enemyAttack = now + Random.nextLong(1800, 2800)
                    specialFlash = now + 550
                    hitFlash = now + 220
                    soundPool.play(sSpecial, 1f, 1f, 1, 0, .75f)
                    show(fighters[enemy].skills[2], 650)
                }
            }

            if (hp1 <= 0f) {
                hp1 = 0f
                result = "DEFEAT"
                soundPool.play(sWin, .8f, .8f, 1, 0, .7f)
            }
        } else {
            // Not close enough: move toward player and try again soon.
            enemyAttack = now + Random.nextLong(250, 600)
        }
    }
}


private fun drawFighter(
    c: Canvas,
    x: Float,
    ground: Float,
    f: Fighter,
    enemySide: Boolean,
    now: Long
) {
    if (f.name == "JOTARO") {
        drawJotaro(c, x, ground, f, enemySide, now)
        return
    }

    val dir = if (enemySide) -1f else 1f

    // Pixel-art scale.
    val scale = (height * 0.0095f).coerceAtLeast(4f)

    // Smooth animation.
    val t = now / 1000f
    val moving = abs(if (enemySide) enemyX else playerX) > 0.001f
    val walk = if (moving) sin(t * 10f) else sin(t * 2.5f) * 0.15f
    val bob = abs(sin(t * 10f)) * scale * 0.12f

    // Small body lean when moving.
    val lean = if (moving) walk * scale * 0.10f else 0f

    // Hit animation.
    val hit = if (hitFlash > now) sin(t * 55f) * scale * 0.18f else 0f

    // Character positions.
    val bodyX = x + lean + hit
    val bodyY = ground

    // ------------------------------------------------------------
    // SHADOW
    // ------------------------------------------------------------

    p.style = Paint.Style.FILL
    p.color = 0x99000000.toInt()

    c.drawOval(
        bodyX - scale * 3.2f,
        ground + scale * 0.15f,
        bodyX + scale * 3.2f,
        ground + scale * 0.85f,
        p
    )

    // ------------------------------------------------------------
    // STAND
    // ------------------------------------------------------------

    val standX = bodyX - dir * scale * 3.0f
    val standY = ground - scale * 4.4f + bob

    // Stand aura.
    p.color = 0x2233CCFF
    c.drawCircle(
        standX,
        standY,
        scale * 2.8f,
        p
    )

    // Stand head shadow.
    p.color = 0x66000000
    c.drawCircle(
        standX,
        standY,
        scale * 1.55f,
        p
    )

    // Stand head.
    p.color = f.accent
    c.drawCircle(
        standX,
        standY,
        scale * 1.30f,
        p
    )

    // Stand face.
    p.color = 0xFFFFD7B5.toInt()
    c.drawCircle(
        standX + dir * scale * 0.18f,
        standY,
        scale * 0.72f,
        p
    )

    // Stand hair/helmet.
    p.color = f.hair

    val standHair = Path()
    standHair.moveTo(
        standX - scale * 1.15f,
        standY - scale * 0.25f
    )
    standHair.lineTo(
        standX - scale * 0.65f,
        standY - scale * 1.25f
    )
    standHair.lineTo(
        standX,
        standY - scale * 1.45f
    )
    standHair.lineTo(
        standX + dir * scale * 0.75f,
        standY - scale * 0.95f
    )
    standHair.lineTo(
        standX + dir * scale * 1.10f,
        standY - scale * 0.20f
    )
    standHair.close()
    c.drawPath(standHair, p)

    // Stand eyes.
    p.color = Color.WHITE
    c.drawRect(
        standX + dir * scale * 0.25f,
        standY - scale * 0.18f,
        standX + dir * scale * 0.52f,
        standY,
        p
    )

    // Stand body.
    p.color = f.accent

    c.drawRoundRect(
        standX - scale * 1.05f,
        standY + scale * 1.0f,
        standX + scale * 1.05f,
        standY + scale * 3.2f,
        scale * 0.35f,
        scale * 0.35f,
        p
    )

    // Stand shoulders.
    p.color = f.hair

    c.drawCircle(
        standX - dir * scale * 1.1f,
        standY + scale * 1.15f,
        scale * 0.55f,
        p
    )

    c.drawCircle(
        standX + dir * scale * 1.1f,
        standY + scale * 1.15f,
        scale * 0.55f,
        p
    )

    // Stand arms.
    p.style = Paint.Style.STROKE
    p.strokeWidth = scale * 0.48f
    p.strokeCap = Paint.Cap.SQUARE
    p.color = f.accent

    val standArmSwing = walk * scale * 0.25f

    c.drawLine(
        standX - dir * scale * 0.75f,
        standY + scale * 1.25f,
        standX - dir * scale * 1.65f,
        standY + scale * 2.15f + standArmSwing,
        p
    )

    c.drawLine(
        standX + dir * scale * 0.75f,
        standY + scale * 1.25f,
        standX + dir * scale * 1.65f,
        standY + scale * 2.05f - standArmSwing,
        p
    )

    // Stand legs.
    c.drawLine(
        standX - scale * 0.55f,
        standY + scale * 3.0f,
        standX - scale * 0.85f,
        standY + scale * 4.25f - walk * scale * 0.25f,
        p
    )

    c.drawLine(
        standX + scale * 0.55f,
        standY + scale * 3.0f,
        standX + scale * 0.85f,
        standY + scale * 4.25f + walk * scale * 0.25f,
        p
    )

    p.style = Paint.Style.FILL

    // ------------------------------------------------------------
    // HUMAN CHARACTER
    // ------------------------------------------------------------

    val hipY = bodyY - scale * 0.8f
    val chestY = bodyY - scale * 3.1f
    val headY = bodyY - scale * 4.45f

    // Legs with animated knees.
    val leftLegSwing = walk * scale * 0.65f
    val rightLegSwing = -walk * scale * 0.65f

    val leftKneeX = bodyX - scale * 0.85f + leftLegSwing
    val leftKneeY = hipY + scale * 1.45f

    val rightKneeX = bodyX + scale * 0.85f + rightLegSwing
    val rightKneeY = hipY + scale * 1.45f

    p.style = Paint.Style.STROKE
    p.strokeWidth = scale * 0.72f
    p.strokeCap = Paint.Cap.SQUARE
    p.color = f.coat

    // Upper legs.
    c.drawLine(
        bodyX - scale * 0.65f,
        hipY,
        leftKneeX,
        leftKneeY,
        p
    )

    c.drawLine(
        bodyX + scale * 0.65f,
        hipY,
        rightKneeX,
        rightKneeY,
        p
    )

    // Lower legs.
    c.drawLine(
        leftKneeX,
        leftKneeY,
        bodyX - scale * 0.95f - leftLegSwing * 0.45f,
        bodyY + scale * 0.05f,
        p
    )

    c.drawLine(
        rightKneeX,
        rightKneeY,
        bodyX + scale * 0.95f - rightLegSwing * 0.45f,
        bodyY + scale * 0.05f,
        p
    )

    // Boots.
    p.strokeWidth = scale * 0.55f

    c.drawLine(
        bodyX - scale * 0.95f - leftLegSwing * 0.45f,
        bodyY,
        bodyX - scale * 1.35f - leftLegSwing * 0.45f,
        bodyY,
        p
    )

    c.drawLine(
        bodyX + scale * 0.95f - rightLegSwing * 0.45f,
        bodyY,
        bodyX + scale * 1.35f - rightLegSwing * 0.45f,
        bodyY,
        p
    )

    // ------------------------------------------------------------
    // BODY
    // ------------------------------------------------------------

    p.style = Paint.Style.FILL
    p.color = f.coat

    c.drawRoundRect(
        bodyX - scale * 1.30f,
        chestY,
        bodyX + scale * 1.30f,
        hipY + scale * 0.35f,
        scale * 0.35f,
        scale * 0.35f,
        p
    )

    // Shirt/armor highlight.
    p.color = 0x55FFFFFF
    c.drawRect(
        bodyX - scale * 0.85f,
        chestY + scale * 0.25f,
        bodyX - scale * 0.35f,
        hipY,
        p
    )

    // Belt.
    p.color = 0xFF111111.toInt()
    c.drawRect(
        bodyX - scale * 1.30f,
        hipY - scale * 0.15f,
        bodyX + scale * 1.30f,
        hipY + scale * 0.18f,
        p
    )

    // Belt buckle.
    p.color = f.accent
    c.drawRect(
        bodyX - scale * 0.25f,
        hipY - scale * 0.20f,
        bodyX + scale * 0.25f,
        hipY + scale * 0.25f,
        p
    )

    // ------------------------------------------------------------
    // ARMS + ELBOWS
    // ------------------------------------------------------------

    val armSwing = walk * scale * 0.75f

    val leftElbowX =
        bodyX - scale * 1.65f + armSwing

    val rightElbowX =
        bodyX + scale * 1.65f - armSwing

    val elbowY = chestY + scale * 1.25f

    p.style = Paint.Style.STROKE
    p.strokeWidth = scale * 0.65f
    p.strokeCap = Paint.Cap.SQUARE
    p.color = f.coat

    // Upper arms.
    c.drawLine(
        bodyX - scale * 1.05f,
        chestY + scale * 0.35f,
        leftElbowX,
        elbowY,
        p
    )

    c.drawLine(
        bodyX + scale * 1.05f,
        chestY + scale * 0.35f,
        rightElbowX,
        elbowY,
        p
    )

    // Forearms.
    c.drawLine(
        leftElbowX,
        elbowY,
        bodyX - scale * 2.0f + armSwing,
        chestY + scale * 2.0f,
        p
    )

    c.drawLine(
        rightElbowX,
        elbowY,
        bodyX + scale * 2.0f - armSwing,
        chestY + scale * 2.0f,
        p
    )

    // Gloves/hands.
    p.style = Paint.Style.FILL
    p.color = f.accent

    c.drawCircle(
        bodyX - scale * 2.0f + armSwing,
        chestY + scale * 2.0f,
        scale * 0.35f,
        p
    )

    c.drawCircle(
        bodyX + scale * 2.0f - armSwing,
        chestY + scale * 2.0f,
        scale * 0.35f,
        p
    )

    // ------------------------------------------------------------
    // NECK
    // ------------------------------------------------------------

    p.color = 0xFFFFD7B5.toInt()

    c.drawRect(
        bodyX - scale * 0.42f,
        chestY - scale * 0.35f,
        bodyX + scale * 0.42f,
        chestY + scale * 0.35f,
        p
    )

    // ------------------------------------------------------------
    // HEAD
    // ------------------------------------------------------------

    p.color = 0xFFFFD7B5.toInt()

    c.drawCircle(
        bodyX,
        headY,
        scale * 0.98f,
        p
    )

    // Face shadow.
    p.color = 0x33000000
    c.drawCircle(
        bodyX + dir * scale * 0.45f,
        headY + scale * 0.20f,
        scale * 0.55f,
        p
    )

    // Hair.
    p.color = f.hair

    val hair = Path()

    hair.moveTo(
        bodyX - scale * 1.0f,
        headY + scale * 0.1f
    )

    hair.lineTo(
        bodyX - scale * 0.85f,
        headY - scale * 0.85f
    )

    hair.lineTo(
        bodyX - scale * 0.35f,
        headY - scale * 1.15f
    )

    hair.lineTo(
        bodyX + scale * 0.10f,
        headY - scale * 0.90f
    )

    hair.lineTo(
        bodyX + dir * scale * 0.55f,
        headY - scale * 1.12f
    )

    hair.lineTo(
        bodyX + dir * scale * 1.0f,
        headY - scale * 0.45f
    )

    hair.lineTo(
        bodyX + dir * scale * 0.95f,
        headY + scale * 0.25f
    )

    hair.close()

    c.drawPath(hair, p)

    // Hair highlight.
    p.color = 0x44FFFFFF
    c.drawRect(
        bodyX - scale * 0.55f,
        headY - scale * 0.78f,
        bodyX - scale * 0.20f,
        headY - scale * 0.35f,
        p
    )

    // Eyes.
    p.color = Color.WHITE

    c.drawRect(
        bodyX - dir * scale * 0.62f,
        headY - scale * 0.12f,
        bodyX - dir * scale * 0.20f,
        headY + scale * 0.08f,
        p
    )

    c.drawRect(
        bodyX + dir * scale * 0.20f,
        headY - scale * 0.12f,
        bodyX + dir * scale * 0.62f,
        headY + scale * 0.08f,
        p
    )

    // Pupils.
    p.color = Color.BLACK

    c.drawRect(
        bodyX - dir * scale * 0.40f,
        headY - scale * 0.08f,
        bodyX - dir * scale * 0.23f,
        headY + scale * 0.10f,
        p
    )

    c.drawRect(
        bodyX + dir * scale * 0.23f,
        headY - scale * 0.08f,
        bodyX + dir * scale * 0.40f,
        headY + scale * 0.10f,
        p
    )

    // Mouth.
    p.color = 0xFF5D2630.toInt()

    c.drawRect(
        bodyX + dir * scale * 0.15f,
        headY + scale * 0.40f,
        bodyX + dir * scale * 0.60f,
        headY + scale * 0.48f,
        p
    )

    // ------------------------------------------------------------
    // PIXEL OUTLINE
    // ------------------------------------------------------------

    p.style = Paint.Style.STROKE
    p.strokeWidth = max(1f, scale * 0.10f)
    p.color = 0xFF080808.toInt()

    c.drawRoundRect(
        bodyX - scale * 1.30f,
        chestY,
        bodyX + scale * 1.30f,
        hipY + scale * 0.35f,
        scale * 0.35f,
        scale * 0.35f,
        p
    )

    c.drawCircle(
        bodyX,
        headY,
        scale * 0.98f,
        p
    )

    p.style = Paint.Style.FILL

    // ------------------------------------------------------------
    // ATTACK / HIT EFFECT
    // ------------------------------------------------------------

    if (playerAttack > now && !enemySide) {
        p.color = 0x99FFFFFF.toInt()

        c.drawCircle(
            bodyX + dir * scale * 2.8f,
            chestY + scale * 1.4f,
            scale * 0.55f,
            p
        )
    }

    if (enemyAttack > now && enemySide) {
        p.color = 0x99FFFFFF.toInt()

        c.drawCircle(
            bodyX + dir * scale * 2.8f,
            chestY + scale * 1.4f,
            scale * 0.55f,
            p
        )
    }
}





private fun jotaroMotionOffset(
    enemySide: Boolean,
    now: Long
): Float {
    val velocity = if (enemySide) enemyMoveSmooth else playerMoveSmooth
    val speed = min(1f, abs(velocity) * 8f)

    // Частота шага зависит от скорости
    val step = sin(animationTime * (7f + speed * 8f))

    // Небольшой вертикальный bounce при ходьбе
    return step * speed * 2.2f
}

private fun jotaroBodyTilt(
    enemySide: Boolean
): Float {
    val velocity = if (enemySide) enemyMoveSmooth else playerMoveSmooth

    // Наклон вперёд при движении
    return (velocity * 18f).coerceIn(-7f, 7f)
}

private fun jotaroStepPhase(
    enemySide: Boolean
): Float {
    val velocity = if (enemySide) enemyMoveSmooth else playerMoveSmooth

    return sin(
        animationTime * (7f + min(1f, abs(velocity) * 8f))
    ) * min(1f, abs(velocity) * 6f)
}

private fun drawJotaro(
    c: Canvas,
    x: Float,
    ground: Float,
    f: Fighter,
    enemySide: Boolean,
    now: Long
) {
    val dir = if (enemySide) -1f else 1f

    // Размер пиксельного персонажа
    val s = (height * 0.0105f).coerceAtLeast(4f)

    // Время анимации
    val t = now / 1000f

    // Плавное покачивание тела
    val breathing = sin(t * 3.0f) * s * 0.035f

    // Физика движения Jotaro
    val velocity = if (enemySide) enemyMoveSmooth else playerMoveSmooth
    val speed = min(1f, abs(velocity) * 6f)

    // Наклон корпуса вперёд при движении
    val bodyTilt = (velocity * 14f).coerceIn(-6f, 6f)

    // Фаза шага: левая и правая ноги работают в противофазе
    val stepPhase = sin(animationTime * (7f + speed * 7f))

    // Вертикальное движение корпуса при шаге
    val stepBounce = abs(stepPhase) * speed * s * 0.10f

    // Пиксельная анимация ног
    // Ноги двигаются в противофазе: когда одна вперёд, другая назад.
    val jotaroStepLeg = stepPhase * speed * s * 0.55f
    val jotaroStepLegOther = -stepPhase * speed * s * 0.55f


    // Определяем движение
    val currentX = if (enemySide) enemyX else playerX
    val moving = abs(currentX - if (enemySide) 0.70f else 0.30f) > 0.015f

    // Наклон корпуса при движении
    val leanTarget = if (moving) dir * s * 0.22f else 0f
    val lean = sin(t * 8.0f) * if (moving) s * 0.06f else s * 0.025f

    // Небольшое движение ног
    val step = if (moving) sin(t * 12f) else 0f

    // Прыжок/покачивание тела
    val bob = breathing

    // -------------------------
    // SHADOW
    // -------------------------
    p.style = Paint.Style.FILL
    p.color = 0x66000000
    c.drawOval(
        x - s * 3.0f,
        ground + s * .05f,
        x + s * 3.0f,
        ground + s * .65f,
        p
    )

    // -------------------------
    // STAR PLATINUM
    // -------------------------
    val sx = x - dir * s * 2.65f + lean * .15f
    val sy = ground - s * 4.15f - bob

    // Aura
    p.color = 0x332E176B
    c.drawCircle(sx, sy, s * 2.25f, p)

    p.color = 0x442E176B
    c.drawCircle(sx, sy, s * 1.85f, p)

    // Stand head
    p.color = 0xFFB39DDB.toInt()
    c.drawCircle(sx, sy, s * 1.05f, p)

    // Helmet / hair
    p.color = 0xFF4527A0.toInt()

    val helmet = Path()
    helmet.moveTo(sx - s * 1.05f, sy - s * .15f)
    helmet.lineTo(sx - s * 1.10f, sy - s * .85f)
    helmet.lineTo(sx - s * .65f, sy - s * 1.20f)
    helmet.lineTo(sx - s * .20f, sy - s * 1.42f)
    helmet.lineTo(sx + dir * s * .20f, sy - s * 1.12f)
    helmet.lineTo(sx + dir * s * .85f, sy - s * .92f)
    helmet.lineTo(sx + dir * s * 1.05f, sy - s * .15f)
    helmet.close()
    c.drawPath(helmet, p)

    // Helmet highlight
    p.color = 0xFF7E57C2.toInt()
    c.drawRect(
        sx - s * .55f,
        sy - s * 1.05f,
        sx + s * .30f,
        sy - s * .82f,
        p
    )

    // Eyes
    p.color = Color.WHITE
    c.drawRect(
        sx + dir * s * .20f,
        sy - s * .20f,
        sx + dir * s * .48f,
        sy - s * .02f,
        p
    )

    p.color = Color.BLACK
    c.drawRect(
        sx + dir * s * .32f,
        sy - s * .18f,
        sx + dir * s * .43f,
        sy - s * .05f,
        p
    )

    // Stand torso
    p.color = 0xFF7E57C2.toInt()
    c.drawRoundRect(
        sx - s * 1.05f,
        sy + s * .80f,
        sx + s * 1.05f,
        sy + s * 3.10f,
        s * .35f,
        s * .35f,
        p
    )

    // Gold armor
    p.color = 0xFFFFD54F.toInt()

    c.drawRect(
        sx - s * .95f,
        sy + s * .88f,
        sx + s * .95f,
        sy + s * 1.22f,
        p
    )

    c.drawCircle(
        sx,
        sy + s * 1.65f,
        s * .20f,
        p
    )

    // -------------------------
    // STAND ARMS
    // -------------------------
    p.style = Paint.Style.STROKE
    p.strokeWidth = s * .38f
    p.strokeCap = Paint.Cap.ROUND

    val armSwing = if (moving) step * s * .18f else 0f

    // Back arm
    p.color = 0xFF9575CD.toInt()
    c.drawLine(
        sx - dir * s * .70f,
        sy + s * 1.25f,
        sx - dir * s * 1.75f,
        sy + s * .75f + armSwing,
        p
    )

    // Front arm
    c.drawLine(
        sx + dir * s * .70f,
        sy + s * 1.25f,
        sx + dir * s * 1.80f,
        sy + s * .65f - armSwing,
        p
    )

    p.style = Paint.Style.FILL

    // Stand fists
    p.color = 0xFFB39DDB.toInt()

    c.drawCircle(
        sx - dir * s * 1.82f,
        sy + s * .68f + armSwing,
        s * .32f,
        p
    )

    c.drawCircle(
        sx + dir * s * 1.87f,
        sy + s * .58f - armSwing,
        s * .32f,
        p
    )

    // -------------------------
    // JOTARO BODY
    // -------------------------
    val cy = ground - s * 4.15f - bob

    // Body
    p.color = f.coat
    c.drawRoundRect(
        x - s * 1.25f + lean,
        cy + s * .70f,
        x + s * 1.25f + lean,
        cy + s * 3.05f,
        s * .30f,
        s * .30f,
        p
    )

    // Coat shoulders
    p.color = 0xFF263238.toInt()
    c.drawRect(
        x - s * 1.45f + lean,
        cy + s * .75f,
        x + s * 1.45f + lean,
        cy + s * 1.20f,
        p
    )

    // Belt
    p.color = 0xFF111820.toInt()
    c.drawRect(
        x - s * 1.20f + lean,
        cy + s * 2.55f,
        x + s * 1.20f + lean,
        cy + s * 2.85f,
        p
    )

    // Belt buckle
    p.color = 0xFFFFD54F.toInt()
    c.drawRect(
        x - s * .22f + lean,
        cy + s * 2.50f,
        x + s * .22f + lean,
        cy + s * 2.90f,
        p
    )

    // -------------------------
    // HEAD
    // -------------------------
    p.color = 0xFFFFD7B5.toInt()

    c.drawCircle(
        x + lean,
        cy,
        s * .92f,
        p
    )

    // Face shadow
    p.color = 0xFFB98262.toInt()

    c.drawRect(
        x + dir * s * .25f + lean,
        cy + s * .20f,
        x + dir * s * .70f + lean,
        cy + s * .43f,
        p
    )

    // Hair / hat
    p.color = f.hair

    val hair = Path()
    hair.moveTo(x - s * 1.0f + lean, cy - s * .15f)
    hair.lineTo(x - s * .95f + lean, cy - s * 1.00f)
    hair.lineTo(x - s * .45f + lean, cy - s * 1.35f)
    hair.lineTo(x + dir * s * .05f + lean, cy - s * 1.08f)
    hair.lineTo(x + dir * s * .45f + lean, cy - s * 1.30f)
    hair.lineTo(x + dir * s * .85f + lean, cy - s * .85f)
    hair.lineTo(x + dir * s * 1.00f + lean, cy - s * .15f)
    hair.close()
    c.drawPath(hair, p)

    // Eyes
    p.color = Color.BLACK

    c.drawRect(
        x + dir * s * .22f + lean,
        cy - s * .10f,
        x + dir * s * .42f + lean,
        cy + s * .03f,
        p
    )

    c.drawRect(
        x + dir * s * .55f + lean,
        cy - s * .10f,
        x + dir * s * .75f + lean,
        cy + s * .03f,
        p
    )

    // Mouth
    p.color = 0xFF6D4034.toInt()
    c.drawRect(
        x + dir * s * .25f + lean,
        cy + s * .42f,
        x + dir * s * .65f + lean,
        cy + s * .49f,
        p
    )

    // -------------------------
    // JOTARO ARMS
    // -------------------------
    p.style = Paint.Style.STROKE
    p.strokeWidth = s * .48f
    p.strokeCap = Paint.Cap.ROUND

    val playerArm = if (moving) step * s * .25f else 0f

    p.color = f.coat

    // Left arm
    c.drawLine(
        x - s * 1.10f + lean,
        cy + s * 1.00f,
        x - s * 1.65f + lean,
        cy + s * 2.05f + playerArm,
        p
    )

    // Right arm
    c.drawLine(
        x + s * 1.10f + lean,
        cy + s * 1.00f,
        x + s * 1.60f + lean,
        cy + s * 2.00f - playerArm,
        p
    )

    p.style = Paint.Style.FILL

    // Hands
    p.color = 0xFFFFD7B5.toInt()

    c.drawCircle(
        x - s * 1.68f + lean,
        cy + s * 2.12f + playerArm,
        s * .28f,
        p
    )

    c.drawCircle(
        x + s * 1.63f + lean,
        cy + s * 2.07f - playerArm,
        s * .28f,
        p
    )

    // -------------------------
    // LEGS
    // -------------------------
    p.color = f.coat

    val leftStep = step * s * .30f
    val rightStep = -step * s * .30f

    c.drawRoundRect(
        x - s * .90f + lean + leftStep,
        cy + s * 2.90f,
        x - s * .15f + lean + leftStep,
        cy + s * 4.10f,
        s * .20f,
        s * .20f,
        p
    )

    c.drawRoundRect(
        x + s * .15f + lean + rightStep,
        cy + s * 2.90f,
        x + s * .90f + lean + rightStep,
        cy + s * 4.10f,
        s * .20f,
        s * .20f,
        p
    )

    // Boots
    p.color = 0xFF111820.toInt()

    c.drawRoundRect(
        x - s * 1.00f + lean + leftStep,
        cy + s * 3.85f,
        x - s * .05f + lean + leftStep,
        cy + s * 4.25f,
        s * .15f,
        s * .15f,
        p
    )

    c.drawRoundRect(
        x + s * .05f + lean + rightStep,
        cy + s * 3.85f,
        x + s * 1.00f + lean + rightStep,
        cy + s * 4.25f,
        s * .15f,
        s * .15f,
        p
    )

    // Reset paint
    p.style = Paint.Style.FILL
    p.strokeWidth = 1f
    p.strokeCap = Paint.Cap.BUTT
}


private fun drawMiniCharacter(c: Canvas, x: Float, y: Float, s: Float, f: Fighter, active: Boolean) {
        p.color = f.accent; c.drawCircle(x, y-s*2.3f, s*.65f, p)
        p.color = f.hair; c.drawArc(x-s*.7f,y-s*3f,x+s*.7f,y-s*1.8f,180f,180f,true,p)
        p.color=f.coat; c.drawRoundRect(x-s*.75f,y-s*1.7f,x+s*.75f,y+s*.7f,s*.3f,s*.3f,p)
        p.color=f.accent; p.style=Paint.Style.STROKE;p.strokeWidth=s*.35f
        c.drawLine(x-s*.5f,y-s*.9f,x-s*1.3f,y+s*.1f,p); c.drawLine(x+s*.5f,y-s*.9f,x+s*1.3f,y+s*.1f,p)
        p.style=Paint.Style.FILL
        if(active){p.color=Color.WHITE;p.style=Paint.Style.STROKE;p.strokeWidth=2f;c.drawCircle(x,y-s*1.1f,s*2.0f,p);p.style=Paint.Style.FILL}
    }

    private fun button(c: Canvas,l:Float,t:Float,r:Float,b:Float,label:String,color:Int) {
        panel(c,l,t,r,b,color,18f)
        text(c,label,(l+r)/2f,(t+b)/2f+8f,16f,Color.WHITE)
    }
    private fun healthBar(c: Canvas,l:Float,t:Float,r:Float,b:Float,v:Float,color:Int){
        panel(c,l,t,r,b,0xFF1C252C.toInt(),7f)
        panel(c,l,t,l+(r-l)*v.coerceIn(0f,100f)/100f,b,color,7f)
    }
    private fun panel(c:Canvas,l:Float,t:Float,r:Float,b:Float,color:Int,rad:Float){
        p.color=color;c.drawRoundRect(l,t,r,b,rad,rad,p)
    }
    private fun text(c:Canvas,s:String,x:Float,y:Float,size:Float,color:Int=Color.WHITE){
        title.textSize=size;title.color=color;c.drawText(s,x,y,title)
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        val x=e.x; val y=e.y
        if (screen == Screen.FIGHT) {
            if (result != null && e.action == MotionEvent.ACTION_UP) { startFight(); return true }
            val bx=width*.14f; val by=height*.80f; val jr=height*.12f
            when(e.action){
                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                    if (joyPointer==-1 && hypot(x-bx,y-by)<jr || joyPointer==e.getPointerId(e.actionIndex)) {
                        joyPointer=e.getPointerId(e.actionIndex); joyActive=true
                        joyDx=((x-bx)/jr).coerceIn(-1f,1f); joyDy=((y-by)/jr).coerceIn(-1f,1f)
                        playerX=(playerX+joyDx*.008f).coerceIn(.08f,.62f)
                        return true
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if(e.getPointerId(e.actionIndex)==joyPointer){joyPointer=-1;joyActive=false;joyDx=0f;joyDy=0f;return true}
                }
            }
            if(e.action==MotionEvent.ACTION_UP){
                when {
                    x in width*.70f..width*.80f && y in height*.76f..height*.88f -> normalAttack()
                    x in width*.82f..width*.92f && y in height*.76f..height*.88f -> dash()
                    x in width*.70f..width*.80f && y >= height*.90f -> skill()
                    x in width*.82f..width*.92f && y >= height*.90f -> ultimate()
                }
            }
            return true
        }

        if(e.action != MotionEvent.ACTION_UP) return true
        if(screen==Screen.MENU){
            if(y in height*.34f..height*.46f) startFight()
            else if(y in height*.49f..height*.61f) screen=Screen.SELECT
        } else {
            val cw=width*.235f; val ch=height*.14f
            if(y>=height*.085f && y<height*.085f+5*ch){
                val col=(x/(cw)).toInt(); val row=((y-height*.085f)/ch).toInt()
                val i=row*4+col
                if(i in fighters.indices) selected=i
            }
        }
        invalidate(); return true
    }

    private fun startFight(){
        enemy=(selected+1+Random.nextInt(fighters.size-1))%fighters.size
        hp1=100f;hp2=100f;energy=100f;playerX=.28f;enemyX=.72f
        result=null;screen=Screen.FIGHT;enemyAttack=System.currentTimeMillis()+800
        show("FIGHT!",700);soundPool.play(sPunch,.8f,.8f,1,0,1f)
    }
    private fun normalAttack(){
        val now=System.currentTimeMillis()
        if(abs(enemyX-playerX)>.36f){show("TOO FAR",400);return}
        hp2=max(0f,hp2-8);energy=min(100f,energy+7);playerAttack=now+180;hitFlash=now+140
        soundPool.play(sPunch,.9f,.9f,1,0,1f);soundPool.play(sHit,.7f,.7f,1,0,1.2f)
        show(fighters[selected].skills[0],350);checkWin()
    }
    private fun dash(){
        playerX=(playerX+.16f).coerceAtMost(.62f);energy=min(100f,energy+4)
        soundPool.play(sSpecial,.5f,.5f,1,0,1.3f);show("DASH!",350)
    }
    private fun skill(){
        if(energy<25){show("LOW ENERGY",500);return}
        energy-=25
        val f=fighters[selected]
        if(f.stand=="CRAZY DIAMOND" || f.stand=="GOLD EXPERIENCE") hp1=min(100f,hp1+20f)
        else hp2=max(0f,hp2-17f)
        specialFlash=System.currentTimeMillis()+300;hitFlash=System.currentTimeMillis()+180
        soundPool.play(sSpecial,1f,1f,1,0,1f);show(f.skills[1],650);checkWin()
    }
    private fun ultimate(){
        if(energy<60){show("NEED 60 ENERGY",500);return}
        energy-=60
        hp2=max(0f,hp2-30f);specialFlash=System.currentTimeMillis()+650
        soundPool.play(sSpecial,1f,1f,1,0,.65f);show(fighters[selected].skills[2],900);checkWin()
    }
    private fun checkWin(){
        if(hp2<=0){result="VICTORY";soundPool.play(sWin,1f,1f,1,0,1f)}
        else if(hp1<=0){result="DEFEAT";soundPool.play(sHit,1f,1f,1,0,.6f)}
    }
    private fun show(s:String,ms:Long){message=s;messageUntil=System.currentTimeMillis()+ms}
}
