package org.logstorm

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking


data class Rate(val logsPerSecond: Int)

val Int.perSecond: Rate
    get() = Rate(this)

class LogStormEngine {
    var sourceFlow: Flow<String>? = null

    fun source(block: () -> Flow<String>) {
        this.sourceFlow = block()
    }
}

fun logStorm(block: LogStormEngine.() -> Unit): Flow<String> {
    val engine = LogStormEngine()
    engine.block()
    return engine.sourceFlow ?: throw IllegalStateException("Source not configured")
}

fun main(): Unit = runBlocking {
    val pipeline = logStorm {
        source {
            generateLogStream(rate = 1000.perSecond)
        }
    }

    pipeline
        .map { line -> LogEntry.parse(line) }
        .filter { it != null }
        .map { it!! }
        .collect { entry -> println(entry) }
}