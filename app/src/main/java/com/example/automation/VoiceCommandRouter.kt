package com.example.automation

import android.accessibilityservice.AccessibilityService
import android.content.Context
import kotlinx.coroutines.delay

sealed interface ParsedUiCommand {
    data object EmergencyStop : ParsedUiCommand
    data class OpenApp(val appName: String) : ParsedUiCommand
    data object SwitchApp : ParsedUiCommand
    data object CloseToHome : ParsedUiCommand
    data class Scroll(val direction: ScrollDirection) : ParsedUiCommand
    data class Swipe(val direction: ScrollDirection) : ParsedUiCommand
    data class Tap(val label: String) : ParsedUiCommand
    data class TypeText(val text: String) : ParsedUiCommand
    data object PasteClipboard : ParsedUiCommand
    data object SubmitEnter : ParsedUiCommand
    data object NavBack : ParsedUiCommand
    data object NavHome : ParsedUiCommand
    data object NavRecents : ParsedUiCommand
    data object InspectScreen : ParsedUiCommand
}

object VoiceCommandRouter {

    fun matchImmediateCommand(rawInput: String): ParsedUiCommand? {
        val text = rawInput.trim()
        if (text.isBlank()) return null
        val lower = text.lowercase()

        // 1. Emergency Kill Switch phrases (English, Bengali, Hindi, Malay, Arabic)
        val stopPhrases = listOf(
            "stop all actions", "emergency stop", "stop automation", "abort automation", "kill automation",
            "সব অ্যাকশন বন্ধ", "অটোমেশন বন্ধ", "সব বন্ধ করো", "থামো",
            "सब बंद करो", "ऑटोमेशन बंद", "रोको",
            "henti semua", "tutup automasi", "أوقف كل شيء"
        )
        if (stopPhrases.any { lower.contains(it) }) {
            return ParsedUiCommand.EmergencyStop
        }

        // 2. Navigation / Switch / Close
        if (lower in setOf("go back", "back", "navigate back", "ব্যাক", "পিছনে যাও", "पीछे जाओ", "kembali", "رجوع")) {
            return ParsedUiCommand.NavBack
        }
        if (lower in setOf("go home", "home screen", "হোম স্ক্রিন", "होम स्क्रीन", "laman utama", "الشاشة الرئيسية") ||
            lower.startsWith("close this app") || lower.startsWith("close app") ||
            lower.contains("অ্যাপ বন্ধ") || lower.contains("ऐप बंद") || lower.contains("tutup aplikasi")
        ) {
            return ParsedUiCommand.CloseToHome
        }
        if (lower.contains("switch app") || lower.contains("recent apps") || lower == "recents" ||
            lower.contains("অ্যাপ পরিবর্তন") || lower.contains("রিসেন্ট") || lower.contains("ऐप बदलो") ||
            lower.contains("tukar aplikasi") || lower.contains("التطبيقات الأخيرة")
        ) {
            return ParsedUiCommand.SwitchApp
        }

        // 3. Scroll & Swipe (4 directions)
        when {
            lower.contains("scroll down") || lower.contains("নিচে স্ক্রল") || lower.contains("नीचे स्क्रॉल") ||
                lower.contains("skrol ke bawah") || lower.contains("تمرير لأسفل") ->
                return ParsedUiCommand.Scroll(ScrollDirection.DOWN)

            lower.contains("scroll up") || lower.contains("উপরে স্ক্রল") || lower.contains("ऊपर स्क्रॉल") ||
                lower.contains("skrol ke atas") || lower.contains("تمرير لأعلى") ->
                return ParsedUiCommand.Scroll(ScrollDirection.UP)

            lower.contains("scroll left") || lower.contains("বামে স্ক্রল") || lower.contains("बाएँ स्क्रॉल") ->
                return ParsedUiCommand.Scroll(ScrollDirection.LEFT)

            lower.contains("scroll right") || lower.contains("ডানে স্ক্রল") || lower.contains("दाएँ स्क्रॉल") ->
                return ParsedUiCommand.Scroll(ScrollDirection.RIGHT)

            lower.contains("swipe left") || lower.contains("বামে সোয়াইপ") || lower.contains("बाएँ स्वाइप") ||
                lower.contains("leret ke kiri") ->
                return ParsedUiCommand.Swipe(ScrollDirection.LEFT)

            lower.contains("swipe right") || lower.contains("ডানে সোয়াইপ") || lower.contains("दाएँ स्वाइप") ||
                lower.contains("leret ke kanan") ->
                return ParsedUiCommand.Swipe(ScrollDirection.RIGHT)

            lower.contains("swipe up") -> return ParsedUiCommand.Swipe(ScrollDirection.UP)
            lower.contains("swipe down") -> return ParsedUiCommand.Swipe(ScrollDirection.DOWN)
        }

        // 4. Keyboard & Clipboard
        if (lower.contains("paste clipboard") || lower == "paste" || lower.startsWith("paste ") ||
            lower.contains("পেস্ট") || lower.contains("पेस्ट") || lower.contains("tampal") || lower.contains("لصق")
        ) {
            return ParsedUiCommand.PasteClipboard
        }
        if (lower in setOf("press enter", "hit enter", "submit field", "enter", "submit", "সাবমিট", "এন্টার")) {
            return ParsedUiCommand.SubmitEnter
        }

        val typePrefixes = listOf("type text ", "type ", "enter text ", "write ", "লিখো ", "टाइप करो ", "taip ")
        for (prefix in typePrefixes) {
            if (lower.startsWith(prefix) && text.length > prefix.length) {
                val payload = text.substring(prefix.length).trim()
                if (payload.isNotBlank()) return ParsedUiCommand.TypeText(payload)
            }
        }

        // 5. Direct Tap
        val tapPrefixes = listOf("tap on ", "tap ", "click on ", "click ", "press ", "ট্যাপ করো ", "ক্লিক করো ", "टैप करो ", "tekan ")
        for (prefix in tapPrefixes) {
            if (lower.startsWith(prefix) && text.length > prefix.length) {
                val label = text.substring(prefix.length).trim()
                if (label.isNotBlank()) return ParsedUiCommand.Tap(label)
            }
        }

        // 6. Inspect Screen directly
        if (lower in setOf("inspect screen", "scan screen", "capture screen", "স্ক্রিন স্ক্যান", "স্ক্রিন দেখো", "imbas skrin")) {
            return ParsedUiCommand.InspectScreen
        }

        return null
    }

