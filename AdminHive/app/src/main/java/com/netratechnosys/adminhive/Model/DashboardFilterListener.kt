package com.netratechnosys.adminhive.Model

interface DashboardFilterListener {

    fun onDateFilterSelected(type: DateFilterType)

    fun onEventFilterSelected(eventType: String?)

    fun onClearFilters()
}

//enum class DateFilterType {
//    TODAY,
//    THIS_WEEK,
//    THIS_MONTH,
//    THIS_YEAR
//}

enum class DateFilterType(val displayText: String) {
    TODAY("Today"),
    THIS_WEEK("This Week"),
    THIS_MONTH("This Month"),
    THIS_YEAR("This Year")
}

