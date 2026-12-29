package io.github.jack01930.dayloop

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.*
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.stringResource as tr
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.abs

@Composable private fun shortDate(day: Long, now: Long): String {
    val date = LocalDate.ofEpochDay(day)
    if (date.year != LocalDate.ofEpochDay(now).year) return planDate(day)
    return date.format(DateTimeFormatter.ofPattern(tr(R.string.quick_date_pattern), LocalConfiguration.current.locales[0]))
}

@Composable private fun addLabel(day: Long, now: Long): String = when {
    day == now -> tr(R.string.quick_today)
    day == now + 1 && LocalDate.ofEpochDay(day).year == LocalDate.ofEpochDay(now).year ->
        tr(R.string.quick_tomorrow)
    else -> tr(R.string.quick_date, shortDate(day, now))
}

// Count distance in one direction. Overscroll and tiny changes of direction never toggle the button.
internal class QuickScroll(private val threshold: Float) : NestedScrollConnection {
    var visible by mutableStateOf(true)
        private set
    private var travel = 0f

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (travel * consumed.y < 0) travel = 0f
        travel += consumed.y
        if (abs(travel) >= threshold) {
            visible = travel > 0
            travel = 0f
        }
        return Offset.Zero
    }
}

@Composable internal fun QuickAddList(
    modifier: Modifier, list: LazyListState, p: Page, calendar: Boolean, vm: PlanModel,
    viewDay: (Long) -> Unit, content: LazyListScope.() -> Unit
) {
    val day = if (calendar) p.day else p.now
    val density = LocalDensity.current
    val scroll = remember(day, list, density) { QuickScroll(with(density) { 24.dp.toPx() }) }
    var reserve by remember(density) { mutableStateOf(68.dp) }
    val atEnd by remember(list, density) {
        derivedStateOf {
            val layout = list.layoutInfo
            val last = layout.visibleItemsInfo.lastOrNull()
            last != null && last.index == layout.totalItemsCount - 1 &&
                last.offset + last.size <= layout.viewportEndOffset - with(density) { reserve.roundToPx() }
        }
    }
    val show = p.entries.isEmpty() || !list.canScrollBackward || !list.canScrollForward || atEnd || scroll.visible
    val host = remember { SnackbarHostState() }
    val added = vm.addedDay
    if (added != null && vm.quick == null) {
        val message = tr(R.string.added_date, shortDate(added, p.now))
        val action = tr(R.string.view_added)
        LaunchedEffect(added) {
            val result = host.showSnackbar(message, action, duration = SnackbarDuration.Long)
            vm.clearAddResult()
            if (result == SnackbarResult.ActionPerformed) viewDay(added)
        }
    }
    if (vm.revealNewTask && vm.quick == null) {
        LaunchedEffect(Unit) {
            // New tasks are appended after the existing ones. Wait for the refreshed list to lay out.
            withFrameNanos { }
            if (list.canScrollForward) list.scrollToItem((list.layoutInfo.totalItemsCount - 1).coerceAtLeast(0))
            vm.clearAddResult()
        }
    }
    Box(modifier) {
        LazyColumn(Modifier.fillMaxSize().nestedScroll(scroll), state = list,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = reserve + 12.dp), content = content)
        Column(Modifier.align(Alignment.BottomCenter)) {
            SnackbarHost(host)
            AnimatedVisibility(show, enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut()) {
                Box(Modifier.fillMaxWidth().onSizeChanged { reserve = with(density) { it.height.toDp() } }
                    .background(Brush.verticalGradient(0f to Color.Transparent, .24f to Paper, 1f to Paper))
                    .padding(vertical = 8.dp)) {
                    Button({ vm.openQuick(day) }, enabled = !p.locked && !vm.savingTask,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                        shape = rounded, colors = ButtonDefaults.buttonColors(containerColor = Coral),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp)) {
                        Icon(Icons.Rounded.Add, null)
                        Spacer(Modifier.width(6.dp))
                        Text(addLabel(day, p.now), fontSize = 16.sp, fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable internal fun QuickAddSheet(p: Page, request: QuickDraft, vm: PlanModel) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true,
        confirmValueChange = { it != SheetValue.Hidden || !vm.savingTask })
    ModalBottomSheet(onDismissRequest = vm::dismissQuick, sheetState = state, containerColor = Paper,
        contentWindowInsets = { WindowInsets.safeDrawing }, dragHandle = null) {
        CompositionLocalProvider(LocalContext provides context, LocalConfiguration provides configuration) {
            key(request.requestId) {
                QuickForm(p, request, vm)
            }
        }
    }
}

@Composable private fun QuickForm(p: Page, request: QuickDraft, vm: PlanModel) {
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val enabled = !p.locked && !vm.savingTask && !request.form.title.isNullOrBlank()
    val blank = remember { Task(title = "", detail = "", category = request.form.category, icon = 0, daily = false) }
    LaunchedEffect(Unit) {
        focus.requestFocus()
        keyboard?.show()
    }
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        // Keep the focused field mounted when the keyboard changes the available height.
        val short = maxHeight < 220.dp
        val sideActions = short && maxWidth >= 420.dp
        val date = shortDate(request.form.schedule.start, p.now)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                if (!short) {
                    Row(Modifier.fillMaxWidth().padding(start = 6.dp, top = 6.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Text(tr(R.string.new_task), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Text(date, Modifier.weight(1f).padding(start = 12.dp),
                            color = Muted, fontSize = 14.sp)
                        TextButton(vm::dismissQuick, enabled = !vm.savingTask) { Text(tr(R.string.cancel)) }
                    }
                }
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (p.locked) Text(tr(R.string.rollback), color = Color.Red)
                    vm.addedDay?.let { Text(tr(R.string.added_date, shortDate(it, p.now)), color = Muted) }
                    TaskFields(p, blank, request.form, quickFocus = focus, quickDate = date.takeIf { short },
                        update = vm::editQuick)
                    if (short && !sideActions) QuickActions(vm, enabled, compact = true)
                }
                if (!short) QuickActions(vm, enabled)
            }
            if (sideActions) {
                Spacer(Modifier.width(8.dp))
                Column(Modifier.width(208.dp).verticalScroll(rememberScrollState())) {
                    QuickActions(vm, enabled, compact = true)
                }
            }
        }
    }
}

@Composable private fun QuickActions(vm: PlanModel, enabled: Boolean, compact: Boolean = false) {
    val next: @Composable (Modifier) -> Unit = { modifier ->
        OutlinedButton({ vm.saveQuick(true) }, modifier.heightIn(min = 50.dp),
            enabled = enabled, shape = rounded, contentPadding = PaddingValues(4.dp)) {
            Text(tr(R.string.save_next), textAlign = TextAlign.Center)
        }
    }
    if (compact) next(Modifier.fillMaxWidth())
    Row(Modifier.fillMaxWidth().padding(vertical = if (compact) 2.dp else 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        if (compact) {
            TextButton(vm::dismissQuick, Modifier.weight(1f), enabled = !vm.savingTask) { Text(tr(R.string.cancel)) }
        } else next(Modifier.weight(1.35f))
        Button({ vm.saveQuick(false) }, Modifier.weight(1f).heightIn(min = 50.dp),
            enabled = enabled, shape = rounded, contentPadding = PaddingValues(4.dp)) { Text(tr(R.string.save)) }
    }
}
