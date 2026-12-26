package com.ivanherboch.klemo.data.sync

import androidx.room.withTransaction
import com.ivanherboch.klemo.content.PlayTime
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.KlemoDatabase
import com.ivanherboch.klemo.data.RoomProgressRepository
import com.ivanherboch.klemo.data.SettingName
import com.ivanherboch.klemo.data.SettingsBackup
import com.ivanherboch.klemo.data.UserBackup
import kotlinx.coroutines.flow.first

/** Un enfant, tel qu'on le montre à l'adulte pour lui demander qui il est. */
data class ChildCard(val key: Long, val name: String, val avatarId: String)

/** « Est-ce le même enfant ? » : [mine] n'est connu que de cet appareil, [others] que des autres. */
data class SameChild(val mine: ChildCard, val others: List<ChildCard>)

/**
 * Les profils réunis, d'après ce que l'adulte répond ([same] : la clé de l'enfant, ou nul si c'en est un autre). La question ne se pose que si chacun a un enfant que l'autre
 * ne connaît pas : le plus souvent le même, dont le profil a été créé deux fois. Le profil le plus ancien reste.
 */
internal suspend fun Shared.reunited(mine: Shared, same: suspend (SameChild) -> Long?): Map<Long, Long> {
    val all = Shared(gone = gone).with(Shared(gone = mine.gone))
    val known = (children.keys + mine.children.keys).associateWith(all::homeOf)
    fun strangers(from: Shared, to: Shared) = from.children.filterKeys { key -> known[key] != null && to.children.keys.none { known[it] == known[key] } }.map { (key, child) -> ChildCard(key, child.name, child.avatarId) }
    var others = strangers(this, mine)
    var gone = mine.gone
    for (child in strangers(mine, this)) {
        if (others.isEmpty()) break
        val twin = same(SameChild(child, others)) ?: continue
        gone = gone + (maxOf(twin, child.key) to minOf(twin, child.key))
        others = others.filterNot { it.key == twin }
    }
    return gone
}

/** Un enfant supprimé puis repris d'une sauvegarde revient sous une autre clé : l'ancienne reste supprimée sur tous les appareils. */
internal fun Shared.reviving(gone: Shared): Shared =
    copy(children = children.mapKeys { (key, _) -> if (gone.homeOf(key) != null) key else generateSequence(key + 1) { it + 1 }.first { it !in gone.gone } })

/** Un jeu vient de commencer pendant l'addition : elle est annulée, et se refera après lui. */
class GameStartedException : Exception()

/**
 * Les enfants de cet appareil, additionnés à ceux d'un autre appareil ou d'un fichier.
 * Une seule transaction : tout s'ajoute, ou rien ne change.
 */
class Household(private val db: KlemoDatabase, private val prefs: SettingsBackup, private val memory: SyncMemory) {
    suspend fun content(): UserBackup.Content = db.withTransaction {
        UserBackup.Content(
            profiles = db.profiles().all(),
            graphemes = db.progress().allGraphemes(),
            words = db.progress().allWords(),
            skills = db.progress().allSkills(),
            games = db.progress().allGames(),
            settings = prefs.snapshot(),
        )
    }

    /** Ce que cet appareil sait, maintenant. Un choix changé depuis la dernière fois date de [nowMs] ; un choix jamais vu, de [firstAt]. */
    suspend fun shared(nowMs: Long, firstAt: Long = nowMs, gone: Map<Long, Long> = emptyMap()): Shared = db.withTransaction {
        val known = memory.known()
        sharedOf(content(), prefs.playTimes(), known.copy(gone = known.gone + gone), memory.here(), nowMs, firstAt)
    }

    /**
     * Ajoute ce que savent les autres, et rend le total. [gone] : les profils réunis à l'instant. L'appareil est relu dans la même transaction : un jeu fini entre-temps
     * n'est pas perdu. [playing] : un jeu est commencé, et rien ne doit changer dessous.
     * @throws GameStartedException
     */
    suspend fun add(
        others: List<Shared>,
        nowMs: Long,
        firstAt: Long = nowMs,
        gone: Map<Long, Long> = emptyMap(),
        joining: Boolean = false,
        playing: () -> Boolean = { false },
    ): Shared = db.withTransaction {
        val total = others.fold(shared(nowMs, firstAt, gone), Shared::with)
        if (others.isNotEmpty() || gone.isNotEmpty()) write(total, nowMs, playing)
        // Tant que l'appareil n'est relié à aucun autre, il n'a pas de choix à dater : ils le seront tous le jour où il le sera.
        if (joining || memory.link.first().joined) memory.remember(total, choicesOf(db.profiles().all(), prefs.snapshot())) else memory.remember(Shared(gone = total.gone), Choices())
        total
    }

