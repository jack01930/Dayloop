package io.github.jack01930.dayloop

import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import java.io.File
import java.util.UUID

val LocalMedia=staticCompositionLocalOf<MediaModel> { error("Missing media store") }

// Private copies survive expiry of the system picker's temporary URI permission.
class MediaModel : ViewModel() {
    var revision by mutableIntStateOf(0)
    var busy by mutableStateOf(false)
    var failed by mutableStateOf(false)
    fun importMedia(context:android.content.Context, dir:File, items:List<Uri>) {
        if(items.isEmpty()) return
        busy=true
        viewModelScope.launch {
            try {
                for(uri in items) {
                    try {
                        withContext(Dispatchers.IO) {
                            val resolver=context.contentResolver
                            val type=resolver.getType(uri).orEmpty()
                            val suffix=when {
                                type.startsWith("image/") -> ".image"
                                type.startsWith("video/") -> ".video"
                                else -> error("Unsupported media type")
                            }
                            check(dir.isDirectory || dir.mkdirs())
                            val target=File(dir,UUID.randomUUID().toString()+suffix)
                            val part=File(dir,target.name+".partial")
                            try {
                                val size=checkNotNull(resolver.openInputStream(uri)).use { input ->
                                    part.outputStream().use { output -> input.copyTo(output) }
                                }
                                check(size>0 && part.renameTo(target))
                            } finally {
                                if(part.exists()) part.delete()
                            }
                        }
                        revision++
                    } catch (cancel:CancellationException) { throw cancel }
                    catch (_:Exception) { failed=true }
                }
            } finally { busy=false }
        }
    }
}

internal fun mediaDirectory(context: android.content.Context, day: Long, task: Long) =
    File(context.noBackupFilesDir, "media/$day/$task")

// Include pending imports. An unreadable directory must not be treated as empty.
internal fun attachmentDays(root: File, task: Long): Set<Long> {
    val media = File(root, "media")
    if (!media.exists()) return emptySet()
    return checkNotNull(media.listFiles()).mapNotNullTo(mutableSetOf()) { folder ->
        val day = folder.name.toLongOrNull() ?: return@mapNotNullTo null
        val dir = File(folder, task.toString())
        day.takeIf { dir.exists() && checkNotNull(dir.list()).isNotEmpty() }
    }
}

@Composable fun AttachmentRow(e:Entry,locked:Boolean) {
    val context=LocalContext.current
    val model=LocalMedia.current
    val dir=remember(e.day,e.task) { mediaDirectory(context,e.day,e.task) }
    val files by produceState(emptyList<File>(),dir,model.revision) {
        value=withContext(Dispatchers.IO) {
            dir.listFiles().orEmpty().filter { it.extension in listOf("image","video") }.sortedBy { it.lastModified() }
        }
    }
    val picker=rememberLauncherForActivityResult(PickMultipleVisualMedia(10)) {
        model.importMedia(context.applicationContext,dir,it)
    }
    var viewing by remember(dir) { mutableStateOf<File?>(null) }
    var removing by remember(dir) { mutableStateOf(false) }
    TextButton({picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageAndVideo))},enabled=!locked && !model.busy) {
        Icon(Icons.Rounded.AddPhotoAlternate,null)
        Spacer(Modifier.width(6.dp))
        Text(stringResource(if(model.busy) R.string.importing else R.string.attach_media))
    }
    if(files.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        files.forEach { f ->
            key(f.name) {
                Box(Modifier.size(82.dp).clip(RoundedCornerShape(12.dp)).background(Mist).clickable { viewing=f },Alignment.Center) {
                    if(f.extension=="video") Icon(Icons.Rounded.PlayCircle,stringResource(R.string.video),Modifier.size(42.dp),tint=Purple)
                    else Photo(f,220)
                }
            }
        }
    }
    viewing?.let { f ->
        Dialog({viewing=null}) {
            Surface(shape=rounded) {
                Column(Modifier.padding(12.dp)) {
                    Box(Modifier.fillMaxWidth().weight(1f,fill=false).heightIn(max=460.dp),Alignment.Center) {
                        if(f.extension=="image") Photo(f,1600)
                        else {
                            var invalid by remember(f) { mutableStateOf(false) }
                            if(invalid) Text(stringResource(R.string.media_error))
                            else AndroidView(factory={ ctx -> VideoView(ctx).apply {
                                setMediaController(MediaController(ctx))
                                setOnErrorListener { _,_,_ -> invalid=true;true }
                                setVideoPath(f.absolutePath)
                                start()
                            } },modifier=Modifier.fillMaxWidth().height(340.dp),onRelease={ it.stopPlayback() })
                        }
                    }
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                        TextButton({removing=true},enabled=!locked) {Text(stringResource(R.string.detach))}
                        TextButton({viewing=null}) {Text(stringResource(R.string.close_media))}
                    }
                }
            }
        }
        if(removing) AlertDialog(onDismissRequest={removing=false},
            text={Text(stringResource(R.string.confirm_detach))},
            confirmButton={TextButton({
                if(f.delete()) model.revision++ else model.failed=true
                removing=false; viewing=null
            }) {Text(stringResource(R.string.detach))}},
            dismissButton={TextButton({removing=false}) {Text(stringResource(R.string.cancel_media))}})
    }
}

@Composable private fun Photo(file:File,limit:Int) {
    val bitmap by produceState<android.graphics.Bitmap?>(null,file,limit) {
        value=withContext(Dispatchers.IO) {
            runCatching {
                if(android.os.Build.VERSION.SDK_INT>=28) {
                    android.graphics.ImageDecoder.decodeBitmap(android.graphics.ImageDecoder.createSource(file)) { decoder,info,_ ->
                        val side=maxOf(info.size.width,info.size.height)
                        if(side>limit) decoder.setTargetSampleSize((side+limit-1)/limit)
                    }
                } else {
                    val options=BitmapFactory.Options().apply { inJustDecodeBounds=true }
                    BitmapFactory.decodeFile(file.path,options)
                    options.inJustDecodeBounds=false
                    options.inSampleSize=1
                    while(maxOf(options.outWidth,options.outHeight)/options.inSampleSize>limit) options.inSampleSize*=2
                    BitmapFactory.decodeFile(file.path,options)
                }
            }.getOrNull()
        }
    }
    bitmap?.let { Image(it.asImageBitmap(),stringResource(R.string.photo),Modifier.fillMaxWidth(),
        contentScale=if(limit<500) ContentScale.Crop else ContentScale.Fit) }
        ?: Icon(Icons.Rounded.Image,stringResource(R.string.photo))
}
