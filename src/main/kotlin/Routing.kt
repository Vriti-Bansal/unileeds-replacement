package com.example

import io.ktor.server.application.*
import io.ktor.server.html.*
import io.ktor.server.http.content.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.html.*
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

fun Application.configureRouting() {
    routing {
        staticResources("/static", "static")
        checkInRoutes()
        attendanceRoutes()

        get("/") {
            call.respondRedirect("/timetable")
        }

        get("/timetable") {
            val sessions = TimetableStore.all()
            val now = LocalDateTime.now()
            val dayFormat = DateTimeFormatter.ofPattern("EEEE d MMMM")
            val timeFormat = DateTimeFormatter.ofPattern("HH:mm")

            // Message shown after a check-in attempt (US2)
            val result = call.request.queryParameters["result"]
            val resultSession = call.request.queryParameters["session"]?.let { TimetableStore.find(it) }
            val className = resultSession?.displayName ?: "this class"
            val message = when (result) {
                "SUCCESS" -> {
                    val time = resultSession?.let { AttendanceStore.find(it.sessionId) }
                        ?.checkedInAt?.format(timeFormat) ?: ""
                    "Checked in to $className at $time"
                }
                "ALREADY_CHECKED_IN" -> "You've already checked in to $className."
                "NOT_OPEN" -> "Check-in for $className isn't open yet. It opens when the class starts."
                "CLOSED" -> "Check-in for $className is closed. The deadline was 11 pm."
                "SAVE_FAILED" -> "Your check-in didn't save. Please try again."
                "NOT_FOUND" -> "We couldn't find that class."
                else -> null
            }

            call.respondHtml {
                head {
                    title { +"My timetable" }; link(rel = "stylesheet", href = "/static/style.css")
                    meta(name = "viewport", content = "width=device-width, initial-scale=1")
                }
                body {
                    h1 { +"This week" }
                    a(href = "/attendance") { +"My attendance" }

                    if (message != null) {
                        div("message") {
                            attributes["role"] = "status"
                            +message
                        }
                    }

                    if (sessions.isEmpty()) {
                        p { +"No classes this week." }
                    }

                    for ((date, daySessions) in sessions.groupBy { it.date }) {
                        h2 { +date.format(dayFormat) }
                        ul {
                            for (s in daySessions) {
                                li {
                                    strong { +"${s.start}–${s.end}  ${s.displayName}" }
                                    br()
                                    +"${s.moduleCode} · ${s.type} · ${s.room}, ${s.building}"
                                    if (s.changed) {
                                        +" · "
                                        em { +"Changed" }
                                    }
                                    br()

                                    // Check-in status, written in words (US1)
                                    val checkIn = AttendanceStore.find(s.sessionId)
                                    when {
                                        checkIn != null ->
                                            strong { +"Checked in ${checkIn.checkedInAt.format(timeFormat)}" }
                                        AttendanceStore.isOpen(s, now) ->
                                            form(action = "/checkin", method = FormMethod.post) {
                                                hiddenInput(name = "sessionId") { value = s.sessionId }
                                                submitInput { value = "Check in" }
                                            }
                                        now.isBefore(LocalDateTime.of(s.date, s.start)) ->
                                            +"Check-in opens at ${s.start}"
                                        else ->
                                            +"Check-in closed"
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}