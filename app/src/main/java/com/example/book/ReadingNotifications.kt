package com.example.book

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.room.Room
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit
import kotlin.random.Random

const val EXTRA_BOOK_TITLE = "com.example.book.EXTRA_BOOK_TITLE"
const val EXTRA_BOOK_AUTHOR = "com.example.book.EXTRA_BOOK_AUTHOR"
const val EXTRA_FOCUS_RATING = "com.example.book.EXTRA_FOCUS_RATING"

// Versioned IDs ensure devices that already created the old DEFAULT channels
// receive the new heads-up (HIGH importance) behavior.
private const val COMPLETION_CHANNEL_ID = "book_completion_v2"
private const val REMINDER_CHANNEL_ID = "book_reading_reminder_v2"
private const val REMINDER_WORK_NAME = "reading_reminder"
private const val COMPLETION_NOTIFICATION_ID = 2001
private const val REMINDER_NOTIFICATION_ID = 2002

private const val CAMERA_ICON = android.R.drawable.ic_menu_camera

private fun notificationText(context: Context, key: String, title: String = "", author: String = ""): String {
    val language = context.getSharedPreferences("book_settings", Context.MODE_PRIVATE)
        .getString("language", "RUSSIAN") ?: "RUSSIAN"
    return when (key) {
        "completionTitle1" -> when (language) { "ENGLISH" -> "You finished the book, let's rate it."; "GERMAN" -> "Sie haben das Buch gelesen – bewerten wir es."; else -> "Вы прочитали книгу, давайте её оценим." }
        "completionTitle2" -> when (language) { "ENGLISH" -> "Book completed! Share your impressions."; "GERMAN" -> "Das Buch ist gelesen! Teilen Sie Ihre Eindrücke."; else -> "Книга «$title» прочитана! Поделитесь впечатлениями." }
        "completionTitle3" -> when (language) { "ENGLISH" -> "Final reached — rate the book."; "GERMAN" -> "Das Finale ist erreicht – bewerten Sie das Buch."; else -> "Финал достигнут — самое время поставить личную оценку книге «$title»." }
        "completionBody" -> ""
         "reminderIdleTitle" -> when (language) { "ENGLISH" -> "Time to open the library."; "GERMAN" -> "Zeit, die Bibliothek zu öffnen."; else -> "Самое время открыть библиотеку." }
         "reminderIdleBody" -> when (language) { "ENGLISH" -> "Read a few pages today."; "GERMAN" -> "Lesen Sie heute ein paar Seiten."; else -> "Прочитайте сегодня несколько страниц." }
        "continueTitle" -> when (language) { "ENGLISH" -> "\u00ab$title\u00bb is waiting for you."; "GERMAN" -> "\u00ab$title\u00bb wartet auf Sie."; else -> "«$title» ждёт продолжения." }
        "nearFinishTitle" -> when (language) { "ENGLISH" -> "The finale is near!"; "GERMAN" -> "Das Finale ist nah!"; else -> "До финала недалеко!" }
        "nearFinishBody" -> when (language) { "ENGLISH" -> "\u00ab$title\u00bb — $author% remaining."; "GERMAN" -> "\u00ab$title\u00bb – noch $author %."; else -> "«$title» — осталось $author%." }
        "escapeTitle" -> when (language) { "ENGLISH" -> "Time to escape reality!"; "GERMAN" -> "Zeit, der Realität zu entfliehen!"; else -> "Время сбежать от реальности!" }
        "escapeBody" -> when (language) { "ENGLISH" -> "What shall we read today?"; "GERMAN" -> "Was lesen wir heute?"; else -> "Что почитаем сегодня?" }
         "pauseTitle" -> when (language) { "ENGLISH" -> "Take a break"; "GERMAN" -> "Machen Sie eine Pause"; else -> "Сделайте паузу" }
         "pauseBody" -> when (language) { "ENGLISH" -> "Launch a favorite game or watch a movie."; "GERMAN" -> "Starten Sie ein Lieblingsspiel oder sehen Sie einen Film."; else -> "Запустите любимую игру или посмотрите фильм." }
        else -> ""
    }
}

private fun ensureNotificationChannels(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val manager = context.getSystemService(NotificationManager::class.java)
    manager.createNotificationChannel(
        NotificationChannel(
            COMPLETION_CHANNEL_ID,
            localizedChannelName(context, "completion"),
            NotificationManager.IMPORTANCE_HIGH
        )
    )
    manager.createNotificationChannel(
        NotificationChannel(
            REMINDER_CHANNEL_ID,
            localizedChannelName(context, "reminder"),
            NotificationManager.IMPORTANCE_HIGH
        )
    )
}

