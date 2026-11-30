package com.example.automation

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.OpenableColumns
import androidx.core.content.ContextCompat
import com.example.data.local.SmartReminderEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import kotlin.math.roundToInt

data class DocumentContentSnapshot(
    val displayName: String,
    val mimeType: String,
    val extractedText: String,
    val previewBitmaps: List<Bitmap>,
    val pageCount: Int
)

data class CalendarConflictResult(
    val conflicts: List<String>,
    val checkedSystemCalendar: Boolean,
    val fallbackNotice: String?
)

data class LocationSnapshot(
    val latitude: Double,
    val longitude: Double,
    val provider: String
)

object ProductivitySystemHelper {

    fun readClipboardText(context: Context): Result<String> {
        return try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                ?: return Result.failure(IllegalStateException("Clipboard service unavailable."))
            val clip = clipboard.primaryClip
            if (clip == null || clip.itemCount == 0) {
                return Result.failure(IllegalStateException("Clipboard is empty or restricted until you paste directly."))
            }
            val itemText = clip.getItemAt(0)?.coerceToText(context)?.toString()?.trim().orEmpty()
            if (itemText.isBlank()) {
                Result.failure(IllegalStateException("Clipboard has no readable text."))
            } else {
                Result.success(itemText)
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Unable to read clipboard."))
        }
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun getLastKnownLocation(context: Context): Result<LocationSnapshot> {
        val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) {
            return Result.failure(SecurityException("Location permission not granted. Using manual/time reminder fallback."))
        }
        return try {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                ?: return Result.failure(IllegalStateException("Location service unavailable."))
            val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
            var best: Location? = null
            for (p in providers) {
                if (runCatching { lm.isProviderEnabled(p) }.getOrDefault(false)) {
                    @Suppress("MissingPermission")
                    val loc = runCatching { lm.getLastKnownLocation(p) }.getOrNull()
                    if (loc != null && (best == null || loc.accuracy < best.accuracy)) {
                        best = loc
                    }
                }
            }
            if (best == null) {
                Result.failure(IllegalStateException("No recent GPS/Network fix available yet. Enable location or set a time/activity trigger."))
            } else {
                Result.success(
                    LocationSnapshot(
                        latitude = best.latitude,
                        longitude = best.longitude,
                        provider = best.provider ?: "location"
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Location unavailable"))
        }
    }

    fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
        val out = FloatArray(1)
        Location.distanceBetween(lat1, lon1, lat2, lon2, out)
        return out[0]
    }

    fun setAlarm(context: Context, hour: Int, minute: Int, label: String): Result<String> {
        val h = hour.coerceIn(0, 23)
        val m = minute.coerceIn(0, 59)
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, h)
            putExtra(AlarmClock.EXTRA_MINUTES, m)
            putExtra(AlarmClock.EXTRA_MESSAGE, label.ifBlank { "Nehastyle Alarm" })
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            if (intent.resolveActivity(context.packageManager) == null) {
                Result.failure(IllegalStateException("No system Clock app available on this device to set alarms. Saved as in-app reminder instead."))
            } else {
                context.startActivity(intent)
                Result.success(String.format("Alarm requested for %02d:%02d", h, m))
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Alarm restriction: ${e.localizedMessage}"))
        }
    }

    fun setTimer(context: Context, seconds: Int, label: String): Result<String> {
        val safeSec = seconds.coerceAtLeast(5)
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, safeSec)
            putExtra(AlarmClock.EXTRA_MESSAGE, label.ifBlank { "Nehastyle Timer" })
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            if (intent.resolveActivity(context.packageManager) == null) {
                Result.failure(IllegalStateException("No system Clock app available to launch timer. Use Focus Macro timer instead."))
            } else {
                context.startActivity(intent)
                val mins = safeSec / 60
                val rem = safeSec % 60
                val fmt = if (mins > 0) "${mins}m ${rem}s" else "${rem}s"
                Result.success("Timer requested for $fmt")
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Timer restriction: ${e.localizedMessage}"))
        }
    }

