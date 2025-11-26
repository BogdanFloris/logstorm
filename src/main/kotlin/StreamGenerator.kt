@file:OptIn(ExperimentalTime::class)

package org.logstorm

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format
import kotlinx.datetime.toLocalDateTime
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

data class Rate(val logsPerSecond: Int)
data class Duration(val ms: Int)

val Int.perSecond: Rate
    get() = Rate(this)
val Int.ms: Duration
    get() = Duration(this)

fun now(): String = Clock.System.now().toLocalDateTime(TimeZone.UTC).format(dateTimeFormat)

fun generateLogStream(rate: Rate, duration: Duration): Flow<String> = flow {
    val frameRateMs = 50L
    val batchSize = (rate.logsPerSecond * frameRateMs / 1000).toInt().coerceAtLeast(1)
    val startTime = System.currentTimeMillis()

    while (true) {
        val frameStart = System.currentTimeMillis()
        if (frameStart - startTime > duration.ms) break

        repeat(batchSize) {
            val logLine = when (Random.nextInt(1, 101)) {
                in 1..80 -> generateNoise(1000)
                in 81..90 -> generateJank()
                in 91..96 -> generateBatteryEvent()
                in 97..98 -> generateError(1000)
                else -> {
                    emitCrashLoop()
                    return@repeat
                }
            }
            if (logLine.isNotEmpty()) emit(logLine)
        }

        val workTime = System.currentTimeMillis() - frameStart
        val delayTime = frameRateMs - workTime
        if (delayTime > 0) {
            delay(delayTime)
        }
    }
}

fun formatLog(level: String, tag: String, msg: String, pid: Int = Random.nextInt(1000, 9999)): String {
    val tid = pid + Random.nextInt(1, 20)
    return "${now()} $pid $tid $level %-15s : $msg".format(tag)
}

val tags = listOf("WifiService", "AudioFlinger", "PackageManager", "LocationManager")

fun generateNoise(basePid: Int): String {
    val msgs = listOf("scan complete", "buffer underrun", "package installed", "location update received")
    return formatLog("I", tags.random(), msgs.random(), pid = basePid + Random.nextInt(0, 500))
}

fun generateError(basePid: Int): String {
    val msgs = listOf("failed to connect", "unsufficient memory", "package failed to install", "failed to get location")
    return formatLog("E", tags.random(), msgs.random(), pid = basePid + Random.nextInt(0, 500))
}

fun generateJank(): String {
    val droppedFrames = Random.nextInt(30, 120)
    return formatLog(
        "W",
        "Choreographer",
        "Skipped $droppedFrames frames! The application may be doing too much work on its main thread."
    )
}

fun generateBatteryEvent(): String {
    return formatLog("D", "PowerManagerService", "acquireWakeLock flags=0x1 tag=\"KeepAlive\"")
}

suspend fun FlowCollector<String>.emitCrashLoop() {
    val crashingPid = Random.nextInt(5000, 9000)
    val packageName = "com.google.android.maps"

    repeat(5) {
        val log = formatLog(
            "F",
            "AndroidRuntime",
            "FATAL EXCEPTION: main Process: $packageName, PID: $crashingPid",
            pid = crashingPid
        )
        emit(log)
        delay(10)
    }
    emit(formatLog("I", "ActivityManager", "Process $packageName (pid $crashingPid) has died", pid = 1000))
}