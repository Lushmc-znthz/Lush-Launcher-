package com.example.overlay

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

/**
 * Real Android WindowManager floating LUSH LAUNCHER overlay service.
 *
 * Renders a small, draggable LUSH logo icon that floats above running games/apps
 * (requiring explicit user-granted SYSTEM_ALERT_WINDOW permission) and opens a compact
 * 12-item in-game context menu that deep-links directly into LUSH LAUNCHER screens.
 */
class LushFloatingOverlayService : Service() {

    private var windowManager: WindowManager? = null
    private var iconView: View? = null
    private var menuView: View? = null
    private var iconParams: WindowManager.LayoutParams? = null
    private var isMenuOpen = false

    private val prefs by lazy { getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        if (!Settings.canDrawOverlays(this)) {
            _isRunning.value = false
            stopSelf()
            return
        }
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        createFloatingIcon()
        _isRunning.value = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (intent?.action == ACTION_REFRESH) {
            applyIconStyle()
        }
        return START_STICKY
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics).toInt()

    private fun createFloatingIcon() {
        val sizeDp = prefs.getInt(KEY_SIZE_DP, 44).coerceIn(34, 68)
        val opacity = prefs.getFloat(KEY_OPACITY, 0.90f).coerceIn(0.35f, 1f)
        val savedX = prefs.getInt(KEY_POS_X, dp(14))
        val savedY = prefs.getInt(KEY_POS_Y, dp(120))

        val container = FrameLayout(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#CC040A1E"))
                setStroke(dp(1), Color.parseColor("#AA00E5FF"))
            }
            alpha = opacity
            elevation = dp(6).toFloat()
        }

        val logo = ImageView(this).apply {
            setImageResource(R.drawable.lush_logo)
            scaleType = ImageView.ScaleType.CENTER_CROP
            setPadding(dp(4), dp(4), dp(4), dp(4))
            contentDescription = "LUSH Launcher In-Game Menu"
        }
        container.addView(
            logo,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        )

        val windowType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            dp(sizeDp),
            dp(sizeDp),
            windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = savedX
            y = savedY
        }

        var downX = 0
        var downY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false

        container.setOnTouchListener { _, ev ->
            when (ev.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = params.x
                    downY = params.y
                    touchX = ev.rawX
                    touchY = ev.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (ev.rawX - touchX).toInt()
                    val dy = (ev.rawY - touchY).toInt()
                    if (abs(dx) > dp(4) || abs(dy) > dp(4)) moved = true
                    if (moved) {
                        params.x = downX + dx
                        params.y = downY + dy
                        runCatching { windowManager?.updateViewLayout(container, params) }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (moved) {
                        prefs.edit().putInt(KEY_POS_X, params.x).putInt(KEY_POS_Y, params.y).apply()
                    } else {
                        toggleMenu()
                    }
                    true
                }
                else -> false
            }
        }

        iconView = container
        iconParams = params
        runCatching { windowManager?.addView(container, params) }
    }

    private fun applyIconStyle() {
        val view = iconView ?: return
        val params = iconParams ?: return
        val sizeDp = prefs.getInt(KEY_SIZE_DP, 44).coerceIn(34, 68)
        val opacity = prefs.getFloat(KEY_OPACITY, 0.90f).coerceIn(0.35f, 1f)
        view.alpha = opacity
        params.width = dp(sizeDp)
        params.height = dp(sizeDp)
        runCatching { windowManager?.updateViewLayout(view, params) }
    }

    private fun toggleMenu() {
        if (isMenuOpen) closeMenu() else openMenu()
    }

    private fun openMenu() {
        if (isMenuOpen) return
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                cornerRadius = dp(10).toFloat()
                setColor(Color.parseColor("#E604091A"))
                setStroke(dp(1), Color.parseColor("#6638B6FF"))
            }
            setPadding(dp(10), dp(10), dp(10), dp(10))
            elevation = dp(10).toFloat()
        }

        val header = TextView(this).apply {
            text = "LUSH MENU  •  LOOMINGLUSH"
            setTextColor(Color.parseColor("#00E5FF"))
            textSize = 10f
            setTypeface(null, Typeface.BOLD)
            setPadding(dp(6), dp(2), dp(6), dp(6))
        }
        root.addView(header)

        val scroll = ScrollView(this)
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        val items = listOf(
            "1. Controls" to "touch",
            "2. Control Editor" to "touch",
            "3. Mouse Settings" to "mouse",
            "4. HUD Editor" to "hud",
            "5. Performance" to "performance",
            "6. Screen Recorder" to "recorder",
            "7. Screenshot" to "screenshots",
            "8. Downloads" to "downloads",
            "9. Game Settings" to "settings",
            "10. Quick Settings" to "settings",
            "11. Return to Game" to "__close__",
            "12. Exit Overlay" to "__stop__"
        )

        items.forEach { (label, route) ->
            val row = TextView(this).apply {
                text = label
                textSize = 12f
                setTextColor(
                    when (route) {
                        "__stop__" -> Color.parseColor("#FF5E7E")
                        "__close__" -> Color.parseColor("#3CE69A")
                        else -> Color.WHITE
                    }
                )
                setPadding(dp(10), dp(7), dp(10), dp(7))
                background = GradientDrawable().apply {
                    cornerRadius = dp(5).toFloat()
                    setColor(Color.parseColor("#18FFFFFF"))
                }
                val lp = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(4) }
                layoutParams = lp
                setOnClickListener {
                    closeMenu()
                    when (route) {
                        "__close__" -> Unit
                        "__stop__" -> stopSelf()
                        else -> openLauncherRoute(route)
                    }
                }
            }
            list.addView(row)
        }
        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(dp(200), dp(290)))

        val windowType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
        }

        menuView = root
        isMenuOpen = true
        runCatching { windowManager?.addView(root, params) }
    }

    private fun closeMenu() {
        menuView?.let {
            runCatching { windowManager?.removeView(it) }
            menuView = null
        }
        isMenuOpen = false
    }

    private fun openLauncherRoute(route: String) {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(EXTRA_ROUTE, route)
        }
        startActivity(intent)
    }

    override fun onDestroy() {
        closeMenu()
        iconView?.let {
            runCatching { windowManager?.removeView(it) }
            iconView = null
        }
        _isRunning.value = false
        super.onDestroy()
    }

    companion object {
        const val PREFS_NAME = "lush_overlay_prefs"
        const val KEY_SIZE_DP = "icon_size_dp"
        const val KEY_OPACITY = "icon_opacity"
        const val KEY_POS_X = "icon_pos_x"
        const val KEY_POS_Y = "icon_pos_y"
        const val EXTRA_ROUTE = "lush_overlay_route"
        const val ACTION_STOP = "com.example.overlay.STOP"
        const val ACTION_REFRESH = "com.example.overlay.REFRESH"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun start(context: Context) {
            if (!Settings.canDrawOverlays(context)) return
            context.startService(Intent(context, LushFloatingOverlayService::class.java))
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, LushFloatingOverlayService::class.java))
        }

        fun refresh(context: Context) {
            if (!_isRunning.value) return
            context.startService(Intent(context, LushFloatingOverlayService::class.java).setAction(ACTION_REFRESH))
        }
    }
}
