import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.text.style.ForegroundColorSpan
import androidx.core.content.ContextCompat
import com.prolificinteractive.materialcalendarview.*
import com.netratechnosys.eventhive.R

class SelectedDayDecorator(
    private val dates: List<CalendarDay>,
    private val context: Context
) : DayViewDecorator {

    override fun shouldDecorate(day: CalendarDay): Boolean {
        return dates.contains(day)
    }

    override fun decorate(view: DayViewFacade) {
        val drawable = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(
                ContextCompat.getColor(context, R.color.calendar_purple)
            )
        }

        view.setBackgroundDrawable(drawable)
        view.addSpan(
            ForegroundColorSpan(
                ContextCompat.getColor(context, R.color.calendar_text_white)
            )
        )
    }
}
