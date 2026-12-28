package io.github.jack01930.dayloop

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

// Android places an explicit per-app language first, otherwise this is the system list.
internal fun languageFor(locale: Locale): Locale =
    if (locale.language == "zh") Locale.SIMPLIFIED_CHINESE else Locale.ENGLISH

internal fun Context.inLanguage(locale: Locale): Context =
    createConfigurationContext(Configuration(resources.configuration).apply { setLocale(locale) })

@Composable
internal fun SystemLanguage(content: @Composable () -> Unit) {
    val base = LocalContext.current
    val configuration = LocalConfiguration.current
    val localized = remember(base, configuration) {
        // Keep the Activity in the wrapper chain for the picker and back handler.
        android.view.ContextThemeWrapper(base, 0).apply {
            applyOverrideConfiguration(Configuration().apply {
                setLocale(languageFor(configuration.locales[0]))
            })
        }
    }
    CompositionLocalProvider(
        LocalContext provides localized,
        LocalConfiguration provides localized.resources.configuration,
        content = content
    )
}

// Compose dialogs supply their own window context. Keep dates and strings in the page language.
@Composable internal fun PlanAlertDialog(
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit,
    text: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    fun localized(slot: @Composable () -> Unit): @Composable () -> Unit = {
        CompositionLocalProvider(LocalContext provides context, LocalConfiguration provides configuration, content = slot)
    }
    androidx.compose.material3.AlertDialog(onDismissRequest = onDismissRequest,
        title = localized(title), text = localized(text), confirmButton = localized(confirmButton),
        dismissButton = dismissButton?.let { localized(it) })
}

// The original database stored the translated text, not resource keys.
// Match the original ID and field value. Never translate free-form notes.
internal class StarterLabels(context: Context) {
    private val en = context.inLanguage(Locale.ENGLISH)
    private val zh = context.inLanguage(Locale.SIMPLIFIED_CHINESE)
    private val active = if (languageFor(context.resources.configuration.locales[0]).language == "zh") zh else en
    private val titles = intArrayOf(R.string.task_0, R.string.task_1, R.string.task_2, R.string.task_3, R.string.task_4, R.string.task_5, R.string.task_6, R.string.task_7, R.string.task_8, R.string.task_9, R.string.task_10, R.string.task_11, R.string.task_12, R.string.task_13, R.string.task_14)
    private val details = intArrayOf(R.string.detail_0, R.string.detail_1, R.string.detail_2, R.string.detail_3, R.string.detail_4, R.string.detail_5, R.string.detail_6, R.string.detail_7, R.string.detail_8, R.string.detail_9, R.string.detail_10, R.string.detail_11, R.string.detail_12, R.string.detail_13, R.string.detail_14)
    private val groups = intArrayOf(R.string.group_0, R.string.group_1, R.string.group_2, R.string.group_3)

    private fun field(id: Long, keys: IntArray, value: String): String {
        if (id !in 1L..keys.size.toLong()) return value
        val key = keys[id.toInt()-1]
        return if (value == en.getString(key) || value == zh.getString(key)) active.getString(key) else value
    }

    fun display(task: Task) = task.copy(title = field(task.id, titles, task.title),
        detail = field(task.id, details, task.detail))

    fun display(raw: Page): Page {
        val categories = raw.groups.map { it.copy(name = field(it.id, groups, it.name)) }
        val names = raw.groups.zip(categories).associate { (source, shown) -> source.name to shown.name }
        fun entry(e: Entry) = e.copy(
            title = field(e.task, titles, e.title),
            detail = field(e.task, details, e.detail),
            category = names[e.category] ?: e.category
        )
        return raw.copy(groups = categories, tasks = raw.tasks.map { display(it) },
            entries = raw.entries.map(::entry), timeline = raw.timeline.map(::entry))
    }
}
