package com.megaman.maverick.game

import java.io.File
import java.lang.management.ManagementFactory
import java.util.concurrent.TimeUnit
import kotlin.reflect.KClass

private const val RESULT_PREFIX = "allocated bytes: "
private const val TIMEOUT_SECONDS = 60L

/**
 * Runs [frames] once to warm up and once more to measure, and returns the bytes that the second run allocated.
 *
 * The measurement has a JVM of its own. In the JVM of the other specs, a MockK mock of any enum instruments
 * `java.lang.Enum` until the JVM ends, and from then on each `ordinal` call allocates, unless the JIT happens to remove
 * it. The JVM only interprets, so that the JIT cannot hide a real allocation either.
 *
 * @param frames a class with a constructor that has no parameters
 */
fun allocatedBytes(frames: KClass<out Runnable>): Long {
    val output = File.createTempFile("allocation", ".txt")
    try {
        val builder = ProcessBuilder(
            File(System.getProperty("java.home"), "bin/java").path,
            "-Xint",
            "-Xmx128m",
            AllocationProbe::class.java.name,
            frames.java.name
        )
        builder.environment()["CLASSPATH"] = System.getProperty("java.class.path")
        val process = builder.redirectErrorStream(true).redirectOutput(output).start()
        val ended = process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        if (!ended) process.destroyForcibly().waitFor()
        val text = output.readText()
        check(ended && process.exitValue() == 0) { "The allocation JVM failed (ended=$ended): $text" }
        return text.lines().first { it.startsWith(RESULT_PREFIX) }.removePrefix(RESULT_PREFIX).toLong()
    } finally {
        output.delete()
    }
}

object AllocationProbe {

    @JvmStatic
    fun main(args: Array<String>) {
        val frames = Class.forName(args[0]).getDeclaredConstructor().newInstance() as Runnable
        val threads = ManagementFactory.getThreadMXBean() as com.sun.management.ThreadMXBean
        val threadId = Thread.currentThread().id
        threads.getThreadAllocatedBytes(threadId)
        frames.run()
        val before = threads.getThreadAllocatedBytes(threadId)
        frames.run()
        val bytes = threads.getThreadAllocatedBytes(threadId) - before
        println("$RESULT_PREFIX$bytes")
    }
}
