package com.iching.ai.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class YearlySavingTest {
    private fun plan(kind: ProductKind, micros: Long?) = StoreProduct("p", "p", kind, "", "", null, null, priceMicros = micros)

    @Test
    fun yearlyAgainstTwelveMonths() {
        // ฿79 a month is ฿948 a year; ฿390 saves 58.8%, said as 58.
        assertEquals(58, yearlySavingPercent(plan(ProductKind.MONTHLY, 79_000_000), plan(ProductKind.YEARLY, 390_000_000)))
        assertEquals(50, yearlySavingPercent(plan(ProductKind.MONTHLY, 100_000_000), plan(ProductKind.YEARLY, 600_000_000)))
    }

    @Test
    fun unknownOrTinySavingSaysNothing() {
        assertNull(yearlySavingPercent(plan(ProductKind.MONTHLY, null), plan(ProductKind.YEARLY, 390_000_000)))
        assertNull(yearlySavingPercent(null, plan(ProductKind.YEARLY, 390_000_000)))
        assertNull(yearlySavingPercent(plan(ProductKind.MONTHLY, 100_000_000), plan(ProductKind.YEARLY, 1_180_000_000)))
        assertNull(yearlySavingPercent(plan(ProductKind.MONTHLY, 100_000_000), plan(ProductKind.YEARLY, 1_300_000_000)))
    }
}
