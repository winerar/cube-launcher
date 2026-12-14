package io.github.winerar.cube.data.today

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

class AgendaTest {
	private val ba = ZoneId.of("America/Argentina/Buenos_Aires") // UTC-3

	private fun at(y: Int, m: Int, d: Int, h: Int, min: Int = 0) =
		LocalDateTime.of(y, m, d, h, min).atZone(ba).toInstant().toEpochMilli()

	private fun utcMidnight(y: Int, m: Int, d: Int) =
		LocalDate.of(y, m, d).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

	@Test
	fun allDayEventsKeepTheirDate() {
		// stored at UTC midnight: read in Buenos Aires time it would fall on the day before
		val holiday = Event("feriado", utcMidnight(2026, 12, 25), utcMidnight(2026, 12, 26), allDay = true)
		assertEquals(LocalDate.of(2026, 12, 25), dayOf(holiday, ba))
	}

	@Test
	fun lateEventsStayOnTheirLocalDay() {
		// 23:30 in Buenos Aires is already the next day in UTC
		val late = Event("cena", at(2026, 12, 14, 23, 30), at(2026, 12, 15, 1), allDay = false)
		assertEquals(LocalDate.of(2026, 12, 14), dayOf(late, ba))
	}

	@Test
	fun groupsByDayAllDayFirst() {
		val events = listOf(
			Event("b", at(2026, 12, 15, 10), at(2026, 12, 15, 11), false),
			Event("a", at(2026, 12, 14, 9), at(2026, 12, 14, 10), false),
			Event("c", utcMidnight(2026, 12, 15), utcMidnight(2026, 12, 16), true),
			Event("d", at(2026, 12, 15, 8), at(2026, 12, 15, 9), false),
		)
		val days = byDay(events, ba)
		assertEquals(listOf(LocalDate.of(2026, 12, 14), LocalDate.of(2026, 12, 15)), days.map { it.first })
		assertEquals(listOf("c", "d", "b"), days[1].second.map { it.title })
	}
}
