package org.logstorm

import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking

fun main(): Unit = runBlocking {
    println("Starting LogStorm System...")

    generateLogStream()
        .map { line -> LogEntry.parse(line) }
        .filter { it != null }
        .map { it!! }
        .collect { entry -> println(entry) }
}