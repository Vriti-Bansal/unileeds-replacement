package com.example

import kotlinx.html.*
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

object Icons {
    const val PIN = """<svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 21s-7-6.2-7-11.5a7 7 0 0 1 14 0C19 14.8 12 21 12 21z"/><circle cx="12" cy="9.5" r="2.5"/></svg>"""
    const val CLOCK = """<svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/></svg>"""
    const val KEY = """<svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><circle cx="8" cy="15" r="4"/><path d="M11 12l9-9M17 6l3 3"/></svg>"""
    const val DOOR = """<svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M5 21V4a1 1 0 0 1 1-1h12a1 1 0 0 1 1 1v17M3 21h18"/><path d="M15 12v.01"/></svg>"""
    const val ALERT = """<svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><circle cx="12" cy="12" r="9"/><path d="M12 7.5v5M12 16.5v.01"/></svg>"""
    const val CALENDAR = """<svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="3" y="5" width="18" height="16" rx="3"/><path d="M3 10h18M8 3v4M16 3v4"/></svg>"""
    const val CHECK_CIRCLE = """<svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><circle cx="12" cy="12" r="9"/><path d="M8 12.5l2.8 2.8L16 9.5"/></svg>"""
    const val BUILDING = """<svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="4" y="3" width="16" height="18" rx="2"/><path d="M9 7h1M14 7h1M9 11h1M14 11h1M9 15h1M14 15h1M10 21v-3h4v3"/></svg>"""
}

private val TABS = listOf(
    Triple("/", "Today", Icons.CALENDAR),
    Triple("/attendance", "Attendance", Icons.CHECK_CIRCLE),
    Triple("/buildings", "Buildings", Icons.BUILDING)
)

// App shell: header area at the top, content in the middle, tab bar at the bottom
fun HTML.appPage(pageTitle: String, activeTab: String, header: DIV.() -> Unit, content: MAIN.() -> Unit) {
    head {
        meta(name = "viewport", content = "width=device-width, initial-scale=1")
        title { +"$pageTitle · UniLeeds" }
        link(rel = "stylesheet", href = "/static/style.css")
    }
    body {
        div("phone") {
            div("top") { header() }
            main("content") { content() }
            nav("tabbar") {
                attributes["aria-label"] = "Main"
                for ((path, label, svg) in TABS) {
                    val active = path == activeTab
                    a(href = path, classes = if (active) "tab active" else "tab") {
                        if (active) attributes["aria-current"] = "page"
                        span("tab-icon") { unsafe { +svg } }
                        span("tab-label") { +label }
                    }
                }
            }
        }
    }
}

// "This week" / "1 Dec Tuesday" heading, like the reference
fun FlowContent.pageHeading(eyebrow: String, heading: String, subheading: String? = null) {
    p("eyebrow") { +eyebrow }
    h1("title") {
        +heading
        if (subheading != null) span("title-sub") { +" $subheading" }
    }
}

// Row of weekdays; the selected day is a dark rounded square
fun FlowContent.dayStrip(selected: LocalDate, today: LocalDate) {
    val monday = selected.minusDays((selected.dayOfWeek.value - 1).toLong())
    nav("day-strip") {
        attributes["aria-label"] = "Choose a day"
        for (i in 0..6) {
            val d = monday.plusDays(i.toLong())
            var cls = "day"
            if (d == selected) cls += " selected"
            if (d == today) cls += " today"
            a(href = "/?day=$d", classes = cls) {
                if (d == selected) attributes["aria-current"] = "date"
                span("day-name") { +d.format(DateTimeFormatter.ofPattern("EEE")) }
                span("day-num") { +d.dayOfMonth.toString() }
            }
        }
    }
}

// A status label: always has words, colour is extra
fun FlowContent.pill(text: String, kind: String) {
    span("pill pill-$kind") { +text }
}

fun typeClass(type: String): String = when (type.lowercase()) {
    "lecture" -> "type-lecture"
    "lab" -> "type-lab"
    "tutorial" -> "type-tutorial"
    else -> "type-other"
}

// Check-in status for one class (US1, US2)
fun FlowContent.checkInStatus(s: ClassSession, now: LocalDateTime, returnTo: String) {
    val checkIn = AttendanceStore.find(s.sessionId)
    when {
        checkIn != null ->
            pill("Checked in ${checkIn.checkedInAt.format(TIME_FORMAT)}", "success")
        AttendanceStore.isOpen(s, now) ->
            form(action = "/checkin", method = FormMethod.post, classes = "checkin-form") {
                hiddenInput(name = "sessionId") { value = s.sessionId }
                hiddenInput(name = "returnTo") { value = returnTo }
                submitInput(classes = "btn-checkin") { value = "Check in" }
            }
        now.isBefore(LocalDateTime.of(s.date, s.start)) ->
            pill("Opens ${s.start.format(TIME_FORMAT)}", "neutral")
        else ->
            pill("Check-in closed", "muted")
    }
}

// One class: time column on the left, coloured card on the right
fun FlowContent.classRow(s: ClassSession, now: LocalDateTime, returnTo: String, isNext: Boolean) {
    val start = LocalDateTime.of(s.date, s.start)
    val end = LocalDateTime.of(s.date, s.end)
    val inProgress = !now.isBefore(start) && now.isBefore(end)
    var cls = "class-row ${typeClass(s.type)}"
    if (inProgress) cls += " is-now"

    article(cls) {
        div("row-time") {
            span("start") { +s.start.format(TIME_FORMAT) }
            span("end") { +s.end.format(TIME_FORMAT) }
        }
        div("row-card") {
            div("row-head") {
                h3("row-title") { +s.displayName }
                if (s.changed) {
                    span("changed-flag") {
                        unsafe { +Icons.ALERT }
                        +"Changed"
                    }
                }
            }
            p("row-sub") {
                +"${s.type} · ${s.moduleCode}"
                if (inProgress) { +" · "; strong { +"Happening now" } }
                else if (isNext) { +" · "; strong { +"Next" } }
            }
            div("row-foot") {
                span("row-place") {
                    unsafe { +Icons.PIN }
                    +"${s.room}, ${s.building}"
                }
                checkInStatus(s, now, returnTo)
            }
        }
    }
}

// Message shown after a check-in attempt (US2)
fun checkInMessage(result: String?, sessionId: String?): Pair<String, String>? {
    val session = sessionId?.let { TimetableStore.find(it) }
    val name = session?.displayName ?: "this class"
    return when (result) {
        "SUCCESS" -> {
            val time = session?.let { AttendanceStore.find(it.sessionId) }?.checkedInAt?.format(TIME_FORMAT) ?: ""
            "Checked in to $name at $time" to "success"
        }
        "ALREADY_CHECKED_IN" -> "You've already checked in to $name." to "info"
        "NOT_OPEN" -> "Check-in for $name isn't open yet. It opens when the class starts." to "info"
        "CLOSED" -> "Check-in for $name is closed. The deadline was 11 pm." to "error"
        "SAVE_FAILED" -> "Your check-in didn't save. Please try again." to "error"
        "NOT_FOUND" -> "We couldn't find that class." to "error"
        else -> null
    }
}

fun FlowContent.messageBanner(message: Pair<String, String>?) {
    if (message == null) return
    div("banner banner-${message.second}") {
        attributes["role"] = "status"
        +message.first
    }
}
