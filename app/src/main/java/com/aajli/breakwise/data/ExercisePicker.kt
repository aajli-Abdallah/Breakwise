package com.aajli.breakwise.data

data class PickItem(val id: String, val area: String)

/**
 * Smart rotation (pure logic). Picks the exercise whose body area was served least recently,
 * then the exercise shown least recently in that area. Never-shown items count as time 0.
 * Ties keep list order (built-in exercises first).
 */
object ExercisePicker {
    fun pick(items: List<PickItem>, lastShown: Map<String, Long>): String? {
        if (items.isEmpty()) return null
        val areaLast = HashMap<String, Long>()
        for (item in items) {
            areaLast[item.area] = maxOf(areaLast[item.area] ?: 0L, lastShown[item.id] ?: 0L)
        }
        return items.minWithOrNull(
            compareBy<PickItem>({ areaLast[it.area] ?: 0L }, { lastShown[it.id] ?: 0L })
        )?.id
    }
}
