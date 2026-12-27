package guru.k56.rootpass

/**
 * The device half `D` from setup to the first unlock ([UNL-1], AR-P37), so that the system prompt does not come twice
 * within seconds, like the extension's handoff.js. Setup [hold]s the `D` it just made, never in strict mode; the unlock
 * that Open Rootpass starts [take]s it, once. It is erased when it is not used for the idle time and at a lock
 * ([CLI-3]); the system prompt then comes as always. No `R` is kept: the unlock reads it from the cache that `D` opens.
 *
 * `clock` is one that runs in sleep: a frozen process runs no timer, so [take] and [expire] check the time as well.
 */
class SetupHalf(
    private val idleMs: Long,
    private val clock: () -> Long,
    private val later: (Runnable, Long) -> Unit,
    private val cancel: (Runnable) -> Unit,
) {
    private var half: ByteArray? = null
    private var used = 0L
    private val timer = Runnable { expire() }

    /** Keep `d`, which is this object's to erase from now on. */
    @Synchronized
    fun hold(d: ByteArray) {
        drop()
        half = d
        use()
    }

    /** Count as use: the idle time starts again, unless it has already passed. */
    @Synchronized
    fun touch() {
        expire()
        if (half != null) use()
    }

    /** The half, or null when there is none (any more). The caller erases it. */
    @Synchronized
    fun take(): ByteArray? {
        expire()
        val d = half
        half = null
        cancel(timer)
        return d
    }

    /** Erase the half if the idle time has passed. */
    @Synchronized
    fun expire() {
        if (half != null && clock() - used >= idleMs) drop()
    }

    @Synchronized
    fun drop() {
        cancel(timer)
        half?.wipe()
        half = null
    }

    private fun use() {
        used = clock()
        cancel(timer)
        later(timer, idleMs)
    }
}
