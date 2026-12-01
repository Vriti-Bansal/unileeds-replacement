package com.example

import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.test.*

class CheckInTest {
    private val lecture = ClassSession(
        "T1", "COMP2850", "Software Engineering", "Lecture",
        LocalDate.of(2026, 12, 3), LocalTime.of(14, 0), LocalTime.of(16, 0),
        "LT A", "Chemistry", false
    )

    private fun at(day: Int, hour: Int, minute: Int) = LocalDateTime.of(2026, 12, day, hour, minute)

    @BeforeTest
    fun useEmptyTempFile() {
        val temp = File.createTempFile("attendance", ".csv")
        temp.writeText("sessionId,studentId,checkedInAt\n")
        temp.deleteOnExit()
        AttendanceStore.file = temp
    }

    @Test
    fun `US1 - can check in during the class`() {
        assertEquals(CheckInResult.SUCCESS, AttendanceStore.checkIn(lecture, at(3, 14, 30)))
        assertTrue(AttendanceStore.hasCheckedIn("T1"))
    }

    @Test
    fun `US1 - can still check in in the evening before 11pm`() {
        assertEquals(CheckInResult.SUCCESS, AttendanceStore.checkIn(lecture, at(3, 22, 59)))
    }

    @Test
    fun `US1 - check-in is not open before the class starts`() {
        assertEquals(CheckInResult.NOT_OPEN, AttendanceStore.checkIn(lecture, at(3, 13, 59)))
        assertFalse(AttendanceStore.hasCheckedIn("T1"))
    }

    @Test
    fun `US1 - check-in is closed after 11pm`() {
        assertEquals(CheckInResult.CLOSED, AttendanceStore.checkIn(lecture, at(3, 23, 0)))
        assertEquals(CheckInResult.CLOSED, AttendanceStore.checkIn(lecture, at(4, 10, 0)))
    }

    @Test
    fun `US2 - checking in twice does not change anything`() {
        AttendanceStore.checkIn(lecture, at(3, 14, 5))
        assertEquals(CheckInResult.ALREADY_CHECKED_IN, AttendanceStore.checkIn(lecture, at(3, 14, 10)))
        assertEquals(1, AttendanceStore.all().size)
    }

    @Test
    fun `US4 - module code is shown when there is no module name`() {
        val noName = lecture.copy(moduleName = "")
        assertEquals("COMP2850", noName.displayName)
    }
}
