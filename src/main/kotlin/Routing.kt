package com.example

import io.ktor.server.application.*
import io.ktor.server.html.*
import io.ktor.server.http.content.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.html.*
import java.time.format.DateTimeFormatter

fun Application.configureRouting() {
    routing {
        staticResources("/static", "static")

        // Opening the site takes you straight to the timetable
        get("/") {
            call.respondRedirect("/timetable")
        }

        get("/timetable") {
            val sessions = TimetableStore.all()
            val dayFormat = DateTimeFormatter.ofPattern("EEEE d MMMM")

            call.respondHtml {
                head {
                    title { +"My timetable" }
                    meta(name = "viewport", content = "width=device-width, initial-scale=1")
                }
                body {
                    h1 { +"This week" }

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
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}