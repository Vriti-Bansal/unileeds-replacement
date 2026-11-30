package com.example

import java.io.File
import java.time.LocalDate
import java.time.LocalTime

data class ClassSession(
    val sessionId: String,
    val moduleCode: String,
    val moduleName: String?,
    val type: String,
    val date: LocalDate,
    val start: LocalTime,
    val end: LocalTime,
    val room: String,
    val building: String,
    val changed: Boolean
) {
    // Shows the module name, or the code if there's no name
    val displayName: String
        get() = if (moduleName.isNullOrBlank()) moduleCode else moduleName
}

object TimetableStore {
    private val file = File("data/timetable.csv")

    fun all(): List<ClassSession> {
        if (!file.exists()) return emptyList()
        return file.readLines()
            .drop(1)                      // skip the header line
            .filter { it.isNotBlank() }
            .map { line ->
                val p = line.split(",").map { it.trim() }
                ClassSession(
                    sessionId = p[0],
                    moduleCode = p[1],
                    moduleName = p[2],
                    type = p[3],
                    date = LocalDate.parse(p[4]),
                    start = LocalTime.parse(p[5]),
                    end = LocalTime.parse(p[6]),
                    room = p[7],
                    building = p[8],
                    changed = p[9].toBoolean()
                )
            }
            .sortedWith(compareBy({ it.date }, { it.start }))
    }

    fun find(sessionId: String): ClassSession? =
        all().find { it.sessionId == sessionId }
}

