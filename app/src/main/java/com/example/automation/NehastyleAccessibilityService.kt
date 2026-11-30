package com.example.automation

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.accessibilityservice.GestureDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Display
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference
import java.util.concurrent.atomic.AtomicLong

enum class ScrollDirection { UP, DOWN, LEFT, RIGHT }

sealed interface ReplayableUiAction {
    data class TapLabel(val query: String) : ReplayableUiAction
    data class TapPoint(val x: Float, val y: Float) : ReplayableUiAction
    data class Scroll(val direction: ScrollDirection) : ReplayableUiAction
    data class Swipe(val direction: ScrollDirection) : ReplayableUiAction
    data class TypeText(val text: String) : ReplayableUiAction
    data object PasteClipboard : ReplayableUiAction
    data object SubmitEnter : ReplayableUiAction
    data class GlobalNav(val action: Int, val label: String) : ReplayableUiAction
    data class OpenApp(val appName: String) : ReplayableUiAction
    data object InspectScreen : ReplayableUiAction
}

data class ScreenElementNode(
    val index: Int,
    val label: String,
    val roleType: String,
    val clickable: Boolean,
    val editable: Boolean,
    val scrollable: Boolean,
    val centerX: Int,
    val centerY: Int
)

data class ScreenContextSnapshot(
    val packageName: String = "No active window",
    val windowSummary: String = "Enable Screen Guide to inspect active UI elements.",
    val elements: List<ScreenElementNode> = emptyList(),
    val capturedAtMs: Long = 0L
)

data class AutomationLogEntry(
    val id: Long = nextLogId.incrementAndGet(),
    val timestampMs: Long = System.currentTimeMillis(),
    val action: String,
    val detail: String,
    val success: Boolean = true,
    val isAlert: Boolean = false,
    val replayAction: ReplayableUiAction? = null
) {
    companion object {
        private val nextLogId = AtomicLong(0L)
    }
}

object ScreenAutomationController {
    private var serviceRef: WeakReference<NehastyleAccessibilityService>? = null

    private val _isServiceConnected = MutableStateFlow(false)
    val isServiceConnected: StateFlow<Boolean> = _isServiceConnected.asStateFlow()

    private val _isAutomationEnabled = MutableStateFlow(false)
    val isAutomationEnabled: StateFlow<Boolean> = _isAutomationEnabled.asStateFlow()

    private val _screenCaptureConsent = MutableStateFlow(false)
    val screenCaptureConsent: StateFlow<Boolean> = _screenCaptureConsent.asStateFlow()

    private val _pointerOverlayEnabled = MutableStateFlow(true)
    val pointerOverlayEnabled: StateFlow<Boolean> = _pointerOverlayEnabled.asStateFlow()

    private val _emergencyStopped = MutableStateFlow(false)
    val emergencyStopped: StateFlow<Boolean> = _emergencyStopped.asStateFlow()

    private val _latestSnapshot = MutableStateFlow(ScreenContextSnapshot())
    val latestSnapshot: StateFlow<ScreenContextSnapshot> = _latestSnapshot.asStateFlow()

    private val _latestScreenshotBitmap = MutableStateFlow<Bitmap?>(null)
    val latestScreenshotBitmap: StateFlow<Bitmap?> = _latestScreenshotBitmap.asStateFlow()

    private val _liveStepStatus = MutableStateFlow<String?>(null)
    val liveStepStatus: StateFlow<String?> = _liveStepStatus.asStateFlow()

    private val _actionLogs = MutableStateFlow<List<AutomationLogEntry>>(emptyList())
    val actionLogs: StateFlow<List<AutomationLogEntry>> = _actionLogs.asStateFlow()

    internal fun attachService(service: NehastyleAccessibilityService) {
        serviceRef = WeakReference(service)
        _isServiceConnected.value = true
        appendLog("Service Connected", "Accessibility screen controller attached.", success = true)
        refreshSnapshot()
    }

    internal fun detachService() {
        serviceRef?.get()?.clearPointerOverlay()
        serviceRef = null
        _isServiceConnected.value = false
        _isAutomationEnabled.value = false
        _liveStepStatus.value = null
        appendLog("Service Disconnected", "Accessibility screen controller detached.", success = false, isAlert = true)
    }

