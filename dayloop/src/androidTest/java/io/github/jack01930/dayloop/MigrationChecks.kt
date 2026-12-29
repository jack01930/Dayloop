package io.github.jack01930.dayloop

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import org.json.JSONObject
import java.io.File
import java.time.LocalDate
import java.util.UUID

// Build a disk database from the released Room schema, not the current entities.
internal fun SQLiteDatabase.createSchema(test: Context, source: Int) {
    val schema = test.assets.open("io.github.jack01930.dayloop.PlanDb/$source.json")
        .bufferedReader().use { JSONObject(it.readText()).getJSONObject("database") }
    val tables = schema.getJSONArray("entities")
    for (i in 0 until tables.length()) {
        val table = tables.getJSONObject(i)
        fun create(definition: JSONObject) {
            execSQL(definition.getString("createSql").replace("\${TABLE_NAME}", table.getString("tableName")))
        }
        create(table)
        val indices = table.optJSONArray("indices") ?: continue
        for (j in 0 until indices.length()) create(indices.getJSONObject(j))
    }
    val setup = schema.getJSONArray("setupQueries")
    for (i in 0 until setup.length()) execSQL(setup.getString(i))
    version = schema.getInt("version")
    check(version == source)
}

private fun SQLiteDatabase.seedV1(first: Long) {
    execSQL("INSERT INTO Category VALUES(31, '旧分类', 2, 3)")
    execSQL("""
        INSERT INTO Task VALUES
        (21,'Daily','detail',31,1,1,3,0,0),
        (42,'Finished','',31,2,0,0,0,1),
        (53,'Pending','',31,3,0,2,0,0),
        (64,'Archived','',31,4,0,1,1,1),
        (75,'Converted','',31,5,0,4,0,1)
    """)
    for (day in first..first + 2) {
        execSQL("INSERT INTO PlanDay VALUES(?)", arrayOf(day))
        execSQL("""
            INSERT INTO Entry(day,task,title,detail,category,color,icon,daily,rank,done,note,visible)
            SELECT ?,id,title,detail,'旧分类',2,icon,daily,rank,0,'',1 FROM Task
            WHERE id != 53 OR ? > ?
        """, arrayOf(day, day, first))
    }
    execSQL("UPDATE Entry SET done=1 WHERE task=21 AND day=$first")
    execSQL("UPDATE Entry SET done=1 WHERE task=42 AND day>$first")
    execSQL("UPDATE Entry SET title='旧标题', note='历史备注📚' WHERE task=42 AND day=$first")
    // A manual correction to yesterday did not set the v1 carry flag.
    execSQL("UPDATE Entry SET done=1 WHERE task=53 AND day=${first + 1}")
    execSQL("UPDATE Entry SET visible=0, done=1, note='归档备注' WHERE task=64 AND day=${first + 2}")
    // Goal -> daily -> goal, with the same task ID and three checked snapshots.
    execSQL("UPDATE Entry SET daily=(day=${first + 1}), done=1 WHERE task=75")
}

internal fun verifyMigration(test: Context, app: Context) {
    val name = "migration-${UUID.randomUUID()}.db"
    val first = LocalDate.of(2028, 2, 28).toEpochDay()
    val media = File(app.noBackupFilesDir, "media/$first/42")
    val created = media.mkdirs()
    val files = mutableListOf<File>()
    fun withDatabase(verify: (PlanDb) -> Unit) {
        val db = Room.databaseBuilder(app, PlanDb::class.java, name)
            .addMigrations(MIGRATION_1_2).build()
        try { verify(db) } finally { db.close() }
    }
    try {
        for (suffix in listOf(".image", ".video")) {
            val file = File.createTempFile("migration-", suffix, media)
            files.add(file)
            file.writeText("attachment$suffix")
        }
        app.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { old ->
            old.createSchema(test, 1)
            old.seedV1(first)
        }
        var now = first + 2
        withDatabase { db ->
            val repo = PlanRepository(db, app::getString) { now }
            val page = repo.read()
            val dao = db.dao()
            check(page.tasks.map { it.id } == listOf(42L, 64L, 53L, 21L, 75L))
            check(page.tasks.single { it.id == 64L }.archived)
            check(page.groups.single() == Category(31, "旧分类", 2, 3))
            check(page.entries.map { it.task } == listOf(42L, 53L, 21L, 75L))
            check(page.entries.filter { it.done }.map { it.task } == listOf(42L, 75L))
            check(dao.schedule(21) == TaskSchedule(21, ScheduleKind.DAILY, first, null, CompletionMode.PER_DAY))
            for (id in listOf(42L, 53L, 64L)) {
                val start = if (id == 53L) first + 1 else first
                check(dao.schedule(id) == TaskSchedule(id, ScheduleKind.RANGE, start, null, CompletionMode.ONCE))
            }
            check(dao.completions(21) == listOf(TaskCompletion(21, first, false, null)))
            check(dao.completions(42) == listOf(TaskCompletion(42, first + 1, true, null)))
            check(dao.completions(53).isEmpty())
            check(dao.completions(64) == listOf(TaskCompletion(64, now, true, null)))
            check(dao.schedule(75)?.startDay == now)
            check(dao.timeline(75).map { it.daily } == listOf(false, true, false))
            check(dao.completions(75) == listOf(
                TaskCompletion(75, first + 1, false, null), TaskCompletion(75, now, true, null)
            ))
            check(dao.timeline(53).map { it.done } == listOf(false, true))
            val original = repo.read(first).entries.single { it.task == 42L }
            check(original.title == "旧标题" && !original.done && original.note == "历史备注📚")
            val dir = File(app.noBackupFilesDir, "media/${original.day}/${original.task}")
            files.forEach { check(File(dir, it.name).readText() == "attachment.${it.extension}") }
            val sql = db.openHelper.writableDatabase
            check(sql.version == 3)
            sql.query("PRAGMA foreign_key_check").use { check(!it.moveToFirst()) }
            repo.archive(64, false)
            check(repo.read().entries.single { it.task == 64L }.let { it.done && it.note == "归档备注" })
            repo.save(page.tasks.single { it.id == 42L }.copy(title = "Edited"))
            check(dao.schedule(42)?.startDay == first)
            check(dao.completions(42).single().day == first + 1)
        }
        withDatabase { db ->
            val repo = PlanRepository(db, app::getString) { now }
            now++
            val next = repo.read()
            check(next.entries.filter { it.done }.map { it.task } == listOf(42L, 64L, 75L))
            check(next.entries.first().title == "Edited")
            check(next.entries.all { it.note.isEmpty() })
            check(repo.read(first).entries.single { it.task == 42L }.note == "历史备注📚")
            now--
            check(repo.read().locked)
            check(runCatching { repo.archive(42, true) }.isFailure)
        }
    } finally {
        files.forEach { it.delete() }
        if (created) media.delete()
        app.deleteDatabase(name)
    }
}