    fun executeParsedCommand(context: Context, command: ParsedUiCommand): Result<String> {
        return when (command) {
            is ParsedUiCommand.EmergencyStop -> {
                ScreenAutomationController.emergencyStop()
                Result.success("Stopped all automated device, pointer, and keyboard actions.")
            }
            is ParsedUiCommand.OpenApp -> {
                val res = DeviceAutomationHelper.openApp(context, command.appName)
                res.onSuccess { msg ->
                    ScreenAutomationController.setLiveStepStatus(msg)
                    ScreenAutomationController.recordExternalActionLog(
                        action = "Open App",
                        detail = msg,
                        success = true,
                        replayAction = ReplayableUiAction.OpenApp(command.appName)
                    )
                }.onFailure { err ->
                    ScreenAutomationController.recordExternalActionLog(
                        action = "Open App Failed",
                        detail = err.localizedMessage ?: "Failed to open ${command.appName}",
                        success = false,
                        replayAction = ReplayableUiAction.OpenApp(command.appName)
                    )
                }
                res
            }
            is ParsedUiCommand.SwitchApp, is ParsedUiCommand.NavRecents ->
                ScreenAutomationController.performGlobalNavigation(
                    AccessibilityService.GLOBAL_ACTION_RECENTS,
                    "Recents / App Switcher"
                )
            is ParsedUiCommand.CloseToHome, is ParsedUiCommand.NavHome ->
                ScreenAutomationController.performGlobalNavigation(
                    AccessibilityService.GLOBAL_ACTION_HOME,
                    "Home"
                )
            is ParsedUiCommand.NavBack ->
                ScreenAutomationController.performGlobalNavigation(
                    AccessibilityService.GLOBAL_ACTION_BACK,
                    "Back"
                )
            is ParsedUiCommand.Scroll -> ScreenAutomationController.scrollDirection(command.direction)
            is ParsedUiCommand.Swipe -> ScreenAutomationController.swipeDirection(command.direction)
            is ParsedUiCommand.Tap -> ScreenAutomationController.tapElementByText(command.label)
            is ParsedUiCommand.TypeText -> ScreenAutomationController.inputText(command.text)
            is ParsedUiCommand.PasteClipboard -> ScreenAutomationController.pasteFromClipboard(context)
            is ParsedUiCommand.SubmitEnter -> ScreenAutomationController.submitImeEnter()
            is ParsedUiCommand.InspectScreen ->
                ScreenAutomationController.refreshSnapshot().map {
                    "Inspected ${it.packageName}: ${it.elements.size} UI elements"
                }
        }
    }

