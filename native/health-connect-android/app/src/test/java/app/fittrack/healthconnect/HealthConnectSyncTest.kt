package app.fittrack.healthconnect

import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Test

class HealthConnectSyncTest {

    @Test
    fun emptyInputProducesNoBatches() {
        assertEquals(0, HealthConnectSync.chunked(JSONArray()).size)
    }

    @Test
    fun batchesNeverExceedServerLimit() {
        val input = JSONArray()
        // chunked() batches JSONObject records (the shape the bridge emits); putting
        // raw ints here threw JSONException "not a JSONObject".
        repeat(951) { input.put(org.json.JSONObject().put("index", it)) }

        val batches = HealthConnectSync.chunked(input)

        assertEquals(listOf(450, 450, 51), batches.map { it.length() })
        assertEquals(951, batches.sumOf { it.length() })
    }

    @Test
    fun batchingPreservesRecordOrder() {
        val input = JSONArray()
        repeat(451) { input.put(org.json.JSONObject().put("index", it)) }

        val output = HealthConnectSync.chunked(input)
            .flatMap { batch -> (0 until batch.length()).map { batch.getJSONObject(it).getInt("index") } }

        assertEquals((0..450).toList(), output)
    }
}
