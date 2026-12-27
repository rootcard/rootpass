package guru.k56.rootpass

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** The device half between setup and the first unlock ([UNL-1], AR-P37). */
class SetupHalfTest {
    private val idle = 1_000L
    private var time = 5_000L
    private var timer: Pair<Runnable, Long>? = null
    private val holder = SetupHalf(idle, { time }, { r, ms -> timer = r to time + ms }, { timer = null })
    private val zero = ByteArray(32)

    private fun half() = ByteArray(32) { 7 }

    @Test
    fun isTakenOnce() {
        val d = half()
        holder.hold(d)
        assertArrayEquals(half(), holder.take())
        assertNull(holder.take())
        assertNull("no timer is left", timer)
    }

    @Test
    fun isErasedByTheTimerAfterTheIdleTime() {
        val d = half()
        holder.hold(d)
        val (run, at) = timer!!
        assertEquals(time + idle, at)
        time = at
        run.run()
        assertArrayEquals(zero, d)
        assertNull(holder.take())
    }

    @Test
    fun isNotGivenOutAfterTheIdleTimeWhenTheTimerDidNotRun() {
        val d = half()
        holder.hold(d)
        time += idle
        assertNull(holder.take())
        assertArrayEquals(zero, d)
    }

    @Test
    fun useStartsTheIdleTimeAgainButDoesNotBringItBack() {
        val d = half()
        holder.hold(d)
        time += idle - 1
        holder.touch()
        time += idle - 1
        holder.expire()
        assertArrayEquals(half(), d)
        time += 1
        holder.touch()
        assertArrayEquals(zero, d)
        assertNull(holder.take())
    }

    @Test
    fun aLockErasesIt() {
        val d = half()
        holder.hold(d)
        holder.drop()
        assertArrayEquals(zero, d)
        assertNull(holder.take())
        assertNull(timer)
    }

    @Test
    fun aNewSetupErasesTheHalfOfTheLast() {
        val d = half()
        holder.hold(d)
        holder.hold(half())
        assertArrayEquals(zero, d)
        assertNotNull(holder.take())
    }
}
