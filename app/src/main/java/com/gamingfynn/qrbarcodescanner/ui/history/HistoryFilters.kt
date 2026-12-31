package com.gamingfynn.qrbarcodescanner.ui.history

import com.gamingfynn.qrbarcodescanner.domain.model.ScanCategory
import com.gamingfynn.qrbarcodescanner.domain.model.ScanResult
import java.util.Calendar
import java.util.TimeZone

fun cutoffFor(
    filter: DateFilter,
    now: Long = System.currentTimeMillis(),
    timeZone: TimeZone = TimeZone.getDefault()
): Long? {
    if (filter == DateFilter.ALL) return null
    val calendar = Calendar.getInstance(timeZone).apply {
        timeInMillis = now
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        when (filter) {
            DateFilter.TODAY -> Unit
            DateFilter.WEEK -> add(Calendar.DAY_OF_YEAR, -6)
            DateFilter.MONTH -> add(Calendar.DAY_OF_YEAR, -29)
            DateFilter.ALL -> Unit
        }
    }
    return calendar.timeInMillis
}

fun comparatorFor(sortMode: HistorySortMode): Comparator<ScanResult> {
    return when (sortMode) {
        HistorySortMode.NEWEST -> compareByDescending { it.timestamp }
        HistorySortMode.OLDEST -> compareBy { it.timestamp }
        HistorySortMode.FAVORITES -> compareByDescending<ScanResult> { it.isFavorite }.thenByDescending { it.timestamp }
        HistorySortMode.TYPE -> compareBy<ScanResult> { it.category.name }.thenByDescending { it.timestamp }
    }
}

fun filterAndSortScans(
    scans: List<ScanResult>,
    category: ScanCategory? = null,
    dateFilter: DateFilter = DateFilter.ALL,
    sortMode: HistorySortMode = HistorySortMode.NEWEST,
    onlyFavorites: Boolean = false,
    now: Long = System.currentTimeMillis(),
    timeZone: TimeZone = TimeZone.getDefault()
): List<ScanResult> {
    val cutoff = cutoffFor(dateFilter, now, timeZone)
    return scans.asSequence()
        .filter { scan ->
            (category == null || scan.category == category) &&
                (cutoff == null || scan.timestamp >= cutoff) &&
                (!onlyFavorites || scan.isFavorite)
        }
        .sortedWith(comparatorFor(sortMode))
        .toList()
}
