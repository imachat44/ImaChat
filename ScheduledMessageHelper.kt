package com.example.core.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject

/**
 * v2.4.0: Planlı mesaj – yerel AlarmManager ile zamanı gelince bildirim + gönderim tetikleri.
 * Gerçek gönderim ChatViewModel / foreground service tarafından işlenir;
 * bu yardımcı zamanlama ve hatırlatma bildirimi sağlar.
 */
object ScheduledMessageHelper {
    private const val PREFS = "imachat_scheduled_messages"
    private const val KEY_ITEMS = "items_v1"
    const val ACTION_FIRE = "com.example.imachat.SCHEDULED_MESSAGE_FIRE"
    const val EXTRA_ID = "scheduled_id"
    const val EXTRA_CHAT_ID = "chat_id"
    const val EXTRA_TEXT = "text"

    data class PendingItem(
        val id: String,
        val chatId: String,
        val text: String,
        val fireAtMs: Long,
        val uid: String
    )

    fun schedule(
        context: Context,
        uid: String,
        chatId: String,
        text: String,
        fireAtMs: Long
    ): String {
        val id = "sch_${System.currentTimeMillis()}_${(0..9999).random()}"
        val item = PendingItem(id, chatId, text, fireAtMs, uid)
        val items = load(context).toMutableList()
        items.add(item)
        save(context, items)
        setAlarm(context, item)
        return id
    }

    fun cancel(context: Context, id: String) {
        val items = load(context).filterNot { it.id == id }
        save(context, items)
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pi = pendingIntent(context, id, "", "")
        am.cancel(pi)
    }

    fun load(context: Context): List<PendingItem> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_ITEMS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        PendingItem(
                            id = o.getString("id"),
                            chatId = o.getString("chatId"),
                            text = o.getString("text"),
                            fireAtMs = o.getLong("fireAtMs"),
                            uid = o.optString("uid")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun save(context: Context, items: List<PendingItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject()
                    .put("id", item.id)
                    .put("chatId", item.chatId)
                    .put("text", item.text)
                    .put("fireAtMs", item.fireAtMs)
                    .put("uid", item.uid)
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit {
            putString(KEY_ITEMS, arr.toString())
        }
    }

    private fun pendingIntent(context: Context, id: String, chatId: String, text: String): PendingIntent {
        val intent = Intent(context, ScheduledMessageReceiver::class.java).apply {
            action = ACTION_FIRE
            putExtra(EXTRA_ID, id)
            putExtra(EXTRA_CHAT_ID, chatId)
            putExtra(EXTRA_TEXT, text)
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            (if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0)
        return PendingIntent.getBroadcast(context, id.hashCode(), intent, flags)
    }

    private fun setAlarm(context: Context, item: PendingItem) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pi = pendingIntent(context, item.id, item.chatId, item.text)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, item.fireAtMs, pi)
        } else {
            am.setExact(AlarmManager.RTC_WAKEUP, item.fireAtMs, pi)
        }
    }

    fun rescheduleAll(context: Context) {
        load(context).forEach { item ->
            if (item.fireAtMs > System.currentTimeMillis()) {
                setAlarm(context, item)
            }
        }
    }
}

class ScheduledMessageReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ScheduledMessageHelper.ACTION_FIRE) return
        val id = intent.getStringExtra(ScheduledMessageHelper.EXTRA_ID).orEmpty()
        val chatId = intent.getStringExtra(ScheduledMessageHelper.EXTRA_CHAT_ID).orEmpty()
        val text = intent.getStringExtra(ScheduledMessageHelper.EXTRA_TEXT).orEmpty()
        // Bildirim göster
        runCatching {
            ImaChatNotificationHelper.showScheduledMessageReady(
                context.applicationContext,
                chatId = chatId,
                preview = text.take(80)
            )
        }
        // Listeden düş
        if (id.isNotBlank()) {
            ScheduledMessageHelper.cancel(context.applicationContext, id)
        }
    }
}