    fun executeUiAction(
        context: Context,
        uiAction: String?,
        target: String?,
        textInput: String?
    ): Result<String> {
        val action = uiAction?.trim()?.uppercase().orEmpty()
        if (action.isBlank()) {
            return Result.failure(IllegalArgumentException("No UI action specified."))
        }
        return when (action) {
            "OPEN_APP" -> {
                val app = target?.trim().orEmpty()
                if (app.isBlank()) Result.failure(IllegalArgumentException("No target app provided."))
                else executeParsedCommand(context, ParsedUiCommand.OpenApp(app))
            }
            "CLOSE_APP", "NAV_HOME" -> executeParsedCommand(context, ParsedUiCommand.NavHome)
            "SWITCH_APP", "NAV_RECENTS" -> executeParsedCommand(context, ParsedUiCommand.NavRecents)
            "NAV_BACK" -> executeParsedCommand(context, ParsedUiCommand.NavBack)
            "TAP" -> {
                val query = target?.trim().orEmpty()
                if (query.isBlank()) Result.failure(IllegalArgumentException("Specify a UI element label to tap."))
                else ScreenAutomationController.tapElementByText(query)
            }
            "SCROLL_DOWN" -> ScreenAutomationController.scrollDirection(ScrollDirection.DOWN)
            "SCROLL_UP" -> ScreenAutomationController.scrollDirection(ScrollDirection.UP)
            "SCROLL_LEFT" -> ScreenAutomationController.scrollDirection(ScrollDirection.LEFT)
            "SCROLL_RIGHT" -> ScreenAutomationController.scrollDirection(ScrollDirection.RIGHT)
            "SWIPE_LEFT" -> ScreenAutomationController.swipeDirection(ScrollDirection.LEFT)
            "SWIPE_RIGHT" -> ScreenAutomationController.swipeDirection(ScrollDirection.RIGHT)
            "SWIPE_UP" -> ScreenAutomationController.swipeDirection(ScrollDirection.UP)
            "SWIPE_DOWN" -> ScreenAutomationController.swipeDirection(ScrollDirection.DOWN)
            "TYPE_TEXT" -> {
                val txt = textInput ?: target.orEmpty()
                if (txt.isBlank()) Result.failure(IllegalArgumentException("No text provided to type."))
                else ScreenAutomationController.inputText(txt)
            }
            "PASTE_TEXT" -> ScreenAutomationController.pasteFromClipboard(context)
            "SUBMIT_ENTER" -> ScreenAutomationController.submitImeEnter()
            "INSPECT_SCREEN" -> executeParsedCommand(context, ParsedUiCommand.InspectScreen)
            else -> Result.failure(IllegalArgumentException("Unsupported UI action: $action"))
        }
    }

