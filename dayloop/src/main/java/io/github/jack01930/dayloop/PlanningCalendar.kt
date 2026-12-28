package io.github.jack01930.dayloop

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource as tr
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

// Monday through Sunday, including any visible dates in adjacent months.
internal fun calendarGrid(date: LocalDate): LongRange {
    val first = date.withDayOfMonth(1)
    val last = date.withDayOfMonth(date.lengthOfMonth())
    return (first.toEpochDay() - first.dayOfWeek.value + 1)..(last.toEpochDay() + 7 - last.dayOfWeek.value)
}

internal fun inMonth(day: Long, month: YearMonth): Long =
    month.atDay(minOf(LocalDate.ofEpochDay(day).dayOfMonth, month.lengthOfMonth())).toEpochDay()

internal fun calendarDraft(day: Long, now: Long) =
    ScheduleDraft(DateMode.SINGLE, day, completedDay = day.takeIf { it < now })

internal data class CalendarMark(val progress: Progress? = null, val count: Int? = null)

internal fun calendarMark(day: Long, now: Long, rows: List<Mark>): CalendarMark {
    val totals = ProgressCalculator.forDay(rows)
    return CalendarMark(totals.overall.takeIf { day < now && it.total > 0 },
        totals.plannedCustomCount.takeIf { day > now && it > 0 })
}

@Composable internal fun PlanningCalendar(p: Page, select: (Long) -> Unit) {
    val selected = LocalDate.ofEpochDay(p.day)
    val month = YearMonth.from(selected)
    val grid = calendarGrid(selected)
    val marks = remember(p.marks, p.now) {
        p.marks.groupBy { it.day }.mapValues { (day, rows) -> calendarMark(day, p.now, rows) }
    }
    var jumping by rememberSaveable { mutableStateOf(false) }
    val title = selected.format(DateTimeFormatter.ofPattern(tr(R.string.month_year), LocalConfiguration.current.locales[0]))
    val changeMonth by rememberUpdatedState<(Long) -> Unit> { offset ->
        val target = month.plusMonths(offset)
        if (target.year in 1..9999) select(inMonth(p.day, target))
    }
    CardBox(Modifier.pointerInput(month) {
        var drag = 0f
        detectHorizontalDragGestures(
            onDragStart = { drag = 0f },
            onDragEnd = {
                val threshold = 44.dp.toPx()
                if (drag < -threshold) changeMonth(1)
                if (drag > threshold) changeMonth(-1)
            }
        ) { event, distance -> event.consume(); drag += distance }
    }) {
        Row(Modifier.fillMaxWidth().background(Pink, rounded), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween) {
            IconButton({ changeMonth(-1) }, enabled = month != YearMonth.of(1, 1)) {
                Icon(Icons.Rounded.ChevronLeft, tr(R.string.prev_month))
            }
            Row(Modifier.clip(rounded).clickable(onClickLabel = tr(R.string.choose_month)) { jumping = true }
                .heightIn(min = 46.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(title, fontWeight = FontWeight.Bold)
                Icon(Icons.Rounded.ArrowDropDown, null)
            }
            IconButton({ changeMonth(1) }, enabled = month != YearMonth.of(9999, 12)) {
                Icon(Icons.Rounded.ChevronRight, tr(R.string.next_month))
            }
        }
        Column {
            WeekHeader()
            for (week in grid step 7) Row {
                repeat(7) { index ->
                    val day = week + index
                    val date = LocalDate.ofEpochDay(day)
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        if (date.year in 1..9999) CalendarDay(date, p.day, p.now, date.month == selected.month,
                            marks[day] ?: CalendarMark()) { select(day) }
                    }
                }
            }
        }
    }
    if (jumping) MonthPicker(month, { jumping = false }) {
        jumping = false
        select(inMonth(p.day, it))
    }
}

