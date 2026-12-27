package com.ivanherboch.klemo.content

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

private const val MINUTE_MS = 60_000L

/** Les parents décident du temps de jeu, du temps de pause avant de pouvoir rejouer, et du total d'une journée. */
data class PlayRule(val playMinutes: Int = DEFAULT_PLAY, val restMinutes: Int = DEFAULT_REST, val dayMinutes: Int = NO_LIMIT) {
    val isOn: Boolean get() = playMinutes != NO_LIMIT
    val playMs: Long get() = playMinutes * MINUTE_MS

    /** Le plus qu'il joue en une journée, toutes parties réunies. */
    val dayMs: Long get() = if (dayMinutes == NO_LIMIT) Long.MAX_VALUE else dayMinutes * MINUTE_MS

    /** La même, avec [minutes] de jeu. Un temps de jeu plus long que le total de la journée n'aurait pas de sens : le total suit. */
    fun playing(minutes: Int): PlayRule =
        copy(playMinutes = minutes, dayMinutes = if (dayMinutes == NO_LIMIT || minutes <= dayMinutes) dayMinutes else DAY_CHOICES.first { it >= minutes })

    /** Fin d'une pause commencée à [fromMs]. */
    fun restEnd(fromMs: Long, zone: ZoneId): Long = if (restMinutes == UNTIL_TOMORROW) nextMorning(fromMs, zone) else fromMs + restMinutes * MINUTE_MS

    companion object {
        const val NO_LIMIT = 0
        const val UNTIL_TOMORROW = 0
        const val DEFAULT_PLAY = 15
        const val DEFAULT_REST = 60
        val PLAY_CHOICES = listOf(10, 12, 15, 20, 30, NO_LIMIT)
        val REST_CHOICES = listOf(30, 60, 90, 120, 180, UNTIL_TOMORROW)
        val DAY_CHOICES = listOf(20, 25, 30, 45, 60, NO_LIMIT)
    }
}

/** Ce que Klémo conseille à cet âge, tant que les parents n'ont rien choisi : plus l'enfant est petit, plus c'est court et plus la pause est longue. */
val SchoolLevel.advisedPlay: PlayRule
    get() = when (this) {
        SchoolLevel.PETITE -> PlayRule(playMinutes = 10, restMinutes = 180, dayMinutes = 20)
        SchoolLevel.MOYENNE -> PlayRule(playMinutes = 12, restMinutes = 90, dayMinutes = 20)
        SchoolLevel.GRANDE -> PlayRule(playMinutes = 12, restMinutes = 60, dayMinutes = 20)
        SchoolLevel.CP -> PlayRule(playMinutes = 15, restMinutes = 60, dayMinutes = 25)
    }

/** Une journée de jeu commence à six heures : une pause du soir ne finit pas à minuit, et jouer à minuit compte encore pour la veille. */
private val MORNING = LocalTime.of(6, 0)

private fun nextMorning(fromMs: Long, zone: ZoneId): Long {
    val from = Instant.ofEpochMilli(fromMs).atZone(zone)
    val morning = from.with(MORNING)
    return (if (morning.isAfter(from)) morning else morning.plusDays(1)).toInstant().toEpochMilli()
}

/**
 * Où en est un enfant : [playedMs] de jeu depuis sa dernière pause, la dernière fois à [lastAt]. En pause, de [restFrom] à [restUntil] ; zéro sinon.
 * [todayMs] : tout ce qu'il a joué dans la journée, pauses comprises ou non, la dernière fois à [todayAt].
 * Gardé sur l'appareil : fermer l'application ne remet rien à zéro.
 */
data class PlayTime(
    val playedMs: Long = 0L,
    val lastAt: Long = 0L,
    val restFrom: Long = 0L,
    val restUntil: Long = 0L,
    val todayMs: Long = 0L,
    val todayAt: Long = 0L,
) {
    val isResting: Boolean get() = restUntil != 0L

    fun leftMs(rule: PlayRule): Long = if (rule.isOn) minOf(rule.playMs - playedMs, rule.dayMs - todayMs) else Long.MAX_VALUE

    /**
     * Le même, à l'instant [nowMs]. Une pause finie laisse rejouer, et l'enfant qui s'est arrêté de lui-même assez longtemps a déjà fait la sienne.
     * Sans limite, plus de pause. Une horloge remise en arrière ne la rallonge pas : elle repart, de sa durée habituelle.
     */
    fun at(nowMs: Long, rule: PlayRule, zone: ZoneId): PlayTime {
        val now = if (todayAt != 0L && nextMorning(todayAt, zone) != nextMorning(nowMs, zone)) copy(todayMs = 0L, todayAt = 0L) else this
        return when {
            !rule.isOn -> PlayTime()
            isResting -> when {
                nowMs >= restUntil -> now.rested()
                nowMs < restFrom -> now.resting(nowMs, rule, zone)
                else -> now
            }
            lastAt != 0L && nowMs >= rule.restEnd(lastAt, zone) -> now.rested()
            else -> now
        }
    }

    /** La pause est faite : une nouvelle partie commence, dans la même journée. */
    private fun rested() = PlayTime(todayMs = todayMs, todayAt = todayAt)

    fun played(ms: Long, nowMs: Long): PlayTime = copy(playedMs = playedMs + ms, lastAt = nowMs, todayMs = todayMs + ms, todayAt = nowMs)

    /** La pause commence. Jusqu'au lendemain si la journée est finie, ou s'il n'en resterait que quelques minutes : Léo ne se réveille pas pour se recoucher. */
    fun resting(nowMs: Long, rule: PlayRule, zone: ZoneId): PlayTime {
        val dayIsOver = rule.dayMs - todayMs < WORTH_WAKING_MS
        return rested().copy(restFrom = nowMs, restUntil = if (dayIsOver) nextMorning(nowMs, zone) else rule.restEnd(nowMs, zone))
    }

    /** Le même, avec encore au moins [ms] devant lui. */
    fun withLeft(ms: Long, rule: PlayRule): PlayTime = copy(playedMs = minOf(playedMs, rule.playMs - ms), todayMs = minOf(todayMs, rule.dayMs - ms))

    /** Part de la pause déjà passée, de 0 à 1. */
    fun restDone(nowMs: Long): Float = if (!isResting) 1f else ((nowMs - restFrom).toFloat() / (restUntil - restFrom)).coerceIn(0f, 1f)

    private companion object {
        /** Le temps d'une séance, et un peu plus. */
        const val WORTH_WAKING_MS = 5 * MINUTE_MS
    }
}
