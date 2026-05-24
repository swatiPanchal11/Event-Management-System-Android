package com.netratechnosys.eventhive.Model

import com.prolificinteractive.materialcalendarview.CalendarDay

data class EventFilter(
    var dateRange: Pair<CalendarDay?, CalendarDay?>? = null,
    var location: String? = null,
    var category: String? = "All" // default to All
)
