package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Color as AndroidColor
import android.graphics.Rect
import android.os.Build
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.delay

/**
 * Pure timing and decision helpers for IME-aware Back handling (JVM unit-testable).
 */
object ImeBackDecisionLogic {
    const val HIDE_GRACE_WINDOW_MS = 750L
    const val VISIBLE_FRAME_SHRINK_THRESHOLD = 0.12f

    fun isFrameShrunkForIme(rootHeightPx: Int, visibleBottomPx: Int): Boolean {
        if (rootHeightPx <= 0) return false
        return (rootHeightPx - visibleBottomPx) > (rootHeightPx * VISIBLE_FRAME_SHRINK_THRESHOLD)
    }

    fun isWithinGraceWindow(
        lastVisibleElapsedMs: Long,
        nowElapsedMs: Long,
        windowMs: Long = HIDE_GRACE_WINDOW_MS
    ): Boolean {
        if (lastVisibleElapsedMs <= 0L) return false
        val elapsed = nowElapsedMs - lastVisibleElapsedMs
        return elapsed in 0L..windowMs
    }

    fun shouldConsumeBackForIme(
        imeVisibleNow: Boolean,
        lastVisibleElapsedMs: Long,
        nowElapsedMs: Long,
        windowMs: Long = HIDE_GRACE_WINDOW_MS
    ): Boolean {
        return imeVisibleNow || isWithinGraceWindow(lastVisibleElapsedMs, nowElapsedMs, windowMs)
    }
}

/**
 * Tracks when the soft keyboard was last visible across Activity, Dialog, and ModalBottomSheet
 * windows so a Back press that races with the IME hide animation or gesture-back dispatch is
 * swallowed cleanly instead of closing the active sheet, dialog, or screen.
 */
private object ImeVisibilityTracker {
    @Volatile
    private var lastVisibleElapsedMs: Long = 0L

    fun markVisible() {
        lastVisibleElapsedMs = SystemClock.elapsedRealtime()
    }

    fun clear() {
        lastVisibleElapsedMs = 0L
    }

    fun wasRecentlyVisible(windowMs: Long = ImeBackDecisionLogic.HIDE_GRACE_WINDOW_MS): Boolean {
        return ImeBackDecisionLogic.isWithinGraceWindow(
            lastVisibleElapsedMs = lastVisibleElapsedMs,
            nowElapsedMs = SystemClock.elapsedRealtime(),
            windowMs = windowMs
        )
    }

    fun shouldConsumeBack(imeVisibleNow: Boolean): Boolean {
        return ImeBackDecisionLogic.shouldConsumeBackForIme(
            imeVisibleNow = imeVisibleNow,
            lastVisibleElapsedMs = lastVisibleElapsedMs,
            nowElapsedMs = SystemClock.elapsedRealtime()
        )
    }
}

private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

private fun isSingleViewImeVisible(view: View): Boolean {
    val rootInsets = ViewCompat.getRootWindowInsets(view)
    if (rootInsets != null) {
        val imeVisible = rootInsets.isVisible(WindowInsetsCompat.Type.ime())
        val imeBottom = rootInsets.getInsets(WindowInsetsCompat.Type.ime()).bottom
        val navBottom = rootInsets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
        if (imeVisible || imeBottom > navBottom) return true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) return false
    }
    val rect = Rect()
    view.getWindowVisibleDisplayFrame(rect)
    val rootHeight = view.rootView?.height ?: 0
    return ImeBackDecisionLogic.isFrameShrunkForIme(rootHeight, rect.bottom)
}

fun isSoftKeyboardVisible(view: View): Boolean {
    if (isSingleViewImeVisible(view)) {
        ImeVisibilityTracker.markVisible()
        return true
    }
    val activityDecor = view.context.findActivity()?.window?.decorView
    if (activityDecor != null && activityDecor !== view && isSingleViewImeVisible(activityDecor)) {
        ImeVisibilityTracker.markVisible()
        return true
    }
    return false
}