    /** Un enfant supprimé ici doit l'être aussi ailleurs. Sans autre appareil, cela ne regarde personne. */
    suspend fun forget(createdAt: Long) {
        if (!memory.link.first().joined) return
        val known = memory.known()
        memory.remember(known.copy(gone = known.gone + (createdAt to Shared.DELETED)), memory.here())
    }

    private suspend fun write(total: Shared, nowMs: Long, playing: () -> Boolean) {
        val before = content()
        val profiles = db.profiles()
        val progress = db.progress()
        val here = before.profiles.groupBy { total.homeOf(it.createdAt) }
        val ids = HashMap<Long, Long>()
        for ((key, child) in total.children.entries.sortedBy { it.key }) {
            // Deux profils réunis : le premier reste, et garde son numéro ; l'autre s'en va avec ses lignes, déjà comptées dans le total.
            val old = here[key]?.minByOrNull { it.createdAt }
            val new = child.profile(id = old?.id ?: 0L, key)
            ids[key] = if (new == old) old.id else profiles.save(new)
        }
        val staying = ids.values.toSet()
        for (leaving in before.profiles) if (leaving.id !in staying) profiles.deleteById(leaving.id)

        val had = before.byChild()
        for ((key, child) in total.children) {
            val id = ids.getValue(key)
            val old = had[id] ?: SharedChild()
            progress.insertGraphemes(child.sounds.filter { (k, row) -> old.sounds[k] != row }.values.map { it.copy(profileId = id) })
            progress.insertWords(child.words.filter { (k, row) -> old.words[k] != row }.values.map { it.copy(profileId = id) })
            progress.insertSkills(child.skills.filter { (k, row) -> old.skills[k] != row }.values.map { it.copy(profileId = id) })
            progress.insertGames(child.games.filter { (k, _) -> k !in old.games }.values.sortedBy { it.playedAt }.map { it.copy(id = 0L, profileId = id) })
        }
        progress.forgetGames(keep = RoomProgressRepository.MOST_GAMES)

        // L'enfant qui jouait a rejoint un autre profil : c'est celui-là qui joue.
        val active = before.settings[SettingName.ACTIVE_PROFILE] as? Long
        val moved = before.profiles.firstOrNull { it.id == active }?.takeIf { it.id !in staying }?.let { ids[total.homeOf(it.createdAt)] }
        // Les réglages ne s'annulent pas : ils ne s'écrivent qu'une fois le reste assuré.
        if (playing()) throw GameStartedException()
        val settings = settingsOf(total, ids) + listOfNotNull(moved?.let { SettingName.ACTIVE_PROFILE to it })
        // Seulement ce qui change : un réglage que les parents touchent à cet instant n'est pas écrasé par sa valeur d'avant.
        prefs.restore(settings.filter { (name, value) -> before.settings[name] != value }, playTimesOf(total, ids, nowMs))
    }
}

internal fun SharedChild.profile(id: Long, key: Long) = ChildProfile(
    id = id,
    name = name,
    avatarId = avatarId,
    createdAt = key,
    unlockedUpToStep = Progression.safeStep(choices[SharedChild.STEP]?.value?.toIntOrNull() ?: 1),
    leftHanded = choices[SharedChild.LEFT_HANDED]?.value == YES,
)

/** Les lignes de chaque enfant, par numéro de profil, sans ce numéro. */
internal fun UserBackup.Content.byChild(): Map<Long, SharedChild> {
    val sounds = graphemes.groupBy { it.profileId }
    val words = words.groupBy { it.profileId }
    val skills = skills.groupBy { it.profileId }
    val games = games.groupBy { it.profileId }
    return profiles.associate { child ->
        child.id to SharedChild(
            sounds = sounds[child.id].orEmpty().associate { it.graphemeId to it.copy(profileId = 0L) },
            words = words[child.id].orEmpty().associate { it.wordId to it.copy(profileId = 0L) },
            skills = skills[child.id].orEmpty().associate { (it.schoolLevel to it.skillId) to it.copy(profileId = 0L) },
            games = games[child.id].orEmpty().associate { it.key to it.copy(id = 0L, profileId = 0L) },
        )
    }
}