private fun localizedChannelName(context: Context, kind: String): String {
    val language = context.getSharedPreferences("book_settings", Context.MODE_PRIVATE).getString("language", "RUSSIAN")
    return when (kind) {
        "completion" -> when (language) { "ENGLISH" -> "Book completion"; "GERMAN" -> "Buchabschluss"; else -> "Завершение книги" }
        else -> when (language) { "ENGLISH" -> "Reading reminders"; "GERMAN" -> "Leseerinnerungen"; else -> "Напоминания о чтении" }
    }
}

private fun openBookIntent(context: Context, title: String, author: String, focusRating: Boolean): PendingIntent {
    val intent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(EXTRA_BOOK_TITLE, title)
        putExtra(EXTRA_BOOK_AUTHOR, author)
        putExtra(EXTRA_FOCUS_RATING, focusRating)
    }
    return PendingIntent.getActivity(
        context,
        (title + "\u001f" + author).hashCode(),
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}

fun showBookCompletedNotification(context: Context, title: String, author: String) {
    ensureNotificationChannels(context)
    val variant = listOf("completionTitle1", "completionTitle2", "completionTitle3").random()
    val notification = NotificationCompat.Builder(context, COMPLETION_CHANNEL_ID)
        .setSmallIcon(CAMERA_ICON)
        .setContentTitle(notificationText(context, variant, title, author))
        .setContentText(notificationText(context, "completionBody", title, author))
        .setStyle(NotificationCompat.BigTextStyle().bigText(notificationText(context, "completionBody", title, author)).setSummaryText(author))
        .setSubText(author)
        .setTicker(notificationText(context, variant, title, author))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setCategory(NotificationCompat.CATEGORY_PROGRESS)
        .setAutoCancel(true)
        .setContentIntent(openBookIntent(context, title, author, true))
        .build()
    context.getSystemService(NotificationManager::class.java)
        .notify(COMPLETION_NOTIFICATION_ID + (title + author).hashCode(), notification)
}

private class ReadingReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {
    override suspend fun doWork(): Result {
        val settings = applicationContext.getSharedPreferences("book_settings", Context.MODE_PRIVATE)
        val lastOpened = settings.getLong("last_opened_at", 0L)
        val inactive = lastOpened == 0L || System.currentTimeMillis() - lastOpened >= TimeUnit.HOURS.toMillis(36)
        if (inactive) {
            ensureNotificationChannels(applicationContext)
            val books = runCatching {
                Room.databaseBuilder(applicationContext, BookDatabase::class.java, "books.db").build()
                    .bookDao().observeAll().first()
            }.getOrDefault(emptyList())
            val nearFinish = books.firstOrNull { it.totalPages > 0 && it.readPages < it.totalPages && ((it.totalPages - it.readPages) * 100 / it.totalPages) < 15 }
            val variant = when {
                nearFinish != null -> "nearFinish"
                Random.nextInt(100) == 0 -> "pause"
                books.firstOrNull() != null -> "continue"
                else -> "escape"
            }
            val selected = nearFinish ?: books.firstOrNull()
            val remaining = selected?.let { ((it.totalPages - it.readPages).coerceAtLeast(0) * 100 / it.totalPages.coerceAtLeast(1)) } ?: 0
            val body = when (variant) {
                "pause" -> notificationText(applicationContext, "pauseBody")
                "nearFinish" -> notificationText(applicationContext, "nearFinishBody", selected!!.title, remaining.toString())
                "continue" -> notificationText(applicationContext, "reminderIdleBody")
                else -> notificationText(applicationContext, "escapeBody")
            }
            val notification = NotificationCompat.Builder(applicationContext, REMINDER_CHANNEL_ID)
                .setSmallIcon(CAMERA_ICON)
                .setContentTitle(when (variant) {
                    "pause" -> notificationText(applicationContext, "pauseTitle")
                    "nearFinish" -> notificationText(applicationContext, "nearFinishTitle")
                    "continue" -> notificationText(applicationContext, "continueTitle", selected?.title.orEmpty())
                    else -> notificationText(applicationContext, "escapeTitle")
                })
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setAutoCancel(true)
                .setContentIntent(openBookIntent(applicationContext, "", "", false))
                .build()
            applicationContext.getSystemService(NotificationManager::class.java)
                .notify(REMINDER_NOTIFICATION_ID, notification)
        }
        return Result.success()
    }
}

fun scheduleReadingReminder(context: Context) {
    val request = PeriodicWorkRequestBuilder<ReadingReminderWorker>(1, TimeUnit.DAYS)
        .setInitialDelay(1, TimeUnit.DAYS)
        .build()
    WorkManager.getInstance(context).enqueueUniquePeriodicWork(
        REMINDER_WORK_NAME,
        ExistingPeriodicWorkPolicy.KEEP,
        request
    )
}
