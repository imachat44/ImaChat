package com.example.features.calls

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.display.DisplayManager
import android.media.projection.MediaProjectionConfig
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import android.util.DisplayMetrics
import android.view.Display
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import java.util.concurrent.CopyOnWriteArraySet
import kotlin.math.max
import kotlin.math.roundToInt

object ScreenShareServiceController {
    const val ACTION_START = "com.example.imachat.action.SCREEN_SHARE_START"
    const val ACTION_STOP = "com.example.imachat.action.SCREEN_SHARE_STOP"
    const val EXTRA_TITLE = "extra_screen_share_title"
    const val EXTRA_BODY = "extra_screen_share_body"

    private val stopListeners = CopyOnWriteArraySet<() -> Unit>()

    @Volatile
    var isServiceRunning: Boolean = false
        internal set

    fun addStopListener(listener: () -> Unit) {
        stopListeners.add(listener)
    }

    fun removeStopListener(listener: () -> Unit) {
        stopListeners.remove(listener)
    }

    internal fun dispatchStopRequested() {
        stopListeners.forEach { listener ->
            runCatching { listener() }
        }
    }

    fun createCaptureIntent(
        context: Context,
        preferAppChoice: Boolean = true
    ): Intent? {
        val manager = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager
            ?: return null
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val config = if (preferAppChoice) {
                MediaProjectionConfig.createConfigForUserChoice()
            } else {
                MediaProjectionConfig.createConfigForDefaultDisplay()
            }
            manager.createScreenCaptureIntent(config)
        } else {
            manager.createScreenCaptureIntent()
        }
    }

    fun start(
        context: Context,
        title: String = "Ekran paylaşılıyor",
        body: String = "İmaChat görüntülü görüşmesinde ekranınız paylaşılıyor."
    ) {
        val intent = Intent(context.applicationContext, ScreenShareForegroundService::class.java).apply {
            action = ACTION_START
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
        }
        runCatching {
            ContextCompat.startForegroundService(context.applicationContext, intent)
        }
    }

    fun stop(context: Context) {
        if (!isServiceRunning) return
        val intent = Intent(context.applicationContext, ScreenShareForegroundService::class.java)
        runCatching {
            context.applicationContext.stopService(intent)
        }
        isServiceRunning = false
    }

    fun computeScreenCaptureSize(context: Context, maxSide: Int = 1280): Triple<Int, Int, Int> {
        val dm = DisplayMetrics()
        val displayManager = context.getSystemService(DisplayManager::class.java)
        val display = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)
        if (display != null) {
            @Suppress("DEPRECATION")
            display.getRealMetrics(dm)
        } else {
            dm.setTo(context.resources.displayMetrics)
        }
        val rawW = dm.widthPixels.coerceAtLeast(360)
        val rawH = dm.heightPixels.coerceAtLeast(640)
        val longest = max(rawW, rawH).toFloat()
        val scale = if (longest > maxSide) maxSide.toFloat() / longest else 1f
        val scaledW = ((rawW * scale).roundToInt() / 2 * 2).coerceAtLeast(320)
        val scaledH = ((rawH * scale).roundToInt() / 2 * 2).coerceAtLeast(320)
        return Triple(scaledW, scaledH, 15)
    }
}

class ScreenShareForegroundService : Service() {

    companion object {
        private const val CHANNEL_ID = "imachat_screen_share"
        private const val NOTIFICATION_ID = 4912
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ScreenShareServiceController.ACTION_STOP -> {
                ScreenShareServiceController.dispatchStopRequested()
                stopSelfClean()
                return START_NOT_STICKY
            }
            else -> {
                val title = intent?.getStringExtra(ScreenShareServiceController.EXTRA_TITLE)
                    ?.takeIf { it.isNotBlank() } ?: "Ekran paylaşılıyor"
                val body = intent?.getStringExtra(ScreenShareServiceController.EXTRA_BODY)
                    ?.takeIf { it.isNotBlank() } ?: "İmaChat görüntülü görüşmesinde ekranınız paylaşılıyor."
                ensureChannel()
                val notification = buildNotification(title, body)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
                ScreenShareServiceController.isServiceRunning = true
                return START_NOT_STICKY
            }
        }
    }

    private fun stopSelfClean() {
        ScreenShareServiceController.isServiceRunning = false
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        ScreenShareServiceController.isServiceRunning = false
        super.onDestroy()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Ekran Paylaşımı",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Görüntülü arama sırasında aktif ekran paylaşımı bildirimi"
                    setShowBadge(false)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    private fun buildNotification(title: String, body: String): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            101,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, ScreenShareForegroundService::class.java).apply {
            action = ScreenShareServiceController.ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            102,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_share)
            .setContentTitle(title)
            .setContentText(body)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(openPending)
            .addAction(0, "Paylaşımı Durdur", stopPending)
            .build()
    }
}
