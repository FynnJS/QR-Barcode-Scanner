package com.gamingfynn.qrbarcodescanner.ui.history

import com.gamingfynn.qrbarcodescanner.domain.model.ScanCategory
import com.gamingfynn.qrbarcodescanner.domain.model.ScanContent
import com.gamingfynn.qrbarcodescanner.domain.model.ScanResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.TimeZone

class HistoryFiltersTest {

    private val zone = ZoneId.of("Europe/Berlin")
    private val timeZone = TimeZone.getTimeZone(zone)

    private fun epoch(year: Int, month: Int, day: Int, hour: Int = 0): Long =
        ZonedDateTime.of(year, month, day, hour, 0, 0, 0, zone).toInstant().toEpochMilli()

    private fun scan(
        id: Long,
        category: ScanCategory = ScanCategory.TEXT,
        timestamp: Long,
        favorite: Boolean = false
    ): ScanResult = ScanResult(
        id = id,
        rawValue = "value$id",
        type = "TEXT",
        timestamp = timestamp,
        content = ScanContent.Text("value$id"),
        category = category,
        isFavorite = favorite
    )

    @Test
    fun allFilterHasNoCutoff() {
        assertNull(cutoffFor(DateFilter.ALL, epoch(2026, 6, 15, 12), timeZone))
    }

    @Test
    fun todayCutoffIsLocalMidnight() {
        val now = epoch(2026, 6, 15, 18)
        assertEquals(epoch(2026, 6, 15), cutoffFor(DateFilter.TODAY, now, timeZone))
    }

    @Test
    fun weekCutoffIsSixDaysBeforeLocalMidnight() {
        val now = epoch(2026, 6, 15, 18)
        assertEquals(epoch(2026, 6, 9), cutoffFor(DateFilter.WEEK, now, timeZone))
    }

    @Test
    fun monthCutoffIsTwentyNineDaysBeforeLocalMidnight() {
        val now = epoch(2026, 6, 30, 18)
        assertEquals(epoch(2026, 6, 1), cutoffFor(DateFilter.MONTH, now, timeZone))
    }

    @Test
    fun weekCutoffRespectsLocalDayAcrossDstChange() {
        // Daylight saving time starts in Europe/Berlin on 2026-03-29.
        val now = epoch(2026, 3, 31, 12)
        assertEquals(epoch(2026, 3, 25), cutoffFor(DateFilter.WEEK, now, timeZone))
    }

    @Test
    fun cutoffUsesPassedTimeZone() {
        val now = epoch(2026, 6, 15, 2)
        val utcMidnight = ZonedDateTime.of(2026, 6, 15, 0, 0, 0, 0, ZoneId.of("UTC"))
            .toInstant().toEpochMilli()
        assertEquals(utcMidnight, cutoffFor(DateFilter.TODAY, now, TimeZone.getTimeZone("UTC")))
        assertEquals(epoch(2026, 6, 15), cutoffFor(DateFilter.TODAY, now, timeZone))
    }

    @Test
    fun newestSortsByTimestampDescending() {
        val scans = listOf(scan(1, timestamp = 100), scan(2, timestamp = 300), scan(3, timestamp = 200))
        assertEquals(
            listOf(2L, 3L, 1L),
            scans.sortedWith(comparatorFor(HistorySortMode.NEWEST)).map { it.id }
        )
    }

    @Test
    fun oldestSortsByTimestampAscending() {
        val scans = listOf(scan(1, timestamp = 100), scan(2, timestamp = 300), scan(3, timestamp = 200))
        assertEquals(
            listOf(1L, 3L, 2L),
            scans.sortedWith(comparatorFor(HistorySortMode.OLDEST)).map { it.id }
        )
    }

    @Test
    fun favoritesSortPutsFavoritesFirstThenNewest() {
        val scans = listOf(
            scan(1, timestamp = 100, favorite = true),
            scan(2, timestamp = 300),
            scan(3, timestamp = 200, favorite = true)
        )
        assertEquals(
            listOf(3L, 1L, 2L),
            scans.sortedWith(comparatorFor(HistorySortMode.FAVORITES)).map { it.id }
        )
    }

    @Test
    fun typeSortGroupsByCategoryThenNewest() {
        val scans = listOf(
            scan(1, ScanCategory.WIFI, timestamp = 100),
            scan(2, ScanCategory.URL, timestamp = 200),
            scan(3, ScanCategory.TEXT, timestamp = 300),
            scan(4, ScanCategory.TEXT, timestamp = 400)
        )
        assertEquals(
            listOf(4L, 3L, 2L, 1L),
            scans.sortedWith(comparatorFor(HistorySortMode.TYPE)).map { it.id }
        )
    }

    @Test
    fun dateFilterIncludesScansAtCutoffAndExcludesEarlierOnes() {
        val now = epoch(2026, 6, 15, 12)
        val cutoff = epoch(2026, 6, 9)
        val scans = listOf(scan(1, timestamp = cutoff), scan(2, timestamp = cutoff - 1))
        val result = filterAndSortScans(
            scans = scans,
            dateFilter = DateFilter.WEEK,
            sortMode = HistorySortMode.OLDEST,
            now = now,
            timeZone = timeZone
        )
        assertEquals(listOf(1L), result.map { it.id })
    }

    @Test
    fun filterAndSortAppliesCategoryDateFavoritesAndSort() {
        val now = epoch(2026, 6, 15, 12)
        val todayMorning = epoch(2026, 6, 15, 8)
        val todayEvening = epoch(2026, 6, 15, 20)
        val old = epoch(2026, 6, 1, 8)
        val scans = listOf(
            scan(1, ScanCategory.URL, timestamp = todayEvening, favorite = true),
            scan(2, ScanCategory.URL, timestamp = old, favorite = true),
            scan(3, ScanCategory.TEXT, timestamp = todayMorning, favorite = true),
            scan(4, ScanCategory.URL, timestamp = todayMorning, favorite = true),
            scan(5, ScanCategory.URL, timestamp = todayMorning, favorite = false)
        )
        val result = filterAndSortScans(
            scans = scans,
            category = ScanCategory.URL,
            dateFilter = DateFilter.TODAY,
            sortMode = HistorySortMode.OLDEST,
            onlyFavorites = true,
            now = now,
            timeZone = timeZone
        )
        assertEquals(listOf(4L, 1L), result.map { it.id })
    }
}
