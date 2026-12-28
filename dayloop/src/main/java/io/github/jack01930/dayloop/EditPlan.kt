package io.github.jack01930.dayloop

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource as tr
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*

@Composable internal fun EditPlan(
    p: Page, id: Long, vm: PlanModel, back: () -> Unit, archive: (Task) -> Unit,
    selectedDay: Long? = null
) {
    var loaded by remember(id, p.now) { mutableStateOf<PlanEditor?>(null) }
    var failed by remember(id, p.now) { mutableStateOf(false) }
    LaunchedEffect(id, p.now, failed) {
        if (!failed) {
            loaded = vm.loadPlan(id)
            failed = loaded == null
        }
    }
    val editor = loaded
    val first = selectedDay ?: editor?.next
    if (editor == null || first == null || !editor.scheduled(first)) {
        Heading(tr(R.string.edit_task), back)
        if (failed) {
            Text(tr(R.string.storage))
            TextButton({ failed = false }) { Text(tr(R.string.retry)) }
        } else if (editor != null) Text(tr(R.string.plan_changed))
        else LinearProgressIndicator(Modifier.fillMaxWidth())
        return
    }
    var day by rememberSaveable(id, first) { mutableLongStateOf(first) }
    var scope by rememberSaveable(id) {
        mutableStateOf(if (editor.scoped) EditScope.FROM else EditScope.WHOLE)
    }
    var pick by rememberSaveable { mutableStateOf<PlanAction?>(null) }
    var preview by remember { mutableStateOf<PlanChange?>(null) }
    val context = LocalContext.current
    val stored = remember(editor, day) { editor.at(day) }
    val shown = remember(stored, context) { StarterLabels(context).display(stored) }
    var form by rememberSaveable(id) {
        mutableStateOf(TaskDraft(stored.category, stored.icon, schedule = ScheduleDraft.from(editor.spec)))
    }
    val editable = !vm.savingTask && !p.locked && !LocalMedia.current.busy
    Heading(tr(R.string.edit_task), back) {
        Spacer(Modifier.weight(1f))
        Button({
            val schedule = if (scope == EditScope.DAY) editor.spec else form.schedule.spec()
            preview = PlanChange(editor, PlanAction.SAVE, day, scope, form.applyTo(stored), schedule)
        }, enabled = editable && (form.title ?: shown.title).isNotBlank()) { Text(tr(R.string.save)) }
    }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (!editor.single) CardBox {
            if (editor.scoped) {
                DateField(tr(R.string.effective_day), planDate(day)) { pick = PlanAction.SAVE }
                Segments(listOf(tr(R.string.only_day), tr(R.string.from_day)),
                    if (scope == EditScope.DAY) 0 else 1, Color(0xFF7241C9)) {
                    scope = if (it == 0) EditScope.DAY else EditScope.FROM
                }
            } else {
                Text(tr(R.string.whole_plan), fontWeight = FontWeight.Bold)
                Text(tr(R.string.shared_edit), color = Muted, fontSize = 14.sp)
            }
        }
        TaskFields(p, shown, form, scope != EditScope.DAY) { form = it }
        CardBox {
            Text(tr(R.string.saved_plan), fontWeight = FontWeight.Bold)
            if (!editor.scoped && !editor.single) {
                DateField(tr(R.string.execution_day), planDate(day)) { pick = PlanAction.SAVE }
            }
            TextButton({ preview = PlanChange(editor, PlanAction.REMOVE, day) }, enabled = editable) {
                Text(tr(R.string.remove_day, planDate(day)))
            }
            if (!editor.single) TextButton({ pick = PlanAction.END }, enabled = editable) {
                Text(tr(R.string.end_plan))
            }
            HorizontalDivider(color = Mist)
            TextButton({ archive(p.tasks.first { it.id == id }) }, enabled = editable) {
                Text(tr(R.string.archive_task))
            }
            if (editor.canDelete) TextButton({ preview = PlanChange(editor, PlanAction.DELETE, day) },
                enabled = editable) { Text(tr(R.string.delete_plan)) }
        }
    }
    pick?.let { action ->
        val title = if (action == PlanAction.END) R.string.last_day else R.string.execution_day
        ExecutionDatePicker(editor, day, title, { pick = null }) { selected ->
            if (action == PlanAction.END) {
                preview = PlanChange(editor, action, selected, spec = editor.endAt(selected))
            } else if (day != selected) {
                val target = editor.at(selected)
                form = form.copy(category = if (form.category == stored.category) target.category else form.category,
                    icon = if (form.icon == stored.icon) target.icon else form.icon)
                day = selected
            }
            pick = null
        }
    }
    preview?.let { request ->
        ChangePreview(request, editable, { preview = null }) { undo ->
            preview = null
            vm.submitChange(request, undo, back)
        }
    }
}