fun dismissImeAndFocus(
    view: View,
    keyboardController: SoftwareKeyboardController?,
    focusManager: FocusManager,
    extendGraceWindow: Boolean = true
) {
    if (extendGraceWindow) {
        // Keep the grace window active during the keyboard hide animation so bounced/queued Back
        // events never fall through to dismissing the active sheet or dialog.
        ImeVisibilityTracker.markVisible()
    } else {
        ImeVisibilityTracker.clear()
    }
    keyboardController?.hide()
    val imm = view.context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
    imm?.hideSoftInputFromWindow(view.windowToken, 0)
    imm?.hideSoftInputFromWindow(view.rootView?.windowToken, 0)
    view.context.findActivity()?.window?.decorView?.windowToken?.let { token ->
        imm?.hideSoftInputFromWindow(token, 0)
    }
    focusManager.clearFocus(force = true)
}

@Composable
fun rememberIsImeVisible(): Boolean {
    val density = LocalDensity.current
    val view = LocalView.current
    val composeImeOpen = WindowInsets.ime.getBottom(density) > 0
    var viewImeOpen by remember(view) { mutableStateOf(isSoftKeyboardVisible(view)) }
    val currentImeOpen = composeImeOpen || viewImeOpen
    var wasImeOpen by remember(view) { mutableStateOf(currentImeOpen) }

    LaunchedEffect(currentImeOpen) {
        if (currentImeOpen) {
            ImeVisibilityTracker.markVisible()
        } else if (wasImeOpen) {
            // Capture the exact closing edge for Compose WindowInsets.ime as well as View layout.
            ImeVisibilityTracker.markVisible()
        }
        wasImeOpen = currentImeOpen
    }

    DisposableEffect(view) {
        val activityDecor = view.context.findActivity()?.window?.decorView
        var attachedViewTreeObserver: ViewTreeObserver? = null
        var attachedDecorObserver: ViewTreeObserver? = null

        val listener = ViewTreeObserver.OnGlobalLayoutListener {
            val visible = isSoftKeyboardVisible(view)
            if (visible) {
                ImeVisibilityTracker.markVisible()
            } else if (viewImeOpen) {
                // Only record the exact visible -> hidden transition edge.
                ImeVisibilityTracker.markVisible()
            }
            if (visible != viewImeOpen) {
                viewImeOpen = visible
            }
        }

        fun attachObservers() {
            val currentObserver = view.viewTreeObserver
            if (currentObserver.isAlive && currentObserver !== attachedViewTreeObserver) {
                attachedViewTreeObserver?.takeIf { it.isAlive }?.removeOnGlobalLayoutListener(listener)
                currentObserver.addOnGlobalLayoutListener(listener)
                attachedViewTreeObserver = currentObserver
            }
            if (activityDecor != null) {
                val decorObserver = activityDecor.viewTreeObserver
                if (decorObserver.isAlive && decorObserver !== currentObserver && decorObserver !== attachedDecorObserver) {
                    attachedDecorObserver?.takeIf { it.isAlive }?.removeOnGlobalLayoutListener(listener)
                    decorObserver.addOnGlobalLayoutListener(listener)
                    attachedDecorObserver = decorObserver
                }
            }
        }

        val attachListener = object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                attachObservers()
                val visible = isSoftKeyboardVisible(v)
                if (visible) ImeVisibilityTracker.markVisible()
                viewImeOpen = visible
            }

            override fun onViewDetachedFromWindow(v: View) {
                attachedViewTreeObserver?.takeIf { it.isAlive }?.removeOnGlobalLayoutListener(listener)
                attachedViewTreeObserver = null
            }
        }

        attachObservers()
        view.addOnAttachStateChangeListener(attachListener)
        onDispose {
            view.removeOnAttachStateChangeListener(attachListener)
            attachedViewTreeObserver?.takeIf { it.isAlive }?.removeOnGlobalLayoutListener(listener)
            attachedDecorObserver?.takeIf { it.isAlive }?.removeOnGlobalLayoutListener(listener)
        }
    }

    return currentImeOpen
}

