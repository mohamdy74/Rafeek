package com.rafeek.app

import com.rafeek.app.domain.RequestStatus
import com.rafeek.app.domain.WeakenActionType
import com.rafeek.app.domain.WeakenDelayEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeakenDelayEngineTest {

    @Test
    fun weakeningWaitsFull24HoursByDefault() {
        val now = 1_700_000_000_000L
        val req = WeakenDelayEngine.createPendingRequest(
            actionType = WeakenActionType.DISABLE_BLOCKER,
            targetValue = "blocker",
            label = "إيقاف الحظر",
            nowMs = now
        )
        assertFalse(WeakenDelayEngine.canExecute(req, now))
        assertFalse(WeakenDelayEngine.canExecute(req, now + WeakenDelayEngine.DELAY_MS - 1))
        assertTrue(WeakenDelayEngine.canExecute(req, now + WeakenDelayEngine.DELAY_MS))
    }

    @Test
    fun customDelayHoursWorkCorrectly() {
        val now = 1_700_000_000_000L
        val req6h = WeakenDelayEngine.createPendingRequest(
            actionType = WeakenActionType.DISABLE_BLOCKER,
            targetValue = "blocker",
            label = "إيقاف الحظر",
            nowMs = now,
            delayHours = 6
        )
        val sixHoursMs = 6L * 3_600_000L
        assertFalse(WeakenDelayEngine.canExecute(req6h, now + sixHoursMs - 1))
        assertTrue(WeakenDelayEngine.canExecute(req6h, now + sixHoursMs))

        val reqInstant = WeakenDelayEngine.createPendingRequest(
            actionType = WeakenActionType.DISABLE_BLOCKER,
            targetValue = "blocker",
            label = "إيقاف الحظر",
            nowMs = now,
            delayHours = 0
        )
        assertTrue(WeakenDelayEngine.canExecute(reqInstant, now))
    }

    @Test
    fun cancelledRequestCannotExecuteAfter24Hours() {
        val now = 1_700_000_000_000L
        val req = WeakenDelayEngine.createPendingRequest(
            WeakenActionType.REMOVE_BLOCKED_SITE,
            "example.com",
            "حذف موقع",
            now
        ).copy(status = RequestStatus.CANCELLED)
        assertFalse(WeakenDelayEngine.canExecute(req, now + WeakenDelayEngine.DELAY_MS + 10_000))
    }

    @Test
    fun strengtheningActionsIdentifiedImmediately() {
        assertTrue(WeakenDelayEngine.isStrengtheningAction("ADD_BLOCK_SITE"))
        assertTrue(WeakenDelayEngine.isStrengtheningAction("ENABLE_PROTECTION"))
        assertFalse(WeakenDelayEngine.isStrengtheningAction("DISABLE_BLOCKER"))
    }

    @Test
    fun requestsForInventoryDayFiltersCorrectly() {
        val r1 = WeakenDelayEngine.createPendingRequest(WeakenActionType.DISABLE_BLOCKER, "b", "1", 1000L)
        val r2 = WeakenDelayEngine.createPendingRequest(WeakenActionType.DISABLE_BLOCKER, "b", "2", 5000L)
        val res = WeakenDelayEngine.requestsForInventoryDay(listOf(r1, r2), 0L, 2000L)
        assertEquals(1, res.size)
        assertEquals("1", res.first().label)
    }
}
