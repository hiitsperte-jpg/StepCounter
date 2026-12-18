package com.stepcounter.app

import android.content.Context
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CrashLog {
    private const val MAX_CHARS = 200_000

    fun install(context: Context) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, e ->
            try {
                val dir = context.getExternalFilesDir(null)
                if (dir != null) {
                    val f = File(dir, "crash_log.txt")
                    val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.UK).format(Date())
                    val entry = "\n==== crash " + stamp + " thread=" + thread.name + " ====\n" +
                        Log.getStackTraceString(e)
                    val existing = if (f.exists()) f.readText() else ""
                    f.writeText((existing + entry).takeLast(MAX_CHARS))
                }
            } catch (ignored: Exception) {
            }
            previous?.uncaughtException(thread, e)
        }
    }

    fun read(context: Context): String = try {
        val f = File(context.getExternalFilesDir(null), "crash_log.txt")
        if (f.exists() && f.length() > 0L) f.readText().takeLast(4000) else ""
    } catch (e: Exception) {
        ""
    }
}
