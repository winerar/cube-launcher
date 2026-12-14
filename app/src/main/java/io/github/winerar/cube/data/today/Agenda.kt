package io.github.winerar.cube.data.today

import android.content.ContentUris
import android.content.Context
import android.provider.CalendarContract.Attendees
import android.provider.CalendarContract.Instances
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/** One occurrence of a calendar event. Times in epoch ms; all-day ones are UTC midnights. */
data class Event(val title: String, val begin: Long, val end: Long, val allDay: Boolean)

/** The day an event falls on, here: all-day events are stored at UTC midnight, the rest are instants. */
fun dayOf(e: Event, zone: ZoneId): LocalDate =
	Instant.ofEpochMilli(e.begin).atZone(if (e.allDay) ZoneOffset.UTC else zone).toLocalDate()

/** Events by day, days in order, all-day first within a day, then by start. */
fun byDay(events: List<Event>, zone: ZoneId): List<Pair<LocalDate, List<Event>>> =
	events.groupBy { dayOf(it, zone) }
		.toSortedMap()
		.map { (day, list) -> day to list.sortedWith(compareBy({ !it.allDay }, { it.begin })) }

/**
 * The next [days] days of every visible calendar; cancelled events and declined invitations left out.
 * Needs READ_CALENDAR; runs on the IO dispatcher.
 */
suspend fun readAgenda(context: Context, from: LocalDate, days: Long, zone: ZoneId): List<Event> =
	withContext(Dispatchers.IO) {
		val start = from.atStartOfDay(zone).toInstant().toEpochMilli()
		val end = from.plusDays(days).atStartOfDay(zone).toInstant().toEpochMilli()
		val uri = Instances.CONTENT_URI.buildUpon().also {
			ContentUris.appendId(it, start)
			ContentUris.appendId(it, end)
		}.build()
		val columns = arrayOf(Instances.TITLE, Instances.BEGIN, Instances.END, Instances.ALL_DAY)
		val where = "${Instances.VISIBLE} = 1" +
			" AND ${Instances.STATUS} != ${Instances.STATUS_CANCELED}" +
			" AND ${Instances.SELF_ATTENDEE_STATUS} != ${Attendees.ATTENDEE_STATUS_DECLINED}"
		val out = mutableListOf<Event>()
		context.contentResolver.query(uri, columns, where, null, "${Instances.BEGIN} ASC")?.use { c ->
			while (c.moveToNext()) {
				out += Event(c.getString(0).orEmpty(), c.getLong(1), c.getLong(2), c.getInt(3) == 1)
			}
		}
		// all-day events starting before today (UTC midnight) can still come back; drop them
		out.filter { !dayOf(it, zone).isBefore(from) }
	}
