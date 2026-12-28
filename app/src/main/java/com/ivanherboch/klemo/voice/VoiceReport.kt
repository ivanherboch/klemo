package com.ivanherboch.klemo.voice

import com.ivanherboch.klemo.review.JudgedBench
import com.ivanherboch.klemo.review.verdicts

/** Dans le bilan, ce qu'on pense des sons. */
fun soundReport(bench: JudgedBench<BenchSound>): String = bench.verdicts(
    thing = "son",
    unseen = "Pas encore écoutés" to "à écouter",
    list = { it.items.first().category.label },
    name = { it.written().first() },
) { sound ->
    "**${sound.written().joinToString(", ")}** (`${sound.id}`${sound.expected()?.let { ", $it" }.orEmpty()}) → « ${sound.spoken} »"
}
