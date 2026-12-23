package com.piboh.why1time

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.ImageView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Accessibility service that owns the glass capture overlay, the optional
 * draggable bubble and the abstract-socket client to the helper.
 */
class OverlayService : AccessibilityService() {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var wm: WindowManager? = null
    private lateinit var prefs: Prefs
    private var panelView: View? = null
    private var panelOwner: OverlayOwner? = null
    private var bubbleView: ImageView? = null

    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            hidePanel()
        }
    }

    private val prefsListener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == Prefs.KEY_BUBBLE) mainHandler.post { syncBubble() }
        }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        prefs = Prefs(this)
        HelperClient.init(applicationContext)
        HelperClient.start()
        registerReceiver(screenOffReceiver, IntentFilter(Intent.ACTION_SCREEN_OFF), Context.RECEIVER_NOT_EXPORTED)
        prefs.registerListener(prefsListener)
        scope.launch {
            HelperClient.events.collect { event ->
                when (event) {
                    HelperClient.Event.RecentsLongPress -> showPanel()
                    HelperClient.Event.ScreenOff -> hidePanel()
                }
            }
        }
        syncBubble()
        Log.i(TAG, "SERVICE_CONNECTED")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        Log.i(TAG, "SERVICE_DESTROYED")
        hidePanel()
        removeBubble()
        try {
            unregisterReceiver(screenOffReceiver)
        } catch (_: Throwable) {
        }
        if (::prefs.isInitialized) prefs.unregisterListener(prefsListener)
        scope.cancel()
        if (instance === this) instance = null
        super.onDestroy()
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density + 0.5f).toInt()

    private fun showPanel() {
        mainHandler.post {
            if (panelView != null) return@post
            val manager = wm ?: return@post
            val view = ComposeView(this).apply {
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            }
            val owner = OverlayOwner()
            owner.create()
            view.setViewTreeLifecycleOwner(owner)
            view.setViewTreeSavedStateRegistryOwner(owner)
            view.setContent {
                Why1TimeTheme { OverlayPanel(onClose = { hidePanel() }) }
            }
            val lp = WindowManager.LayoutParams(
                dp(300),
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT,
            ).apply {
                gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                y = dp(72)
                try {
                    blurBehindRadius = dp(40)
                } catch (_: Throwable) {
                    // Blur behind is optional and not available on every device.
                }
            }
            try {
                manager.addView(view, lp)
                panelView = view
                panelOwner = owner
                Log.i(TAG, "OVERLAY_ADDED")
            } catch (t: Throwable) {
                Log.i(TAG, "OVERLAY_ERR $t")
                owner.destroy()
            }
        }
    }

    private fun hidePanel() {
        mainHandler.post {
            val view = panelView ?: return@post
            panelView = null
            try {
                wm?.removeView(view)
            } catch (_: Throwable) {
            }
            panelOwner?.destroy()
            panelOwner = null
            Log.i(TAG, "OVERLAY_REMOVED")
        }
    }

    private fun syncBubble() {
        mainHandler.post {
            val want = prefs.bubbleEnabled
            if (want && bubbleView == null) addBubble()
            if (!want && bubbleView != null) removeBubble()
        }
    }

    private fun addBubble() {
        val manager = wm ?: return
        if (bubbleView != null) return
        val size = dp(56)
        val view = ImageView(this).apply {
            setImageResource(R.drawable.logo)
            scaleType = ImageView.ScaleType.CENTER_CROP
            contentDescription = getString(R.string.app_name)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(0xCC1C1C1E.toInt())
                setStroke(dp(1), 0x66FFFFFF)
            }
            clipToOutline = true
            setPadding(dp(4), dp(4), dp(4), dp(4))
        }
        val lp = WindowManager.LayoutParams(
            size,
            size,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(12)
            y = dp(160)
        }
        view.setOnTouchListener(object : View.OnTouchListener {
            private var downX = 0f
            private var downY = 0f
            private var startX = 0
            private var startY = 0
            private var moved = false

            override fun onTouch(v: View, event: MotionEvent): Boolean {
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        downX = event.rawX
                        downY = event.rawY
                        startX = lp.x
                        startY = lp.y
                        moved = false
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = event.rawX - downX
                        val dy = event.rawY - downY
                        if (abs(dx) > dp(6) || abs(dy) > dp(6)) moved = true
                        if (moved) {
                            lp.x = startX + dx.toInt()
                            lp.y = startY + dy.toInt()
                            try {
                                manager.updateViewLayout(v, lp)
                            } catch (_: Throwable) {
                            }
                        }
                        return true
                    }
                    MotionEvent.ACTION_UP -> {
                        if (!moved) showPanel()
                        return true
                    }
                }
                return false
            }
        })
        try {
            manager.addView(view, lp)
            bubbleView = view
        } catch (t: Throwable) {
            Log.i(TAG, "BUBBLE_ERR $t")
        }
    }

    private fun removeBubble() {
        val view = bubbleView ?: return
        bubbleView = null
        try {
            wm?.removeView(view)
        } catch (_: Throwable) {
        }
    }

    private class OverlayOwner : LifecycleOwner, SavedStateRegistryOwner {
        private val registry = LifecycleRegistry(this)
        private val controller = SavedStateRegistryController.create(this)

        override val lifecycle: Lifecycle get() = registry
        override val savedStateRegistry: SavedStateRegistry get() = controller.savedStateRegistry

        fun create() {
            controller.performRestore(null)
            registry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
            registry.handleLifecycleEvent(Lifecycle.Event.ON_START)
            registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }

        fun destroy() {
            registry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
            registry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
            registry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        }
    }

    companion object {
        private const val TAG = "Why1Time"

        @Volatile
        private var instance: OverlayService? = null

        /** Shows the overlay if the accessibility service is connected. */
        fun requestShow(): Boolean {
            val svc = instance ?: return false
            svc.mainHandler.post { svc.showPanel() }
            return true
        }
    }
}

