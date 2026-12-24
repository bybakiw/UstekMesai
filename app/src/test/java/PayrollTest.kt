package com.bybakiw.ustek

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class PayrollTest {
    private fun work(
        a: String,
        b: String,
        night: Boolean = false,
        kind: Kind = Kind.NORMAL,
        r: Rules = Rules(),
    ) = calculate(Span(parse(a)!!, parse(b)!!), night, kind, r)

    @Test fun earlyStart() = assertEquals(210, work("06:00", "17:30").normal)

    @Test fun saturday() = assertEquals(-60, work("08:00", "15:00").normal)

    @Test fun lateFinish() = assertEquals(Result(210, 0, 30), work("08:00", "20:00"))

    @Test fun longDay() = assertEquals(330, work("06:00", "20:00").normal)

    @Test fun midnight() = assertEquals(Result(), work("17:30", "03:00", true))

    @Test fun nightMeal() = assertEquals(Result(150, 0, 30), work("17:30", "06:00", true))

    @Test
    fun sunday() = assertEquals(Result(0, 660, 30), work("06:00", "17:30", kind = Kind.SPECIAL))

    @Test fun inwardRounding() = assertEquals(180, work("06:05", "17:42").normal)

    @Test fun noOverlap() = assertEquals(0, work("08:00", "18:29").pause)

    @Test
    fun partialOverlap() =
        assertEquals(15, work("08:00", "18:30", r = Rules(dayBreak = Span(1095, 1125))).pause)

    @Test
    fun mealAcrossMidnight() =
        assertEquals(
            -30,
            work("17:30", "03:00", true, r = Rules(nightBreak = Span(1425, 15))).normal,
        )

    @Test fun shortSpan() = assertEquals(Result(), work("23:55", "00:07", kind = Kind.SPECIAL))

    @Test
    fun nextDayRounding() = assertEquals(60, work("23:45", "01:10", kind = Kind.SPECIAL).special)

    @Test fun eve() = assertEquals(Result(30, 180, 30), work("08:00", "16:00", kind = Kind.EVE))

    @Test
    fun eveSplitMeal() =
        assertEquals(
            Result(0, 165, 30),
            work(
                "08:00",
                "16:00",
                kind = Kind.EVE,
                r = Rules(eveBase = 285, eveBreak = Span(765, 795)),
            ),
        )

    @Test
    fun eveAfternoon() = assertEquals(Result(-240, 120), work("13:00", "15:00", kind = Kind.EVE))

    @Test fun eveMorning() = assertEquals(Result(-60), work("08:00", "11:00", kind = Kind.EVE))

    @Test
    fun adjustedBase() =
        assertEquals(60, work("08:00", "16:00", r = Rules(day = Span(480, 900))).normal)

    @Test fun salary() = assertEquals(250.0, Result(-60, 120).pay(27000.0), 0.001)

    @Test
    fun rotation() {
        val wed = LocalDate.parse("2025-12-31")
        assertFalse(nightOn(wed.plusDays(4), wed, false))
        assertTrue(nightOn(wed.plusDays(5), wed, false))
        assertTrue(nightOn(wed.minusDays(3), wed, false))
        assertTrue(nightOn(wed.plusWeeks(2), wed, true))
    }

    @Test
    fun holidays() {
        assertTrue(holiday(LocalDate.parse("2026-03-19"))!!.half)
        assertFalse(holiday(LocalDate.parse("2026-03-20"))!!.half)
        assertNotNull(holiday(LocalDate.parse("2026-05-30")))
        assertNull(holiday(LocalDate.parse("2026-05-31")))
        assertTrue(holiday(LocalDate.parse("2026-10-28"))!!.half)
    }

    @Test
    fun validation() {
        assertNull(parse("24:00"))
        assertNull(parse("02:60"))
        for (m in 0..1439) assertEquals(m, parse(clock(m)))
    }

    @Test
    fun settingsRoundtrip() {
        val r = Rules(eveBase = 210, night = Span(1200, 240))
        assertEquals(r, Profile(schedule = encode(r)).rules())
    }

    @Test
    fun monthlyDeficitDeductedOnce() {
        val entries =
            listOf(
                Entry("2026-03-06", 360, 960, false, Kind.NORMAL, 120, 0, 0),
                Entry("2026-03-07", 480, 900, false, Kind.NORMAL, -60, 0, 0),
                Entry("2026-03-08", 480, 540, false, Kind.SPECIAL, 0, 60, 0),
            )
        val dashboard =
            Dashboard(
                Profile(salary = 27000.0),
                java.time.YearMonth.of(2026, 3),
                entries.associateBy { it.date },
                emptyMap(),
            )
        assertEquals(60, dashboard.normal)
        assertEquals(60, dashboard.missing)
        assertEquals(60, dashboard.special)
        assertEquals(350.0, dashboard.pay, 0.001)
    }

    @Test
    fun overridesReplaceAndRemoveHolidays() {
        val d = LocalDate.parse("2026-10-29")
        val edit = DayEdit(d.toString(), "Özel tatil", true)
        val dashboard =
            Dashboard(null, java.time.YearMonth.from(d), emptyMap(), mapOf(edit.date to edit))
        assertEquals(Holiday("Özel tatil", true), dashboard.holidayAt(d))
        val cleared = dashboard.copy(edits = mapOf(edit.date to edit.copy(name = "")))
        assertNull(cleared.holidayAt(d))
    }
}
