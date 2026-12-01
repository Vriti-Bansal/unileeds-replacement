package com.example

import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import java.io.File
import java.time.LocalDateTime
import java.time.LocalTime

const val STUDENT_ID = "demo"   // the prototype has no login, so there is one student

data class CheckIn(
    val sessionId: String,
    val studentId: String,
    val checkedInAt: LocalDateTime
)

enum class CheckInResult { SUCCESS, ALREADY_CHECKED_IN, NOT_OPEN, CLOSED, SAVE_FAILED }

object AttendanceStore {
    var file = File("data/attendance.csv")          // a var so tests can use a temporary file
    val CLOSING_TIME: LocalTime = LocalTime.of(23, 0)

    fun all(): List<CheckIn> {
        if (!file.exists()) return emptyList()
        return file.readLines().drop(1).filter { it.isNotBlank() }.map { line ->
            val p = line.split(",").map { it.trim() }
            CheckIn(p[0], p[1], LocalDateTime.parse(p[2]))
        }
    }

    fun find(sessionId: String, studentId: String = STUDENT_ID): CheckIn? =
        all().find { it.sessionId == sessionId && it.studentId == studentId }

    fun hasCheckedIn(sessionId: String, studentId: String = STUDENT_ID): Boolean =
        find(sessionId, studentId) != null

    // Web check-in is open from the start of the class until 11 pm that day
    fun isOpen(session: ClassSession, now: LocalDateTime): Boolean {
        val opens = LocalDateTime.of(session.date, session.start)
        val closes = LocalDateTime.of(session.date, CLOSING_TIME)
        return !now.isBefore(opens) && now.isBefore(closes)
    }

    fun checkIn(
        session: ClassSession,
        now: LocalDateTime = LocalDateTime.now(),
        studentId: String = STUDENT_ID
    ): CheckInResult {
        if (hasCheckedIn(session.sessionId, studentId)) return CheckInResult.ALREADY_CHECKED_IN
        if (now.isBefore(LocalDateTime.of(session.date, session.start))) return CheckInResult.NOT_OPEN
        if (!now.isBefore(LocalDateTime.of(session.date, CLOSING_TIME))) return CheckInResult.CLOSED
        return try {
            if (!file.exists()) {
                file.parentFile?.mkdirs()
                file.writeText("sessionId,studentId,checkedInAt\n")
            }
            val needsNewline = file.length() > 0 && !file.readText().endsWith("\n")
            val time = now.withSecond(0).withNano(0)
            file.appendText((if (needsNewline) "\n" else "") + "${session.sessionId},$studentId,$time\n")
            CheckInResult.SUCCESS
        } catch (e: Exception) {
            CheckInResult.SAVE_FAILED
        }
    }
}

fun Route.checkInRoutes() {
    post("/checkin") {
        val params = call.receiveParameters()
        // Go back to the screen the student checked in from
        val returnTo = params["returnTo"]?.takeIf { it.startsWith("/") && !it.startsWith("//") } ?: "/"
        val sep = if ("?" in returnTo) "&" else "?"
        val session = params["sessionId"]?.let { TimetableStore.find(it) }
        if (session == null) {
            call.respondRedirect("$returnTo${sep}result=NOT_FOUND")
            return@post
        }
        val result = AttendanceStore.checkIn(session)
        call.respondRedirect("$returnTo${sep}result=${result.name}&session=${session.sessionId}")
    }
}