@Composable private fun CalendarDay(
    date: LocalDate, selected: Long, now: Long, currentMonth: Boolean, mark: CalendarMark, select: () -> Unit
) {
    val day = date.toEpochDay()
    val active = day == selected
    val today = day == now
    val progress = mark.progress
    val count = mark.count
    val label = listOfNotNull(planDate(day), if (today) tr(R.string.today) else null,
        progress?.let { tr(R.string.calendar_progress, (100 * it.ratio).roundToInt()) },
        count?.let { pluralStringResource(R.plurals.planned_tasks, it, it) }).joinToString(", ")
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).selectable(active, onClick = select)
        .semantics { contentDescription = label }.heightIn(min = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(34.dp), contentAlignment = Alignment.Center) {
            if (progress != null) Canvas(Modifier.fillMaxSize().padding(1.dp)) {
                val width = 2.dp.toPx()
                val tint = Coral.copy(alpha = if (currentMonth) 1f else .45f)
                drawCircle(tint.copy(alpha = .16f), style = Stroke(width))
                drawArc(tint, -90f, progress.ratio * 360f, false, style = Stroke(width, cap = StrokeCap.Round))
            }
            Box(Modifier.size(if (progress != null) 27.dp else 32.dp)
                .then(if (active) Modifier.background(Coral, CircleShape)
                    else if (today) Modifier.border(2.dp, Coral, CircleShape) else Modifier),
                contentAlignment = Alignment.Center) {
                Text(date.dayOfMonth.toString(), fontSize = 14.sp, maxLines = 1,
                    fontWeight = if (active || today) FontWeight.Bold else FontWeight.Normal,
                    color = when {
                        active -> Color.White
                        today -> Color(0xFFC63535)
                        !currentMonth -> Muted.copy(alpha = .58f)
                        else -> Ink
                    })
            }
        }
        if (count != null) Text(count.toString(), fontWeight = FontWeight.Bold, fontSize = 11.sp,
            lineHeight = 13.sp, color = Color(0xFF7241C9).copy(alpha = if (currentMonth) 1f else .58f))
    }
}

@Composable private fun MonthPicker(initial: YearMonth, dismiss: () -> Unit, choose: (YearMonth) -> Unit) {
    var year by rememberSaveable { mutableIntStateOf(initial.year) }
    var years by rememberSaveable { mutableStateOf(false) }
    val locale = LocalConfiguration.current.locales[0]
    PlanAlertDialog(onDismissRequest = dismiss, title = {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            IconButton({ year-- }, enabled = year > 1) { Icon(Icons.Rounded.ChevronLeft, tr(R.string.previous_year)) }
            TextButton({ years = !years }) {
                Text(year.toString(), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                Icon(if (years) Icons.Rounded.ArrowDropUp else Icons.Rounded.ArrowDropDown, tr(R.string.choose_year))
            }
            IconButton({ year++ }, enabled = year < 9999) { Icon(Icons.Rounded.ChevronRight, tr(R.string.next_year)) }
        }
    }, text = {
        key(years, year) {
            val state = rememberLazyGridState(if (years) (year - 5).coerceAtLeast(0) else 0)
            LazyVerticalGrid(GridCells.Fixed(3), state = state, modifier = Modifier.heightIn(max = 216.dp)) {
                items(if (years) 9999 else 12) { index ->
                    val number = index + 1
                    val active = if (years) number == year else number == initial.monthValue && year == initial.year
                    val name = if (years) number.toString() else YearMonth.of(year, number)
                        .format(DateTimeFormatter.ofPattern(tr(R.string.month_short), locale))
                    TextButton({
                        if (years) { year = number; years = false } else choose(YearMonth.of(year, number))
                    }, colors = ButtonDefaults.textButtonColors(
                        containerColor = if (active) Pink else Color.Transparent,
                        contentColor = if (active) Color(0xFFC63535) else Ink)) { Text(name) }
                }
            }
        }
    }, confirmButton = { TextButton(dismiss) { Text(tr(R.string.cancel)) } })
}
