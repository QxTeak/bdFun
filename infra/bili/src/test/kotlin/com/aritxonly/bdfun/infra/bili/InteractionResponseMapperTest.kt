package com.aritxonly.bdfun.infra.bili

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class InteractionResponseMapperTest {
    @Test fun tripleUsesServerFlagsAndMultiply() {
        val result = parseTripleResult(JSONObject("""{"like":true,"coin":true,"fav":false,"multiply":2}"""))
        assertTrue(result.like)
        assertTrue(result.coin)
        assertFalse(result.favorite)
        assertEquals(2, result.multiply)
    }

    @Test fun relationReadsAllFlags() {
        val result = parseVideoActionRelation(JSONObject("""{"like":true,"coin":2,"favorite":true,"dislike":false}"""))
        assertTrue(result.liked)
        assertTrue(result.coined)
        assertTrue(result.favorited)
        assertFalse(result.disliked)
    }

    @Test fun incompleteRelationIsRejected() {
        assertThrows(IllegalArgumentException::class.java) { parseVideoActionRelation(JSONObject("""{"like":true}""")) }
    }

    @Test fun onlyOrdinaryKeywordsAreImportedAndEmptyListIsValid() {
        val data = JSONObject("""{"rule":[{"type":0,"filter":"hello"},{"type":1,"filter":"regex"},{"type":2,"filter":"123"},{"type":0,"filter":"hello"}]}""")
        assertEquals(setOf("hello"), parseDanmakuKeywords(data))
        assertTrue(parseDanmakuKeywords(JSONObject("""{"rule":[]}""")).isEmpty())
        assertThrows(IllegalStateException::class.java) { parseDanmakuKeywords(JSONObject()) }
    }
}
