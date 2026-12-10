package io.github.a092devs.nexfusion

import android.util.Log
import io.github.a092devs.nexfusion.compat.XposedBridge
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Logging for the patcher itself. Bundles usually log through their own extension code. */
object PatcherLog {
    private const val TAG = "NexFusion"
    private const val MAX_LOG_BYTES = 64 * 1024L

    /** Whether [info] messages are logged. Set by NexFusion for debug builds. */
    @Volatile
    var verbose = false

    @Volatile
    private var logFile: File? = null
    private val fileLock = Any()
    private val timeFormat = ThreadLocal.withInitial {
        SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US)
    }

    /** Enables persistent rolling file logging inside the target app's private NexFusion directory. */
    fun initFileLogging(file: File) {
        synchronized(fileLock) {
            runCatching {
                file.parentFile?.mkdirs()
                if (file.exists() && file.length() > MAX_LOG_BYTES) {
                    val tail = file.readText().takeLast((MAX_LOG_BYTES / 2).toInt())
                    file.writeText(tail)
                }
                logFile = file
            }
        }
    }

    private fun appendToFile(level: String, text: String, throwable: Throwable? = null) {
        val target = logFile ?: return
        synchronized(fileLock) {
            runCatching {
                val ts = timeFormat.get()?.format(Date()) ?: ""
                val sb = StringBuilder()
                sb.append(ts).append(' ').append(level).append(' ').append(text).append('\n')
                if (throwable != null) {
                    sb.append(Log.getStackTraceString(throwable))
                    if (!sb.endsWith("\n")) sb.append('\n')
                }
                target.appendText(sb.toString())
            }
        }
    }

    fun d(msg: String) {
        if (verbose) {
            Log.d(TAG, msg)
            appendToFile("D", msg)
        }
    }

    fun i(msg: String) {
        Log.i(TAG, msg)
        appendToFile("I", msg)
    }

    fun w(msg: String) {
        Log.w(TAG, msg)
        appendToFile("W", msg)
    }

    fun e(msg: String, throwable: Throwable? = null) {
        Log.e(TAG, msg, throwable)
        appendToFile("E", msg, throwable)
    }

    fun info(throwable: Throwable? = null, message: () -> String) {
        if (!verbose) return
        val text = message()
        Log.i(TAG, text, throwable)
        appendToFile("I", text, throwable)
        runCatching {
            XposedBridge.log("$TAG [INFO]: $text")
            if (throwable != null) XposedBridge.log(throwable)
        }
    }

    /**
     * Non-fatal warnings (e.g. missing hook targets or skipped fallbacks) that are always
     * emitted in release builds to both logcat and Xposed/LSPosed module logs.
     */
    fun warn(throwable: Throwable? = null, message: () -> String) {
        val text = message()
        Log.w(TAG, text, throwable)
        appendToFile("W", text, throwable)
        runCatching {
            XposedBridge.log("$TAG [WARN]: $text")
            if (throwable != null) XposedBridge.log(throwable)
        }
    }

    /**
     * State diagnostics that release builds log too: the per-bundle cache decision, the applied
     * summary and patch failures all show up in both logcat and Xposed/LSPosed module logs,
     * so a device can be audited without a debug build.
     */
    fun state(throwable: Throwable? = null, message: () -> String) {
        val text = message()
        Log.i(TAG, text, throwable)
        appendToFile("S", text, throwable)
        runCatching {
            XposedBridge.log("$TAG: $text")
            if (throwable != null) XposedBridge.log(throwable)
        }
    }

    fun error(throwable: Throwable? = null, message: () -> String) {
        val text = message()
        Log.e(TAG, text, throwable)
        appendToFile("E", text, throwable)
        runCatching {
            XposedBridge.log("$TAG [ERROR]: $text")
            if (throwable != null) XposedBridge.log(throwable)
        }
    }
}
