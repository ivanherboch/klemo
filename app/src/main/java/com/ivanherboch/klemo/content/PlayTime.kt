package com.ivanherboch.klemo.content

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

private const val MINUTE_MS = 60_000L

/** Les parents décident du temps de jeu, puis du temps de pause avant de pouvoir rejouer. */
data class PlayRule(val playMinutes: Int = DEFAULT_PLAY, val restMinutes: Int = DEFAULT_REST) {
    val isOn: Boolean get() = playMinutes != NO_LIMIT
    val playMs: Long get() = playMinutes * MINUTE_MS

    /** Fin d'une pause commencée à [fromMs]. */
    fun restEnd(fromMs: Long, zone: ZoneId): Long {
        if (restMinutes != UNTIL_TOMORROW) return fromMs + restMinutes * MINUTE_MS
        val from = Instant.ofEpochMilli(fromMs).atZone(zone)
        val morning = from.with(MORNING)
        return (if (morning.isAfter(from)) morning else morning.plusDays(1)).toInstant().toEpochMilli()
    }

    companion object {
        const val NO_LIMIT = 0
        const val UNTIL_TOMORROW = 0
        const val DEFAULT_PLAY = 15
        const val DEFAULT_REST = 60
        val PLAY_CHOICES = listOf(10, 15, 20, 30, NO_LIMIT)
        val REST_CHOICES = listOf(30, 60, 120, UNTIL_TOMORROW)

        /** « Demain » commence à six heures : une pause du soir ne finit pas à minuit. */
        private val MORNING = LocalTime.of(6, 0)
    }
}

/**
 * Où en est un enfant : [playedMs] de jeu depuis sa dernière pause, la dernière fois à [lastAt]. En pause, de [restFrom] à [restUntil] ; zéro sinon.
 * Gardé sur l'appareil : fermer l'application ne remet rien à zéro.
 */
data class PlayTime(val playedMs: Long = 0L, val lastAt: Long = 0L, val restFrom: Long = 0L, val restUntil: Long = 0L) {
    val isResting: Boolean get() = restUntil != 0L

    fun leftMs(rule: PlayRule): Long = if (rule.isOn) rule.playMs - playedMs else Long.MAX_VALUE

    /**
     * Le même, à l'instant [nowMs]. Une pause finie laisse rejouer, et l'enfant qui s'est arrêté de lui-même assez longtemps a déjà fait la sienne.
     * Sans limite, plus de pause. Une horloge remise en arrière ne la rallonge pas : elle repart, de sa durée habituelle.
     */
    fun at(nowMs: Long, rule: PlayRule, zone: ZoneId): PlayTime = when {
        !rule.isOn -> PlayTime()
        isResting -> when {
            nowMs >= restUntil -> PlayTime()
            nowMs < restFrom -> resting(nowMs, rule, zone)
            else -> this
        }
        lastAt != 0L && nowMs >= rule.restEnd(lastAt, zone) -> PlayTime()
        else -> this
    }

    fun played(ms: Long, nowMs: Long): PlayTime = copy(playedMs = playedMs + ms, lastAt = nowMs)

    fun resting(nowMs: Long, rule: PlayRule, zone: ZoneId): PlayTime = PlayTime(restFrom = nowMs, restUntil = rule.restEnd(nowMs, zone))

    /** Part de la pause déjà passée, de 0 à 1. */
    fun restDone(nowMs: Long): Float = if (!isResting) 1f else ((nowMs - restFrom).toFloat() / (restUntil - restFrom)).coerceIn(0f, 1f)
}