/** Les choix d'un appareil, sans leur date. */
data class Choices(val children: Map<Long, Map<String, String>> = emptyMap(), val settings: Map<String, String> = emptyMap())

private fun choicesOf(profiles: List<ChildProfile>, settings: Map<String, Any>): Choices {
    val more = childChoices(settings)
    val children = profiles.associate {
        it.createdAt to mapOf(
            SharedChild.NAME to it.name,
            SharedChild.AVATAR to it.avatarId,
            SharedChild.LEFT_HANDED to if (it.leftHanded) YES else NO,
            SharedChild.STEP to it.unlockedUpToStep.toString(),
        ) + more[it.id].orEmpty()
    }
    return Choices(children, sharedSettings(settings))
}

/**
 * Un contenu lu sur l'appareil ou dans une sauvegarde, prêt à être additionné. [here] : ce que l'appareil avait fait des choix de [known]. Une version plus ancienne ne sait pas
 * toujours les suivre (une étape qu'elle n'a pas) : tant que personne n'y touche ici, ce n'est pas un nouveau choix.
 */
internal fun sharedOf(content: UserBackup.Content, playTimes: Map<Long, PlayTime>, known: Shared, here: Choices, nowMs: Long, firstAt: Long): Shared {
    fun dated(now: Map<String, String>, before: Map<String, Choice>, here: Map<String, String>?) = before + now.mapValues { (key, value) ->
        val old = before[key]
        if (old != null && (value == old.value || value == here?.get(key))) old else Choice(value, if (old == null) firstAt else old.later(nowMs))
    }
    val choices = choicesOf(content.profiles, content.settings)
    val rows = content.byChild()
    val children = content.profiles.associate {
        val before = known.children[it.createdAt]?.choices.orEmpty()
        val chosen = dated(choices.children.getValue(it.createdAt), before, here.children[it.createdAt])
        it.createdAt to rows.getValue(it.id).copy(choices = chosen + playChoices(playTimes[it.id], before, nowMs))
    }
    val full = content.games.size >= RoomProgressRepository.MOST_GAMES
    return Shared(children, dated(choices.settings, known.settings, here.settings), known.gone, since = if (full) content.games.minOf { it.playedAt } else 0L)
}

/**
 * Le temps de jeu porte déjà sa date. La pause, elle, n'est datée que quand elle commence ou quand les parents la lèvent : finie d'elle-même, elle ne dit rien,
 * et surtout pas de réveiller Léo sur un autre appareil.
 */
private fun playChoices(time: PlayTime?, before: Map<String, Choice>, nowMs: Long): Map<String, Choice> {
    val old = before[SharedChild.REST]
    val rest = if (time != null && time.restUntil > nowMs) "${time.restFrom}.${time.restUntil}" else ""
    val oldRest = old?.value.orEmpty().takeIf { restOf(it, nowMs) != null }.orEmpty()
    return listOfNotNull(
        if (rest == oldRest) null else SharedChild.REST to Choice(rest, old?.later(nowMs) ?: nowMs),
        time?.takeIf { it.lastAt > 0L && !it.isResting }?.let { SharedChild.PLAYED to Choice(it.playedMs.toString(), it.lastAt) },
    ).toMap()
}

/** Le moment d'un choix qui remplace celui-ci : après lui, même si l'horloge de cet appareil retarde. */
private fun Choice.later(nowMs: Long): Long = maxOf(nowMs, at + 1)

private fun restOf(value: String, nowMs: Long): PlayTime? {
    val (from, until) = value.split(".").mapNotNull { it.toLongOrNull() }.takeIf { it.size == 2 } ?: return null
    return PlayTime(restFrom = from, restUntil = until).takeIf { until > nowMs }
}

private fun playTimesOf(total: Shared, ids: Map<Long, Long>, nowMs: Long): Map<Long, PlayTime> = total.children.entries.associate { (key, child) ->
    val played = child.choices[SharedChild.PLAYED]
    ids.getValue(key) to (restOf(child.choices[SharedChild.REST]?.value.orEmpty(), nowMs) ?: PlayTime(playedMs = played?.value?.toLongOrNull() ?: 0L, lastAt = played?.at ?: 0L))
}

internal const val YES = "1"
internal const val NO = "0"
