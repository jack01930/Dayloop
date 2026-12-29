package io.github.jack01930.dayloop

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

// All plan dates use the same local epoch days as Entry. Room persists enum names.
enum class ScheduleKind { DAILY, RANGE, DATES }
enum class CompletionMode { PER_DAY, ONCE }

@Entity(foreignKeys = [ForeignKey(
    entity = Task::class, parentColumns = ["id"], childColumns = ["task"],
    onDelete = ForeignKey.CASCADE
)])
data class TaskSchedule(
    @PrimaryKey val task: Long,
    val kind: ScheduleKind,
    val startDay: Long,
    val endDay: Long?,
    val completionMode: CompletionMode
) {
    companion object {
        fun legacy(task: Long, daily: Boolean, startDay: Long) = TaskSchedule(
            task, if (daily) ScheduleKind.DAILY else ScheduleKind.RANGE, startDay, null,
            if (daily) CompletionMode.PER_DAY else CompletionMode.ONCE
        )
    }
}

// A single explicit date is a DATES schedule with one row.
@Entity(
    primaryKeys = ["task", "day"], indices = [Index("day")],
    foreignKeys = [ForeignKey(
        entity = TaskSchedule::class, parentColumns = ["task"], childColumns = ["task"],
        onDelete = ForeignKey.CASCADE
    )]
)
data class TaskDate(val task: Long, val day: Long)

// A change from a given day forward takes one row even for an unbounded schedule.
@Entity(
    primaryKeys = ["task", "day"], indices = [Index("category")],
    foreignKeys = [
        ForeignKey(entity = TaskSchedule::class, parentColumns = ["task"], childColumns = ["task"],
            onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Category::class, parentColumns = ["id"], childColumns = ["category"])
    ]
)
data class TaskRevision(val task: Long, val day: Long, val title: String, val detail: String,
    val category: Long, val icon: Int) {
    fun applyTo(base: Task) = base.copy(title = title, detail = detail, category = category, icon = icon)
}

// Null override fields inherit the plan's values.
@Entity(
    primaryKeys = ["task", "day"], indices = [Index("day"), Index("category")],
    foreignKeys = [
        ForeignKey(entity = TaskSchedule::class, parentColumns = ["task"], childColumns = ["task"],
            onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Category::class, parentColumns = ["id"], childColumns = ["category"])
    ]
)
data class TaskException(
    val task: Long, val day: Long, val cancelled: Boolean,
    val title: String? = null, val detail: String? = null,
    val category: Long? = null, val icon: Int? = null
)

// A shared record belongs to its effective day, not every day inheriting it.
// V1 did not record the time at which a user checked a task.
@Entity(
    primaryKeys = ["task", "day"], indices = [Index("day")],
    foreignKeys = [ForeignKey(
        entity = TaskSchedule::class, parentColumns = ["task"], childColumns = ["task"],
        onDelete = ForeignKey.CASCADE
    )]
)
data class TaskCompletion(
    val task: Long, val day: Long, val shared: Boolean, val completedAtMillis: Long?
)
