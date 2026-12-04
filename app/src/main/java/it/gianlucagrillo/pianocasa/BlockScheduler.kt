package it.gianlucagrillo.pianocasa

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.app.Notification
import java.util.Calendar

/**
 * Notifiche all'attivazione dei blocchi: ogni giorno alle 18:00 (sera), il sabato anche alle 10:00 (faccende).
 * Gli orari sono gli stessi della pagina (EVENING_HOUR = 18, sabato 10; la domenica le faccende sono alle 18).
 * Promemoria del piano sonno (4 dic 2026), a orari fissi invece che all'apertura di un blocco:
 * 7:30 sveglia e pesata, 20:30 melatonina e scarico mentale, 22:15 luci basse e telefono lontano.
 */
object BlockScheduler {
    private const val CHANNEL = "blocks"
    private const val EXTRA_KIND = "kind"

    private fun candidates(now: Calendar): List<Pair<Long, String>> {
        val out = mutableListOf<Pair<Long, String>>()
        for (d in 0..7) {
            val day = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, d) }
            val wd = day.get(Calendar.DAY_OF_WEEK)
            out += at(day, 7, 30) to "morning"
            if (wd == Calendar.SATURDAY) out += at(day, 10) to "weekend"
            out += at(day, 18) to "evening"
            out += at(day, 20, 30) to "melatonin"
            out += at(day, 22, 15) to "winddown"
        }
        return out
    }

    private fun at(day: Calendar, hour: Int, minute: Int = 0): Long = (day.clone() as Calendar).apply {
        set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, minute); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    fun scheduleNext(ctx: Context) {
        val now = Calendar.getInstance()
        val next = candidates(now).filter { it.first > now.timeInMillis + 1000 }.minByOrNull { it.first } ?: return
        val i = Intent(ctx, BlockAlarmReceiver::class.java).putExtra(EXTRA_KIND, next.second)
        val pi = PendingIntent.getBroadcast(ctx, 1, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        // Allarme esatto: quello "inesatto" su molti telefoni arriva con molto ritardo o non arriva.
        if (android.os.Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms())
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.first, pi)
        else
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.first, pi)
    }

    fun notify(ctx: Context, kind: String?) {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Task blocks", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "When a new block of tasks becomes available"
        })
        val (title, text) = when (kind) {
            "morning" -> "Good morning" to "Weigh in before drinking or eating"
            "weekend" -> "Weekend chores are here" to (null as String?)
            // la melatonina tornerà nel testo quando ci sarà (per ora solo lo scarico mentale)
            "melatonin" -> "Mental dump" to "5 minutes to write tomorrow down"
            "winddown" -> "Wind down" to "Lights low, phone away from the bed"
            else -> "Good evening" to "You have something to do"
        }
        val open = PendingIntent.getActivity(ctx, 0, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val n = Notification.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat)
            .setColor(0xFF146C60.toInt())
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try { nm.notify(100, n) } catch (_: SecurityException) {}
    }
}

class BlockAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        BlockScheduler.notify(ctx, intent.getStringExtra("kind"))
        BlockScheduler.scheduleNext(ctx)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        BlockScheduler.scheduleNext(ctx)
    }
}