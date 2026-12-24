package com.bybakiw.ustek

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale

val tr = Locale("tr", "TR")

fun clock(m: Int) = "%02d:%02d".format(tr, m % 1440 / 60, m % 60)

fun parse(s: String): Int? {
    if (!Regex("([01]?\\d|2[0-3]):[0-5]\\d").matches(s)) return null
    return s.substringBefore(':').toInt() * 60 + s.takeLast(2).toInt()
}

data class Span(val start: Int, val end: Int) {
    val duration
        get() = Math.floorMod(end - start, 1440)

    fun overlap(a: Int, b: Int) =
        (-1..1).sumOf {
            val from = start + it * 1440
            (minOf(b, from + duration) - maxOf(a, from)).coerceAtLeast(0)
        }
}

data class Rules(
    val day: Span = Span(480, 960),
    val night: Span = Span(1050, 180),
    val saturday: Span = Span(480, 900),
    val dayBreak: Span = Span(1080, 1110),
    val nightBreak: Span = Span(300, 330),
    val specialBreak: Span = Span(720, 750),
    val eveBreak: Span = Span(720, 750),
    val eveBase: Int = 240,
) {
    fun spans() = listOf(day, night, saturday, dayBreak, nightBreak, specialBreak, eveBreak)
}

enum class Kind(val title: String) {
    NORMAL("Normal Mesai"),
    SPECIAL("Pazar / Özel Gün Mesaisi"),
    EVE("Arefe • 13:00 sonrası özel"),
}

data class Result(val normal: Int = 0, val special: Int = 0, val pause: Int = 0) {
    fun pay(salary: Double) = salary / 270 * (normal * 1.5 + special * 2) / 60
}

fun nightOn(date: LocalDate, anchor: LocalDate, firstNight: Boolean): Boolean =
    firstNight xor
        (ChronoUnit.WEEKS.between(
            anchor.with(java.time.DayOfWeek.MONDAY),
            date.with(java.time.DayOfWeek.MONDAY),
        ) % 2L != 0L)

fun calculate(work: Span, night: Boolean, kind: Kind, r: Rules = Rules()): Result {
    val a = (work.start + 29) / 30 * 30
    val b = maxOf(a, (work.start + work.duration) / 30 * 30)
    return when (kind) {
        Kind.NORMAL -> {
            val base = if (night) r.night else r.day
            val pause = (if (night) r.nightBreak else r.dayBreak).overlap(a, b)
            Result(b - a - pause - base.duration, 0, pause)
        }
        Kind.SPECIAL -> {
            val pause = r.specialBreak.overlap(a, b)
            Result(0, b - a - pause, pause)
        }
        Kind.EVE -> {
            val split = 780.coerceIn(a, b)
            val before = r.eveBreak.overlap(a, split)
            val after = r.eveBreak.overlap(split, b)
            Result(split - a - before - r.eveBase, b - split - after, before + after)
        }
    }
}

data class Holiday(val name: String, val half: Boolean = false)

private val fixed =
    mapOf(
        "01-01" to Holiday("Yılbaşı"),
        "04-23" to Holiday("Ulusal Egemenlik ve Çocuk Bayramı"),
        "05-01" to Holiday("Emek ve Dayanışma Günü"),
        "05-19" to Holiday("Atatürk’ü Anma, Gençlik ve Spor Bayramı"),
        "07-15" to Holiday("Demokrasi ve Millî Birlik Günü"),
        "08-30" to Holiday("Zafer Bayramı"),
        "10-28" to Holiday("Cumhuriyet Bayramı arifesi", true),
        "10-29" to Holiday("Cumhuriyet Bayramı"),
    )
private val festivals =
    buildMap<LocalDate, Holiday> {
        fun add(days: Int, name: String, dates: String) {
            for (raw in dates.split(" ")) {
                val date = LocalDate.parse(raw)
                put(date.minusDays(1), Holiday("$name arefesi", true))
                repeat(days) { put(date.plusDays(it.toLong()), Holiday(name)) }
            }
        }
        add(
            3,
            "Ramazan Bayramı",
            "2019-06-04 2020-05-24 2021-05-13 2022-05-02 2023-04-21 2024-04-10 2025-03-30 2026-03-20 2027-03-09 2028-02-26 2029-02-14 2030-02-04 2031-01-24 2032-01-14 2033-01-02 2033-12-23 2034-12-12 2035-12-01 2036-11-19",
        )
        add(
            4,
            "Kurban Bayramı",
            "2019-08-11 2020-07-31 2021-07-20 2022-07-09 2023-06-28 2024-06-16 2025-06-06 2026-05-27 2027-05-16 2028-05-05 2029-04-24 2030-04-13 2031-04-02 2032-03-22 2033-03-11 2034-03-01 2035-02-18 2036-02-07",
        )
    }

fun holiday(d: LocalDate): Holiday? {
    val a = fixed[d.toString().takeLast(5)]
    val b = festivals[d]
    return if (a != null && b != null) Holiday(a.name + " • " + b.name, a.half && b.half)
    else a ?: b
}
