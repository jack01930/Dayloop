package io.github.jack01930.dayloop

import android.app.Application
import android.content.*
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import java.time.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow

class PlanModel(private val app:Application, private val savedState: SavedStateHandle):AndroidViewModel(app) {
    private val repository by lazy {
        val db=Room.databaseBuilder(app,PlanDb::class.java,"dayloop.db")
            .addMigrations(MIGRATION_1_2)
            .build()
        PlanRepository(db,::localizedString)
    }
    private fun localizedString(id:Int):String =
        app.inLanguage(languageFor(app.resources.configuration.locales[0])).getString(id)
    @OptIn(ExperimentalCoroutinesApi::class)
    private val worker=Dispatchers.IO.limitedParallelism(1)
    val page=MutableStateFlow<Page?>(null)
    val selected: Long? get() = savedState["selected"]
    private val archivedId: Long? get() = savedState["archivedId"]
    private var navigation = 0L
    var loading by mutableStateOf(false)
        private set
    var undo by mutableStateOf<UndoPreview?>(null)
        private set

    fun toggle(entry: Entry) {
        if (loading || undo != null) return
        val target = navigation
        var preview: UndoPreview? = null
        run(after = { if (navigation == target) undo = preview }) {
            preview = setCompleted(entry.task, entry.day, !entry.done)
        }
    }

    fun finishUndo(confirm: Boolean) {
        val request = undo ?: return
        undo = null
        if (confirm) run { confirmUndo(request) }
    }
    var error by mutableStateOf("")
    var retry:(()->Unit)?=null
    var savingTask by mutableStateOf(false)
        private set

    private fun mediaDays(id: Long) = attachmentDays(app.noBackupFilesDir, id)

    internal suspend fun loadPlan(id: Long): PlanEditor? = withContext(worker) {
        try {
            repository.openPlan(id, ::mediaDays)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            null
        }
    }

    internal fun submitChange(request: PlanChange, undo: UndoPreview?, after: () -> Unit) =
        submit(after) { applyPlan(request, undo, ::mediaDays) }

    internal fun submitNew(task: Task, spec: ScheduleSpec, completedDay: Long?, after: () -> Unit) =
        submit(after) { createScheduled(task, spec, completedDay) }

    private fun submit(after: () -> Unit, work: PlanRepository.() -> Unit) {
        if (savingTask) return
        savingTask = true
        run(after, { savingTask = false }, work)
    }

    private var editing:Pair<Long,Long>?=null
    fun focus(e:Entry,active:Boolean) {
        val key=e.day to e.task
        if(active) editing=key
        else if(editing==key) {
            editing=null
            if(page.value?.now!=e.day) refresh()
        }
    }

    init { refresh() }
    fun show(date:Long?=null,archive:Long?=null) {
        editing=null
        undo=null
        navigation++
        loading=true
        savedState["selected"]=date
        savedState["archivedId"]=archive
        refresh()
    }
    fun refresh() = run { }
    fun run(after:()->Unit={}, finished:()->Unit={}, work:PlanRepository.()->Unit) {
        val date=selected ?: editing?.first
        val archive=archivedId
        val target=navigation
        viewModelScope.launch(worker) {
            val result=runCatching { repository.work() }
            val state=runCatching { repository.read(date,archive) }
            withContext(Dispatchers.Main.immediate) {
                finished()
                if (target != navigation) return@withContext
                loading=false
                state.getOrNull()?.let { page.value=it }
                val failure=result.exceptionOrNull() ?: state.exceptionOrNull()
                if(failure!=null) {
                    error=(failure as? IllegalArgumentException)?.message ?: localizedString(R.string.storage)
                    retry=if(failure is IllegalArgumentException) null else if(result.isSuccess) {
                        { run(after) {} }
                    } else { { run(after,finished,work) } }
                } else after()
            }
        }
    }
}

class MainActivity:ComponentActivity() {
    private val model by viewModels<PlanModel>()
    private val media by viewModels<MediaModel>()
    private val rotationPolicy by lazy { PhoneRotation(this) }
    private var midnight:Job?=null
    private val clockChange=object:BroadcastReceiver() {
        override fun onReceive(context:Context,intent:Intent) { watchClock() }
    }
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle=androidx.activity.SystemBarStyle.light(0,0),
            navigationBarStyle=androidx.activity.SystemBarStyle.light(0,0))
        setContent {
            SystemLanguage { CompositionLocalProvider(LocalMedia provides media) {
                Dayloop(model)
                if(media.failed) androidx.compose.material3.AlertDialog(
                    onDismissRequest={media.failed=false},
                    text={ androidx.compose.material3.Text(androidx.compose.ui.res.stringResource(R.string.media_error)) },
                    confirmButton={ androidx.compose.material3.TextButton({media.failed=false}) {
                        androidx.compose.material3.Text(androidx.compose.ui.res.stringResource(R.string.close_media))
                    } })
            } }
        }
    }
    private fun watchClock() {
        midnight?.cancel()
        midnight=model.viewModelScope.launch {
            while(isActive) {
                model.refresh()
                val now=ZonedDateTime.now()
                val next=now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
                delay(Duration.between(now,next).toMillis().coerceAtLeast(1)+50)
            }
        }
    }
    override fun onStart() {
        super.onStart()
        rotationPolicy.start()
        registerReceiver(clockChange,IntentFilter().apply {
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        })
        watchClock()
    }
    override fun onStop() {
        rotationPolicy.stop()
        midnight?.cancel()
        unregisterReceiver(clockChange)
        super.onStop()
    }
}