@Composable private fun dates(days: Collection<Long>) = days.sorted().map { planDate(it) }.joinToString(" · ")

@Composable private fun range(start: Long, end: Long?): String = when (end) {
    null -> tr(R.string.since_date, planDate(start))
    start -> planDate(start)
    else -> tr(R.string.date_span, planDate(start), planDate(end))
}

@Composable internal fun affected(spec: ScheduleSpec, from: Long, removed: Set<Long>): String {
    val first = maxOf(from, spec.startDay)
    if (spec.kind == ScheduleKind.DATES) {
        val days = spec.dates.filter { it >= first && it !in removed }
        return if (days.isEmpty()) tr(R.string.no_dates) else dates(days)
    }
    if (spec.endDay != null && first > spec.endDay) return tr(R.string.no_dates)
    val excluded = removed.filter { it >= first && spec.includes(it) }
    return range(first, spec.endDay) + if (excluded.isEmpty()) "" else "\n" + tr(R.string.excluding, dates(excluded))
}

@Composable internal fun UndoDetails(undo: UndoPreview) {
    Text(tr(R.string.undo_impact, planDate(undo.source.day)))
    Text(undo.dates?.let { dates(it) } ?: range(undo.source.day, undo.endDay))
    if (undo.excluded.isNotEmpty()) Text(tr(R.string.excluding, dates(undo.excluded)))
}

@Composable private fun ChangePreview(
    change: PlanChange, enabled: Boolean, cancel: () -> Unit, submit: (UndoPreview?) -> Unit
) {
    var second by remember(change) { mutableStateOf(false) }
    val undo = change.undo
    val editor = change.editor
    val removed = editor.exceptions.filter { it.cancelled }.mapTo(mutableSetOf()) { it.day }
    val blocked = !change.valid || change.conflicts.isNotEmpty()
    val title = when {
        second -> R.string.undo_shared
        change.action == PlanAction.DELETE -> R.string.delete_plan
        change.action == PlanAction.END -> R.string.end_plan
        change.action == PlanAction.REMOVE -> R.string.remove_one
        else -> R.string.review_changes
    }
    PlanAlertDialog(onDismissRequest = cancel, title = { Text(tr(title)) }, text = {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (second && undo != null) {
                UndoDetails(undo)
            } else {
                when (change.action) {
                    PlanAction.DELETE -> {
                        Text(tr(R.string.delete_warning))
                        Text(affected(editor.spec, editor.spec.startDay, removed))
                    }
                    PlanAction.REMOVE -> Text(tr(R.string.remove_day, planDate(change.day)))
                    PlanAction.END -> {
                        Text(tr(R.string.end_impact, planDate(change.day)))
                        Text(tr(R.string.stops, affected(editor.spec, change.day + 1, removed)))
                    }
                    PlanAction.SAVE -> {
                        val from = if (change.scope == EditScope.FROM) change.day else minOf(
                            editor.spec.startDay, change.spec.startDay)
                        if (change.scope == EditScope.DAY) Text(tr(R.string.applies_on, planDate(change.day)))
                        else {
                            if (change.spec != editor.spec)
                                Text(tr(R.string.previous_dates, affected(editor.spec, from, removed)))
                            Text(tr(R.string.applies_on, affected(change.spec, from, removed)))
                            val exceptions = editor.exceptions.filter {
                                !it.cancelled && it.day > change.day && change.spec.includes(it.day)
                            }
                            if (exceptions.isNotEmpty()) Text(tr(R.string.kept_exceptions, dates(exceptions.map { it.day })))
                            val replaced = editor.revisions.map { it.day }.filter { it > change.day }
                            if (change.contentChanged && replaced.isNotEmpty()) {
                                Text(tr(R.string.replace_revisions, dates(replaced)))
                            }
                        }
                    }
                }
                if (!change.valid) Text(tr(R.string.prefix_warning), color = MaterialTheme.colorScheme.error)
                if (change.conflicts.isNotEmpty()) {
                    Text(tr(R.string.plan_has_records), color = MaterialTheme.colorScheme.error)
                    Text(dates(change.conflicts))
                } else if (change.touched.isNotEmpty()) Text(tr(R.string.keep_records, dates(change.touched)))
                if (undo != null && !blocked) Text(tr(R.string.needs_undo, planDate(undo.source.day)))
            }
        }
    }, dismissButton = { TextButton(cancel) { Text(tr(R.string.cancel)) } }, confirmButton = {
        if (!blocked) TextButton({
            if (!second && undo != null) second = true else submit(undo)
        }, enabled = enabled) {
            Text(tr(when {
                second -> R.string.confirm_undo_change
                undo != null -> R.string.review_undo
                change.action == PlanAction.DELETE -> R.string.delete_plan
                else -> R.string.confirm_change
            }))
        }
    })
}