@Composable
fun ImeAwareBackHandler(
    enabled: Boolean = true,
    useGraceWindow: Boolean = false,
    onBack: () -> Unit
) {
    val view = LocalView.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val imeVisible = rememberIsImeVisible()

    BackHandler(enabled = enabled) {
        val visibleNow = imeVisible || isSoftKeyboardVisible(view)
        val shouldConsume = if (useGraceWindow) {
            ImeVisibilityTracker.shouldConsumeBack(visibleNow)
        } else {
            visibleNow
        }
        if (shouldConsume) {
            // Only extend the grace window while the keyboard is actively closing; never re-arm it
            // repeatedly when already hidden so a subsequent Back press always succeeds.
            dismissImeAndFocus(
                view = view,
                keyboardController = keyboardController,
                focusManager = focusManager,
                extendGraceWindow = visibleNow && useGraceWindow
            )
        } else {
            ImeVisibilityTracker.clear()
            onBack()
        }
    }
}

@Composable
private fun rememberImeOrGracePeriod(): Boolean {
    val imeVisible = rememberIsImeVisible()
    var inGracePeriod by remember { mutableStateOf(false) }

    LaunchedEffect(imeVisible) {
        if (imeVisible) {
            inGracePeriod = true
        } else if (inGracePeriod) {
            delay(ImeBackDecisionLogic.HIDE_GRACE_WINDOW_MS)
            inGracePeriod = false
        }
    }

    return imeVisible || inGracePeriod
}

