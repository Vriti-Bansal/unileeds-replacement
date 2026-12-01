package com.example

import io.ktor.server.application.*
import io.ktor.server.html.*
import io.ktor.server.routing.*
import kotlinx.html.*
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

// Attended or missed (US3) and weekly total (US7)
fun Route.attendanceRoutes() {
    get("/attendance") {
        val now = LocalDateTime.now()
        val ended = TimetableStore.all()
            .filter { LocalDateTime.of(it.date, it.end).isBefore(now) }
            .sortedWith(compareByDescending<ClassSession> { it.date }.thenByDescending { it.start })
        val attended = ended.count { AttendanceStore.hasCheckedIn(it.sessionId) }
        val missed = ended.count {
            !AttendanceStore.hasCheckedIn(it.sessionId) &&
                !now.isBefore(LocalDateTime.of(it.date, AttendanceStore.CLOSING_TIME))
        }
        val pending = ended.size - attended - missed

        call.respondHtml {
            appPage("Attendance", "/attendance", header = {
                pageHeading("This week", "Attendance")
            }) {
                div("summary-card") {
                    p("summary-main") {
                        span("summary-num") { +"$attended" }
                        span("summary-of") { +" of ${ended.size}" }
                    }
                    p("summary-label") { +"classes attended so far" }
                    div("summary-split") {
                        pill("$attended attended", "success")
                        pill("$missed missed", "danger")
                        if (pending > 0) pill("$pending can still check in", "neutral")
                    }
                }

                if (ended.isEmpty()) {
                    div("empty-state") { p { +"No classes have finished yet." } }
                }

                for (s in ended) {
                    val checkIn = AttendanceStore.find(s.sessionId)
                    val deadline = LocalDateTime.of(s.date, AttendanceStore.CLOSING_TIME)
                    article("class-row ${typeClass(s.type)}") {
                        div("row-time") {
                            span("start") { +s.date.format(DateTimeFormatter.ofPattern("EEE")) }
                            span("end") { +s.date.format(DateTimeFormatter.ofPattern("d MMM")) }
                        }
                        div("row-card") {
                            div("row-head") { h3("row-title") { +s.displayName } }
                            p("row-sub") { +"${s.type} · ${s.start.format(TIME_FORMAT)}–${s.end.format(TIME_FORMAT)}" }
                            div("row-foot") {
                                span("row-place") {
                                    unsafe { +Icons.PIN }
                                    +s.room
                                }
                                when {
                                    checkIn != null ->
                                        pill("Attended · ${checkIn.checkedInAt.format(TIME_FORMAT)}", "success")
                                    now.isBefore(deadline) ->
                                        pill("Not checked in · closes 11 pm", "neutral")
                                    else ->
                                        pill("Missed", "danger")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
