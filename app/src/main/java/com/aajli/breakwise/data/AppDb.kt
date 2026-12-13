package com.aajli.breakwise.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [SessionEntity::class, BreakEventEntity::class, CustomExerciseEntity::class],
    version = 2,
    exportSchema = true
)
abstract class AppDb : RoomDatabase() {
    abstract fun sessions(): SessionDao
    abstract fun breaks(): BreakDao
    abstract fun exercises(): ExerciseDao

    companion object {
        /** v1.7.0: adds custom exercises. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `custom_exercises` (" +
                        "`id` TEXT NOT NULL, `name` TEXT NOT NULL, `steps` TEXT NOT NULL, " +
                        "`area` TEXT NOT NULL, `seconds` INTEGER NOT NULL, `enabled` INTEGER NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                )
            }
        }

        @Volatile
        private var instance: AppDb? = null

        fun get(ctx: Context): AppDb = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(ctx.applicationContext, AppDb::class.java, "breakwise.db")
                .addMigrations(MIGRATION_1_2)
                .build()
                .also { instance = it }
        }
    }
}
