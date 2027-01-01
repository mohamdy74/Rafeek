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

    @Test
    fun delayDecreaseIsWeakeningIncreaseIsInstant() {
        assertTrue(WeakenDelayEngine.delayChangeIsWeakening(24, 0))   // «فوري» gated
        assertTrue(WeakenDelayEngine.delayChangeIsWeakening(24, 12))
        assertFalse(WeakenDelayEngine.delayChangeIsWeakening(24, 48)) // raise = instant
        assertFalse(WeakenDelayEngine.delayChangeIsWeakening(24, 24))
        assertFalse(WeakenDelayEngine.delayChangeIsWeakening(0, 24))
    }

    @Test
    fun reduceDelayRequestWaitsCurrentDelay() {
        val now = 1_700_000_000_000L
        val elapsed = 5_000_000L
        val req = WeakenDelayEngine.createPendingRequest(
            WeakenActionType.REDUCE_DELAY, "0", "تقليل المهلة",
            nowMs = now, delayHours = 24, nowElapsedMs = elapsed
        )
        assertFalse(WeakenDelayEngine.canExecute(req, now, elapsed))
        assertTrue(
            WeakenDelayEngine.canExecute(
                req, now + WeakenDelayEngine.DELAY_MS, elapsed + WeakenDelayEngine.DELAY_MS
            )
        )
    }

    @Test
    fun clockAdvanceDoesNotUnlockRequest() {
        val now = 1_700_000_000_000L
        val elapsed = 5_000_000L
        val req = WeakenDelayEngine.createPendingRequest(
            WeakenActionType.DISABLE_BLOCKER, "blocker", "إيقاف",
            nowMs = now, delayHours = 24, nowElapsedMs = elapsed
        )
        // Wall clock jumped 7 days, only 1 real hour passed: still locked.
        val jumpedWall = now + 7 * WeakenDelayEngine.DELAY_MS
        assertFalse(WeakenDelayEngine.canExecute(req, jumpedWall, elapsed + 3_600_000L))
        // Remaining reflects real elapsed time, not the jumped wall clock.
        assertEquals(
            WeakenDelayEngine.DELAY_MS - 3_600_000L,
            WeakenDelayEngine.remainingMillis(req, jumpedWall, elapsed + 3_600_000L)
        )
        // Anchored request with no elapsed supplied fails closed.
        assertFalse(WeakenDelayEngine.canExecute(req, jumpedWall))
    }

    @Test
    fun elapsedReachedUnlocksEvenIfWallClockMovedBack() {
        val now = 1_700_000_000_000L
        val elapsed = 5_000_000L
        val req = WeakenDelayEngine.createPendingRequest(
            WeakenActionType.DISABLE_BLOCKER, "blocker", "إيقاف",
            nowMs = now, delayHours = 1, nowElapsedMs = elapsed
        )
        // Both must pass: wall deadline reached AND elapsed deadline reached.
        assertTrue(WeakenDelayEngine.canExecute(req, now + 3_600_000L, elapsed + 3_600_000L))
        assertFalse(WeakenDelayEngine.canExecute(req, now + 3_600_000L, elapsed + 3_599_999L))
    }

    @Test
    fun rebootRestartsMonotonicWait() {
        val now = 1_700_000_000_000L
        val elapsedBeforeReboot = 500_000_000L
        val req = WeakenDelayEngine.createPendingRequest(
            WeakenActionType.DISABLE_BLOCKER, "blocker", "إيقاف",
            nowMs = now, delayHours = 24, nowElapsedMs = elapsedBeforeReboot
        )
        val wallAfter = now + WeakenDelayEngine.DELAY_MS
        // Rebooted: elapsed reset to 1h since boot -> full delay must pass again.
        assertFalse(WeakenDelayEngine.canExecute(req, wallAfter, 3_600_000L))
        assertTrue(WeakenDelayEngine.canExecute(req, wallAfter, WeakenDelayEngine.DELAY_MS))
    }

    @Test
    fun legacyRequestWithoutAnchorUsesWallClock() {
        val now = 1_700_000_000_000L
        val req = WeakenDelayEngine.createPendingRequest(
            WeakenActionType.DISABLE_BLOCKER, "blocker", "إيقاف", nowMs = now
        )
        assertFalse(WeakenDelayEngine.canExecute(req, now))
        assertTrue(WeakenDelayEngine.canExecute(req, now + WeakenDelayEngine.DELAY_MS))
    }

    @Test
    fun windowNarrowOrShiftWeakensWidenStrengthens() {
        // 20:00-03:00 old window
        assertTrue(WeakenDelayEngine.windowChangeIsWeakening(1200, 180, 1320, 180))  // later start
        assertTrue(WeakenDelayEngine.windowChangeIsWeakening(1200, 180, 1200, 60))   // earlier end
        assertTrue(WeakenDelayEngine.windowChangeIsWeakening(1200, 180, 1260, 240))  // shifted
        assertFalse(WeakenDelayEngine.windowChangeIsWeakening(1200, 180, 1140, 240)) // widened
        assertFalse(WeakenDelayEngine.windowChangeIsWeakening(1200, 180, 1200, 180)) // same
    }
}
