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
import androidx.compose.material.icons.automirrored.rounded.*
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalDensity

val Coral=Color(0xFFFF625D)
val Purple=Color(0xFF9665FB)
val Ink=Color(0xFF241F23)
val Muted=Color(0xFF706970)
val Paper=Color(0xFFFFF8F7)
val Pink=Color(0xFFFFE4EC)
val Mist=Color(0xFFF4F2F4)
val palette=listOf(Color(0xFF2BBD8C),Color(0xFFFF950E),Color(0xFF428DFA),Purple,Coral,
    Color(0xFFEC629E),Color(0xFF30B4CC),Color(0xFFCFAB28))
val glyphs=with(Icons.Rounded) { listOf(Icons.AutoMirrored.Rounded.DirectionsRun,AccountBalanceWallet,Icons.AutoMirrored.Rounded.MenuBook,Code,LaptopMac,
    CreditCard,PhoneAndroid,Bedtime,Description,Home,Groups,School,Lightbulb,BugReport,DataObject,
    Favorite,Star,LocalCafe,Edit,MusicNote,CheckCircle,SelfImprovement,Palette,Work) }
val rounded=RoundedCornerShape(16.dp)
@Composable fun dateText(day:Long):String {
    val d=LocalDate.ofEpochDay(day)
    return d.format(java.time.format.DateTimeFormatter.ofPattern(tr(R.string.date_pattern), androidx.compose.ui.platform.LocalConfiguration.current.locales[0]))
}
@Composable fun Badge(color:Int,icon:Int,size:Int=42) {
    val c=palette[color]
    Box(Modifier.size(size.dp).background(c.copy(.17f),RoundedCornerShape((size*.29f).dp)),Alignment.Center) {
        Icon(glyphs[icon],null,tint=c,modifier=Modifier.size((size*.66f).dp))
    }
}
@Composable fun CardBox(modifier:Modifier=Modifier,content:@Composable ColumnScope.()->Unit) {
    Column(modifier.fillMaxWidth().shadow(1.dp,rounded).background(Color.White,rounded).padding(16.dp),
        verticalArrangement=Arrangement.spacedBy(10.dp),content=content)
}
@Composable fun Heading(text:String,back:(()->Unit)?=null,extra:@Composable RowScope.()->Unit={}) {
    Row(Modifier.fillMaxWidth().heightIn(min=54.dp),verticalAlignment=Alignment.CenterVertically) {
        if(back!=null) IconButton(back) { Icon(Icons.AutoMirrored.Rounded.ArrowBack,tr(R.string.back)) }
        Text(text,fontSize=if(back==null) 29.sp else 22.sp,fontWeight=FontWeight.Bold,
            modifier=Modifier.padding(start=if(back==null) 6.dp else 0.dp))
        extra()
    }
}
@Composable fun Rings(p:Page) {
    val progress=remember(p.entries) { ProgressCalculator.forDay(p.entries.map { it.mark() }) }
    val daily=progress.daily
    val custom=progress.custom
    val a by animateFloatAsState(daily.ratio,tween(380),label="daily")
    val b by animateFloatAsState(custom.ratio,tween(380),label="custom")
    Row(Modifier.fillMaxWidth().padding(vertical=9.dp),verticalAlignment=Alignment.CenterVertically,
        horizontalArrangement=Arrangement.SpaceEvenly) {
        val screen = androidx.compose.ui.platform.LocalConfiguration.current
        val ringLimit = if (screen.screenWidthDp > screen.screenHeightDp) 136.dp else 194.dp
        Box(Modifier.weight(1f, fill=false).widthIn(max=ringLimit).aspectRatio(1f),contentAlignment=Alignment.Center) {
            Canvas(Modifier.fillMaxSize().padding(5.dp)) {
                val width=size.width*.085f
                fun arc(inset:Float,c:Color,value:Float) {
                    val r=size.width/2-inset-width/2
                    drawCircle(c.copy(.16f),r,style=Stroke(width))
                    if(value>0) drawArc(c,-90f,360f*value,false,Offset(center.x-r,center.y-r),
                        Size(2*r,2*r),style=Stroke(width,cap=StrokeCap.Round))
                }
                arc(0f,Coral,a)
                arc(width*1.38f,Purple,b)
            }
            BoxWithConstraints(Modifier.fillMaxSize(.44f),contentAlignment=Alignment.Center) {
                // Fit both labels and up to 100% inside the inner ring.
                val unit=with(LocalDensity.current) { (maxWidth/7.4f).toSp() }
                Column(horizontalAlignment=Alignment.CenterHorizontally) {
                    RingValue(tr(R.string.daily),daily.total==0,a,Color(0xFFC63535),unit)
                    RingValue(tr(R.string.custom),custom.total==0,b,Color(0xFF7241C9),unit)
                }
            }
        }
        Column(Modifier.weight(1f).padding(start=12.dp),verticalArrangement=Arrangement.spacedBy(18.dp)) {
            listOf(daily,custom).forEachIndexed { i,rows ->
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Box(Modifier.size(15.dp).background(if(i==0) Coral else Purple,CircleShape))
                    Text(tr(if(i==0) R.string.daily_repeat else R.string.custom_dates),
                        Modifier.weight(1f,fill=false).padding(horizontal=6.dp),fontSize=15.sp)
                    Text(if(rows.total==0) "—" else "${rows.done}/${rows.total}",fontWeight=FontWeight.Bold)
                }
            }
        }
    }
}
@Composable private fun RingValue(label:String,empty:Boolean,ratio:Float,color:Color,unit:TextUnit) {
    Row(verticalAlignment=Alignment.CenterVertically) {
        Text(label,color=color,fontSize=unit,lineHeight=unit*1.6f,fontWeight=FontWeight.Medium)
        Spacer(Modifier.width(3.dp))
        Text(if(empty) "—" else "${(100*ratio).roundToInt()}%",color=color,
            fontSize=unit*1.25f,lineHeight=unit*1.6f,fontWeight=FontWeight.Bold,maxLines=1)
    }
}
@Composable fun PlanCard(e:Entry,p:Page,vm:PlanModel,history:Boolean,onDate:(Long)->Unit) {
    var open by rememberSaveable(e.day,e.task) { mutableStateOf(false) }
    val bg by animateColorAsState(if(e.done) Pink else Color.White,tween(220),label="completion")
    val haptic=LocalHapticFeedback.current
    val marks=remember(p.marks,e.task) { p.marks.filter { it.task==e.task }.associateBy { it.day } }
    val tint=palette[e.color]
    Column(Modifier.fillMaxWidth().shadow(1.dp,rounded).background(bg,rounded).clip(rounded).animateContentSize()) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Row(Modifier.weight(1f).clickable(enabled=!p.locked,onClickLabel=if(e.done) tr(R.string.undo) else tr(R.string.mark)) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                vm.run { mark(e,history) }
            }.padding(start=12.dp,top=10.dp,bottom=10.dp),verticalAlignment=Alignment.CenterVertically) {
                Badge(e.color,e.icon)
                Column(Modifier.weight(1f).padding(horizontal=11.dp)) {
                    Text(e.title,fontWeight=FontWeight.SemiBold,fontSize=16.sp,color=if(e.done) Color(0xFF62525C) else Ink)
                    Row(Modifier.padding(top=5.dp),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                        for(day in e.day-6..e.day) {
                            val mark=marks[day]
                            Box(Modifier.size(13.dp,11.dp).clip(RoundedCornerShape(3.dp))
                                .background(when(mark?.done){true->tint;false->Color(0xFFD8D5D8);null->Color.Transparent})
                                .then(if(mark==null) Modifier.border(1.dp,Color(0xFFE5DFE2),RoundedCornerShape(3.dp)) else Modifier))
                        }
                    }
                }
                if(e.done) Icon(Icons.Rounded.Check,tr(R.string.done),tint=Color(0xFFF74049),modifier=Modifier.size(27.dp))
            }
            IconButton({open=!open}) {
                Icon(if(open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    if(open) tr(R.string.collapse) else tr(R.string.expand),tint=Muted)
            }
        }
        if(open) Column(Modifier.padding(start=14.dp,end=14.dp,bottom=14.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            Text(e.detail.ifBlank { e.title },fontSize=15.sp)
            val first=LocalDate.ofEpochDay(e.day).withDayOfMonth(1)
            val plan = p.schedules[e.task]
            val rule = when {
                e.daily -> R.string.daily_repeat
                e.day < p.now || plan == null || plan.startDay == plan.endDay -> R.string.custom_dates
                plan.completionMode == CompletionMode.ONCE -> R.string.once_short
                else -> R.string.per_day_short
            }
            Text(first.format(java.time.format.DateTimeFormatter.ofPattern(tr(R.string.month), androidx.compose.ui.platform.LocalConfiguration.current.locales[0]))+"  ·  "+e.category+"  ·  "+tr(rule),fontSize=13.sp,color=Muted)
            MonthGrid(first) { day ->
                val mark=marks[day]
                Box(Modifier.padding(2.dp).height(26.dp).fillMaxWidth().clip(RoundedCornerShape(6.dp))
                    .background(when(mark?.done){true->tint;false->Color(0xFFE0DDE1);null->Color.White.copy(.35f)})
                    .then(if(day==e.day) Modifier.border(1.dp,Ink,RoundedCornerShape(6.dp)) else Modifier)
                    .clickable(enabled=mark!=null) { onDate(day) },Alignment.Center) {
                    Text(LocalDate.ofEpochDay(day).dayOfMonth.toString(),fontSize=11.sp,
                        color=if(mark==null) Color(0xFFA09AA0) else Ink)
                }
            }
            var draft by remember(e.task,e.day) { mutableStateOf(e.note) }
            DisposableEffect(e.task,e.day) { onDispose { if(!history) vm.focus(e,false) } }
            OutlinedTextField(draft,{ draft=it; vm.run { note(e,it) } },
                Modifier.fillMaxWidth().onFocusChanged { if(!history) vm.focus(e,it.isFocused) },
                enabled=!p.locked,label={ Text(if(e.day==p.now) tr(R.string.today_note) else tr(R.string.note,dateText(e.day))) },
                minLines=2,maxLines=6,singleLine=false,shape=RoundedCornerShape(12.dp))
            AttachmentRow(e,p.locked)
        }
    }
}
@Composable fun MonthGrid(first:LocalDate,cell:@Composable (Long)->Unit) {
    val lead=first.dayOfWeek.value-1
    Column {
        Row { tr(R.string.week).forEach { Box(Modifier.weight(1f).height(26.dp),Alignment.Center) { Text(it.toString(),fontSize=12.sp,color=Muted) } } }
        repeat((first.lengthOfMonth()+lead+6)/7) { week ->
            Row {
                repeat(7) { col ->
                    val d=week*7+col-lead
                    Box(Modifier.weight(1f),Alignment.Center) { if(d in 0 until first.lengthOfMonth()) cell(first.toEpochDay()+d) }
                }
            }
        }
    }
}
@Composable fun History(p:Page,select:(Long)->Unit) {
    val first=LocalDate.ofEpochDay(p.day).withDayOfMonth(1)
    val days=remember(p.marks) { p.marks.groupBy { it.day } }
    CardBox {
        Row(Modifier.fillMaxWidth().background(Pink,rounded),verticalAlignment=Alignment.CenterVertically,
            horizontalArrangement=Arrangement.SpaceBetween) {
            IconButton({select(maxOf(p.first,first.minusMonths(1).toEpochDay()))},enabled=first.toEpochDay()>p.first) { Icon(Icons.Rounded.ChevronLeft,tr(R.string.prev_month)) }
            Text(first.format(java.time.format.DateTimeFormatter.ofPattern(tr(R.string.month_year), androidx.compose.ui.platform.LocalConfiguration.current.locales[0])),fontWeight=FontWeight.Bold)
            IconButton({select(first.plusMonths(1).toEpochDay())},enabled=first.plusMonths(1).toEpochDay()<=p.now) { Icon(Icons.Rounded.ChevronRight,tr(R.string.next_month)) }
        }
        MonthGrid(first) { day ->
            val enabled=day in p.first..p.now
            val rows=days[day].orEmpty().filter { it.daily }
            Box(Modifier.size(38.dp).padding(2.dp).clip(CircleShape)
                .background(if(day==p.day) Coral else Color.Transparent).clickable(enabled=enabled) {select(day)},Alignment.Center) {
                if(rows.isNotEmpty() && day!=p.day) Canvas(Modifier.fillMaxSize().padding(2.dp)) {
                    drawArc(Coral,-90f,360f*rows.count { it.done }/rows.size,false,style=Stroke(2.dp.toPx(),cap=StrokeCap.Round))
                }
                Text(LocalDate.ofEpochDay(day).dayOfMonth.toString(),fontSize=14.sp,
                    color=when { day==p.day->Color.White;enabled->Ink;else->Color.LightGray })
            }
        }
    }
    Text(tr(R.string.selected_date,dateText(p.day)),Modifier.padding(6.dp),fontSize=14.sp,color=Muted)
}
