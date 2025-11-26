package org.logstorm

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.runBlocking


class LogStormEngine {
    private var sourceFlow: Flow<String>? = null
    private var filterPredicates = mutableListOf<(LogEntry) -> Boolean>()
    private var alertActions = mutableListOf<(LogEntry) -> Unit>()
    private var inspectActions = mutableListOf<(LogEntry, Int) -> Unit>()
    private var finalActions = mutableListOf<(LogStormEngine) -> Unit>()
    var count = 0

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

    fun inspect(action: (LogEntry, Int) -> Unit) {
        inspectActions.add(action)
    }

    fun finally(action: (LogStormEngine) -> Unit) {
        finalActions.add(action)
    }

    suspend fun start() {
        val flow = this.sourceFlow ?: throw IllegalStateException("Source not configured")

        val combinedPredicate: (LogEntry) -> Boolean =
            if (filterPredicates.isEmpty()) ({ true })
            else ({ entry -> filterPredicates.all { it(entry) } })

        flow
            .flowOn(Dispatchers.Default)
            .buffer(2000)
            .mapNotNull { LogEntry.parse(it) }
            .onEach { entry ->
                count++
                inspectActions.forEach { action -> action(entry, count) }
            }
            .filter(combinedPredicate)
            .onEach { entry ->
                alertActions.forEach { action -> action(entry) }
            }
            .collect()

        finalActions.forEach { action -> action(this) }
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
        inspect { _, i -> if (i % 500 == 0) println("Processed $i logs") }
        inspect { log, _ -> if (log.tag == "LocationManager") println(log) }
        filter { it.level >= LogLevel.WARN }
        alertOn(LogLevel.FATAL) { log ->
            println("CRITICAL ALERT: ${log.message}")
        }
        alertOn(LogLevel.ERROR) { log ->
            println("Error detected: ${log.message}")
        }
        finally { println("FINAL LOG COUNT: $count") }

    }.start()
}