    fun checkCalendarConflicts(
        context: Context,
        startMillis: Long,
        endMillis: Long,
        localReminders: List<SmartReminderEntity>,
        proposedLabel: String
    ): CalendarConflictResult {
        val conflicts = mutableListOf<String>()
        val hasCalendarPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED

        if (hasCalendarPerm) {
            try {
                val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
                ContentUris.appendId(builder, startMillis)
                ContentUris.appendId(builder, endMillis)
                val projection = arrayOf(
                    CalendarContract.Instances.TITLE,
                    CalendarContract.Instances.BEGIN,
                    CalendarContract.Instances.END
                )
                context.contentResolver.query(
                    builder.build(),
                    projection,
                    null,
                    null,
                    "${CalendarContract.Instances.BEGIN} ASC"
                )?.use { cursor ->
                    val titleIdx = cursor.getColumnIndex(CalendarContract.Instances.TITLE)
                    while (cursor.moveToNext() && conflicts.size < 5) {
                        val title = if (titleIdx >= 0) cursor.getString(titleIdx).orEmpty() else "Calendar Event"
                        conflicts.add("Calendar conflict: ${title.ifBlank { "Busy Event" }}")
                    }
                }
            } catch (_: Exception) {
                // Fallback handled below
            }
        }

        // Always check local reminders for overlapping label/time window too
        val lowerLabel = proposedLabel.trim().lowercase()
        localReminders.filter { !it.isCompleted }.forEach { rem ->
            if (lowerLabel.isNotBlank() && rem.triggerValue.lowercase().contains(lowerLabel)) {
                conflicts.add("Local reminder overlap: ${rem.title} (${rem.triggerValue})")
            }
        }

        val notice = if (!hasCalendarPerm) {
            "READ_CALENDAR not granted — checked local reminders only. Grant Calendar permission for system schedule conflict checks."
        } else {
            null
        }
        return CalendarConflictResult(
            conflicts = conflicts.distinct(),
            checkedSystemCalendar = hasCalendarPerm,
            fallbackNotice = notice
        )
    }

    fun openCalendarEventInsert(
        context: Context,
        title: String,
        startMillis: Long,
        endMillis: Long,
        description: String
    ): Result<String> {
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, title.ifBlank { "Nehastyle Reminder" })
            putExtra(CalendarContract.Events.DESCRIPTION, description)
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            if (intent.resolveActivity(context.packageManager) == null) {
                Result.failure(IllegalStateException("No Calendar app found to open event composer. Saved in local Smart Reminders."))
            } else {
                context.startActivity(intent)
                Result.success("Opened Calendar event composer")
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Unable to open Calendar app."))
        }
    }

    suspend fun extractDocumentContext(context: Context, uri: Uri): Result<DocumentContentSnapshot> =
        withContext(Dispatchers.IO) {
            try {
                val resolver = context.contentResolver
                val mimeType = resolver.getType(uri).orEmpty()
                val displayName = queryDisplayName(context, uri)
                val isPdf = mimeType.contains("pdf", ignoreCase = true) ||
                    displayName.endsWith(".pdf", ignoreCase = true)

                if (isPdf) {
                    val pfd = resolver.openFileDescriptor(uri, "r")
                        ?: return@withContext Result.failure(IllegalStateException("Could not open selected PDF (file missing or permission expired)."))
                    pfd.use { descriptor ->
                        PdfRenderer(descriptor).use { renderer ->
                            val totalPages = renderer.pageCount
                            if (totalPages <= 0) {
                                return@withContext Result.failure(IllegalStateException("Selected PDF has no readable pages or is corrupted."))
                            }
                            val pagesToRender = totalPages.coerceAtMost(4)
                            val bitmaps = mutableListOf<Bitmap>()
                            for (i in 0 until pagesToRender) {
                                renderer.openPage(i).use { page ->
                                    val scale = (960f / page.width.coerceAtLeast(1)).coerceIn(0.4f, 1.5f)
                                    val w = (page.width * scale).roundToInt().coerceIn(300, 1080)
                                    val h = (page.height * scale).roundToInt().coerceIn(300, 1600)
                                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.RGB_565)
                                    Canvas(bmp).drawColor(Color.WHITE)
                                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                    bitmaps.add(bmp)
                                }
                            }
                            return@withContext Result.success(
                                DocumentContentSnapshot(
                                    displayName = displayName,
                                    mimeType = "application/pdf",
                                    extractedText = "PDF Document: $displayName ($totalPages pages, rendered first $pagesToRender page(s) for Gemini Vision Q&A).",
                                    previewBitmaps = bitmaps,
                                    pageCount = totalPages
                                )
                            )
                        }
                    }
                } else {
                    val text = resolver.openInputStream(uri)?.use { stream ->
                        BufferedReader(InputStreamReader(stream)).use { reader ->
                            reader.readText().take(18_000)
                        }
                    }.orEmpty()
                    if (text.isBlank()) {
                        return@withContext Result.failure(IllegalStateException("Selected document appears empty, binary, or unreadable."))
                    }
                    Result.success(
                        DocumentContentSnapshot(
                            displayName = displayName,
                            mimeType = mimeType.ifBlank { "text/plain" },
                            extractedText = text,
                            previewBitmaps = emptyList(),
                            pageCount = 1
                        )
                    )
                }
            } catch (e: SecurityException) {
                Result.failure(IllegalStateException("Selected file is password-protected or access permission expired. Please pick it again."))
            } catch (e: OutOfMemoryError) {
                Result.failure(IllegalStateException("File is too large for device memory. Try a smaller document."))
            } catch (e: Exception) {
                Result.failure(IllegalStateException("Corrupted or missing file: ${e.localizedMessage ?: "Unable to read document."}"))
            }
        }

    private fun queryDisplayName(context: Context, uri: Uri): String {
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) return c.getString(idx).orEmpty().ifBlank { "document" }
                }
            }
        }
        return uri.lastPathSegment ?: "document"
    }
}
