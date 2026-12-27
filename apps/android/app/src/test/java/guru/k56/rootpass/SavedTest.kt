package guru.k56.rootpass

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException

/** [CLI-8], #205: a save that this phone's storage refuses locks, and nothing of it is kept. */
class SavedTest {
    /** Storage that keeps a batch whole or not at all, as [Db] does, and refuses every batch while `full`. */
    private class FullKv : Kv {
        var full = false
        private val t = mutableMapOf<String, MutableMap<String, String>>()
        override fun get(table: String, key: String) = t[table]?.get(key)
        override fun put(table: String, key: String, value: String) {
            t.getOrPut(table) { mutableMapOf() }[key] = value
        }
        override fun del(table: String, key: String) {
            t[table]?.remove(key)
        }
        override fun all(table: String): Map<String, String> = t[table]?.toMap() ?: emptyMap()
        override fun batch(ops: List<Kv.Op>) {
            if (full) throw IOException("No space left on device")
            super.batch(ops)
        }
    }

    @Test
    fun aRefusedSaveLocksAndKeepsNothing() {
        val db = FullKv()
        val sync = Sync(db)
        var locks = 0
        saved({ locks++ }) { sync.saveChange("S", "head-1", mapOf("a" to "record-a")) }
        assertEquals(0, locks)

        db.full = true
        val failure = try {
            saved({ locks++ }) { sync.saveChange("S", "head-2", mapOf("b" to "record-b")) }
            fail("a refused save must throw")
            null
        } catch (e: Unsaved) {
            e
        }
        assertEquals(1, locks)
        assertEquals(UNSAVED, failure?.message)
        assertEquals("No space left on device", failure?.cause?.message)
        // What was saved before is what the next unlock opens: the old head, and no record of the refused change.
        assertEquals("head-1", db.get("heads", "S"))
        assertEquals("record-a", db.get("records", "S/a"))
        assertNull(db.get("records", "S/b"))
        assertEquals("""{"a":true}""", db.get("meta", "dirty:S"))
    }

    @Test
    fun aSaveThatWorksReturnsItsValue() {
        val value = Any()
        assertSame(value, saved({ fail("no lock") }) { value })
    }
}