@Composable
fun ImeDismissOnBackEffect() {
    val view = LocalView.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val shouldIntercept = rememberImeOrGracePeriod()

    BackHandler(enabled = shouldIntercept) {
        dismissImeAndFocus(view, keyboardController, focusManager)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun imeAwareModalSheetProperties(): ModalBottomSheetProperties {
    val view = LocalView.current
    val imeOrGrace = rememberImeOrGracePeriod()
    val blockDismiss = imeOrGrace || isSoftKeyboardVisible(view)
    return ModalBottomSheetProperties(shouldDismissOnBackPress = !blockDismiss)
}

/**
 * Use together with [ModalSheetImeBackHandler] inside the ModalBottomSheet content lambda so Back
 * is always evaluated in the sheet's own Dialog window: first Back closes the soft keyboard,
 * second Back closes only the sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
fun nonDismissingModalSheetProperties(): ModalBottomSheetProperties =
    ModalBottomSheetProperties(shouldDismissOnBackPress = false)

@Composable
fun ModalSheetImeBackHandler(onDismiss: () -> Unit) {
    ImeAwareBackHandler(enabled = true, useGraceWindow = true, onBack = onDismiss)
}

/**
 * Use together with [DialogImeBackHandler] (or [ImeAwareBackHandler]) inside Dialog / AlertDialog
 * content so Back is always evaluated in the dialog's own window instead of the parent Activity.
 */
fun nonDismissingDialogProperties(
    dismissOnClickOutside: Boolean = true,
    usePlatformDefaultWidth: Boolean = true,
    decorFitsSystemWindows: Boolean = true
): DialogProperties = DialogProperties(
    dismissOnBackPress = false,
    dismissOnClickOutside = dismissOnClickOutside,
    usePlatformDefaultWidth = usePlatformDefaultWidth,
    decorFitsSystemWindows = decorFitsSystemWindows
)

@Composable
fun DialogImeBackHandler(
    enabled: Boolean = true,
    onDismiss: () -> Unit
) {
    ImeAwareBackHandler(enabled = enabled, useGraceWindow = true, onBack = onDismiss)
}

@Composable
fun imeAwareDialogProperties(
    usePlatformDefaultWidth: Boolean = true,
    decorFitsSystemWindows: Boolean = true
): DialogProperties {
    val view = LocalView.current
    val imeOrGrace = rememberImeOrGracePeriod()
    val blockDismiss = imeOrGrace || isSoftKeyboardVisible(view)
    return DialogProperties(
        dismissOnBackPress = !blockDismiss,
        usePlatformDefaultWidth = usePlatformDefaultWidth,
        decorFitsSystemWindows = decorFitsSystemWindows
    )
}

/**
 * Forces a Compose [androidx.compose.ui.window.Dialog] window to fill the exact screen bounds
 * with transparent edge-to-edge system bars, proper display cutout support, and fresh insets
 * so bottom capture/action buttons never get clipped under system navigation bars on any device.
 */
@Immutable
data class DialogSafeInsets(
    val top: Dp,
    val bottom: Dp,
    val left: Dp,
    val right: Dp,
    val imeBottom: Dp
)

/**
 * Computes reliable edge-to-edge safe insets inside Compose [androidx.compose.ui.window.Dialog]
 * windows across all Android versions and OEM ROMs by taking the maximum of the Dialog's own
 * Compose insets and the host Activity's root window insets. This prevents bottom camera shutter,
 * mode tabs, and status like/comment controls from ever being clipped under 3-button or gesture
 * navigation bars on devices where Dialog windows temporarily report 0 insets.
 */
@Composable
fun rememberDialogSafeInsets(): DialogSafeInsets {
    val context = LocalContext.current
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current

    val composeSystem = WindowInsets.systemBars.union(WindowInsets.displayCutout).asPaddingValues()
    val composeImeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()

    val hostInsets = remember(context) {
        val activity = context.findActivity()
        activity?.window?.decorView?.let { ViewCompat.getRootWindowInsets(it) }
    }
    val hostBar = hostInsets?.getInsets(
        WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
    )
    val hostIme = hostInsets?.getInsets(WindowInsetsCompat.Type.ime())

    val hostTop = with(density) { (hostBar?.top ?: 0).toDp() }
    val hostBottom = with(density) { (hostBar?.bottom ?: 0).toDp() }
    val hostLeft = with(density) { (hostBar?.left ?: 0).toDp() }
    val hostRight = with(density) { (hostBar?.right ?: 0).toDp() }
    val hostImeBottom = with(density) { (hostIme?.bottom ?: 0).toDp() }

    val compTop = composeSystem.calculateTopPadding()
    val compBottom = composeSystem.calculateBottomPadding()
    val compLeft = composeSystem.calculateLeftPadding(layoutDirection)
    val compRight = composeSystem.calculateRightPadding(layoutDirection)

    return DialogSafeInsets(
        top = max(compTop, hostTop),
        bottom = max(compBottom, hostBottom),
        left = max(compLeft, hostLeft),
        right = max(compRight, hostRight),
        imeBottom = max(composeImeBottom, hostImeBottom)
    )
}

@Composable
fun ConfigureFullscreenDialogWindow(
    lightStatusBars: Boolean = false,
    lightNavigationBars: Boolean = false,
    adjustResize: Boolean = false
) {
    val dialogView = LocalView.current
    SideEffect {
        val dialogWindow = (dialogView.parent as? DialogWindowProvider)?.window ?: return@SideEffect
        dialogWindow.setLayout(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        dialogWindow.clearFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS)
        @Suppress("DEPRECATION")
        dialogWindow.statusBarColor = AndroidColor.TRANSPARENT
        @Suppress("DEPRECATION")
        dialogWindow.navigationBarColor = AndroidColor.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            dialogWindow.isNavigationBarContrastEnforced = false
            @Suppress("DEPRECATION")
            dialogWindow.isStatusBarContrastEnforced = false
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            dialogWindow.attributes = dialogWindow.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        if (adjustResize) {
            @Suppress("DEPRECATION")
            dialogWindow.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }
        WindowCompat.setDecorFitsSystemWindows(dialogWindow, false)
        WindowInsetsControllerCompat(dialogWindow, dialogView).apply {
            isAppearanceLightStatusBars = lightStatusBars
            isAppearanceLightNavigationBars = lightNavigationBars
        }
        ViewCompat.requestApplyInsets(dialogView)
    }
}

