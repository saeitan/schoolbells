package com.example.bells

import java.time.DayOfWeek
import java.time.LocalTime

data class Lesson(val number: Int, val name: String, val start: LocalTime, val end: LocalTime)

private fun l(n: Int, name: String, start: String, end: String) =
    Lesson(n, name, LocalTime.parse(start), LocalTime.parse(end))

// ============ РАСПИСАНИЕ ПО ДНЯМ (время строго ЧЧ:ММ) ============
val WEEK: Map<DayOfWeek, List<Lesson>> = mapOf(
    DayOfWeek.MONDAY to listOf(
        l(0, "Образовательный час", "08:00", "08:20"),
        l(1, "Физика", "08:25", "09:10"),
        l(2, "Алгебра и начала анализа", "09:15", "10:00"),
        l(3, "Қазақ тілі", "10:05", "10:50"),
        l(4, "История Казахстана", "10:55", "11:40"),
        l(5, "Иностранный язык", "11:45", "12:30"),
        l(6, "Информатика и искусственный интеллект", "12:35", "13:20"),
    ),
    DayOfWeek.TUESDAY to listOf(
        l(1, "Алгебра и начала анализа", "08:00", "08:45"),
        l(2, "Русский язык и литература", "08:50", "09:35"),
        l(3, "Химия", "09:45", "10:30"),
        l(4, "Геометрия", "10:35", "11:20"),
        l(5, "Физическая культура", "11:25", "12:10"),
        l(6, "Биология", "12:15", "13:00"),
        l(7, "Иностранный язык", "13:05", "13:50"),
    ),
    DayOfWeek.WEDNESDAY to listOf(
        l(1, "Казахская литература", "08:00", "08:45"),
        l(2, "Алгебра и начала анализа", "08:50", "09:35"),
        l(3, "Иностранный язык", "09:45", "10:30"),
        l(4, "Всемирная история", "10:35", "11:20"),
        l(5, "Физика", "11:25", "12:10"),
        l(6, "География", "12:15", "13:00"),
        l(7, "Физическая культура", "13:05", "13:50"),
    ),
    DayOfWeek.THURSDAY to listOf(
        l(1, "Казахская литература", "08:00", "08:45"),
        l(2, "Геометрия", "08:50", "09:35"),
        l(3, "Русский язык и литература", "09:45", "10:30"),
        l(4, "Начальная военная подготовка", "10:35", "11:20"),
        l(5, "Биология", "11:25", "12:10"),
        l(6, "История Казахстана", "12:15", "13:00"),
    ),
    DayOfWeek.FRIDAY to listOf(
        l(1, "Алгебра и начала анализа", "08:00", "08:45"),
        l(2, "Химия", "08:50", "09:35"),
        l(3, "География", "09:45", "10:30"),
        l(4, "Информатика и искусственный интеллект", "10:35", "11:20"),
        l(5, "Физическая культура", "11:25", "12:10"),
        l(6, "Основы права", "12:15", "13:00"),
    ),
)
// ================================================================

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

/** Ближайший учебный день после [today] и время первого урока. */
fun nextSchoolStart(today: DayOfWeek): Pair<DayOfWeek, LocalTime>? {
    for (i in 1..7) {
        val d = today.plus(i.toLong())
        val first = WEEK[d]?.firstOrNull()
        if (first != null) return d to first.start
    }
    return null
}
