package com.example

import io.ktor.server.html.*
import io.ktor.server.routing.*
import kotlinx.html.*
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

fun Route.attendanceRoutes() {
    get("/attendance") {
        val now = LocalDateTime.now()
        val timeFormat = DateTimeFormatter.ofPattern("HH:mm")
        val dateFormat = DateTimeFormatter.ofPattern("EEE d MMM")

        // Only classes that have already ended are marked (US3, criterion 3)
        val ended = TimetableStore.all()
            .filter { LocalDateTime.of(it.date, it.end).isBefore(now) }
            .sortedWith(compareByDescending<ClassSession> { it.date }.thenByDescending { it.start })

        val attendedCount = ended.count { AttendanceStore.hasCheckedIn(it.sessionId) }

        call.respondHtml {
            head {
                title { +"My attendance" }; link(rel = "stylesheet", href = "/static/style.css")
                meta(name = "viewport", content = "width=device-width, initial-scale=1")
            }
            body {
                a(href = "/timetable") { +"← Back to timetable" }
                h1 { +"My attendance" }
                p { strong { +"$attendedCount of ${ended.size} classes attended so far" } }   // US7

                if (ended.isEmpty()) {
                    p { +"No classes have finished yet." }
                }

                ul {
                    for (s in ended) {
                        val checkIn = AttendanceStore.find(s.sessionId)
                        val deadline = LocalDateTime.of(s.date, AttendanceStore.CLOSING_TIME)
                        li {
                            strong { +s.displayName }
                            +" · ${s.type} · ${s.date.format(dateFormat)} ${s.start}"
                            br()
                            when {
                                checkIn != null ->
                                    +"Attended (checked in ${checkIn.checkedInAt.format(timeFormat)})"
                                now.isBefore(deadline) ->
                                    +"Not checked in yet. You can still check in until 11 pm."
                                else ->
                                    +"Missed"
                            }
                        }
                    }
                }
            }
        }
    }
}