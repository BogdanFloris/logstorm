@file:OptIn(ExperimentalTime::class)

package org.logstorm

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format
import kotlinx.datetime.format.char
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

enum class LogLevel(val code: String) {
    VERBOSE("V"),
    DEBUG("D"),
    INFO("I"),
    WARN("W"),
    ERROR("E"),
    FATAL("F");

    override fun toString(): String = code

    companion object {
        fun fromCode(code: String) = entries
            .firstOrNull { it.code[0].equals(code[0], ignoreCase = true) }
    }
}

val logRegex =
    """^(\d{4}-\d{1,2}-\d{1,2}\s\d{1,2}:\d{2}:\d{2}\.\d{3})\s+(\d+)\s+(\d+)\s+([A-Za-z])\s+(.+?)\s*:\s+(.*)$"""
        .toRegex()
val dateTimeFormat = LocalDateTime.Format {
    year()
    char('-')
    monthNumber()
    char('-')
    day()
    char(' ')
    hour()
    char(':')
    minute()
    char(':')
    second()
    char('.')
    secondFraction(3)
}

data class LogEntry(
    val timestamp: Long, val pid: Int, val tid: Int, val level: LogLevel, val tag: String, val message: String
) {

    override fun toString(): String {
        val dateTime = Instant.fromEpochMilliseconds(timestamp).toLocalDateTime(TimeZone.UTC)
        return "${dateTime.format(dateTimeFormat)}${pid.toString().padStart(6, ' ')}${
            tid.toString().padStart(6)
        } $level ${tag.padEnd(20)} : $message"
    }

    companion object {
        fun parse(text: String): LogEntry? {
            val matchResult = logRegex.find(text) ?: return null
            val (dateTime, pid, tid, l, tag, msg) = matchResult.destructured
            val epochMs = dateTimeFormat.parse(dateTime).toInstant(TimeZone.UTC).toEpochMilliseconds()
            val level = LogLevel.fromCode(l) ?: return null

            return LogEntry(
                epochMs,
                pid.toInt(),
                tid.toInt(),
                level,
                tag,
                msg
            )
        }
    }
}