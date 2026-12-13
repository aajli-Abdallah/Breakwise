package com.aajli.breakwise.engine

import android.content.Context
import com.aajli.breakwise.data.AppDb
import com.aajli.breakwise.data.Exercise
import com.aajli.breakwise.data.ExercisePicker
import com.aajli.breakwise.data.Exercises
import com.aajli.breakwise.data.PickItem
import com.aajli.breakwise.data.toExercise

object ExerciseLibrary {
    /**
     * Next movement exercise: enabled built-ins plus enabled custom ones, minus areas flagged as painful.
     * If nothing is allowed, falls back to the eye break (looking away is always safe).
     */
    suspend fun pick(app: Context): Exercise {
        val p = AppPrefs.get(app)
        val now = System.currentTimeMillis()
        val customs = AppDb.get(app).exercises().enabledOnce().map { it.toExercise() }
        val disabled = p.disabledExercises.value
        val flagged = p.activePainAreas(now)
        val allowed = (Exercises.all.filter { it.id !in disabled } + customs).filter { it.area !in flagged }
        val id = ExercisePicker.pick(allowed.map { PickItem(it.id, it.area) }, p.lastShownMap())
        val chosen = allowed.firstOrNull { it.id == id } ?: Exercises.eyeBreak
        p.markShown(chosen.id, now)
        return chosen
    }
}

fun Exercise.displayName(ctx: Context): String = customName ?: Locales.localized(ctx).getString(nameRes)
