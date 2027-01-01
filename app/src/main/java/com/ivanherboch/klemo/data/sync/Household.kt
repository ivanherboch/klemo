package com.ivanherboch.klemo.data.sync

import androidx.room.withTransaction
import com.ivanherboch.klemo.content.PlayTime
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.GameHistory
import com.ivanherboch.klemo.data.KlemoDatabase
import com.ivanherboch.klemo.data.RoomProgressRepository
import com.ivanherboch.klemo.data.SettingName
import com.ivanherboch.klemo.data.SettingsBackup
import com.ivanherboch.klemo.data.UserBackup
import com.ivanherboch.klemo.review.SharedReviews
import kotlinx.coroutines.flow.first

/** Un enfant, tel qu'on le montre à l'adulte pour lui demander qui il est. */
data class ChildCard(val key: Long, val name: String, val avatarId: String)

/** « Est-ce le même enfant ? » : [mine] n'est connu que de cet appareil, [others] que des autres. */
data class SameChild(val mine: ChildCard, val others: List<ChildCard>)

/**
 * Les profils réunis, d'après ce que l'adulte répond ([same] : la clé de l'enfant, ou nul si c'en est un autre). La question ne se pose que si chacun a un enfant que l'autre
 * ne connaît pas : le plus souvent le même, dont le profil a été créé deux fois. Le profil le plus ancien reste. Un enfant supprimé ne se propose pas.
 */
