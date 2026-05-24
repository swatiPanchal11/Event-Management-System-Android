import android.content.Context
import android.graphics.drawable.GradientDrawable
import androidx.core.content.ContextCompat
import com.prolificinteractive.materialcalendarview.*
import com.netratechnosys.eventhive.R

class RangeDecorator(
    private val dates: List<CalendarDay>,
    private val context: Context
) : DayViewDecorator {

    override fun shouldDecorate(day: CalendarDay): Boolean {
        return dates.contains(day)
    }

    override fun decorate(view: DayViewFacade) {
        val drawable = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 20f
            setColor(
                ContextCompat.getColor(context, R.color.calendar_purple_light)
            )
        }
        view.setBackgroundDrawable(drawable)
    }
}
