package com.example.overlay

import android.annotation.SuppressLint
import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.DisplayMetrics
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.ai.ChartAiAnalyzer
import com.example.ai.configureAppCheck
import com.example.data.local.ChartPulseDatabase
import com.example.data.local.ScanHistoryMapper
import com.example.engine.QuotexChartVisionEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

private const val TAG = "FloatingOverlayService"
private const val CHANNEL_ID = "chartpulse_overlay_channel"
private const val NOTIFICATION_ID = 7401

class FloatingOverlayService : Service() {

    companion object {
        const val ACTION_START = "com.example.overlay.START"
        const val ACTION_STOP = "com.example.overlay.STOP"
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_RESULT_DATA = "result_data"
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val aiAnalyzer = ChartAiAnalyzer()

    private lateinit var windowManager: WindowManager
    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null

    private var overlayCanvasView: OverlayCanvasView? = null
    private var bubbleContainer: LinearLayout? = null
    private var bubbleParams: WindowManager.LayoutParams? = null
    private var expandedMenu: LinearLayout? = null
    private var isMenuExpanded = false
    private var isCapturing = false
    private var isAutoLive = false
    private var autoLiveJob: Job? = null
    private var autoLiveButton: TextView? = null

    private var screenWidth = 1080
    private var screenHeight = 2400
    private var screenDensity = 420

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        resolveDisplayMetrics()
        createNotificationChannel()
        // Safely ensure Firebase/AppCheck if google-services.json is configured in this build
        if (ChartAiAnalyzer.ensureFirebaseReady(applicationContext)) {
            configureAppCheck(applicationContext, null)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        val notification = buildNotification()
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to enter foreground mediaProjection service", e)
            stopSelf()
            return START_NOT_STICKY
        }

        val resultCode = intent?.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
            ?: Activity.RESULT_CANCELED
        val resultData: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent?.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent?.getParcelableExtra(EXTRA_RESULT_DATA)
        }

        if (resultCode == Activity.RESULT_OK && resultData != null) {
            setupMediaProjection(resultCode, resultData)
        }