internal suspend fun Shared.reunited(mine: Shared, same: suspend (SameChild) -> Long?): Map<Long, Long> {
    val all = Shared(gone = gone).with(Shared(gone = mine.gone))
    val known = (children.keys + mine.children.keys).associateWith(all::homeOf)
    fun strangers(from: Shared, to: Shared) = from.children.filter { (key, child) -> child.deletedAt == 0L && known[key] != null && to.children.keys.none { known[it] == known[key] } }.map { (key, child) -> ChildCard(key, child.name, child.avatarId) }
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

/**
 * Un enfant repris d'une sauvegarde revient, même s'il est supprimé sur l'appareil ([mine]). Effacé pour de bon, il revient sous une autre clé : l'ancienne reste effacée
 * sur tous les appareils.
 */
internal fun Shared.reviving(mine: Shared, nowMs: Long): Shared {
    val back = children.mapKeys { (key, _) -> if (mine.homeOf(key) != null) key else generateSequence(key + 1) { it + 1 }.first { it !in mine.gone } }.toMutableMap()
    for (home in children.keys.mapNotNull(mine::homeOf)) {
        val deleted = mine.children[home]?.takeIf { it.deletedAt != 0L } ?: continue
        val child = back[home] ?: SharedChild()
        back[home] = child.copy(choices = child.choices + (SharedChild.DELETED to deleted.recovered(nowMs).choices.getValue(SharedChild.DELETED)))
    }
    return copy(children = back)
}

/** Avant d'être relié, un appareil a pu supprimer un enfant pour lui seul : si la famille ([others]) l'a toujours, il y reste. */
private fun Shared.sparing(others: List<Shared>): Shared = copy(
    children = children.mapValues { (key, child) -> if (others.any { it.children[key]?.deletedAt == 0L }) child.copy(choices = child.choices - SharedChild.DELETED) else child },
)

/** Un jeu vient de commencer pendant l'addition : elle est annulée, et se refera après lui. */
class GameStartedException : Exception()

/**
 * Les enfants de cet appareil, additionnés à ceux d'un autre appareil ou d'un fichier.
 * Une seule transaction : tout s'ajoute, ou rien ne change. [reviews] : ce que les parents pensent des sons et des dessins.
 */
class Household(
    private val db: KlemoDatabase,
    private val prefs: SettingsBackup,
    private val memory: SyncMemory,
    private val reviews: SharedReviews = SharedReviews(),
    private val history: GameHistory? = null,
) {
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
        sharedOf(content(), prefs.playTimes(), known.copy(gone = known.gone + gone), memory.here(), nowMs, firstAt, reviews.read())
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
        val linked = joining || memory.link.first().joined
        val mine = shared(nowMs, firstAt, gone).let { if (joining) it.sparing(others) else it }
        val sum = others.fold(mine, Shared::with)
        val total = if (linked) sum.settled(nowMs) else sum
        // Même sans nouvelles des autres : un enfant supprimé depuis trop longtemps, ou que la version d'avant ne savait pas cacher.
        val upToDate = db.profiles().all().all { it == total.children[it.createdAt]?.profile(it.id, it.createdAt) }
        if (others.isNotEmpty() || gone.isNotEmpty() || !upToDate) write(total, nowMs, playing)
        // Tant que l'appareil n'est relié à aucun autre, il n'a pas de choix à dater : ils le seront tous le jour où il le sera.
        if (linked) memory.remember(total, choicesOf(db.profiles().all(), prefs.snapshot(), reviews.read())) else memory.remember(Shared(gone = total.gone), Choices())
        total
    }

    /** Efface les enfants supprimés depuis trop longtemps. Relié à d'autres appareils, il attend l'échange : l'un d'eux l'a peut-être récupéré. */
    suspend fun tidy(nowMs: Long) {
        if (memory.link.first().joined) return
        for (child in db.profiles().all()) if (child.isDeleted && ChildProfile.isExpired(child.deletedAt, nowMs)) db.profiles().deleteById(child.id)
    }

    /** Un enfant effacé ici doit l'être aussi ailleurs. */
    suspend fun forget(createdAt: Long) = tellOthers { it.copy(gone = it.gone + (createdAt to Shared.ERASED)) }

    /** L'historique des jeux est effacé ici : il doit l'être aussi ailleurs. */
    suspend fun forgetHistory(nowMs: Long) = tellOthers {
        val at = it.settings[Shared.HISTORY_CLEARED]?.later(nowMs) ?: nowMs
        it.copy(settings = it.settings + (Shared.HISTORY_CLEARED to Choice("$nowMs", at)))
    }

    /** Sans autre appareil, cela ne regarde personne. Dans une transaction, comme l'addition : l'une ne passe pas par-dessus l'autre. */
    private suspend fun tellOthers(change: (Shared) -> Shared) = db.withTransaction {
        if (memory.link.first().joined) memory.remember(change(memory.known()), memory.here())
    }

    /** L'historique des jeux de chaque enfant du [total], une fois ajouté celui des autres appareils ([others], par enfant). */
    suspend fun meetHistory(total: Shared, others: List<Map<Long, List<String>>>, nowMs: Long): Map<Long, List<String>> {
        val history = history ?: return emptyMap()
        val theirs = others.flatMap { it.entries }.groupBy({ total.homeOf(it.key) }, { it.value })
        return db.profiles().all().associate { it.createdAt to history.meet(it, theirs[it.createdAt].orEmpty().flatten(), minOf(total.historyClearedAt, nowMs), nowMs) }.filterValues { it.isNotEmpty() }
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
        val judged = reviews.read()
        reviews.write(total.settings.filterKeys { it.startsWith(SharedReviews.PREFIX) }.mapValues { it.value.value }.filter { (name, review) -> judged[name].orEmpty() != review })
        // Seulement ce qui change : un réglage que les parents touchent à cet instant n'est pas écrasé par sa valeur d'avant.
        prefs.restore(settings.filter { (name, value) -> before.settings[name] != value }, playTimesOf(total, ids, nowMs))
    }
}

