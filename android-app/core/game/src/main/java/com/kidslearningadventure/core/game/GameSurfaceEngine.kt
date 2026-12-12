package com.kidslearningadventure.core.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Build
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Contract implemented by each dedicated 2D/3D-styled game renderer (Levels 1, 3, 5, 7, 9).
 */
interface AdventureGameRenderer {
    fun onViewportChanged(width: Int, height: Int)
    fun update(dtSeconds: Float)
    fun render(canvas: Canvas, width: Int, height: Int)
    fun onTouch(action: Int, x: Float, y: Float): Boolean = false
}

/**
 * Dedicated Android SurfaceView hosting a smooth 60fps game loop decoupled from Compose recomposition.
 * Handles hardware-accelerated canvas locking, pause/resume, and leak-free thread teardown.
 */
class AdventureGameSurfaceView(
    context: Context,
    private val renderer: AdventureGameRenderer,
) : SurfaceView(context), SurfaceHolder.Callback {

    @Volatile
    private var isRunning = false

    @Volatile
    private var isPaused = false

    @Volatile
    private var surfaceWidth = 0

    @Volatile
    private var surfaceHeight = 0

    private var renderThread: Thread? = null

    init {
        holder.addCallback(this)
        isFocusable = true
    }

    fun setPaused(paused: Boolean) {
        isPaused = paused
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        startLoop()
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        surfaceWidth = width
        surfaceHeight = height
        renderer.onViewportChanged(width, height)
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        stopLoop()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (isPaused) return false
        return renderer.onTouch(event.actionMasked, event.x, event.y) || super.onTouchEvent(event)
    }

    private fun startLoop() {
        if (isRunning) return
        isRunning = true
        renderThread = Thread(
            {
                var lastNanos = System.nanoTime()
                val targetFrameMs = 16L

                while (isRunning) {
                    val nowNanos = System.nanoTime()
                    val rawDt = (nowNanos - lastNanos) / 1_000_000_000f
                    lastNanos = nowNanos
                    val dt = rawDt.coerceIn(0.001f, 0.05f)

                    if (!isPaused && surfaceWidth > 0 && surfaceHeight > 0) {
                        renderer.update(dt)
                    }

                    val canvas = lockBestCanvas()
                    if (canvas != null) {
                        try {
                            if (surfaceWidth > 0 && surfaceHeight > 0) {
                                renderer.render(canvas, surfaceWidth, surfaceHeight)
                            }
                        } finally {
                            runCatching { holder.unlockCanvasAndPost(canvas) }
                        }
                    }

                    val frameElapsedMs = (System.nanoTime() - nowNanos) / 1_000_000L
                    val sleepMs = targetFrameMs - frameElapsedMs
                    if (sleepMs > 0) {
                        try {
                            Thread.sleep(sleepMs)
                        } catch (_: InterruptedException) {
                            break
                        }
                    }
                }
            },
            "AdventureGameLoop",
        ).apply { start() }
    }

    fun stopLoop() {
        isRunning = false
        val thread = renderThread
        renderThread = null
        if (thread != null && thread !== Thread.currentThread()) {
            thread.interrupt()
            runCatching { thread.join(300L) }
        }
    }

    private fun lockBestCanvas(): Canvas? {
        if (!holder.surface.isValid) return null
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                holder.lockHardwareCanvas()
            } else {
                holder.lockCanvas()
            }
        }.getOrElse {
            runCatching { holder.lockCanvas() }.getOrNull()
        }
    }
}

/**
 * Lifecycle-aware Compose host embedding [AdventureGameSurfaceView] via [AndroidView].
 * Automatically pauses the render loop on ON_PAUSE and cleans up on disposal.
 */
