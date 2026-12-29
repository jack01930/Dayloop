package io.github.jack01930.dayloop

import androidx.compose.ui.res.stringResource as tr
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import java.time.*
import kotlin.math.roundToInt
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.delay

@Composable fun ActionRow(label:String,icon:ImageVector,c:Color,count:Int,action:()->Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick=action).padding(vertical=9.dp),verticalAlignment=Alignment.CenterVertically) {
        Box(Modifier.size(40.dp).background(c.copy(.14f),RoundedCornerShape(12.dp)),Alignment.Center) {
            Icon(icon,null,tint=c)
        }
        Text(label,Modifier.weight(1f).padding(start=12.dp),fontSize=17.sp,fontWeight=FontWeight.SemiBold)
        Text(count.toString(),color=Muted)
        Icon(Icons.Rounded.ChevronRight,null,tint=Muted)
    }
}
@Composable fun Dashboard(p:Page,go:(String,Long)->Unit) {
    val active=p.tasks.filterNot { it.archived }
    CardBox {
        ActionRow(tr(R.string.tasks),Icons.Rounded.AssignmentTurnedIn,Coral,active.size) {go("tasks",0)}
        ActionRow(tr(R.string.categories),Icons.Rounded.Layers,Purple,p.groups.size) {go("groups",0)}
        ActionRow(tr(R.string.archived),Icons.Rounded.Inventory2,Muted,p.tasks.size-active.size) {go("archive",0)}
    }
    Text(tr(R.string.overview),Modifier.padding(8.dp),fontWeight=FontWeight.Bold,fontSize=21.sp)
    Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        listOf(true,false).forEach { daily ->
            val c=if(daily) Coral else Purple
            Column(Modifier.weight(1f).background(c.copy(.11f),rounded).padding(16.dp)) {
                Text(tr(if(daily) R.string.daily_repeat else R.string.custom_dates),color=Ink)
                Text(active.count { it.daily==daily }.toString(),fontSize=32.sp,fontWeight=FontWeight.Black)
            }
        }
    }
    CategoryList(p,go)
    Box(Modifier.fillMaxWidth().padding(vertical=12.dp),contentAlignment=Alignment.Center) {
        Text(tr(R.string.version_label,BuildConfig.VERSION_NAME),color=Muted,fontSize=13.sp)
    }
}
@Composable fun CategoryList(p:Page,go:(String,Long)->Unit) {
    CardBox {
        p.groups.forEach { g ->
            ActionRow(g.name,glyphs[g.icon],palette[g.color],p.tasks.count { !it.archived && it.category==g.id }) {go("group",g.id)}
        }
    }
}
@Composable fun TaskList(
    p: Page, vm: PlanModel, archived: Boolean, go: (String, Long) -> Unit, back: () -> Unit, confirm: (Task) -> Unit
) {
    var status by rememberSaveable { mutableStateOf(if (archived) PlanStatus.ARCHIVED else PlanStatus.ACTIVE) }
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableIntStateOf(0) }
    val rows = remember(p, status, query, filter) {
        p.filteredTasks(status, query, when (filter) { 1 -> true; 2 -> false; else -> null })
    }
    val records = status == PlanStatus.ARCHIVED || status == PlanStatus.ENDED
    val statuses = listOf(tr(R.string.plan_active), tr(R.string.upcoming), tr(R.string.ended), tr(R.string.archived))
    val add = { go(if (filter == 2) "newCustom" else "task", 0) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compact = maxHeight < 390.dp
        val showTabs = maxHeight >= 200.dp
        val narrow = maxWidth < 320.dp * LocalDensity.current.fontScale
        Column(verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 12.dp)) {
            if (!compact) Heading(tr(R.string.tasks), back)
            if (showTabs) {
                TaskStatusTabs(statuses, status.ordinal, narrow) { status = PlanStatus.entries[it] }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (compact) IconButton(back) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, tr(R.string.back)) }
                OutlinedTextField(query, { query = it }, Modifier.weight(1f),
                    placeholder = { Text(tr(R.string.search_tasks), maxLines = 1) }, singleLine = true, shape = rounded,
                    leadingIcon = if (compact && narrow) null else { { Icon(Icons.Rounded.Search, null) } },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (query.isNotEmpty()) IconButton({ query = "" }) {
                                Icon(Icons.Rounded.Close, tr(R.string.clear_search))
                            }
                            ScheduleFilter(filter, compact || narrow) { filter = it }
                        }
                    })
                if (compact) IconButton(add) { Icon(Icons.Rounded.Add, tr(R.string.add_task), tint = Coral) }
            }
            if (rows.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
                    Text(tr(R.string.no_matches), color = Muted)
                }
            } else key(status, filter, query) {
                TaskRows(p, vm, rows, records, go, confirm)
            }
            if (!compact) Button(add, Modifier.fillMaxWidth().height(50.dp), shape = rounded) {
                Text(tr(R.string.add_task))
            }
        }
    }
}

