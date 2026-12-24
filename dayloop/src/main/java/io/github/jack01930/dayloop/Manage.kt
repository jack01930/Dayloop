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
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.ui.input.pointer.pointerInput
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
                Text(if(daily) tr(R.string.habits) else tr(R.string.goals),color=Ink)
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
@Composable fun ColumnScope.TaskList(p:Page,vm:PlanModel,go:(String,Long)->Unit) {
    var filter by rememberSaveable { mutableIntStateOf(0) }
    val rows=p.tasks.filter { !it.archived && (filter==0 || it.daily==(filter==1)) }
    val list=rememberLazyListState()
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
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        listOf(tr(R.string.all),tr(R.string.habits),tr(R.string.goals)).forEachIndexed { i,s ->
            FilterChip(filter==i,{filter=i},{Text(s)})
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
                    Row(Modifier.weight(1f).clickable { go("task",t.id) }.padding(12.dp),verticalAlignment=Alignment.CenterVertically) {
                        Badge(p.groups.first { it.id==t.category }.color,t.icon)
                        Column(Modifier.padding(start=10.dp)) {
                            Text(t.title,fontWeight=FontWeight.Bold)
                            Text(if(t.daily) tr(R.string.reset) else tr(R.string.carry),fontSize=13.sp,color=Muted)
                        }
                    }
                    Icon(Icons.Rounded.DragIndicator,tr(R.string.drag),Modifier.width(56.dp),tint=Muted)
                }
            }
        }
        Box(dragStrip.align(Alignment.CenterEnd))
    }
    Button({go(if(filter==2) "newGoal" else "task",0)},Modifier.fillMaxWidth().height(50.dp),shape=rounded) {
        Text(if(filter==2) tr(R.string.add_goal) else tr(R.string.add_task))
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
@Composable fun TaskForm(p:Page,id:Long,vm:PlanModel,defaultDaily:Boolean,back:()->Unit,archive:(Task)->Unit) {
    val original=p.tasks.find { it.id==id } ?: Task(title="",detail="",category=p.groups.first().id,icon=0,daily=defaultDaily)
    var editedTitle by rememberSaveable { mutableStateOf<String?>(null) }
    var editedDetail by rememberSaveable { mutableStateOf<String?>(null) }
    val title=editedTitle ?: original.title
    val detail=editedDetail ?: original.detail
    var group by rememberSaveable { mutableLongStateOf(original.category) }
    var icon by rememberSaveable { mutableIntStateOf(original.icon) }
    var daily by rememberSaveable { mutableStateOf(original.daily) }
    var picking by rememberSaveable { mutableStateOf(false) }
    var categories by remember { mutableStateOf(false) }
    val c=p.groups.first { it.id==group }
    Heading(if(id==0L) tr(R.string.new_task) else tr(R.string.edit_task),back) {
        Spacer(Modifier.weight(1f))
        TextButton({
            val stored=vm.page.value?.tasks?.find { it.id==id } ?: original
            val updated=stored.copy(title=editedTitle ?: stored.title,detail=editedDetail ?: stored.detail,category=group,icon=icon,daily=daily)
            vm.run(back) { save(updated) }
        },enabled=title.isNotBlank()) { Text(tr(R.string.save),fontSize=17.sp) }
    }
    CardBox {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Badge(c.color,icon)
            Spacer(Modifier.width(10.dp))
            OutlinedTextField(title,{editedTitle=it},label={Text(tr(R.string.title))},singleLine=true,modifier=Modifier.weight(1f))
        }
        OutlinedTextField(detail,{editedDetail=it},Modifier.fillMaxWidth(),label={Text(tr(R.string.details))},minLines=3)
    }
    CardBox {
        Box {
            ActionChoice(tr(R.string.category),c.name) {categories=true}
            DropdownMenu(categories,{categories=false}) {
                p.groups.forEach { g ->
                    DropdownMenuItem({Text(g.name)},{
                        if(icon==c.icon) icon=g.icon
                        group=g.id;categories=false
                    },leadingIcon={Badge(g.color,g.icon,30)})
                }
            }
        }
        HorizontalDivider(color=Mist)
        ActionChoice(tr(R.string.icon),if(picking) tr(R.string.collapse) else tr(R.string.pick)) {picking=!picking}
        if(picking) Picker(icon) {icon=it}
    }
    CardBox {
        Text(tr(R.string.midnight),fontWeight=FontWeight.Bold)
        listOf(true,false).forEach { option ->
            Row(Modifier.fillMaxWidth().clickable {daily=option}.heightIn(min=44.dp),verticalAlignment=Alignment.CenterVertically) {
                RadioButton(option==daily,null)
                Text(if(option) tr(R.string.reset) else tr(R.string.carry),Modifier.padding(start=12.dp))
            }
        }
        Text((if(daily) tr(R.string.reset_detail) else tr(R.string.carry_detail))+"\n"+tr(R.string.note_detail),
            Modifier.fillMaxWidth().background(Mist,rounded).padding(12.dp),color=Muted,fontSize=14.sp)
    }
    if(id!=0L) OutlinedButton({archive(original)},Modifier.fillMaxWidth(),shape=rounded) { Text(tr(R.string.archive_task)) }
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
