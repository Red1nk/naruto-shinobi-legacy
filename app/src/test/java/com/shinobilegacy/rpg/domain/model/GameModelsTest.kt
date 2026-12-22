package com.shinobilegacy.rpg.domain.model

import com.shinobilegacy.rpg.data.local.Converters
import org.junit.Assert.assertEquals
import org.junit.Test

class GameModelsTest {

    @Test
    fun seasonFromMonth_mapsAllTwelveMonths() {
        assertEquals(Season.WINTER, Season.fromMonth(1))
        assertEquals(Season.WINTER, Season.fromMonth(2))
        assertEquals(Season.SPRING, Season.fromMonth(3))
        assertEquals(Season.SPRING, Season.fromMonth(5))
        assertEquals(Season.SUMMER, Season.fromMonth(6))
        assertEquals(Season.SUMMER, Season.fromMonth(8))
        assertEquals(Season.AUTUMN, Season.fromMonth(9))
        assertEquals(Season.AUTUMN, Season.fromMonth(11))
        assertEquals(Season.WINTER, Season.fromMonth(12))
    }

    @Test
    fun worldCalendar_formatsHumanReadableDate() {
        val calendar = WorldCalendar(year = 102, month = 4, day = 1, season = Season.SPRING)
        assertEquals("Year 102, Month 4, Day 1 (Spring)", calendar.formatted())
    }

    @Test
    fun converters_roundTripAllEnums() {
        val converters = Converters()
        NinjaRank.entries.forEach { rank ->
            assertEquals(rank, converters.toNinjaRank(converters.fromNinjaRank(rank)))
        }
        SaveSlotStatus.entries.forEach { status ->
            assertEquals(status, converters.toSaveSlotStatus(converters.fromSaveSlotStatus(status)))
        }
        Season.entries.forEach { season ->
            assertEquals(season, converters.toSeason(converters.fromSeason(season)))
        }
        JournalCategory.entries.forEach { category ->
            assertEquals(category, converters.toJournalCategory(converters.fromJournalCategory(category)))
        }
        BloodlineStatus.entries.forEach { status ->
            assertEquals(status, converters.toBloodlineStatus(converters.fromBloodlineStatus(status)))
        }
    }
}