    suspend fun runMacroSteps(
        context: Context,
        macroName: String,
        stepsText: String,
        onStepStatus: (String) -> Unit
    ): Result<String> {
        val rawSteps = stepsText
            .split('\n', ';')
            .map { it.trim() }
            .filter { it.isNotBlank() }

        if (rawSteps.isEmpty()) {
            return Result.failure(IllegalArgumentException("Macro has no steps to run."))
        }

        var completedSteps = 0
        for ((idx, step) in rawSteps.withIndex()) {
            if (ScreenAutomationController.emergencyStopped.value) {
                val haltedMsg = "Macro \"$macroName\" halted at step ${idx + 1} by Stop All Actions."
                ScreenAutomationController.setLiveStepStatus(haltedMsg)
                onStepStatus(haltedMsg)
                return Result.failure(IllegalStateException(haltedMsg))
            }

            val stepStatus = "Macro \"$macroName\" • Step ${idx + 1}/${rawSteps.size}: $step"
            ScreenAutomationController.setLiveStepStatus(stepStatus)
            onStepStatus(stepStatus)

            val colonIdx = step.indexOf(':')
            val token = if (colonIdx > 0) step.substring(0, colonIdx).trim().uppercase() else step.uppercase()
            val arg = if (colonIdx > 0) step.substring(colonIdx + 1).trim() else ""

            val stepResult: Result<String> = when (token) {
                "OPEN" -> executeParsedCommand(context, ParsedUiCommand.OpenApp(arg))
                "TAP" -> ScreenAutomationController.tapElementByText(arg)
                "SCROLL" -> {
                    val dir = parseDirection(arg, defaultDir = ScrollDirection.DOWN)
                    ScreenAutomationController.scrollDirection(dir)
                }
                "SWIPE" -> {
                    val dir = parseDirection(arg, defaultDir = ScrollDirection.LEFT)
                    ScreenAutomationController.swipeDirection(dir)
                }
                "TYPE" -> ScreenAutomationController.inputText(arg)
                "PASTE" -> ScreenAutomationController.pasteFromClipboard(context)
                "ENTER", "SUBMIT" -> ScreenAutomationController.submitImeEnter()
                "BACK" -> executeParsedCommand(context, ParsedUiCommand.NavBack)
                "HOME", "CLOSE" -> executeParsedCommand(context, ParsedUiCommand.NavHome)
                "RECENTS", "SWITCH" -> executeParsedCommand(context, ParsedUiCommand.NavRecents)
                "INSPECT" -> executeParsedCommand(context, ParsedUiCommand.InspectScreen)
                "WAIT" -> {
                    val ms = arg.toLongOrNull()?.coerceIn(150L, 5000L) ?: 1000L
                    delay(ms)
                    Result.success("Waited ${ms}ms")
                }
                else -> {
                    // Check if plain step matches a natural phrase or descriptive AI step
                    val parsed = matchImmediateCommand(step)
                    if (parsed != null) {
                        executeParsedCommand(context, parsed)
                    } else {
                        ScreenAutomationController.recordExternalActionLog(
                            action = "Macro Step",
                            detail = step,
                            success = true
                        )
                        Result.success(step)
                    }
                }
            }

            if (stepResult.isFailure) {
                val errMsg = stepResult.exceptionOrNull()?.localizedMessage ?: "Step failed"
                ScreenAutomationController.setLiveStepStatus("Macro stopped at step ${idx + 1}: $errMsg")
                return Result.failure(IllegalStateException("Step ${idx + 1} failed: $errMsg"))
            }

            completedSteps++
            if (token != "WAIT" && idx < rawSteps.lastIndex) {
                delay(550L)
            }
        }

        val doneMsg = "Completed macro \"$macroName\" ($completedSteps steps)"
        ScreenAutomationController.setLiveStepStatus(doneMsg)
        onStepStatus(doneMsg)
        return Result.success(doneMsg)
    }

    fun isScreenQuery(text: String): Boolean {
        val lower = text.lowercase()
        val keywords = listOf(
            "screen", "what's on", "what is on", "summarize this page", "translate this",
            "স্ক্রিন", "পর্দায়", "स्क्रीन", "skrin", "الشاشة"
        )
        return keywords.any { lower.contains(it) }
    }

    private fun parseDirection(raw: String, defaultDir: ScrollDirection): ScrollDirection {
        return when (raw.trim().uppercase()) {
            "UP" -> ScrollDirection.UP
            "DOWN" -> ScrollDirection.DOWN
            "LEFT" -> ScrollDirection.LEFT
            "RIGHT" -> ScrollDirection.RIGHT
            else -> defaultDir
        }
    }
}
