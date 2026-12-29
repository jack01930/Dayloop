package io.github.jack01930.dayloop

/** Fetch the inputs once per window, including shared completions before its first day. */
internal class PlanWindow(
    dao: PlanDao,
    start: Long,
    end: Long,
    tasks: List<Task> = dao.tasks(),
    groups: List<Category> = dao.categories()
) {
    private val categories = groups.associateBy { it.id }
    private val plans: List<Pair<Task, ScheduleResolver>>
    private val shared: Map<Long, TaskCompletion>
    private val individual: Map<Long, Map<Long, TaskCompletion>>
    private val revisions = dao.revisions(end).groupBy { it.task }

    init {
        val schedules = dao.schedules(start, end).associateBy { it.task }
        val dates = dao.dates(start, end).groupBy { it.task }
        val exceptions = dao.exceptions(start, end).groupBy { it.task }
        plans = tasks.mapNotNull { task ->
            val schedule = schedules[task.id] ?: return@mapNotNull null
            task to ScheduleResolver(
                schedule, dates[task.id].orEmpty().mapTo(mutableSetOf()) { it.day },
                exceptions[task.id].orEmpty().associateBy { it.day }
            )
        }
        val (once, perDay) = dao.completionsInRange(start, end).partition { it.shared }
        shared = once.associateBy { it.task }
        individual = perDay.groupBy { it.task }.mapValues { (_, rows) -> rows.associateBy { it.day } }
    }

    fun entries(day: Long): List<Entry> = plans.mapNotNull { (task, resolver) ->
        val base = revisions[task.id]?.lastOrNull { it.day <= day }?.applyTo(task) ?: task
        val item = resolver.occurrence(base, day) ?: return@mapNotNull null
        val schedule = resolver.schedule
        val category = categories.getValue(item.category)
        val source = if (schedule.completionMode == CompletionMode.ONCE) shared[item.id]
            else individual[item.id]?.get(day)
        Entry(day, item.id, item.title, item.detail, category.name, category.color, item.icon,
            schedule.kind == ScheduleKind.DAILY, item.rank,
            CompletionPolicy.done(schedule, day, source), "", true)
    }
}