    internal fun updateSnapshot(snapshot: ScreenContextSnapshot) {
        _latestSnapshot.value = snapshot
    }

    fun isAccessibilityEnabledInSystem(context: Context): Boolean {
        val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
        val enabled = am?.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            ?.any { it.resolveInfo?.serviceInfo?.packageName == context.packageName } == true
        if (enabled && _isServiceConnected.value) return true
        val settingVal = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
        }.getOrNull().orEmpty()
        return settingVal.contains(context.packageName, ignoreCase = true)
    }

    fun openAccessibilitySettings(context: Context): Result<String> {
        return try {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            appendLog("Settings Opened", "Opened Android Accessibility Settings for user consent.")
            Result.success("Opened Android Accessibility Settings. Enable \"Nehastyle Screen Guide & Control\" to grant permission.")
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Unable to open Accessibility Settings."))
        }
    }

    fun setAutomationEnabled(enabled: Boolean): Result<String> {
        if (enabled && !_isServiceConnected.value) {
            return Result.failure(IllegalStateException("Enable the Accessibility Service in Android Settings first."))
        }
        if (enabled) {
            _emergencyStopped.value = false
            _isAutomationEnabled.value = true
            _liveStepStatus.value = "Automation active and ready"
            appendLog("Automation Enabled", "Device & screen controller is now active.")
            refreshSnapshot()
            return Result.success("Device & screen automation enabled.")
        } else {
            _isAutomationEnabled.value = false
            serviceRef?.get()?.clearPointerOverlay()
            _liveStepStatus.value = "Automation paused"
            appendLog("Automation Paused", "Guided UI actions paused by user.")
            return Result.success("Device & screen automation paused.")
        }
    }

    fun setScreenCaptureConsent(granted: Boolean) {
        _screenCaptureConsent.value = granted
        if (!granted) {
            _latestScreenshotBitmap.value = null
            appendLog("Screen Capture Revoked", "Visual screen capture disabled by user.")
        } else {
            appendLog("Screen Capture Granted", "Visual screen capture enabled when automation is active.")
        }
    }

    fun setPointerOverlayEnabled(enabled: Boolean) {
        _pointerOverlayEnabled.value = enabled
        if (!enabled) {
            serviceRef?.get()?.clearPointerOverlay()
        }
        appendLog(
            action = "Pointer Overlay",
            detail = if (enabled) "Visual target pointer highlighter enabled." else "Visual target pointer highlighter hidden."
        )
    }

    fun setLiveStepStatus(status: String?) {
        _liveStepStatus.value = status
    }

    fun emergencyStop() {
        _isAutomationEnabled.value = false
        _emergencyStopped.value = true
        _latestScreenshotBitmap.value = null
        _liveStepStatus.value = "Stopped: All automated actions halted"
        serviceRef?.get()?.clearPointerOverlay()
        appendLog(
            action = "STOP ALL ACTIONS",
            detail = "All automated screen, pointer, and keyboard actions halted immediately.",
            success = false,
            isAlert = true
        )
    }

    fun refreshSnapshot(): Result<ScreenContextSnapshot> {
        val svc = serviceRef?.get()
            ?: return Result.failure(IllegalStateException("Accessibility Service is not active yet."))
        val snap = svc.captureActiveScreenSnapshot()
        _latestSnapshot.value = snap
        appendLog(
            action = "Screen Inspected",
            detail = "${snap.packageName}: ${snap.elements.size} UI nodes captured.",
            success = true,
            replayAction = ReplayableUiAction.InspectScreen
        )
        return Result.success(snap)
    }

    fun captureVisualScreenIfPermitted(onResult: (Result<Bitmap>) -> Unit) {
        ensureReadyForAction()?.let {
            onResult(Result.failure(it))
            return
        }
        if (!_screenCaptureConsent.value) {
            onResult(Result.failure(IllegalStateException("Grant Screen Capture consent in the Safety Control Center first.")))
            return
        }
        val svc = serviceRef?.get()
        if (svc == null) {
            onResult(Result.failure(IllegalStateException("Accessibility Service unavailable.")))
            return
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            onResult(Result.failure(IllegalStateException("Visual screenshot capture requires Android 11+; UI node tree remains available.")))
            return
        }
        _liveStepStatus.value = "Capturing active screen..."
        svc.captureAccessibilityScreenshot { res ->
            res.onSuccess { bmp ->
                _latestScreenshotBitmap.value = bmp
                _liveStepStatus.value = "Captured visual screen snapshot"
                appendLog("Visual Capture", "Captured ${bmp.width}x${bmp.height} visual snapshot.", success = true)
            }.onFailure { err ->
                _liveStepStatus.value = err.localizedMessage
                appendLog("Visual Capture Failed", err.localizedMessage ?: "Capture unavailable", success = false, isAlert = true)
            }
            onResult(res)
        }
    }

    fun tapElementByText(query: String): Result<String> {
        ensureReadyForAction()?.let { return Result.failure(it) }
        val clean = query.trim()
        if (clean.isBlank()) return Result.failure(IllegalArgumentException("Enter an element label to tap."))
        val svc = serviceRef?.get() ?: return Result.failure(IllegalStateException("Service unavailable."))
        _liveStepStatus.value = "Tapping \"$clean\"..."
        return svc.clickNodeMatching(clean, _pointerOverlayEnabled.value).also { res ->
            res.onSuccess {
                _liveStepStatus.value = it
                appendLog("Tap Element", it, success = true, replayAction = ReplayableUiAction.TapLabel(clean))
            }.onFailure {
                val msg = it.localizedMessage ?: "Element not found"
                _liveStepStatus.value = msg
                appendLog("Tap Failed", msg, success = false, isAlert = true, replayAction = ReplayableUiAction.TapLabel(clean))
            }
        }
    }

    fun tapAt(x: Float, y: Float): Result<String> {
        ensureReadyForAction()?.let { return Result.failure(it) }
        val svc = serviceRef?.get() ?: return Result.failure(IllegalStateException("Service unavailable."))
        _liveStepStatus.value = "Tapping point (${x.toInt()}, ${y.toInt()})..."
        if (_pointerOverlayEnabled.value) {
            svc.showPointerHighlight(x, y, "Tap")
        }
        return svc.dispatchTapGesture(x, y).also { res ->
            res.onSuccess {
                _liveStepStatus.value = it
                appendLog("Tap Coordinate", it, success = true, replayAction = ReplayableUiAction.TapPoint(x, y))
            }.onFailure {
                val msg = it.localizedMessage ?: "Gesture failed"
                _liveStepStatus.value = msg
                appendLog("Tap Failed", msg, success = false, isAlert = true)
            }
        }
    }

    fun scroll(forward: Boolean): Result<String> =
        scrollDirection(if (forward) ScrollDirection.DOWN else ScrollDirection.UP)

    fun scrollDirection(direction: ScrollDirection): Result<String> {
        ensureReadyForAction()?.let { return Result.failure(it) }
        val svc = serviceRef?.get() ?: return Result.failure(IllegalStateException("Service unavailable."))
        _liveStepStatus.value = "Scrolling ${direction.name.lowercase()}..."
        return svc.performScrollDirection(direction, _pointerOverlayEnabled.value).also { res ->
            res.onSuccess {
                _liveStepStatus.value = it
                appendLog("Scroll ${direction.name}", it, success = true, replayAction = ReplayableUiAction.Scroll(direction))
            }.onFailure {
                val msg = it.localizedMessage ?: "Unable to scroll"
                _liveStepStatus.value = msg
                appendLog("Scroll Failed", msg, success = false, isAlert = true, replayAction = ReplayableUiAction.Scroll(direction))
            }
        }
    }

    fun swipeDirection(direction: ScrollDirection): Result<String> {
        ensureReadyForAction()?.let { return Result.failure(it) }
        val svc = serviceRef?.get() ?: return Result.failure(IllegalStateException("Service unavailable."))
        _liveStepStatus.value = "Swiping ${direction.name.lowercase()}..."
        return svc.performSwipeGesture(direction, _pointerOverlayEnabled.value).also { res ->
            res.onSuccess {
                _liveStepStatus.value = it
                appendLog("Swipe ${direction.name}", it, success = true, replayAction = ReplayableUiAction.Swipe(direction))
            }.onFailure {
                val msg = it.localizedMessage ?: "Swipe rejected"
                _liveStepStatus.value = msg
                appendLog("Swipe Failed", msg, success = false, isAlert = true, replayAction = ReplayableUiAction.Swipe(direction))
            }
        }
    }

    fun inputText(text: String): Result<String> {
        ensureReadyForAction()?.let { return Result.failure(it) }
        val svc = serviceRef?.get() ?: return Result.failure(IllegalStateException("Service unavailable."))
        _liveStepStatus.value = "Typing text into focused field..."
        return svc.setFocusedInputText(text, _pointerOverlayEnabled.value).also { res ->
            res.onSuccess {
                _liveStepStatus.value = it
                appendLog("Keyboard Input", it, success = true, replayAction = ReplayableUiAction.TypeText(text))
            }.onFailure {
                val msg = it.localizedMessage ?: "No editable field focused"
                _liveStepStatus.value = msg
                appendLog("Input Failed", msg, success = false, isAlert = true, replayAction = ReplayableUiAction.TypeText(text))
            }
        }
    }

    fun pasteFromClipboard(context: Context): Result<String> {
        ensureReadyForAction()?.let { return Result.failure(it) }
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val clipText = cm?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
        if (clipText.isBlank()) {
            return Result.failure(IllegalStateException("Clipboard is empty."))
        }
        val svc = serviceRef?.get() ?: return Result.failure(IllegalStateException("Service unavailable."))
        _liveStepStatus.value = "Pasting clipboard text..."
        return svc.setFocusedInputText(clipText, _pointerOverlayEnabled.value).also { res ->
            res.onSuccess {
                val msg = "Pasted clipboard text (${clipText.take(24)}${if (clipText.length > 24) "..." else ""})"
                _liveStepStatus.value = msg
                appendLog("Paste Text", msg, success = true, replayAction = ReplayableUiAction.PasteClipboard)
            }.onFailure {
                val msg = it.localizedMessage ?: "Paste failed"
                _liveStepStatus.value = msg
                appendLog("Paste Failed", msg, success = false, isAlert = true, replayAction = ReplayableUiAction.PasteClipboard)
            }
        }
    }

    fun submitImeEnter(): Result<String> {
        ensureReadyForAction()?.let { return Result.failure(it) }
        val svc = serviceRef?.get() ?: return Result.failure(IllegalStateException("Service unavailable."))
        _liveStepStatus.value = "Submitting focused field..."
        return svc.performImeEnterAction(_pointerOverlayEnabled.value).also { res ->
            res.onSuccess {
                _liveStepStatus.value = it
                appendLog("Keyboard Submit", it, success = true, replayAction = ReplayableUiAction.SubmitEnter)
            }.onFailure {
                val msg = it.localizedMessage ?: "Submit unsupported"
                _liveStepStatus.value = msg
                appendLog("Submit Failed", msg, success = false, isAlert = true)
            }
        }
    }

    fun performGlobalNavigation(action: Int, label: String): Result<String> {
        ensureReadyForAction()?.let { return Result.failure(it) }
        val svc = serviceRef?.get() ?: return Result.failure(IllegalStateException("Service unavailable."))
        _liveStepStatus.value = "Navigating: $label..."
        val ok = svc.performGlobalAction(action)
        return if (ok) {
            val msg = "Executed $label"
            _liveStepStatus.value = msg
            appendLog("System Navigation", msg, success = true, replayAction = ReplayableUiAction.GlobalNav(action, label))
            Result.success(msg)
        } else {
            val msg = "Android rejected $label action."
            _liveStepStatus.value = msg
            appendLog("Navigation Failed", msg, success = false, isAlert = true)
            Result.failure(IllegalStateException(msg))
        }
    }

    fun replayLogEntry(context: Context, entry: AutomationLogEntry): Result<String> {
        val action = entry.replayAction
            ?: return Result.failure(IllegalStateException("This log entry does not support replay."))
        return when (action) {
            is ReplayableUiAction.TapLabel -> tapElementByText(action.query)
            is ReplayableUiAction.TapPoint -> tapAt(action.x, action.y)
            is ReplayableUiAction.Scroll -> scrollDirection(action.direction)
            is ReplayableUiAction.Swipe -> swipeDirection(action.direction)
            is ReplayableUiAction.TypeText -> inputText(action.text)
            is ReplayableUiAction.PasteClipboard -> pasteFromClipboard(context)
            is ReplayableUiAction.SubmitEnter -> submitImeEnter()
            is ReplayableUiAction.GlobalNav -> performGlobalNavigation(action.action, action.label)
            is ReplayableUiAction.OpenApp -> DeviceAutomationHelper.openApp(context, action.appName).also { res ->
                res.onSuccess { recordExternalActionLog("Open App", it, true, action) }
                    .onFailure { recordExternalActionLog("Open App Failed", it.localizedMessage ?: "Failed", false, action) }
            }
            is ReplayableUiAction.InspectScreen -> refreshSnapshot().map { "Refreshed ${it.elements.size} UI nodes" }
        }
    }

    fun recordExternalActionLog(
        action: String,
        detail: String,
        success: Boolean = true,
        replayAction: ReplayableUiAction? = null
    ) {
        appendLog(action = action, detail = detail, success = success, isAlert = !success, replayAction = replayAction)
    }

    fun buildPromptContext(): String {
        val snap = _latestSnapshot.value
        if (!_isServiceConnected.value || snap.elements.isEmpty()) {
            return "Screen context unavailable (Accessibility Screen Guide is not enabled or no window elements captured)."
        }
        val lines = snap.elements.take(30).joinToString("\n") { el ->
            val flags = buildList {
                if (el.clickable) add("clickable")
                if (el.editable) add("editable")
                if (el.scrollable) add("scrollable")
            }.joinToString(",")
            "- [${el.roleType}${if (flags.isNotBlank()) " $flags" else ""}] ${el.label}"
        }
        return "Active App: ${snap.packageName}\nVisible Elements:\n$lines"
    }

    fun clearLogs() {
        _actionLogs.value = emptyList()
    }

    private fun ensureReadyForAction(): Throwable? {
        if (_emergencyStopped.value) {
            return IllegalStateException("Stop All Actions is active. Toggle Automation ON to resume.")
        }
        if (!_isServiceConnected.value) {
            return IllegalStateException("Accessibility Service is not enabled in Android Settings.")
        }
        if (!_isAutomationEnabled.value) {
            return IllegalStateException("Automation switch is paused. Turn on Automation first.")
        }
        return null
    }

    private fun appendLog(
        action: String,
        detail: String,
        success: Boolean = true,
        isAlert: Boolean = false,
        replayAction: ReplayableUiAction? = null
    ) {
        val entry = AutomationLogEntry(
            action = action,
            detail = detail,
            success = success,
            isAlert = isAlert,
            replayAction = replayAction
        )
        _actionLogs.value = (listOf(entry) + _actionLogs.value).take(50)
    }
}

