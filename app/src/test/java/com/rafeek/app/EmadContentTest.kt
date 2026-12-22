package com.rafeek.app

import com.rafeek.app.core.content.StaticArabicContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EmadContentTest {
    @Test
    fun emadCoreCapsulesExist() {
        val ids = StaticArabicContent.CAPSULES.map { it.id }.toSet()
        listOf(
            "cap_sick_not_corrupt", "cap_willpower", "cap_surrender", "cap_pen_phone",
            "cap_resentment", "cap_fantasy", "cap_perfectionism", "cap_futility",
            "cap_pain_lies", "cap_slip_not_end"
        ).forEach { assertTrue("missing $it", it in ids) }
        assertEquals(StaticArabicContent.CAPSULES.size, ids.size)
    }

    @Test
    fun haltCheckIncludesHunger() {
        assertTrue("جوع" in StaticArabicContent.HALT_CHECK)
        assertTrue(StaticArabicContent.EMOTION_WHEEL.any { it.name == "جوع" })
        assertEquals(6, StaticArabicContent.LOSS_DOMAINS.size)
        assertTrue(StaticArabicContent.ROTATING_REMINDERS.isNotEmpty())
    }

    @Test
    fun deepAxesCoverStepFourAndAmends() {
        val keys = StaticArabicContent.DEEP_AXES.map { it.key }.toSet()
        listOf("resentments", "sexual_relationships", "amends", "step_five").forEach {
            assertTrue("missing axis $it", it in keys)
        }
    }
}
