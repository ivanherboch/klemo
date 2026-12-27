package com.ivanherboch.klemo.feature.exercise

import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SpacedReview
import java.time.ZoneId

/**
 * La petite musique de fin de séance salue un vrai moment de travail ; à chaque séance d'une minute, elle deviendrait une récompense qu'on rejoue pour l'entendre.
 * Elle sonne donc après trois minutes d'exercices, ou si l'enfant ne l'a pas entendue depuis dix minutes ; en petite section, une seule fois par jour.
 * Rien n'est gardé : une application rouverte repart de zéro.
 */
internal class Fanfare(private val clockMs: () -> Long, private val zone: ZoneId = ZoneId.systemDefault()) {
    /** Quand chaque enfant l'a entendue pour la dernière fois. */
    private val heardAt = mutableMapOf<Long, Long>()

    /** Vrai si elle sonne pour cette séance de [lastedMs], que l'enfant [childId] vient de finir. */
    fun sounds(childId: Long, level: SchoolLevel, lastedMs: Long): Boolean {
        val now = clockMs()
        val before = heardAt[childId]
        val sounds = when {
            before == null -> true
            level == SchoolLevel.PETITE -> SpacedReview.dayOf(before, zone) != SpacedReview.dayOf(now, zone)
            else -> lastedMs >= REAL_SESSION_MS || now - before >= SELDOM_MS
        }
        if (sounds) heardAt[childId] = now
        return sounds
    }

    private companion object {
        const val REAL_SESSION_MS = 180_000L
        const val SELDOM_MS = 600_000L
    }
}
