package com.aajli.breakwise.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExercisePickerTest {
    private val a1 = PickItem("a1", "A")
    private val a2 = PickItem("a2", "A")
    private val b1 = PickItem("b1", "B")

    @Test fun emptyListGivesNull() = assertNull(ExercisePicker.pick(emptyList(), emptyMap()))
    @Test fun neverShownKeepsListOrder() = assertEquals("a1", ExercisePicker.pick(listOf(a1, a2, b1), emptyMap()))
    @Test fun leastRecentAreaWins() =
        assertEquals("b1", ExercisePicker.pick(listOf(a1, b1), mapOf("a1" to 100L)))
    @Test fun leastRecentExerciseInsideArea() =
        assertEquals("a2", ExercisePicker.pick(listOf(a1, a2), mapOf("a1" to 200L, "a2" to 100L)))
    @Test fun areaRecencyUsesItsMostRecentExercise() =
        // area A was served at 300 (via a2), area B at 200: B is older, so b1 wins
        assertEquals("b1", ExercisePicker.pick(listOf(a1, a2, b1), mapOf("a1" to 100L, "a2" to 300L, "b1" to 200L)))
    @Test fun rotationVisitsEveryAreaBeforeRepeating() {
        val items = listOf(a1, a2, b1, PickItem("c1", "C"))
        val shown = HashMap<String, Long>()
        val order = ArrayList<String>()
        for (step in 1..3) {
            val id = ExercisePicker.pick(items, shown)!!
            shown[id] = step.toLong()
            order.add(items.first { it.id == id }.area)
        }
        assertEquals(listOf("A", "B", "C"), order)
    }
}
