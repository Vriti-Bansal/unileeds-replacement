package com.example

import io.ktor.server.application.*
import io.ktor.server.html.*
import io.ktor.server.routing.*
import kotlinx.html.*
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

// Today screen: day strip + that day's classes (US1, US4, US5, US6)
fun Route.homeRoutes() {
    get("/") {
        val now = LocalDateTime.now()
        val today = now.toLocalDate()
        val selected = call.request.queryParameters["day"]
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: today
        val sessions = TimetableStore.all()
        val daySessions = sessions.filter { it.date == selected }
        val next = sessions.firstOrNull { LocalDateTime.of(it.date, it.start).isAfter(now) }
        val message = checkInMessage(call.request.queryParameters["result"], call.request.queryParameters["session"])
        val returnTo = "/?day=$selected"

        call.respondHtml {
            appPage("Today", "/", header = {
                pageHeading(
                    "This week",
                    selected.format(DateTimeFormatter.ofPattern("d MMM")),
                    selected.format(DateTimeFormatter.ofPattern("EEEE"))
                )
                dayStrip(selected, today)
            }) {
                messageBanner(message)

                if (daySessions.isEmpty()) {
                    div("empty-state") {
                        p { +"No classes on ${selected.format(DateTimeFormatter.ofPattern("EEEE"))}." }
                    }
                }

                // Dashed "now" line between past and upcoming classes (today only)
                var nowLineShown = selected != today
                for (s in daySessions) {
                    if (!nowLineShown && LocalDateTime.of(s.date, s.start).isAfter(now)) {
                        div("now-line") { span { +"Now ${now.format(TIME_FORMAT)}" } }
                        nowLineShown = true
                    }
                    classRow(s, now, returnTo, isNext = s == next)
                }
                if (!nowLineShown && daySessions.isNotEmpty()) {
                    div("now-line") { span { +"Now ${now.format(TIME_FORMAT)}" } }
                }
            }
        }
    }
}
