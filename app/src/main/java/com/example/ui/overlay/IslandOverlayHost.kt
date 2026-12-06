package com.example.ui.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.IslandApplication
import com.example.model.CutoutCalibration
import com.example.model.CutoutEdge
import com.example.model.CutoutProfileKey
import com.example.model.DisplayOrientation
import com.example.model.FoldablePosture
import com.example.model.IslandSettings
import com.example.model.QuickControlMode
import com.example.ui.theme.ExpressiveIslandTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class IslandOverlayHost(
    private val context: Context,
    private val windowType: Int
) : LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val app = context.applicationContext as IslandApplication
    private val coordinator = app.stateCoordinator
    private val gestureExecutor = app.gestureExecutor
    private val hw = app.hardwareController

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var settingsJob: Job? = null
    private var runtimeJob: Job? = null
    private var composeView: ComposeView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var lastAppliedPos: Triple<Int, Int, Int>? = null
    private var lastAppliedVisibility: Int? = null
    private var lastAppliedWatchOutside: Boolean = false

    fun attach() {
        if (composeView != null) return
        savedStateController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

        val view = ComposeView(context).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setViewTreeLifecycleOwner(this@IslandOverlayHost)
            setViewTreeViewModelStoreOwner(this@IslandOverlayHost)
            setViewTreeSavedStateRegistryOwner(this@IslandOverlayHost)
            attachOutsideTouchObserver(this)
            setContent {
                val settings by coordinator.settingsState.collectAsStateWithLifecycle()
                val runtime by coordinator.runtimeState.collectAsStateWithLifecycle()
                val calibration = resolveCurrentCalibration(settings)
                val hidden = coordinator.shouldHideOverlay()

                ExpressiveIslandTheme(palette = settings.palette, themeMode = settings.themeMode) {
                    if (!hidden) {
                        Box(modifier = Modifier.wrapContentSize()) {
                            DynamicIslandSurface(
                                runtimeState = runtime,
                                settings = settings,
                                calibration = calibration,
                                onGesture = { gestureExecutor.handleGesture(it) },
                                onPlayPause = { hw.mediaPlayPause() },
                                onNext = { hw.mediaNext() },
                                onPrevious = { hw.mediaPrevious() },
                                onSeek = { hw.mediaSeekTo(it) },
                                onTorchToggle = { hw.toggleFlashlight() },
                                onTorchStrengthChange = { hw.setFlashlightStrength(it) },
                                onVolumeChange = { hw.setVolumePercent(it) },
                                onBrightnessChange = { hw.setBrightnessPercent(it) },
                                onToggleAdaptiveBrightness = { hw.toggleAdaptiveBrightness() },
                                onCycleRinger = {
                                    hw.cycleRingerMode()
                                    coordinator.openQuickControlCard(QuickControlMode.RINGER)
                                },
                                onDismiss = { coordinator.setExpanded(false) },
                                onQuickWidgetAction = { target ->
                                    when (target) {
                                        "volume" -> coordinator.openQuickControlCard(QuickControlMode.VOLUME)
                                        "brightness" -> coordinator.openQuickControlCard(QuickControlMode.BRIGHTNESS)
                                    }
                                },
                                isSystemOverlay = true
                            )
                        }
                    }
                }
            }
        }

        val initialCal = resolveCurrentCalibration(coordinator.settingsState.value)
        val params = createLayoutParams(initialCal)
        val initialVis = if (coordinator.shouldHideOverlay()) View.GONE else View.VISIBLE
        view.visibility = initialVis
        composeView = view
        layoutParams = params
        lastAppliedPos = Triple(params.gravity, params.x, params.y)
        lastAppliedVisibility = initialVis
        lastAppliedWatchOutside = false

        runCatching { windowManager.addView(view, params) }

        settingsJob = scope.launch {
            coordinator.settingsState.collectLatest { settings ->
                updateWindowPosition(settings)
                syncVisibilityAndTouchFlags()
            }
        }
        runtimeJob = scope.launch {
            coordinator.runtimeState.collectLatest {
                syncVisibilityAndTouchFlags()
            }
        }
    }

    private fun syncVisibilityAndTouchFlags() {
        val view = composeView ?: return
        val params = layoutParams ?: return
        val hidden = coordinator.shouldHideOverlay()
        val targetVis = if (hidden) View.GONE else View.VISIBLE
        if (lastAppliedVisibility != targetVis) {
            lastAppliedVisibility = targetVis
            view.visibility = targetVis
        }
        val watchOutside = !hidden && coordinator.runtimeState.value.isExpanded
        if (lastAppliedWatchOutside != watchOutside) {
            lastAppliedWatchOutside = watchOutside
            params.flags = if (watchOutside) {
                params.flags or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
            } else {
                params.flags and WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH.inv()
            }
            runCatching {
                if (view.isAttachedToWindow) {
                    windowManager.updateViewLayout(view, params)
                }
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachOutsideTouchObserver(view: View) {
        view.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_OUTSIDE && coordinator.runtimeState.value.isExpanded) {
                coordinator.setExpanded(false)
            }
            false
        }
    }

    fun updateConfiguration() {
        updateWindowPosition(coordinator.settingsState.value)
    }

    private fun updateWindowPosition(settings: IslandSettings) {
        val view = composeView ?: return
        val params = layoutParams ?: return
        val cal = resolveCurrentCalibration(settings)
        val gravity = when (cal.edge) {
            CutoutEdge.LEFT -> Gravity.TOP or Gravity.START
            CutoutEdge.RIGHT -> Gravity.TOP or Gravity.END
            CutoutEdge.CENTER -> Gravity.TOP or Gravity.CENTER_HORIZONTAL
        }
        val newX = dpToPx(cal.offsetXDp)
        val newY = dpToPx(cal.offsetYDp)
        val posTriple = Triple(gravity, newX, newY)
        if (lastAppliedPos == posTriple) return
        lastAppliedPos = posTriple
        params.gravity = gravity
        params.x = newX
        params.y = newY
        runCatching {
            if (view.isAttachedToWindow) {
                windowManager.updateViewLayout(view, params)
            }
        }
    }

    private fun resolveCurrentCalibration(settings: IslandSettings): CutoutCalibration {
        val config = context.resources.configuration
        val orientation = if (config.orientation == Configuration.ORIENTATION_LANDSCAPE) {
            DisplayOrientation.LANDSCAPE
        } else {
            DisplayOrientation.PORTRAIT
        }
        val posture = if (config.smallestScreenWidthDp >= 580) {
            FoldablePosture.UNFOLDED_INNER
        } else {
            FoldablePosture.DEFAULT_OR_COVER
        }
        val activeEdge = settings.cutoutProfiles[settings.activeCalibrationKey]?.edge ?: CutoutEdge.CENTER
        val key = CutoutProfileKey(activeEdge, orientation, posture).storageKey()
        return settings.cutoutProfiles[key]
            ?: settings.cutoutProfiles[settings.activeCalibrationKey]
            ?: CutoutCalibration(edge = activeEdge)
    }

    private fun createLayoutParams(cal: CutoutCalibration): WindowManager.LayoutParams {
        val gravity = when (cal.edge) {
            CutoutEdge.LEFT -> Gravity.TOP or Gravity.START
            CutoutEdge.RIGHT -> Gravity.TOP or Gravity.END
            CutoutEdge.CENTER -> Gravity.TOP or Gravity.CENTER_HORIZONTAL
        }
        val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS

        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            windowType,
            flags,
            PixelFormat.TRANSLUCENT
        ).apply {
            this.gravity = gravity
            this.x = dpToPx(cal.offsetXDp)
            this.y = dpToPx(cal.offsetYDp)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
    }

    private fun dpToPx(dp: Float): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp,
            context.resources.displayMetrics
        ).toInt()
    }

    fun detach() {
        settingsJob?.cancel()
        runtimeJob?.cancel()
        scope.cancel()
        composeView?.let { view ->
            runCatching {
                if (view.isAttachedToWindow) windowManager.removeView(view)
            }
        }
        composeView = null
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
    }
}
