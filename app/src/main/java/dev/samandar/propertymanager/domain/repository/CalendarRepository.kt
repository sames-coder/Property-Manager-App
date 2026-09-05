package dev.samandar.propertymanager.domain.repository

import dev.samandar.propertymanager.ui.calendar.data.CalendarDayModel

interface CalendarRepository {
    /**
     * Berilgan yil va oy uchun barcha to'lovlar va kontraktlarni
     * kalendar uchun qulay formatda olib beradi.
     */
    suspend fun getCalendarData(year: Int, month: Int, houseId: Int): List<CalendarDayModel>
}