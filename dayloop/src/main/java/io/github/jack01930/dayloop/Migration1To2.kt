package io.github.jack01930.dayloop

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

// Additive migration: Entry remains the authoritative record of each historical
// day, including manual corrections. Its (day, task) key also locates media.
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE TaskSchedule (
                task INTEGER NOT NULL PRIMARY KEY REFERENCES Task(id) ON DELETE CASCADE,
                kind TEXT NOT NULL, startDay INTEGER NOT NULL, endDay INTEGER,
                completionMode TEXT NOT NULL
            )
        """)
        db.execSQL("""
            CREATE TABLE TaskDate (
                task INTEGER NOT NULL REFERENCES TaskSchedule(task) ON DELETE CASCADE,
                day INTEGER NOT NULL, PRIMARY KEY(task, day)
            )
        """)
        db.execSQL("CREATE INDEX index_TaskDate_day ON TaskDate(day)")
        db.execSQL("""
            CREATE TABLE TaskException (
                task INTEGER NOT NULL REFERENCES TaskSchedule(task) ON DELETE CASCADE,
                day INTEGER NOT NULL, cancelled INTEGER NOT NULL,
                title TEXT, detail TEXT, category INTEGER REFERENCES Category(id), icon INTEGER,
                PRIMARY KEY(task, day)
            )
        """)
        db.execSQL("CREATE INDEX index_TaskException_day ON TaskException(day)")
        db.execSQL("CREATE INDEX index_TaskException_category ON TaskException(category)")
        db.execSQL("""
            CREATE TABLE TaskCompletion (
                task INTEGER NOT NULL REFERENCES TaskSchedule(task) ON DELETE CASCADE,
                day INTEGER NOT NULL, shared INTEGER NOT NULL, completedAtMillis INTEGER,
                PRIMARY KEY(task, day)
            )
        """)
        db.execSQL("CREATE INDEX index_TaskCompletion_day ON TaskCompletion(day)")

        // Start the current schedule after the last type switch. Earlier history
        // stays in Entry. Include hidden rows for tasks archived on their first day.
        db.execSQL("""
            INSERT INTO TaskSchedule(task, kind, startDay, endDay, completionMode)
            SELECT t.id, CASE WHEN t.daily THEN 'DAILY' ELSE 'RANGE' END,
                   COALESCE((SELECT MIN(day) FROM Entry
                             WHERE task = t.id AND daily = t.daily
                               AND day > COALESCE(
                                   (SELECT MAX(day) FROM Entry WHERE task = t.id AND daily != t.daily),
                                   (SELECT MIN(day) - 1 FROM PlanDay)
                               )),
                            (SELECT MAX(day) FROM PlanDay),
                            CAST(julianday('now', 'localtime') - 2440587.5 AS INTEGER)),
                   NULL, CASE WHEN t.daily THEN 'PER_DAY' ELSE 'ONCE' END
            FROM Task t
        """)
        db.execSQL("""
            INSERT INTO TaskCompletion(task, day, shared, completedAtMillis)
            SELECT task, day, 0, NULL FROM Entry WHERE daily = 1 AND done = 1
        """)
        // Only the final carried run is active. Earlier runs, type changes and
        // independent edits to the past are preserved in the original snapshots.
        db.execSQL("""
            INSERT INTO TaskCompletion(task, day, shared, completedAtMillis)
            SELECT t.id, COALESCE((
                SELECT MIN(e.day) FROM Entry e
                WHERE e.task = t.id AND e.daily = 0 AND e.done = 1
                  AND e.day > COALESCE((
                      SELECT MAX(p.day) FROM Entry p
                      WHERE p.task = t.id AND (p.daily = 1 OR p.done = 0)
                  ), s.startDay - 1)
            ), (SELECT MAX(day) FROM Entry WHERE task = t.id AND daily = 0), s.startDay), 1, NULL
            FROM Task t JOIN TaskSchedule s ON s.task = t.id
            WHERE t.daily = 0 AND t.carry = 1
        """)
    }
}
