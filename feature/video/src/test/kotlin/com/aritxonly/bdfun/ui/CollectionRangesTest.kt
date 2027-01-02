package com.aritxonly.bdfun.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class CollectionRangesTest {
    @Test fun rangesOnlyAppearAboveFiftyEpisodes() {
        assertEquals(emptyList<IntRange>(), collectionRanges(0))
        assertEquals(emptyList<IntRange>(), collectionRanges(50))
        assertEquals(listOf(0..49, 50..50), collectionRanges(51))
        assertEquals(listOf(0..49, 50..99), collectionRanges(100))
        assertEquals(listOf(0..49, 50..99, 100..100), collectionRanges(101))
    }
}
