package com.example.bells

import java.time.DayOfWeek
import java.time.LocalTime

data class Lesson(val number: Int, val name: String, val start: LocalTime, val end: LocalTime)

private fun l(n: Int, name: String, start: String, end: String) =
    Lesson(n, name, LocalTime.parse(start), LocalTime.parse(end))

// ============ WEEKLY SCHEDULE (time format strictly HH:MM) ============
val WEEK: Map<DayOfWeek, List<Lesson>> = mapOf(
    DayOfWeek.MONDAY to listOf(
        l(0, "Educational Hour", "08:00", "08:20"),
        l(1, "Physics", "08:25", "09:10"),
        l(2, "Algebra & Calculus", "09:15", "10:00"),
        l(3, "Kazakh Language", "10:05", "10:50"),
        l(4, "History of Kazakhstan", "10:55", "11:40"),
        l(5, "Foreign Language", "11:45", "12:30"),
        l(6, "Computer Science & AI", "12:35", "13:20"),
    ),
    DayOfWeek.TUESDAY to listOf(
        l(1, "Algebra & Calculus", "08:00", "08:45"),
        l(2, "Russian Language & Literature", "08:50", "09:35"),
        l(3, "Chemistry", "09:45", "10:30"),
        l(4, "Geometry", "10:35", "11:20"),
        l(5, "Physical Education", "11:25", "12:10"),
        l(6, "Biology", "12:15", "13:00"),
        l(7, "Foreign Language", "13:05", "13:50"),
    ),
    DayOfWeek.WEDNESDAY to listOf(
        l(1, "Kazakh Literature", "08:00", "08:45"),
        l(2, "Algebra & Calculus", "08:50", "09:35"),
        l(3, "Foreign Language", "09:45", "10:30"),
        l(4, "World History", "10:35", "11:20"),
        l(5, "Physics", "11:25", "12:10"),
        l(6, "Geography", "12:15", "13:00"),
        l(7, "Physical Education", "13:05", "13:50"),
    ),
    DayOfWeek.THURSDAY to listOf(
        l(1, "Kazakh Literature", "08:00", "08:45"),
        l(2, "Geometry", "08:50", "09:35"),
        l(3, "Russian Language & Literature", "09:45", "10:30"),
        l(4, "Basic Military Training", "10:35", "11:20"),
        l(5, "Biology", "11:25", "12:10"),
        l(6, "History of Kazakhstan", "12:15", "13:00"),
    ),
    DayOfWeek.FRIDAY to listOf(
        l(1, "Algebra & Calculus", "08:00", "08:45"),
        l(2, "Chemistry", "08:50", "09:35"),
        l(3, "Geography", "09:45", "10:30"),
        l(4, "Computer Science & AI", "10:35", "11:20"),
        l(5, "Physical Education", "11:25", "12:10"),
        l(6, "Fundamentals of Law", "12:15", "13:00"),
    ),
)
// =====================================================================

sealed interface Phase {
    data class Before(val first: Lesson) : Phase
    data class InLesson(val lesson: Lesson, val next: Lesson?) : Phase
    data class Break(val prev: Lesson, val next: Lesson) : Phase
    data object Finished : Phase
    data object DayOff : Phase
}

fun phaseAt(now: LocalTime, day: DayOfWeek): Phase {
    val lessons = WEEK[day] ?: return Phase.DayOff
    val first = lessons.first()
    if (now < first.start) return Phase.Before(first)
    for (i in lessons.indices) {
        val cur = lessons[i]
        val next = lessons.getOrNull(i + 1)
        if (now >= cur.start && now < cur.end) return Phase.InLesson(cur, next)
        if (next != null && now >= cur.end && now < next.start) return Phase.Break(cur, next)
    }
    return Phase.Finished
}

/** Next school day after [today] and the start time of its first lesson. */
fun nextSchoolStart(today: DayOfWeek): Pair<DayOfWeek, LocalTime>? {
    for (i in 1..7) {
        val d = today.plus(i.toLong())
        val first = WEEK[d]?.firstOrNull()
        if (first != null) return d to first.start
    }
    return null
}
