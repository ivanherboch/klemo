package com.ivanherboch.klemo.data

import com.ivanherboch.klemo.content.Difficulty
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.SkillState

/** Savoir-faire déjà rencontrés dans la classe [level] ; une ligne d'un jeu qui n'existe plus est ignorée. */
fun List<SkillProgress>.skillsFor(level: SchoolLevel): Map<Skill, SkillState> = filter { it.schoolLevel == level.id }.mapNotNull { row ->
    val skill = Skill.of(row.skillId) ?: return@mapNotNull null
    val difficulty = Difficulty.entries.getOrElse(row.difficulty) { Difficulty.NORMAL }
    skill to SkillState(skill, difficulty, row.streak, row.stumbles, row.lastPlayedAt)
}.toMap()

fun SkillState.toProgress(profileId: Long, level: SchoolLevel): SkillProgress =
    SkillProgress(profileId, level.id, skill.id, difficulty.ordinal, streak, stumbles, lastPlayedAt)
