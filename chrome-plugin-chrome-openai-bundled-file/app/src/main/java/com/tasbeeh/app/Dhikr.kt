package com.tasbeeh.app

import java.util.UUID

data class Dhikr(
    val id: String,
    val name: String,
    val target: Int,
    val counter: Counter
)

fun defaultDhikrs(activeTarget: Int = 33): List<Dhikr> = listOf(
    Dhikr("default-subhanallah", "سبحان الله", activeTarget, Counter.PRIMARY),
    Dhikr("default-alhamdulillah", "الحمد لله", activeTarget, Counter.SECONDARY),
    Dhikr("default-allahu-akbar", "الله أكبر", 33, Counter.PRIMARY),
    Dhikr("default-tahlil", "لا إله إلا الله", 100, Counter.SECONDARY)
)

fun newDhikrId(): String = UUID.randomUUID().toString()

fun TasbeehState.activeDhikrFor(counter: Counter): Dhikr? {
    val id = if (counter == Counter.PRIMARY) activePrimaryDhikrId else activeSecondaryDhikrId
    return dhikrs.firstOrNull { it.id == id && it.counter == counter }
}