class NehastyleAccessibilityService : AccessibilityService() {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var activeOverlayView: View? = null
    private val removeOverlayRunnable = Runnable { removePointerOverlayNow() }

    override fun onServiceConnected() {
        super.onServiceConnected()
        ScreenAutomationController.attachService(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!ScreenAutomationController.isAutomationEnabled.value) return
        if (ScreenAutomationController.emergencyStopped.value) return
        val pkg = event?.packageName?.toString().orEmpty()
        if (pkg.isNotBlank() && event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            ScreenAutomationController.updateSnapshot(captureActiveScreenSnapshot())
        }
    }

    override fun onInterrupt() {
        ScreenAutomationController.emergencyStop()
    }

    override fun onDestroy() {
        super.onDestroy()
        clearPointerOverlay()
        ScreenAutomationController.detachService()
    }

    fun clearPointerOverlay() {
        mainHandler.removeCallbacks(removeOverlayRunnable)
        mainHandler.post { removePointerOverlayNow() }
    }

    fun showPointerHighlight(x: Float, y: Float, label: String? = null) {
        mainHandler.removeCallbacks(removeOverlayRunnable)
        mainHandler.post {
            runCatching {
                removePointerOverlayNow()
                val wm = getSystemService(WINDOW_SERVICE) as? WindowManager ?: return@runCatching
                val density = resources.displayMetrics.density
                val sizePx = (72f * density).toInt()
                val pointerView = PointerTargetView(this, label)
                val params = WindowManager.LayoutParams(
                    sizePx,
                    sizePx,
                    WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT
                ).apply {
                    gravity = Gravity.TOP or Gravity.START
                    this.x = (x.toInt() - sizePx / 2).coerceAtLeast(0)
                    this.y = (y.toInt() - sizePx / 2).coerceAtLeast(0)
                }
                wm.addView(pointerView, params)
                activeOverlayView = pointerView
                mainHandler.postDelayed(removeOverlayRunnable, 950L)
            }
        }
    }

