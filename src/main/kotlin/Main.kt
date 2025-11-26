package org.logstorm

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.runBlocking


class LogStormEngine {
    private var sourceFlow: Flow<String>? = null
    private var filterPredicates = mutableListOf<(LogEntry) -> Boolean>()
    private var alertActions = mutableListOf<(LogEntry) -> Unit>()

    fun source(block: () -> Flow<String>) {
        this.sourceFlow = block()
    }

    fun filter(predicate: (LogEntry) -> Boolean) {
        filterPredicates.add(predicate)
    }

    fun alertOn(level: LogLevel, action: (LogEntry) -> Unit) {
        alertActions.add { entry ->
            if (entry.level == level) action(entry)
        }
    }

    suspend fun start() {
        val flow = this.sourceFlow ?: throw IllegalStateException("Source not configured")

        val combinedPredicate: (LogEntry) -> Boolean =
            if (filterPredicates.isEmpty()) ({ true })                      // no filters => pass-through
            else ({ entry -> filterPredicates.all { it(entry) } })

        flow
            .mapNotNull { LogEntry.parse(it) }
            .filter(combinedPredicate)
            .onEach { entry -> alertActions.forEach { action -> action(entry) } }
            .collect()
    }
}

fun logStorm(block: LogStormEngine.() -> Unit): LogStormEngine {
    val engine = LogStormEngine()
    engine.block()
    return engine
}

fun main(): Unit = runBlocking {
    logStorm {
        source {
            generateLogStream(rate = 1_000.perSecond, duration = 10_000.ms)
        }

        filter { it.level >= LogLevel.WARN }

        alertOn(LogLevel.FATAL) { log ->
            println("CRITICAL ALERT: ${log.message}")
        }

        alertOn(LogLevel.ERROR) { log ->
            println("Error detected: ${log.message}")
        }

    }.start()
}