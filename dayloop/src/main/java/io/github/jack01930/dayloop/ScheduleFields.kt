package io.github.jack01930.dayloop

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource as tr
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable internal fun planDate(day: Long): String {
    val format = DateTimeFormatter.ofPattern(tr(R.string.schedule_date_pattern), LocalConfiguration.current.locales[0])
    return LocalDate.ofEpochDay(day).format(format)
}

@Composable internal fun scheduleSummary(row: TaskSchedule): String {
    val first = planDate(row.startDay)
    val dates = when {
        row.endDay == null -> tr(R.string.since_date, first)
        row.endDay == row.startDay -> first
        row.kind == ScheduleKind.DATES -> tr(R.string.selected_days) + " · " + tr(R.string.since_date, first)
        else -> tr(R.string.date_span, first, planDate(row.endDay))
    }
    val rule = when {
        row.kind == ScheduleKind.DAILY -> tr(R.string.daily_repeat)
        row.startDay == row.endDay -> tr(R.string.custom_dates)
        row.completionMode == CompletionMode.ONCE -> tr(R.string.once_short)
        else -> tr(R.string.per_day_short)
    }
    return "$rule · $dates"
}

@Composable internal fun Segments(
    labels: List<String>, selected: Int, accent: Color, choose: (Int) -> Unit
) {
    val measurer = rememberTextMeasurer()
    val style = LocalTextStyle.current.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold)
    val inset = 3.dp
    BoxWithConstraints(Modifier.fillMaxWidth().selectableGroup().background(Mist, RoundedCornerShape(14.dp)).padding(4.dp)) {
        // Reserve the selected width for every option so a tap never moves the next target.
        val widest = labels.maxOf { measurer.measure(it, style, softWrap = false).size.width }
        val cellWidth = widest + 2 * with(LocalDensity.current) { inset.roundToPx() }
        val columns = (constraints.maxWidth / cellWidth).coerceIn(1, labels.size)
        FlowRow(Modifier.fillMaxWidth(), maxItemsInEachRow = columns) {
            labels.forEachIndexed { i, label ->
                val active = i == selected
                Box(Modifier.weight(1f).clip(RoundedCornerShape(11.dp))
                    .background(if (active) Color.White else Color.Transparent)
                    .selectable(active, role = Role.RadioButton, onClick = { choose(i) })
                    .heightIn(min = 42.dp).padding(horizontal = inset, vertical = 6.dp),
                    contentAlignment = Alignment.Center) {
                    Text(label, style = style, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) accent else Muted, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable internal fun DateField(label: String, value: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick)
        .heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.CalendarMonth, null, tint = Muted, modifier = Modifier.size(20.dp))
        FlowRow(Modifier.weight(1f).padding(start = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, Modifier.padding(end = 10.dp), color = Ink, fontSize = 15.sp)
            Text(value, color = Muted, fontSize = 14.sp)
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = Muted)
    }
}

private enum class DateFieldType { START, END, SINGLE, MULTIPLE, COMPLETION }

@Composable internal fun ScheduleFields(
    draft: ScheduleDraft, now: Long, creating: Boolean, update: (ScheduleDraft) -> Unit
) {
    var field by rememberSaveable { mutableStateOf<DateFieldType?>(null) }
    val daily = draft.mode == DateMode.DAILY
    val accent = if (daily) Color(0xFFC63535) else Color(0xFF7241C9)
    CardBox {
        Text(tr(R.string.schedule_label), fontWeight = FontWeight.Bold)
        Segments(listOf(tr(R.string.daily_repeat), tr(R.string.custom_dates)), if (daily) 0 else 1, accent) {
            if ((it == 0) != daily) update(draft.switchTo(if (it == 0) DateMode.DAILY else DateMode.SINGLE))
        }
        if (!daily) {
            val modes = listOf(DateMode.SINGLE, DateMode.RANGE, DateMode.MULTIPLE)
            Segments(listOf(tr(R.string.one_date), tr(R.string.range_dates), tr(R.string.multiple_dates)),
                modes.indexOf(draft.mode), accent) { update(draft.switchTo(modes[it])) }
        }
        when (draft.mode) {
            DateMode.SINGLE -> DateField(tr(R.string.on_date), planDate(draft.start)) { field = DateFieldType.SINGLE }
            DateMode.MULTIPLE -> {
                val summary = if (draft.days.size == 1) planDate(draft.start)
                    else pluralStringResource(R.plurals.days_count, draft.days.size, draft.days.size)
                DateField(tr(R.string.selected_days), summary) { field = DateFieldType.MULTIPLE }
                if (draft.days.size > 1) {
                    val dates = draft.days.take(5).map { planDate(it) }.joinToString(" · ")
                    Text(if (draft.days.size > 5) "$dates …" else dates, fontSize = 13.sp, color = Muted)
                }
            }
            else -> {
                DateField(tr(R.string.start_date), planDate(draft.start)) { field = DateFieldType.START }
                HorizontalDivider(color = Mist)
                DateField(tr(R.string.end_date), draft.end?.let { planDate(it) } ?: tr(R.string.no_end)) {
                    field = DateFieldType.END
                }
            }
        }
        if (draft.multiple) {
            HorizontalDivider(color = Mist)
            Text(tr(R.string.completion_label), fontWeight = FontWeight.Bold)
            Column(Modifier.selectableGroup()) {
                CompletionMode.entries.forEach { choice ->
                    val active = choice == draft.completion
                    Row(Modifier.fillMaxWidth().selectable(active, role = Role.RadioButton) {
                        if (!active) update(draft.copy(completion = choice, completedDay = null))
                    }.heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(active, null, colors = RadioButtonDefaults.colors(selectedColor = accent))
                        Text(tr(if (choice == CompletionMode.ONCE) R.string.once else R.string.per_day),
                            Modifier.padding(start = 10.dp), fontSize = 15.sp)
                    }
                }
            }
            if (draft.completion == CompletionMode.ONCE) Text(tr(R.string.once_hint), color = Muted, fontSize = 13.sp)
        }
        if (creating && draft.canCheck) {
            HorizontalDivider(color = Mist)
            Row(Modifier.fillMaxWidth().toggleable(draft.completedDay != null, role = Role.Checkbox) { checked ->
                if (checked && draft.multiple) field = DateFieldType.COMPLETION
                else update(draft.copy(completedDay = if (checked) draft.start else null))
            }.heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(draft.completedDay != null, null, colors = CheckboxDefaults.colors(checkedColor = accent))
                Text(tr(R.string.mark_created_done), Modifier.padding(start = 10.dp))
            }
            if (draft.multiple && draft.completedDay != null) {
                DateField(tr(R.string.completed_on), planDate(draft.completedDay)) { field = DateFieldType.COMPLETION }
                Text(tr(R.string.applies_on, affected(draft.spec(), draft.completedDay, emptySet())),
                    color = Muted, fontSize = 13.sp)
            }
        }
        if (!creating) Text(tr(R.string.schedule_history), fontSize = 13.sp, color = Muted)
    }
    field?.let { target ->
        ScheduleCalendar(draft, target, now, dismiss = { field = null }) {
            if (it != draft) update(it)
            field = null
        }
    }
}

@Composable internal fun ExecutionDatePicker(
    editor: PlanEditor, initial: Long, title: Int, dismiss: () -> Unit, select: (Long) -> Unit
) {
    ScheduleCalendar(ScheduleDraft(DateMode.SINGLE, initial), DateFieldType.SINGLE, editor.now,
        title, editor::scheduled, dismiss) { select(it.start) }
}

@Composable private fun DateDialog(dismiss: () -> Unit, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    Dialog(onDismissRequest = dismiss) {
        CompositionLocalProvider(LocalContext provides context, LocalConfiguration provides configuration, content = content)
    }
}

@Composable private fun ScheduleCalendar(
    draft: ScheduleDraft, field: DateFieldType, now: Long,
    heading: Int? = null, selectableDay: (Long) -> Boolean = { true },
    dismiss: () -> Unit, accept: (ScheduleDraft) -> Unit
) {
    val multi = field == DateFieldType.MULTIPLE
    val initial = when (field) {
        DateFieldType.END -> draft.end ?: maxOf(now, draft.start)
        DateFieldType.COMPLETION -> draft.completedDay ?: now.takeIf(draft::includes) ?: draft.start
        else -> draft.start
    }
    var month by rememberSaveable { mutableLongStateOf(LocalDate.ofEpochDay(initial).withDayOfMonth(1).toEpochDay()) }
    var selected by rememberSaveable { mutableStateOf(if (multi) draft.days.toLongArray() else longArrayOf(initial)) }
    val first = LocalDate.ofEpochDay(month)
    val title = when (field) {
        DateFieldType.START -> R.string.pick_start
        DateFieldType.END -> R.string.pick_end
        DateFieldType.SINGLE -> R.string.on_date
        DateFieldType.MULTIPLE -> R.string.pick_days
        DateFieldType.COMPLETION -> R.string.choose_completion
    }
    val accent = if (draft.mode == DateMode.DAILY) Color(0xFFC63535) else Color(0xFF7241C9)
    val label = first.format(DateTimeFormatter.ofPattern(tr(R.string.month_year), LocalConfiguration.current.locales[0]))
    DateDialog(dismiss) {
        Surface(shape = RoundedCornerShape(22.dp), color = Color.White) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(14.dp)) {
                Text(tr(heading ?: title), Modifier.padding(6.dp), fontWeight = FontWeight.Bold, fontSize = 19.sp)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    IconButton({ month = first.minusMonths(1).toEpochDay() }) {
                        Icon(Icons.Rounded.ChevronLeft, tr(R.string.prev_month))
                    }
                    Text(label, fontWeight = FontWeight.Bold)
                    IconButton({ month = first.plusMonths(1).toEpochDay() }) {
                        Icon(Icons.Rounded.ChevronRight, tr(R.string.next_month))
                    }
                }
                MonthGrid(first) { day ->
                    val enabled = when (field) {
                        DateFieldType.END -> day >= draft.start
                        DateFieldType.COMPLETION -> draft.includes(day)
                        else -> selectableDay(day)
                    }
                    val active = day in selected
                    val description = planDate(day)
                    Box(Modifier.aspectRatio(1f).padding(1.dp).clip(CircleShape)
                        .background(if (active) accent else Color.Transparent)
                        .then(if (day == now && !active) Modifier.border(1.dp, accent, CircleShape) else Modifier)
                        .semantics { contentDescription = description }
                        .selectable(active, enabled = enabled) {
                            selected = when {
                                !multi -> longArrayOf(day)
                                active -> selected.filterNot { it == day }.toLongArray()
                                else -> selected + day
                            }
                        }, contentAlignment = Alignment.Center) {
                        Text(LocalDate.ofEpochDay(day).dayOfMonth.toString(), fontSize = 14.sp,
                            color = when { active -> Color.White; enabled -> Ink; else -> Color.LightGray })
                    }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (multi) Text(pluralStringResource(R.plurals.days_count, selected.size, selected.size),
                        color = Muted, fontSize = 13.sp)
                    if (field == DateFieldType.END) {
                        TextButton({ accept(draft.withBounds(draft.start, null)) }) { Text(tr(R.string.no_end)) }
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(dismiss) { Text(tr(R.string.cancel)) }
                    TextButton({
                        val day = selected.first()
                        accept(when (field) {
                            DateFieldType.START -> draft.withBounds(day, draft.end?.coerceAtLeast(day))
                            DateFieldType.END -> draft.withBounds(draft.start, day)
                            DateFieldType.SINGLE -> if (day == draft.start) draft else ScheduleDraft(DateMode.SINGLE, day)
                            DateFieldType.MULTIPLE -> draft.withDates(selected.toList())
                            DateFieldType.COMPLETION -> draft.copy(completedDay = day)
                        })
                    }, enabled = selected.isNotEmpty()) { Text(tr(R.string.ok)) }
                }
            }
        }
    }
}