@Composable private fun ScheduleFilter(selected: Int, iconOnly: Boolean, choose: (Int) -> Unit) {
    var menu by remember { mutableStateOf(false) }
    val types = listOf(tr(R.string.all_times), tr(R.string.daily_repeat), tr(R.string.custom_dates))
    Box {
        if (iconOnly) {
            IconButton({ menu = true }) {
                Icon(Icons.Rounded.FilterList, types[selected], tint = if (selected == 0) Muted else Coral)
            }
        } else TextButton({ menu = true }) {
            Text(types[selected])
            Icon(Icons.Rounded.ArrowDropDown, null)
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            types.forEachIndexed { index, label ->
                DropdownMenuItem({ Text(label) }, { choose(index); menu = false },
                    trailingIcon = { if (index == selected) Icon(Icons.Rounded.Check, null) })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun TaskStatusTabs(labels: List<String>, selected: Int, scrollable: Boolean, choose: (Int) -> Unit) {
    val accent = Color(0xFFB93642)
    if (!scrollable) {
        Segments(labels, selected, accent, choose)
        return
    }
    PrimaryScrollableTabRow(selected, edgePadding = 0.dp, containerColor = Paper, contentColor = accent) {
        labels.forEachIndexed { index, label ->
            Tab(selected == index, { choose(index) }, text = { Text(label, softWrap = false) },
                unselectedContentColor = Muted)
        }
    }
}

@Composable private fun ColumnScope.TaskRows(
    p: Page, vm: PlanModel, rows: List<Task>, records: Boolean, go: (String, Long) -> Unit, confirm: (Task) -> Unit
) {
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    val list = rememberLazyListState()
    var dragged by remember { mutableStateOf<Long?>(null) }
    var pointer by remember { mutableFloatStateOf(0f) }
    var destination by remember { mutableIntStateOf(-1) }
    fun target() {
        val info=list.layoutInfo.visibleItemsInfo
        destination=info.minByOrNull { kotlin.math.abs(it.offset+it.size/2-pointer) }?.index ?: -1
    }
    LaunchedEffect(dragged) {
        while(dragged!=null) {
            val edge=list.layoutInfo.viewportEndOffset
            val speed=when { pointer<100 -> -22f; pointer>edge-100 -> 22f; else -> 0f }
            if(speed!=0f) { list.scrollBy(speed); target() }
            delay(20)
        }
    }
    // A separate strip owns the drag, even when the source row scrolls out.
    val dragStrip=Modifier.width(56.dp).fillMaxHeight().pointerInput(rows) {
        detectDragGestures(onDragStart={ point ->
            val item=list.layoutInfo.visibleItemsInfo.firstOrNull { point.y in it.offset.toFloat()..(it.offset+it.size).toFloat() }
            if(item!=null) {
                dragged=rows[item.index].id; pointer=point.y; destination=item.index
            }
        },onDragEnd={
            val from=rows.indexOfFirst { it.id==dragged }
            val to=destination
            if(from>=0 && to in rows.indices && from!=to) {
                val ids=rows.map { it.id }.toMutableList()
                ids.add(to,ids.removeAt(from))
                vm.run { order(ids) }
            }
            dragged=null; destination=-1
        },onDragCancel={dragged=null;destination=-1}) { change,amount ->
            if(dragged!=null) { change.consume(); pointer+=amount.y;target() }
        }
    }
    Box(Modifier.fillMaxWidth().weight(1f)) {
        LazyColumn(state=list,verticalArrangement=Arrangement.spacedBy(9.dp)) {
            // Anchor scrolling to the slot, not to the item that just moved.
            itemsIndexed(rows) { i,t ->
                Row(Modifier.fillMaxWidth().clip(rounded).background(if(i==destination) Pink else Color.White)
                    .then(if(i==destination) Modifier.border(2.dp,Coral,rounded) else Modifier),
                    verticalAlignment=Alignment.CenterVertically) {
                    Row(Modifier.weight(1f).clickable {
                        focus.clearFocus()
                        go(if (records) "timeline" else "task", t.id)
                    }.padding(12.dp),verticalAlignment=Alignment.CenterVertically) {
                        Badge(p.groups.first { it.id==t.category }.color,t.icon)
                        Column(Modifier.padding(start=10.dp)) {
                            Text(t.title,fontWeight=FontWeight.Bold)
                            p.schedules[t.id]?.let { Text(scheduleSummary(it),fontSize=13.sp,color=Muted) }
                            if (records) Text(tr(R.string.records), fontSize=13.sp, color=Muted)
                        }
                    }
                    if (records) IconButton({ confirm(t) }, enabled = !p.locked) {
                        Icon(if (t.archived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                            tr(if (t.archived) R.string.restore else R.string.archive_task), tint=Muted)
                    } else Icon(Icons.Rounded.DragIndicator,tr(R.string.drag),Modifier.width(56.dp),tint=Muted)
                }
            }
        }
        if (!records) Box(dragStrip.align(Alignment.CenterEnd))
    }
}
@Composable fun Picker(selected:Int,choose:(Int)->Unit) {
    Column(verticalArrangement=Arrangement.spacedBy(5.dp)) {
        glyphs.indices.chunked(6).forEach { line ->
            Row(horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                line.forEach { i ->
                    Box(Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(10.dp))
                        .background(if(selected==i) Pink else Mist).clickable { choose(i) }
                        .then(if(selected==i) Modifier.border(1.dp,Coral,RoundedCornerShape(10.dp)) else Modifier),
                        Alignment.Center) { Icon(glyphs[i],tr(R.string.numbered_icon,i+1),tint=palette[i%8]) }
                }
            }
        }
    }
}
@Composable fun TaskForm(p: Page, id: Long, vm: PlanModel, defaultDaily: Boolean, back: () -> Unit,
    calendarDay: Long? = null, archive: (Task) -> Unit) {
    if (id != 0L) {
        EditPlan(p, id, vm, back, archive, selectedDay = calendarDay)
        return
    }
    val blank = Task(title = "", detail = "", category = p.groups.first().id, icon = p.groups.first().icon, daily = defaultDaily)
    val requestId = rememberSaveable { java.util.UUID.randomUUID().toString() }
    var form by rememberSaveable {
        val schedule = ScheduleDraft(if (defaultDaily) DateMode.DAILY else DateMode.SINGLE, p.now)
        mutableStateOf(TaskDraft(blank.category, blank.icon, schedule = schedule))
    }
    Heading(tr(R.string.new_task), back) {
        Spacer(Modifier.weight(1f))
        Button({
            vm.submitNew(form, requestId, back)
        }, enabled = !vm.savingTask && !p.locked && !form.title.isNullOrBlank()) { Text(tr(R.string.save)) }
    }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TaskFields(p, blank, form) { form = it }
    }
}

// The full page and quick-add sheet can supply different defaults and save actions.
@Composable internal fun TaskFields(p: Page, initial: Task, form: TaskDraft, showSchedule: Boolean = true,
    quickFocus: FocusRequester? = null, quickDate: String? = null,
    update: (TaskDraft) -> Unit) {
    val group = p.groups.first { it.id == form.category }
    var categories by remember { mutableStateOf(false) }
    var picking by rememberSaveable { mutableStateOf(false) }
    var more by rememberSaveable { mutableStateOf(initial.detail.isNotBlank()) }
    CardBox {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (quickFocus == null) {
                val iconLabel = tr(R.string.icon)
                Box(Modifier.clip(rounded).semantics { contentDescription = iconLabel }
                    .clickable(onClickLabel = tr(R.string.pick)) { picking = !picking }) {
                    Badge(group.color, form.icon)
                }
                Spacer(Modifier.width(12.dp))
            }
            OutlinedTextField(form.title ?: initial.title, { update(form.copy(title = it)) },
                Modifier.weight(1f).then(if (quickFocus == null) Modifier else Modifier.focusRequester(quickFocus)),
                label = { Text(listOfNotNull(tr(R.string.title), quickDate).joinToString(" · ")) }, singleLine = true)
        }
        if (picking) Picker(form.icon) { update(form.copy(icon = it)); picking = false }
        Box {
            ActionChoice(tr(R.string.category), group.name) { categories = true }
            DropdownMenu(categories, { categories = false }) {
                p.groups.forEach { option ->
                    DropdownMenuItem({ Text(option.name) }, {
                        update(form.copy(category = option.id, icon = if (form.icon == group.icon) option.icon else form.icon))
                        categories = false
                    }, leadingIcon = { Badge(option.color, option.icon, 30) })
                }
            }
        }
    }
    if (showSchedule) ScheduleFields(form.schedule, p.now, initial.id == 0L) {
        update(form.copy(schedule = if (initial.id == 0L) it.afterSelection(form.schedule, p.now) else it))
    }
    CardBox {
        Row(Modifier.fillMaxWidth().clickable { more = !more }.heightIn(min = 40.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text(tr(if (quickFocus == null) R.string.details else R.string.more_settings),
                Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
            Icon(if (more) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null)
        }
        if (more && quickFocus != null) {
            Text(tr(R.string.icon), fontWeight = FontWeight.Bold)
            Picker(form.icon) { update(form.copy(icon = it)) }
        }
        if (more) OutlinedTextField(form.detail ?: initial.detail, { update(form.copy(detail = it)) },
            Modifier.fillMaxWidth(), label = { Text(tr(R.string.details)) }, minLines = 3)
    }
}

@Composable fun ActionChoice(label:String,value:String,click:()->Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick=click).heightIn(min=44.dp),verticalAlignment=Alignment.CenterVertically) {
        Text(label,fontWeight=FontWeight.Bold)
        Text(value,Modifier.weight(1f).padding(horizontal=12.dp),color=Muted)
        Icon(Icons.Rounded.ChevronRight,null)
    }
}
@Composable fun GroupForm(p:Page,id:Long,vm:PlanModel,back:()->Unit) {
    val c=p.groups.find { it.id==id } ?: Category(name="",color=0,icon=0)
    var editedName by rememberSaveable { mutableStateOf<String?>(null) }
    val name=editedName ?: c.name
    var color by rememberSaveable { mutableIntStateOf(c.color) }
    var icon by rememberSaveable { mutableIntStateOf(c.icon) }
    Heading(if(id==0L) tr(R.string.new_category) else tr(R.string.edit_category),back) {
        Spacer(Modifier.weight(1f))
        TextButton({
            val stored=vm.page.value?.groups?.find { it.id==id } ?: c
            vm.run(back) {save(stored.copy(name=editedName ?: stored.name,icon=icon,color=color))}
        },enabled=name.isNotBlank()) { Text(tr(R.string.save),fontSize=17.sp) }
    }
    CardBox {
        OutlinedTextField(name,{editedName=it},Modifier.fillMaxWidth(),label={Text(tr(R.string.group_name))},singleLine=true)
        Text(tr(R.string.group_color),fontWeight=FontWeight.Bold)
        Row(horizontalArrangement=Arrangement.spacedBy(5.dp)) {
            palette.forEachIndexed { i,tint ->
                Box(Modifier.weight(1f).aspectRatio(1f).background(tint,CircleShape).clickable {color=i},Alignment.Center) {
                    if(color==i) Icon(Icons.Rounded.Check,tr(R.string.selected_color),tint=Color.White)
                }
            }
        }
    }
    CardBox { Text(tr(R.string.group_icon),fontWeight=FontWeight.Bold); Picker(icon) {icon=it} }
    CardBox {
        Text(tr(R.string.preview),fontWeight=FontWeight.Bold)
        Row(verticalAlignment=Alignment.CenterVertically) { Badge(color,icon);Text(name,Modifier.padding(start=10.dp)) }
    }
}