@Composable
private fun OverlayPanel(onClose: () -> Unit) {
    val context = LocalContext.current
    val prefs = Prefs(context)
    val state by HelperClient.state.collectAsState()
    val connected = state.connection == HelperClient.Connection.CONNECTED
    val cardShape = RoundedCornerShape(28.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(Brush.verticalGradient(listOf(Color(0xE61C1C1E), Color(0xD9141416))))
            .border(1.dp, Color.White.copy(alpha = 0.22f), cardShape)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(R.drawable.logo),
                contentDescription = null,
                modifier = Modifier.size(30.dp).clip(RoundedCornerShape(9.dp)),
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = stringResource(R.string.overlay_title),
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = captureStatusText(state),
                    color = Color(0xFFB8B8C0),
                    fontSize = 12.sp,
                    maxLines = 2,
                )
            }
        }
        Spacer(Modifier.height(2.dp))
        GlassButton(
            text = stringResource(R.string.action_screenshot),
            modifier = Modifier.fillMaxWidth(),
            enabled = connected &&
                state.capture != HelperClient.CaptureMode.VIDEO &&
                !state.screenshotBusy,
            onClick = { HelperClient.requestScreenshot() },
        )
        GlassButton(
            text = stringResource(R.string.action_video),
            modifier = Modifier.fillMaxWidth(),
            enabled = connected && (
                state.capture == HelperClient.CaptureMode.VIDEO ||
                    (state.capture == HelperClient.CaptureMode.NONE &&
                        state.starting == HelperClient.CaptureMode.NONE)
                ),
            active = state.capture == HelperClient.CaptureMode.VIDEO,
            onClick = {
                if (state.capture == HelperClient.CaptureMode.VIDEO) {
                    HelperClient.stopVideo()
                } else {
                    HelperClient.startVideo(prefs.audioSource, prefs.videoScale)
                }
            },
        )
        GlassButton(
            text = stringResource(R.string.action_audio),
            modifier = Modifier.fillMaxWidth(),
            enabled = connected && (
                state.capture == HelperClient.CaptureMode.AUDIO ||
                    (state.capture == HelperClient.CaptureMode.NONE &&
                        state.starting == HelperClient.CaptureMode.NONE)
                ),
            active = state.capture == HelperClient.CaptureMode.AUDIO,
            onClick = {
                if (state.capture == HelperClient.CaptureMode.AUDIO) {
                    HelperClient.stopAudio()
                } else {
                    HelperClient.startAudio(prefs.audioSource)
                }
            },
        )
        GlassButton(
            text = stringResource(R.string.action_stop_all),
            modifier = Modifier.fillMaxWidth(),
            enabled = connected && (
                state.capture != HelperClient.CaptureMode.NONE ||
                    state.starting != HelperClient.CaptureMode.NONE ||
                    state.screenshotBusy
                ),
            onClick = { HelperClient.stopAll() },
        )
        GlassButton(
            text = stringResource(R.string.action_close),
            modifier = Modifier.fillMaxWidth(),
            onClick = onClose,
        )
    }
}
