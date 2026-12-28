package io.github.jack01930.dayloop

import androidx.compose.ui.res.stringResource as tr
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import java.time.*
import kotlin.math.roundToInt
import androidx.activity.compose.BackHandler
import androidx.compose.ui.platform.LocalFocusManager

@Composable fun Dayloop(vm:PlanModel) {
    MaterialTheme(colorScheme=lightColorScheme(primary=Color(0xFFE24749),secondary=Purple,background=Paper,
        onBackground=Ink,onSurface=Ink,surface=Color.White,secondaryContainer=Pink,onSecondaryContainer=Ink)) {
        val p by vm.page.collectAsState()
        Surface(Modifier.fillMaxSize(),color=Paper) {
            val context=androidx.compose.ui.platform.LocalContext.current
            val labels=remember(context) { StarterLabels(context) }
            val current=remember(p,labels) { p?.let(labels::display) }
            if(current==null) Box(contentAlignment=Alignment.Center) { CircularProgressIndicator() }
            else Shell(vm,current)
            if(vm.error.isNotBlank()) AlertDialog(onDismissRequest={vm.error=""},title={Text(tr(R.string.notice))},
                text={Text(vm.error)},confirmButton={
                    TextButton({val retry=vm.retry;vm.error="";retry?.invoke()}) {Text(if(vm.retry==null) tr(R.string.ok) else tr(R.string.retry))}
                })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun Shell(vm:PlanModel,p:Page) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var screen by rememberSaveable { mutableStateOf("") }
    var parent by rememberSaveable { mutableStateOf("") }
    var id by rememberSaveable { mutableLongStateOf(0) }
    var confirm by remember { mutableStateOf<Task?>(null) }
    val focus=LocalFocusManager.current
    val todayList=rememberLazyListState()
    val historyList=rememberLazyListState()
    fun select(i:Int,day:Long?=null) {
        focus.clearFocus()
        tab=i;screen="";parent=""
        vm.show(day)
    }
    fun go(route:String,key:Long) {
        parent=screen;screen=route;id=key
        if(route=="timeline") vm.show(archive=key)
    }
    fun back() {
        if(screen=="timeline") vm.show()
        if(screen.isNotEmpty()) {screen=parent;parent=""} else select(0)
    }
    BackHandler(tab!=0 || screen.isNotEmpty()) { back() }
    Scaffold(containerColor=Paper,contentWindowInsets=WindowInsets.safeDrawing,
        bottomBar={
            if(screen.isEmpty()) Row(Modifier.fillMaxWidth().background(Color.White).navigationBarsPadding()) {
                listOf(tr(R.string.today),tr(R.string.history),tr(R.string.manage)).forEachIndexed { i,label ->
                    val c=if(tab==i) Coral else Muted
                    Column(Modifier.weight(1f).clickable {select(i)}.padding(vertical=8.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                        Icon(listOf(Icons.Rounded.CalendarToday,Icons.Rounded.BarChart,Icons.Rounded.Layers)[i],null,tint=c)
                        Text(label,fontSize=13.sp,color=c)
                    }
                }
            }
        }) { padding ->
        val base=Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding().padding(horizontal=12.dp)
        if(tab!=2) {
            val history=tab==1
            val list=if(history) historyList else todayList
            LaunchedEffect(p.day,history) { if(history) list.scrollToItem(0) }
            LazyColumn(base,state=list,verticalArrangement=Arrangement.spacedBy(10.dp),contentPadding=PaddingValues(bottom=24.dp)) {
                item {
                    Heading(if(history) tr(R.string.history) else tr(R.string.today)) {
                        if(!history) Text(dateText(p.day),Modifier.padding(start=14.dp),fontSize=15.sp)
                        Spacer(Modifier.weight(1f))
                        if(history) TextButton({select(0)}) {Text(tr(R.string.today_link))}
                        else IconButton({select(1,p.day)}) { Icon(Icons.Rounded.CalendarMonth,tr(R.string.calendar)) }
                    }
                }
                if(p.locked) item {Text(tr(R.string.rollback),color=Color.Red)}
                if(!history && p.day!=p.now) item {
                    TextButton({select(0)}) {Text(tr(R.string.previous))}
                }
                if(history) item { Column { History(p) {select(1,it)} } }
                item { key(p.day, p.entries.count { !it.daily }) { Rings(p) } }
                if(p.entries.isEmpty()) item {CardBox { Text(tr(R.string.empty));TextButton({select(2)}) {Text(tr(R.string.plans))} }}
                items(p.entries,key={"${it.day}-${it.task}"}) { e ->
                    PlanCard(e,p,vm,history) { select(1,it) }
                }
            }
        } else key(screen,id) {
            val modifier=if(screen in listOf("tasks","task","newCustom")) base else base.verticalScroll(rememberScrollState())
            Column(modifier.padding(vertical=6.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                when(screen) {
                    "" -> {
                        Heading(tr(R.string.manage)) {
                            Spacer(Modifier.weight(1f))
                            IconButton({go("task",0)}) {Icon(Icons.Rounded.Add,tr(R.string.create),tint=Coral)}
                        }
                        Dashboard(p,::go)
                    }
                    "tasks" -> {
                        Heading(tr(R.string.tasks),::back)
                        TaskList(p,vm,::go)
                    }
                    "task","newCustom" -> TaskForm(p,id,vm,screen!="newCustom",::back) {confirm=it}
                    "groups" -> {
                        Heading(tr(R.string.categories),::back)
                        CategoryList(p,::go)
                        OutlinedButton({go("group",0)},Modifier.fillMaxWidth()) { Text(tr(R.string.add_group)) }
                    }
                    "group" -> GroupForm(p,id,vm,::back)
                    "archive" -> {
                        Heading(tr(R.string.archived),::back)
                        val archived=p.tasks.filter {it.archived}
                        if(archived.isEmpty()) Text(tr(R.string.no_archived),Modifier.padding(12.dp),color=Muted)
                        archived.forEach {t ->
                            CardBox {
                                Row(verticalAlignment=Alignment.CenterVertically) {
                                    Badge(p.groups.first {it.id==t.category}.color,t.icon)
                                    Column(Modifier.weight(1f).padding(start=12.dp).clickable {go("timeline",t.id)}) {
                                        Text(t.title,fontWeight=FontWeight.Bold)
                                        Text(tr(R.string.records),fontSize=13.sp,color=Muted)
                                    }
                                    TextButton({confirm=t}) {Text(tr(R.string.restore))}
                                }
                            }
                        }
                    }
                    "timeline" -> {
                        Heading(tr(R.string.past_records),::back)
                        p.timeline.filter {it.task==id}.forEach {e ->
                            CardBox {
                                Text(LocalDate.ofEpochDay(e.day).toString()+"  ·  "+if(e.done) tr(R.string.done) else tr(R.string.undone),color=Muted)
                                Text(e.title,fontWeight=FontWeight.Bold)
                                if(e.note.isNotEmpty()) Text(e.note)
                                AttachmentRow(e,p.locked)
                                if(e.visible) TextButton({select(1,e.day)}) {Text(tr(R.string.view_day))}
                            }
                        }
                    }
                }
            }
        }
    }
    confirm?.let { task ->
        val restore=task.archived
        ModalBottomSheet(onDismissRequest={confirm=null},containerColor=Color.White,
            sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true)) {
            Column(Modifier.fillMaxWidth().padding(start=22.dp,end=22.dp,bottom=24.dp)
                .verticalScroll(rememberScrollState()),horizontalAlignment=Alignment.CenterHorizontally,
                verticalArrangement=Arrangement.spacedBy(14.dp)) {
                Icon(if(restore) Icons.Rounded.Restore else Icons.Rounded.Inventory2,null,
                    Modifier.size(54.dp).background(if(restore) Color(0xFFF1EAFF) else Color(0xFFFFF0DB),rounded)
                        .padding(12.dp),tint=if(restore) Purple else palette[1])
                Text(if(restore) tr(R.string.ask_restore) else tr(R.string.ask_archive),fontWeight=FontWeight.Bold,fontSize=22.sp)
                Text(if(restore) tr(R.string.restore_detail,task.title) else tr(R.string.archive_detail,task.title))
                Button({
                    confirm=null
                    vm.run({if(!restore) back()}) {archive(task.id,!restore)}
                },Modifier.fillMaxWidth().height(48.dp),shape=rounded) {Text(if(restore) tr(R.string.confirm_restore) else tr(R.string.confirm_archive))}
                FilledTonalButton({confirm=null},Modifier.fillMaxWidth().height(48.dp),shape=rounded,
                    colors=ButtonDefaults.filledTonalButtonColors(containerColor=Color(0xFFF1EAFF),contentColor=Color(0xFF6D3EB9))) {
                    Text(tr(R.string.cancel))
                }
            }
        }
    }
}