internal fun SharedChild.profile(id: Long, key: Long) = ChildProfile(
    id = id,
    name = name,
    avatarId = avatarId,
    createdAt = key,
    unlockedUpToStep = choices.readingStep() ?: 1,
    leftHanded = choices[SharedChild.LEFT_HANDED]?.value == YES,
    deletedAt = deletedAt,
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

private fun choicesOf(profiles: List<ChildProfile>, settings: Map<String, Any>, reviews: Map<String, String>): Choices {
    val more = childChoices(settings)
    val children = profiles.associate {
        it.createdAt to mapOf(
            SharedChild.NAME to it.name,
            SharedChild.AVATAR to it.avatarId,
            SharedChild.LEFT_HANDED to if (it.leftHanded) YES else NO,
            SharedChild.STEP to Progression.toSix(it.unlockedUpToStep).toString(),
            SharedChild.STAGE to it.unlockedUpToStep.toString(),
        ) + more[it.id].orEmpty() + if (it.isDeleted) mapOf(SharedChild.DELETED to "${it.deletedAt}") else emptyMap()
    }
    return Choices(children, sharedSettings(settings) + reviews)
}

/**
 * Un contenu lu sur l'appareil ou dans une sauvegarde, prêt à être additionné. [here] : ce que l'appareil avait fait des choix de [known]. Une version plus ancienne ne sait pas
 * toujours les suivre (une étape qu'elle n'a pas) : tant que personne n'y touche ici, ce n'est pas un nouveau choix.
 */
internal fun sharedOf(content: UserBackup.Content, playTimes: Map<Long, PlayTime>, known: Shared, here: Choices, nowMs: Long, firstAt: Long, reviews: Map<String, String> = emptyMap()): Shared {
    fun dated(now: Map<String, String>, before: Map<String, Choice>, here: Map<String, String>?) = before + now.mapValues { (key, value) ->
        val old = before[key]
        if (old != null && (value == old.value || value == here?.get(key))) old else Choice(value, if (old == null) firstAt else old.later(nowMs))
    }
    val choices = choicesOf(content.profiles, content.settings, reviews)
    // Un avis que cet appareil avait et n'a plus : les parents l'ont retiré.
    val withdrawn = here.settings.keys.filter { it.startsWith(SharedReviews.PREFIX) && it !in choices.settings }.associateWith { "" }
    val rows = content.byChild()
    val children = content.profiles.associate {
        val before = known.children[it.createdAt]?.choices.orEmpty()
        val chosen = dated(choices.children.getValue(it.createdAt), before, here.children[it.createdAt])
        // Comptée sur douze depuis la 0.57, la même étape n'est pas un nouveau choix : elle garde la date de l'ancien.
        val step = before[SharedChild.STEP]?.takeIf { step -> SharedChild.STAGE !in before && step == chosen[SharedChild.STEP] }
        val stage = if (step == null) emptyMap() else mapOf(SharedChild.STAGE to chosen.getValue(SharedChild.STAGE).copy(at = step.at))
        val child = rows.getValue(it.id).copy(choices = chosen + stage + playChoices(playTimes[it.id], before, nowMs))
        it.createdAt to child.copy(choices = child.choices + deletionChoice(it.deletedAt, before, here.children[it.createdAt], nowMs))
    }
    val full = content.games.size >= RoomProgressRepository.MOST_GAMES
    return Shared(children, dated(choices.settings + withdrawn, known.settings, here.settings), known.gone, since = if (full) content.games.minOf { it.playedAt } else 0L)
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
        time?.takeIf { it.todayAt > 0L }?.let { SharedChild.TODAY to Choice(it.todayMs.toString(), it.todayAt) },
    ).toMap()
}

/** Une suppression porte déjà sa date. Un enfant est récupéré si cet appareil le tenait pour supprimé ([here]) : une version qui ne savait pas le cacher n'a rien décidé. */
private fun deletionChoice(deletedAt: Long, before: Map<String, Choice>, here: Map<String, String>?, nowMs: Long): Map<String, Choice> {
    val old = before[SharedChild.DELETED]
    return when {
        old?.value == "$deletedAt" -> emptyMap()
        deletedAt != 0L -> mapOf(SharedChild.DELETED to Choice("$deletedAt", old?.later(deletedAt) ?: deletedAt))
        old != null && here != null && SharedChild.DELETED in here -> mapOf(SharedChild.DELETED to Choice("", old.later(nowMs)))
        else -> emptyMap()
    }
}

private fun restOf(value: String, nowMs: Long): PlayTime? {
    val (from, until) = value.split(".").mapNotNull { it.toLongOrNull() }.takeIf { it.size == 2 } ?: return null
    return PlayTime(restFrom = from, restUntil = until).takeIf { until > nowMs }
}

private fun playTimesOf(total: Shared, ids: Map<Long, Long>, nowMs: Long): Map<Long, PlayTime> = total.children.entries.associate { (key, child) ->
    val played = child.choices[SharedChild.PLAYED]
    val today = child.choices[SharedChild.TODAY]
    val time = restOf(child.choices[SharedChild.REST]?.value.orEmpty(), nowMs) ?: PlayTime(playedMs = played?.value?.toLongOrNull() ?: 0L, lastAt = played?.at ?: 0L)
    ids.getValue(key) to time.copy(todayMs = today?.value?.toLongOrNull() ?: 0L, todayAt = today?.at ?: 0L)
}

internal const val YES = "1"
internal const val NO = "0"
