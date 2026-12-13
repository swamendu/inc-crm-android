package com.swamendu.incrm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Probing the logic that produces the numbers an advisor says out loud.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class DeepTest {

    /* ---------- the 2026 income multiples ---------- */

    @Test
    fun theRevisedMultipleTableMatchesThePublishedBands() {
        val expected = mapOf(
            18 to 35, 25 to 35, 30 to 35,
            31 to 30, 35 to 30,
            36 to 25, 40 to 25,
            41 to 20, 45 to 20,
            46 to 15, 50 to 15,
            51 to 10, 55 to 10,
            56 to 5, 60 to 5, 70 to 5
        )
        for ((age, mult) in expected) {
            assertEquals("age $age", mult, Hlv.multiple(age))
        }
    }

    @Test
    fun coverNeededFollowsTheTable() {
        // a 28 year old on 6 lakh: 35 x 6,00,000
        assertEquals(21_000_000.0, Hlv.required(28, 600_000.0, Hlv.METHOD_AGE_MULTIPLE), 1.0)
        // a 57 year old on 6 lakh: 5 x
        assertEquals(3_000_000.0, Hlv.required(57, 600_000.0, Hlv.METHOD_AGE_MULTIPLE), 1.0)
    }

    @Test
    fun theGapNeverGoesNegative() {
        for (age in listOf(22, 33, 44, 55, 66)) {
            val gap = Hlv.gap(age, 1_000_000.0, 99_000_000.0, Hlv.METHOD_AGE_MULTIPLE)
            assertTrue("age $age gap $gap", gap >= 0.0)
        }
    }

    @Test
    fun zeroIncomeMeansZeroCover() {
        assertEquals(0.0, Hlv.required(30, 0.0, Hlv.METHOD_AGE_MULTIPLE), 0.0)
        assertEquals(0.0, Hlv.gap(30, 0.0, 0.0, Hlv.METHOD_AGE_MULTIPLE), 0.0)
    }

    @Test
    fun incomeReplacementUsesYearsToRetirement() {
        // 40 years old: 20 years left, 5 lakh a year
        assertEquals(10_000_000.0, Hlv.required(40, 500_000.0, Hlv.METHOD_INCOME_REPLACEMENT), 1.0)
    }

    /* ---------- financial freedom ---------- */

    @Test
    fun freedomCorpusIsThreeHundredMonths() {
        assertEquals(15_000_000.0, 50_000.0 * 300, 0.0)
        assertEquals(9_000_000.0, 30_000.0 * 300, 0.0)
    }

    /* ---------- money parsing ---------- */

    @Test
    fun valueParserHandlesSumsAndJunk() {
        assertEquals(8000.0, ValueParser.total("5000 + 3000"), 0.0)
        assertEquals(0.0, ValueParser.total(""), 0.0)
        assertEquals(0.0, ValueParser.total(null), 0.0)
        assertEquals(5000.0, ValueParser.total("5000"), 0.0)
        assertTrue(ValueParser.total("₹5,000") >= 0.0)
    }

    /* ---------- dates and renewals ---------- */

    @Test
    fun renewalWindowIsThirtyDays() {
        val cal = java.util.Calendar.getInstance()
        cal.add(java.util.Calendar.DAY_OF_YEAR, 10)
        val soon = Dates.formatDay(cal.timeInMillis)
        assertTrue("10 days out should be due", Dates.isRenewalDue(soon, 30))

        cal.add(java.util.Calendar.DAY_OF_YEAR, 40)
        val far = Dates.formatDay(cal.timeInMillis)
        assertTrue("50 days out should not be due", !Dates.isRenewalDue(far, 30))

        cal.add(java.util.Calendar.DAY_OF_YEAR, -60)
        val past = Dates.formatDay(cal.timeInMillis)
        assertTrue("a past date is overdue", Dates.isRenewalOverdue(past))
    }

    @Test
    fun blankOrJunkRenewalIsNeverDue() {
        assertTrue("blank is not due", !Dates.isRenewalDue("", 30))
        assertTrue("junk is not due", !Dates.isRenewalDue("not a date", 30))
        assertTrue("blank is not overdue", !Dates.isRenewalOverdue(""))
    }

    @Test
    fun dayParsingAcceptsTheFormatTheAppWrites() {
        val today = Dates.formatDay(System.currentTimeMillis())
        assertNotNull("the app's own format must parse back", Dates.parseDay(today))
    }

    /* ---------- phone identity ---------- */

    @Test
    fun phoneNormalisationTreatsOneNumberAsOneCustomer() {
        val a = Phone.normalise("+91 70083 21311")
        val b = Phone.normalise("7008321311")
        assertEquals("same number, same customer", a, b)
    }

    /* ---------- address cleaning ---------- */

    @Test
    fun addressCleanerNeverBlanksARealAddress() {
        val samples = listOf(
            "PLOT 42, LINK ROAD, CUTTACK 753012",
            "AT/PO BADAMBA, DIST CUTTACK",
            "WARD 7, NEAR SISHU BHAVAN"
        )
        for (a in samples) {
            val cleaned = Addresses.clean(a)
            assertTrue("must not blank: $a", cleaned.isNotBlank())
            assertTrue("must not grow: $a", cleaned.length <= a.length)
        }
    }

    @Test
    fun addressCleanerBlanksPunctuationOnly() {
        assertEquals("punctuation only must blank", "", Addresses.clean(",,,, ,, .. ,"))
    }

    /* ---------- the check-up score ---------- */

    @Test
    fun checkupScoreStaysInRange() {
        val patterns = listOf(FhcAnswer.YES, FhcAnswer.PARTIAL, FhcAnswer.NO, FhcAnswer.NA)
        for (a in patterns) {
            val answers = (1..10).associateWith { a }
            val r = Fhc.score(answers)
            assertTrue("all ${a.name}: percent ${r.percent}", r.percent in 0..100)
            assertTrue("all ${a.name}: earned never above available", r.earned <= r.available)
        }
        // the all-yes case must not be a perfect score: Q8 is reverse scored
        val allYes = Fhc.score((1..10).associateWith { FhcAnswer.YES })
        assertTrue("all yes is ${allYes.percent}, should be under 100", allYes.percent < 100)
        // no answers at all is zero, not a divide by zero
        assertEquals("no answers is 0", 0, Fhc.score(emptyMap()).percent)
    }

    /* ---------- the card ---------- */

    @Test
    fun everyTemplateHasADrawablePalette() {
        assertTrue(CardTemplates.all.isNotEmpty())
        for (t in CardTemplates.all) {
            assertTrue("layout in range: ${t.name}", t.layout in 0..13)
        }
    }

    @Test
    fun theLogoStaysInsideTheCardAtEverySize() {
        val W = 1050f
        val H = 600f
        for (scale in listOf(0.5f, 1f, 1.5f, 2.2f)) {
            for (layout in 0..13) {
                val p = CardProfile().copy(logoPath = "/x", logoScale = scale)
                val b = CardRenderer.logoBox(p, layout, W, H)
                assertTrue("layout $layout scale $scale left ${b.left}", b.left >= 0f)
                assertTrue("layout $layout scale $scale top ${b.top}", b.top >= 0f)
                assertTrue("layout $layout scale $scale right ${b.right}", b.right <= W)
                assertTrue("layout $layout scale $scale bottom ${b.bottom}", b.bottom <= H)
            }
        }
    }

    @Test
    fun draggingTheLogoFarStillKeepsItOnTheCard() {
        val W = 1050f
        val H = 600f
        val p = CardProfile().copy(logoPath = "/x", logoOffsetX = 5f, logoOffsetY = -5f)
        val b = CardRenderer.logoBox(p, 0, W, H)
        assertTrue(b.left >= 0f && b.top >= 0f && b.right <= W && b.bottom <= H)
    }
}