    private fun removePointerOverlayNow() {
        val view = activeOverlayView ?: return
        activeOverlayView = null
        runCatching {
            val wm = getSystemService(WINDOW_SERVICE) as? WindowManager
            wm?.removeViewImmediate(view)
        }
    }

    fun captureAccessibilityScreenshot(onResult: (Result<Bitmap>) -> Unit) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            onResult(Result.failure(IllegalStateException("Requires Android 11+")))
            return
        }
        try {
            takeScreenshot(
                Display.DEFAULT_DISPLAY,
                mainExecutor,
                object : TakeScreenshotCallback {
                    override fun onSuccess(screenshot: ScreenshotResult) {
                        val hwBuffer = screenshot.hardwareBuffer
                        try {
                            val wrapped = Bitmap.wrapHardwareBuffer(hwBuffer, screenshot.colorSpace)
                            if (wrapped == null) {
                                onResult(Result.failure(IllegalStateException("Unable to decode captured screen buffer.")))
                                return
                            }
                            val soft = wrapped.copy(Bitmap.Config.ARGB_8888, false)
                            wrapped.recycle()
                            val maxSide = maxOf(soft.width, soft.height)
                            val scaled = if (maxSide > 960) {
                                val ratio = 960f / maxSide.toFloat()
                                Bitmap.createScaledBitmap(
                                    soft,
                                    (soft.width * ratio).toInt().coerceAtLeast(1),
                                    (soft.height * ratio).toInt().coerceAtLeast(1),
                                    true
                                ).also { soft.recycle() }
                            } else {
                                soft
                            }
                            onResult(Result.success(scaled))
                        } catch (e: Exception) {
                            onResult(Result.failure(IllegalStateException(e.localizedMessage ?: "Screen capture failed.")))
                        } finally {
                            hwBuffer.close()
                        }
                    }

                    override fun onFailure(errorCode: Int) {
                        onResult(Result.failure(IllegalStateException("Android blocked screen capture (code $errorCode — secure/protected screen or cooldown).")))
                    }
                }
            )
        } catch (e: Exception) {
            onResult(Result.failure(IllegalStateException(e.localizedMessage ?: "Screen capture unavailable.")))
        }
    }

    fun captureActiveScreenSnapshot(): ScreenContextSnapshot {
        val root = rootInActiveWindow ?: return ScreenContextSnapshot(
            packageName = "Unavailable",
            windowSummary = "No accessible window root at this moment.",
            capturedAtMs = System.currentTimeMillis()
        )
        val pkg = root.packageName?.toString().orEmpty().ifBlank { "Unknown App" }
        val collected = mutableListOf<ScreenElementNode>()
        traverseNodes(root, depth = 0, out = collected)
        return ScreenContextSnapshot(
            packageName = pkg,
            windowSummary = "Captured ${collected.size} interactive/text elements from $pkg",
            elements = collected,
            capturedAtMs = System.currentTimeMillis()
        )
    }

    private fun traverseNodes(
        node: AccessibilityNodeInfo,
        depth: Int,
        out: MutableList<ScreenElementNode>
    ) {
        if (depth > 14 || out.size >= 45) return
        val label = node.text?.toString()?.trim().orEmpty()
            .ifBlank { node.contentDescription?.toString()?.trim().orEmpty() }
            .ifBlank { node.hintText?.toString()?.trim().orEmpty() }

        if (label.isNotBlank() || node.isClickable || node.isEditable) {
            val rect = Rect()
            node.getBoundsInScreen(rect)
            val displayLabel = label.ifBlank {
                node.viewIdResourceName?.substringAfterLast('/') ?: "Interactive element"
            }
            val role = when {
                node.isEditable -> "Input"
                node.isClickable -> "Button"
                node.isScrollable -> "List"
                else -> "Text"
            }
            out.add(
                ScreenElementNode(
                    index = out.size + 1,
                    label = displayLabel.take(90),
                    roleType = role,
                    clickable = node.isClickable,
                    editable = node.isEditable,
                    scrollable = node.isScrollable,
                    centerX = rect.centerX(),
                    centerY = rect.centerY()
                )
            )
        }

        for (i in 0 until node.childCount) {
            if (out.size >= 45) break
            val child = node.getChild(i) ?: continue
            traverseNodes(child, depth + 1, out)
        }
    }

    fun clickNodeMatching(query: String, showOverlay: Boolean): Result<String> {
        val root = rootInActiveWindow
            ?: return Result.failure(IllegalStateException("No active screen window available."))
        val target = findNodeByText(root, query, depth = 0)
            ?: return Result.failure(IllegalStateException("Could not find an element matching \"$query\" on screen."))

        val rect = Rect()
        target.getBoundsInScreen(rect)
        if (showOverlay && rect.width() > 0 && rect.height() > 0) {
            showPointerHighlight(rect.centerX().toFloat(), rect.centerY().toFloat(), "Tap")
        }

        var clickableNode: AccessibilityNodeInfo? = target
        var hops = 0
        while (clickableNode != null && !clickableNode.isClickable && hops < 5) {
            clickableNode = clickableNode.parent
            hops++
        }
        if (clickableNode != null && clickableNode.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
            return Result.success("Tapped \"$query\"")
        }

        if (rect.width() > 0 && rect.height() > 0) {
            return dispatchTapGesture(rect.centerX().toFloat(), rect.centerY().toFloat())
        }
        return Result.failure(IllegalStateException("Element \"$query\" is visible but not clickable."))
    }

    private fun findNodeByText(node: AccessibilityNodeInfo, query: String, depth: Int): AccessibilityNodeInfo? {
        if (depth > 15) return null
        val text = node.text?.toString().orEmpty()
        val desc = node.contentDescription?.toString().orEmpty()
        if (text.contains(query, ignoreCase = true) || desc.contains(query, ignoreCase = true)) {
            return node
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val hit = findNodeByText(child, query, depth + 1)
            if (hit != null) return hit
        }
        return null
    }

    fun dispatchTapGesture(x: Float, y: Float): Result<String> {
        val path = Path().apply { moveTo(x.coerceAtLeast(1f), y.coerceAtLeast(1f)) }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 60L)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        val started = dispatchGesture(gesture, null, null)
        return if (started) {
            Result.success("Tapped (${x.toInt()}, ${y.toInt()})")
        } else {
            Result.failure(IllegalStateException("Android denied gesture tap dispatch."))
        }
    }

    fun performScrollDirection(direction: ScrollDirection, showOverlay: Boolean): Result<String> {
        val root = rootInActiveWindow
            ?: return Result.failure(IllegalStateException("No active screen window available."))
        if (direction == ScrollDirection.UP || direction == ScrollDirection.DOWN) {
            val scrollable = findScrollableNode(root, depth = 0)
            if (scrollable != null) {
                val action = if (direction == ScrollDirection.DOWN) {
                    AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
                } else {
                    AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
                }
                if (scrollable.performAction(action)) {
                    if (showOverlay) {
                        val r = Rect()
                        scrollable.getBoundsInScreen(r)
                        if (r.width() > 0 && r.height() > 0) {
                            showPointerHighlight(r.centerX().toFloat(), r.centerY().toFloat(), direction.name)
                        }
                    }
                    return Result.success("Scrolled ${direction.name.lowercase()}")
                }
            }
        }
        return performSwipeGesture(direction, showOverlay, isScrollLabel = true)
    }

    fun performSwipeGesture(
        direction: ScrollDirection,
        showOverlay: Boolean,
        isScrollLabel: Boolean = false
    ): Result<String> {
        val metrics = resources.displayMetrics
        val w = metrics.widthPixels.toFloat()
        val h = metrics.heightPixels.toFloat()
        val cx = w / 2f
        val cy = h / 2f
        val (startX, startY, endX, endY) = when (direction) {
            ScrollDirection.DOWN -> listOf(cx, h * 0.72f, cx, h * 0.28f)
            ScrollDirection.UP -> listOf(cx, h * 0.28f, cx, h * 0.72f)
            ScrollDirection.LEFT -> listOf(w * 0.80f, cy, w * 0.20f, cy)
            ScrollDirection.RIGHT -> listOf(w * 0.20f, cy, w * 0.80f, cy)
        }
        if (showOverlay) {
            showPointerHighlight(cx, cy, direction.name)
        }
        val path = Path().apply {
            moveTo(startX, startY)
            lineTo(endX, endY)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 280L)
        val ok = dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
        val verb = if (isScrollLabel) "Scrolled" else "Swiped"
        return if (ok) {
            Result.success("$verb ${direction.name.lowercase()}")
        } else {
            Result.failure(IllegalStateException("Unable to ${verb.lowercase()} ${direction.name.lowercase()} on current screen."))
        }
    }

    private fun findScrollableNode(node: AccessibilityNodeInfo, depth: Int): AccessibilityNodeInfo? {
        if (depth > 14) return null
        if (node.isScrollable) return node
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val hit = findScrollableNode(child, depth + 1)
            if (hit != null) return hit
        }
        return null
    }

    fun setFocusedInputText(text: String, showOverlay: Boolean): Result<String> {
        val root = rootInActiveWindow
            ?: return Result.failure(IllegalStateException("No active screen window available."))
        val editable = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
            ?.takeIf { it.isEditable }
            ?: findFirstEditableNode(root, depth = 0)
            ?: return Result.failure(IllegalStateException("No editable text field found on the active screen."))

        if (showOverlay) {
            val r = Rect()
            editable.getBoundsInScreen(r)
            if (r.width() > 0 && r.height() > 0) {
                showPointerHighlight(r.centerX().toFloat(), r.centerY().toFloat(), "Type")
            }
        }
        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        val ok = editable.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
        return if (ok) {
            Result.success("Entered text into focused field")
        } else {
            Result.failure(IllegalStateException("Target field did not accept text input."))
        }
    }

    fun performImeEnterAction(showOverlay: Boolean): Result<String> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            return Result.failure(IllegalStateException("Keyboard Enter action requires Android 11+."))
        }
        val root = rootInActiveWindow
            ?: return Result.failure(IllegalStateException("No active screen window available."))
        val editable = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
            ?.takeIf { it.isEditable }
            ?: findFirstEditableNode(root, depth = 0)
            ?: return Result.failure(IllegalStateException("No focused input field found."))
        if (showOverlay) {
            val r = Rect()
            editable.getBoundsInScreen(r)
            if (r.width() > 0 && r.height() > 0) {
                showPointerHighlight(r.centerX().toFloat(), r.centerY().toFloat(), "Enter")
            }
        }
        val ok = editable.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.id)
        return if (ok) {
            Result.success("Sent keyboard Enter / Submit")
        } else {
            Result.failure(IllegalStateException("Focused input rejected keyboard Enter."))
        }
    }

    private fun findFirstEditableNode(node: AccessibilityNodeInfo, depth: Int): AccessibilityNodeInfo? {
        if (depth > 14) return null
        if (node.isEditable) return node
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val hit = findFirstEditableNode(child, depth + 1)
            if (hit != null) return hit
        }
        return null
    }
}

private class PointerTargetView(
    context: Context,
    private val label: String?
) : View(context) {
    private val outerRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#00E5FF")
        style = Paint.Style.STROKE
        strokeWidth = 6f
    }
    private val innerGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(65, 0, 229, 255)
        style = Paint.Style.FILL
    }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FF2E93")
        style = Paint.Style.FILL
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 26f
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val r = (minOf(width, height) / 2f) - 10f
        canvas.drawCircle(cx, cy, r, innerGlowPaint)
        canvas.drawCircle(cx, cy, r, outerRingPaint)
        canvas.drawCircle(cx, cy, 8f, dotPaint)
        if (!label.isNullOrBlank()) {
            canvas.drawText(label.take(8), cx, cy - r + 26f, textPaint)
        }
    }
}
