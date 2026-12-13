package com.aajli.breakwise.data

import com.aajli.breakwise.R

data class Exercise(
    val id: String,
    val emoji: String,
    val area: String,
    val nameRes: Int,
    val stepsRes: Int,
    val seconds: Int = 60,
    val customName: String? = null,
    val customSteps: String? = null
)

/** Built-in library. Order alternates body areas so nothing is skipped for long. */
object Exercises {
    val all: List<Exercise> = listOf(
        Exercise("eyes_far", "👀", "eyes", R.string.ex_eyes_far_name, R.string.ex_eyes_far_steps),
        Exercise("neck_tilt", "🙆", "neck", R.string.ex_neck_tilt_name, R.string.ex_neck_tilt_steps),
        Exercise("heel_raises", "🦵", "legs", R.string.ex_heel_raises_name, R.string.ex_heel_raises_steps),
        Exercise("shoulder_rolls", "💪", "shoulders", R.string.ex_shoulder_rolls_name, R.string.ex_shoulder_rolls_steps),
        Exercise("seated_twist", "🔄", "back", R.string.ex_seated_twist_name, R.string.ex_seated_twist_steps),
        Exercise("knee_ext", "🦿", "knees", R.string.ex_knee_ext_name, R.string.ex_knee_ext_steps),
        Exercise("eyes_palm", "🙈", "eyes", R.string.ex_eyes_palm_name, R.string.ex_eyes_palm_steps),
        Exercise("chin_tuck", "🧍", "neck", R.string.ex_chin_tuck_name, R.string.ex_chin_tuck_steps),
        Exercise("sit_stand", "🪑", "knees", R.string.ex_sit_stand_name, R.string.ex_sit_stand_steps),
        Exercise("blade_squeeze", "🤸", "shoulders", R.string.ex_blade_squeeze_name, R.string.ex_blade_squeeze_steps),
        Exercise("back_ext", "🧘", "back", R.string.ex_back_ext_name, R.string.ex_back_ext_steps),
        Exercise("wrist", "✋", "wrists", R.string.ex_wrist_name, R.string.ex_wrist_steps),
        Exercise("march", "🚶", "legs", R.string.ex_march_name, R.string.ex_march_steps)
    )

    /** Short eye-only break, not part of the movement rotation. */
    val eyeBreak = Exercise("eye_20", "👁", "eyes", R.string.ex_eye_break_name, R.string.ex_eye_break_steps, 20)

    /** 5-minute long break, not part of the movement rotation. */
    val longBreak = Exercise("long_break", "🚶", "legs", R.string.ex_long_break_name, R.string.ex_long_break_steps, 300)

    fun find(id: String): Exercise? = when (id) {
        eyeBreak.id -> eyeBreak
        longBreak.id -> longBreak
        else -> all.firstOrNull { it.id == id }
    }

    fun at(index: Int): Exercise = all[index.coerceIn(0, all.size - 1)]
}

fun CustomExerciseEntity.toExercise(): Exercise =
    Exercise(id, "⭐", area, 0, 0, seconds, customName = name, customSteps = steps)
