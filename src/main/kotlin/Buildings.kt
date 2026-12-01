package com.example

import io.ktor.server.application.*
import io.ktor.server.html.*
import io.ktor.server.routing.*
import kotlinx.html.*
import java.io.File
import java.time.LocalTime

data class Building(
    val name: String,
    val entrances: List<String>,
    val opens: LocalTime,
    val closes: LocalTime,
    val keyCard: Boolean
)

object BuildingStore {
    private val file = File("data/buildings.csv")

    fun all(): List<Building> {
        if (!file.exists()) return emptyList()
        return file.readLines().drop(1).filter { it.isNotBlank() }.map { line ->
            val p = line.split(",").map { it.trim() }
            Building(
                name = p[0],
                entrances = p[1].split(";").map { it.trim() },
                opens = LocalTime.parse(p[2]),
                closes = LocalTime.parse(p[3]),
                keyCard = p[4].toBoolean()
            )
        }.sortedBy { it.name }
    }
}

// Building entrances, opening hours and key card access (US8)
fun Route.buildingRoutes() {
    get("/buildings") {
        val now = LocalTime.now()
        val onTimetable = TimetableStore.all().map { it.building }.toSet()
        // Buildings on your timetable come first
        val buildings = BuildingStore.all().sortedBy { it.name !in onTimetable }

        call.respondHtml {
            appPage("Buildings", "/buildings", header = {
                pageHeading("Campus", "Buildings")
            }) {
                if (buildings.isEmpty()) {
                    div("empty-state") { p { +"No building information yet." } }
                }

                for (b in buildings) {
                    val open = !now.isBefore(b.opens) && now.isBefore(b.closes)
                    article(if (b.name in onTimetable) "building-card on-timetable" else "building-card") {
                        div("row-head") {
                            h3("row-title") { +b.name }
                            pill(if (open) "Open now" else "Closed now", if (open) "success" else "muted")
                        }
                        if (b.name in onTimetable) {
                            p("row-sub") { +"On your timetable this week" }
                        }
                        ul("facts") {
                            li {
                                unsafe { +Icons.CLOCK }
                                span { +"Open ${b.opens}–${b.closes}" }
                            }
                            li {
                                unsafe { +Icons.KEY }
                                span { +(if (b.keyCard) "Key card needed" else "No key card needed") }
                            }
                            li {
                                unsafe { +Icons.DOOR }
                                span { +b.entrances.joinToString(", ") }
                            }
                        }
                    }
                }
                p("footnote") { +"Sample building information for this prototype." }
            }
        }
    }
}