        attachOverlayViews()
        OverlayStateBridge.update {
            it.copy(
                isServiceRunning = true,
                lastMessageBn = "ভাসমান বাবল চালু আছে — Quotex-এ গিয়ে ট্যাপ করুন",
                lastMessageEn = "Floating bubble active — open Quotex and tap to scan"
            )
        }
        return START_NOT_STICKY
    }

    private fun resolveDisplayMetrics() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager.currentWindowMetrics.bounds
            screenWidth = bounds.width().coerceAtLeast(360)
            screenHeight = bounds.height().coerceAtLeast(640)
            screenDensity = resources.displayMetrics.densityDpi
        } else {
            val metrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay?.getRealMetrics(metrics)
            screenWidth = metrics.widthPixels.coerceAtLeast(360)
            screenHeight = metrics.heightPixels.coerceAtLeast(640)
            screenDensity = metrics.densityDpi
        }
    }

    private fun setupMediaProjection(resultCode: Int, resultData: Intent) {
        releaseProjection()
        try {
            val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            val mp = mpm.getMediaProjection(resultCode, resultData) ?: return
            mp.registerCallback(object : MediaProjection.Callback() {
                override fun onStop() {
                    Log.d(TAG, "MediaProjection stopped by system")
                    releaseProjection()
                }
            }, mainHandler)

            val reader = ImageReader.newInstance(
                screenWidth,
                screenHeight,
                PixelFormat.RGBA_8888,
                2
            )
            val vd = mp.createVirtualDisplay(
                "ChartPulseCapture",
                screenWidth,
                screenHeight,
                screenDensity,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                reader.surface,
                null,
                mainHandler
            )
            mediaProjection = mp
            imageReader = reader
            virtualDisplay = vd
            Log.d(TAG, "MediaProjection initialized (${screenWidth}x${screenHeight})")
        } catch (e: Exception) {
            Log.e(TAG, "MediaProjection setup failed", e)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachOverlayViews() {
        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        // 1. Full-screen click-through annotation layer
        if (overlayCanvasView == null) {
            val canvasView = OverlayCanvasView(this)
            val canvasParams = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                overlayType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            )
            windowManager.addView(canvasView, canvasParams)
            overlayCanvasView = canvasView
        }

        // 2. Draggable matte-graphite floating control bubble & expandable quick menu
        if (bubbleContainer == null) {
            val root = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.END
            }

            // Sleek circular trigger pill
            val trigger = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                val sizePx = dp(50)
                layoutParams = LinearLayout.LayoutParams(sizePx, sizePx)
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.parseColor("#EB0C1017"))
                    setStroke(dp(1.2f), Color.parseColor("#665DA9F6"))
                }
                elevation = dp(10).toFloat()
            }

            val icon = ImageView(this).apply {
                setImageResource(R.drawable.ic_overlay_bubble_mark)
                scaleType = ImageView.ScaleType.CENTER_INSIDE
                val inner = dp(28)
                layoutParams = LinearLayout.LayoutParams(inner, inner)
            }
            trigger.addView(icon)

            // Expandable mini glass action bar
            val menu = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                visibility = View.GONE
                val pad = dp(6)
                setPadding(pad, pad, pad, pad)
                background = GradientDrawable().apply {
                    cornerRadius = dp(14).toFloat()
                    setColor(Color.parseColor("#F00C1017"))
                    setStroke(dp(1), Color.parseColor("#FF232C3D"))
                }
                elevation = dp(10).toFloat()
                val lp = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(8) }
                layoutParams = lp
            }

            menu.addView(makeMenuButton("স্ক্যান / Scan", Color.parseColor("#16BD84")) {
                collapseMenu()
                captureAndAnalyze()
            })
            val autoBtn = makeMenuButton("অটো লাইভ: বন্ধ", Color.parseColor("#5DA9F6")) {
                toggleAutoLive()
                collapseMenu()
            }
            autoLiveButton = autoBtn
            menu.addView(autoBtn)
            menu.addView(makeMenuButton("ক্লিয়ার / Clear", Color.parseColor("#98A3B5")) {
                collapseMenu()
                stopAutoLive()
                overlayCanvasView?.clearAll()
            })
            menu.addView(makeMenuButton("অ্যাপ খুলুন", Color.parseColor("#E0A83B")) {
                collapseMenu()
                val launch = Intent(this, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                }
                startActivity(launch)
            })
            menu.addView(makeMenuButton("বন্ধ করুন / Exit", Color.parseColor("#EA4C61")) {
                stopAutoLive()
                stopSelf()
            })

            root.addView(trigger)
            root.addView(menu)

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                overlayType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = screenWidth - dp(66)
                y = (screenHeight * 0.28f).toInt()
            }

            var initialX = 0
            var initialY = 0
            var touchStartX = 0f
            var touchStartY = 0f
            var moved = false
            var longPressTriggered = false

            val longPressRunnable = Runnable {
                longPressTriggered = true
                toggleMenu()
            }

            trigger.setOnTouchListener { _, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        initialX = params.x
                        initialY = params.y
                        touchStartX = event.rawX
                        touchStartY = event.rawY
                        moved = false
                        longPressTriggered = false
                        mainHandler.postDelayed(longPressRunnable, 420L)
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = event.rawX - touchStartX
                        val dy = event.rawY - touchStartY
                        if (abs(dx) > dp(6) || abs(dy) > dp(6)) {
                            moved = true
                            mainHandler.removeCallbacks(longPressRunnable)
                        }
                        params.x = (initialX + dx.toInt()).coerceIn(0, screenWidth - dp(54))
                        params.y = (initialY + dy.toInt()).coerceIn(dp(24), screenHeight - dp(80))
                        runCatching { windowManager.updateViewLayout(root, params) }
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        mainHandler.removeCallbacks(longPressRunnable)
                        if (!moved && !longPressTriggered) {
                            if (isMenuExpanded) {
                                collapseMenu()
                            } else {
                                // Single tap triggers immediate live Quotex screen scan!
                                captureAndAnalyze()
                            }
                        } else if (moved) {
                            // Subtle magnetic snap to left or right edge
                            val snapRight = params.x > screenWidth / 2
                            params.x = if (snapRight) screenWidth - dp(58) else dp(8)
                            runCatching { windowManager.updateViewLayout(root, params) }
                        }
                        true
                    }
                    else -> false
                }
            }

            windowManager.addView(root, params)
            bubbleContainer = root
            bubbleParams = params
            expandedMenu = menu
        }
    }

    private fun toggleMenu() {
        isMenuExpanded = !isMenuExpanded
        expandedMenu?.visibility = if (isMenuExpanded) View.VISIBLE else View.GONE
    }

    private fun collapseMenu() {
        isMenuExpanded = false
        expandedMenu?.visibility = View.GONE
    }

    private fun makeMenuButton(label: String, accent: Int, onClick: () -> Unit): TextView {
        return TextView(this).apply {
            text = label
            setTextColor(accent)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setPadding(dp(12), dp(9), dp(12), dp(9))
            setOnClickListener { onClick() }
        }
    }

    private fun toggleAutoLive() {
        if (isAutoLive) {
            stopAutoLive()
        } else {
            isAutoLive = true
            autoLiveButton?.text = "অটো লাইভ: চালু ✓"
            autoLiveButton?.setTextColor(Color.parseColor("#16BD84"))
            autoLiveJob?.cancel()
            autoLiveJob = scope.launch {
                while (isAutoLive) {
                    captureAndAnalyze(quickCvPreferred = true)
                    delay(3_600L)
                }
            }
        }
    }

    private fun stopAutoLive() {
        isAutoLive = false
        autoLiveJob?.cancel()
        autoLiveJob = null
        autoLiveButton?.text = "অটো লাইভ: বন্ধ"
        autoLiveButton?.setTextColor(Color.parseColor("#5DA9F6"))
    }

    private fun captureAndAnalyze(quickCvPreferred: Boolean = false) {
        if (isCapturing) return
        val reader = imageReader
        if (reader == null || mediaProjection == null) {
            overlayCanvasView?.showError("স্ক্রিন ক্যাপচার অনুমতি সক্রিয় নেই — অ্যাপ থেকে আবার চালু করুন।")
            return
        }

        isCapturing = true
        OverlayStateBridge.update {
            it.copy(
                isScanning = true,
                lastMessageBn = "লাইভ স্ক্রিন স্ক্যান চলছে...",
                lastMessageEn = "Scanning live screen..."
            )
        }

        scope.launch {
            var frame: Bitmap? = null
            try {
                // Temporarily hide bubble & previous overlay so Quotex chart capture is 100% clean
                bubbleContainer?.visibility = View.INVISIBLE
                overlayCanvasView?.clearAll()
                delay(140L)

                frame = withContext(Dispatchers.Default) { acquireLatestBitmap(reader) }
                bubbleContainer?.visibility = View.VISIBLE

                val captured = frame
                if (captured == null) {
                    overlayCanvasView?.showError("স্ক্রিন ফ্রেম পাওয়া যায়নি — আবার ট্যাপ করুন।")
                    return@launch
                }

                // Start precision optical scan sweep directly over Quotex
                overlayCanvasView?.startOpticalScan()

                val firebaseReady = ChartAiAnalyzer.ensureFirebaseReady(applicationContext)
                val result = if (!quickCvPreferred && firebaseReady) {
                    try {
                        aiAnalyzer.analyzeBitmap(
                            bitmap = captured,
                            assetLabel = "Quotex Live Scan",
                            timeframe = "Auto"
                        )
                    } catch (aiError: Exception) {
                        Log.w(TAG, "AI Vision unavailable, switching to real on-device CV scan", aiError)
                        withContext(Dispatchers.Default) {
                            QuotexChartVisionEngine.analyze(captured, "Quotex Live", "Auto")
                        }
                    }
                } else {
                    // Instant real on-device candlestick pixel analysis (works offline & without Firebase!)
                    delay(480L) // Brief smooth optical sweep so animation feels crisp & intentional
                    withContext(Dispatchers.Default) {
                        QuotexChartVisionEngine.analyze(captured, "Quotex Live", "Auto")
                    }
                }

                overlayCanvasView?.showAnalysis(result)
                OverlayStateBridge.update {
                    it.copy(
                        isScanning = false,
                        lastDirection = result.direction.name,
                        lastProbability = result.probabilityPercent,
                        lastMessageBn = "${result.direction.name} ${result.probabilityPercent}% • ${result.trendLabelBn}",
                        lastMessageEn = "${result.direction.name} ${result.probabilityPercent}% • ${result.trendLabelEn}"
                    )
                }

                // Save scan to local Room history automatically
                if (result.zones.isNotEmpty() || result.patterns.isNotEmpty()) {
                    withContext(Dispatchers.IO) {
                        ChartPulseDatabase.getInstance(applicationContext)
                            .scanHistoryDao()
                            .insert(ScanHistoryMapper.toEntity(result))
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Live overlay analysis error", e)
                bubbleContainer?.visibility = View.VISIBLE
                val msg = e.localizedMessage ?: "স্ক্যান ব্যর্থ হয়েছে।"
                overlayCanvasView?.showError(msg)
                OverlayStateBridge.update {
                    it.copy(isScanning = false, lastMessageBn = msg, lastMessageEn = msg)
                }
            } finally {
                runCatching { frame?.recycle() }
                isCapturing = false
            }
        }
    }

    private fun acquireLatestBitmap(reader: ImageReader): Bitmap? {
        val image = reader.acquireLatestImage() ?: return null
        return try {
            val plane = image.planes[0]
            val buffer = plane.buffer
            val pixelStride = plane.pixelStride
            val rowStride = plane.rowStride
            val rowPadding = rowStride - pixelStride * image.width
            val paddedWidth = image.width + rowPadding / pixelStride
            val raw = Bitmap.createBitmap(paddedWidth, image.height, Bitmap.Config.ARGB_8888)
            raw.copyPixelsFromBuffer(buffer)
            if (paddedWidth == image.width) {
                raw
            } else {
                val cropped = Bitmap.createBitmap(raw, 0, 0, image.width, image.height)
                raw.recycle()
                cropped
            }
        } finally {
            image.close()
        }
    }

    private fun releaseProjection() {
        runCatching { virtualDisplay?.release() }
        runCatching { imageReader?.close() }
        runCatching { mediaProjection?.stop() }
        virtualDisplay = null
        imageReader = null
        mediaProjection = null
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "ChartPulse Floating Overlay",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Controls active floating chart analyzer overlay"
            }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, FloatingOverlayService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_overlay_stat)
            .setContentTitle("ChartPulse ফ্লোটিং ওভারলে চালু")
            .setContentText("Quotex-এ গিয়ে ভাসমান বাবলে ট্যাপ করে বিশ্লেষণ করুন")
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(0, "বন্ধ করুন", stopIntent)
            .build()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    private fun dp(value: Float): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        stopAutoLive()
        scope.cancel()
        mainHandler.removeCallbacksAndMessages(null)
        releaseProjection()
        bubbleContainer?.let { runCatching { windowManager.removeView(it) } }
        overlayCanvasView?.let { runCatching { windowManager.removeView(it) } }
        bubbleContainer = null
        overlayCanvasView = null
        OverlayStateBridge.reset()
        super.onDestroy()
    }
}