@Composable
fun GameSurfaceHost(
    renderer: AdventureGameRenderer,
    isPaused: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val surfaceView = remember(renderer) {
        AdventureGameSurfaceView(context, renderer)
    }

    DisposableEffect(lifecycleOwner, surfaceView, isPaused) {
        surfaceView.setPaused(isPaused)
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> surfaceView.setPaused(true)
                Lifecycle.Event.ON_RESUME -> surfaceView.setPaused(isPaused)
                Lifecycle.Event.ON_DESTROY -> surfaceView.stopLoop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            surfaceView.setPaused(true)
            surfaceView.stopLoop()
        }
    }

    AndroidView(
        factory = { surfaceView },
        update = { view -> view.setPaused(isPaused) },
        modifier = modifier,
    )
}

/**
 * Reusable burst particle & pop-ring system for arcade, puzzle, and racing visual effects.
 */
class ParticleBurstSystem {

    private data class Particle(
        var x: Float,
        var y: Float,
        var vx: Float,
        var vy: Float,
        var radius: Float,
        val color: Int,
        var life: Float,
        val maxLife: Float,
    )

    private data class PopRing(
        val x: Float,
        val y: Float,
        var radius: Float,
        val maxRadius: Float,
        val color: Int,
        var life: Float,
        val maxLife: Float,
    )

    private val particles = mutableListOf<Particle>()
    private val rings = mutableListOf<PopRing>()
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 8f
    }

    private val burstColors = intArrayOf(
        Color.parseColor("#FFCA28"),
        Color.parseColor("#FF6B5B"),
        Color.parseColor("#2B9CFF"),
        Color.parseColor("#45C954"),
        Color.parseColor("#AB47BC"),
        Color.parseColor("#FF9538"),
    )

    @Synchronized
    fun emitBurst(x: Float, y: Float, primaryColor: Int = burstColors[0], count: Int = 14) {
        rings.add(
            PopRing(
                x = x,
                y = y,
                radius = 16f,
                maxRadius = 96f,
                color = primaryColor,
                life = 0.35f,
                maxLife = 0.35f,
            ),
        )
        for (i in 0 until count) {
            val angle = (2.0 * PI * i / count) + Random.nextDouble(-0.2, 0.2)
            val speed = Random.nextFloat() * 260f + 120f
            val color = if (i % 2 == 0) primaryColor else burstColors[i % burstColors.size]
            particles.add(
                Particle(
                    x = x,
                    y = y,
                    vx = (cos(angle) * speed).toFloat(),
                    vy = (sin(angle) * speed).toFloat() - 80f,
                    radius = Random.nextFloat() * 9f + 6f,
                    color = color,
                    life = 0.55f,
                    maxLife = 0.55f,
                ),
            )
        }
    }

    @Synchronized
    fun update(dtSeconds: Float) {
        val pIter = particles.iterator()
        while (pIter.hasNext()) {
            val p = pIter.next()
            p.life -= dtSeconds
            if (p.life <= 0f) {
                pIter.remove()
            } else {
                p.vy += 420f * dtSeconds
                p.x += p.vx * dtSeconds
                p.y += p.vy * dtSeconds
            }
        }

        val rIter = rings.iterator()
        while (rIter.hasNext()) {
            val r = rIter.next()
            r.life -= dtSeconds
            if (r.life <= 0f) {
                rIter.remove()
            } else {
                val progress = 1f - (r.life / r.maxLife)
                r.radius = 16f + (r.maxRadius - 16f) * progress
            }
        }
    }

    @Synchronized
    fun render(canvas: Canvas) {
        for (r in rings) {
            val alpha = ((r.life / r.maxLife) * 220f).toInt().coerceIn(0, 255)
            ringPaint.color = r.color
            ringPaint.alpha = alpha
            canvas.drawCircle(r.x, r.y, r.radius, ringPaint)
        }

        for (p in particles) {
            val alpha = ((p.life / p.maxLife) * 255f).toInt().coerceIn(0, 255)
            fillPaint.color = p.color
            fillPaint.alpha = alpha
            canvas.drawCircle(p.x, p.y, p.radius * (0.4f + 0.6f * (p.life / p.maxLife)), fillPaint)
        }
    }

    @Synchronized
    fun clear() {
        particles.clear()
        rings.clear()
    }
}
