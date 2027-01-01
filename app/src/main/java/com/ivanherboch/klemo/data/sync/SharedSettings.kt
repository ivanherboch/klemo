package com.ivanherboch.klemo.data.sync

import com.ivanherboch.klemo.data.SettingName

/*
 * Les réglages, d'un appareil à l'autre. Ils voyagent en texte, tels qu'ils sont écrits : une version plus ancienne transmet sans l'abîmer une leçon qu'elle ne connaît pas.
 * Restent propres à chaque appareil : l'enfant qui joue, car deux enfants peuvent jouer en même temps, et l'icône endormie, que certains écrans d'accueil font disparaître.
 */

/**
 * Réglages communs à la famille, et comment les relire. Les cinq premiers datent d'avant la 0.52 : un enfant qui a les siens ne les suit plus, mais une version plus ancienne
 * n'a qu'eux.
 */
private val FAMILY_SETTINGS: Map<String, (String) -> Any?> = mapOf(
    SettingName.LETTER_STYLE to String::toString,
    SettingName.SPEECH_RATE to String::toFloatOrNull,
    SettingName.SESSION_MINUTES to String::toIntOrNull,
    SettingName.PLAY_MINUTES to String::toIntOrNull,
    SettingName.REST_MINUTES to String::toIntOrNull,
    SettingName.SOUND_EFFECTS to String::toBooleanStrictOrNull,
    SettingName.HAPTICS to String::toBooleanStrictOrNull,
    SettingName.KEEPS_HISTORY to String::toBooleanStrictOrNull,
)

/** Réglages de chaque enfant, une entrée par enfant sur la même ligne : `1:ms,2:cp`. */
private val CHILD_SETTINGS = mapOf(
    SettingName.SCHOOL_LEVELS to SharedChild.LEVEL,
    SettingName.PROGRAMMES to SharedChild.PROGRAMME,
    SettingName.LETTER_STYLES to SharedChild.LETTER_STYLE,
    SettingName.SPEECH_RATES to SharedChild.SPEECH_RATE,
    SettingName.SESSIONS_MINUTES to SharedChild.SESSION_MINUTES,
    SettingName.PLAYS_MINUTES to SharedChild.PLAY_MINUTES,
    SettingName.RESTS_MINUTES to SharedChild.REST_MINUTES,
    SettingName.DAYS_MINUTES to SharedChild.DAY_MINUTES,
    SettingName.READING_COMFORTS to SharedChild.READING_COMFORT,
    SettingName.FAST_MODES to SharedChild.FAST_MODE,
    SettingName.CLASSES_SOUNDS to SharedChild.CLASS_SOUNDS,
    SettingName.ADVICE_SEEN to SharedChild.ADVICE_SEEN,
    SettingName.PAUSES_LIFTED to SharedChild.PAUSES_LIFTED,
    SettingName.LATELY_ASKED to SharedChild.LATELY_ASKED,
)

/** Les leçons faites, `1:SYLLABLES:1=0.1.2` : l'enfant, le mode, l'étape, puis les leçons. */
private val LESSON_SETTINGS = mapOf(SettingName.LESSONS_DONE to SharedChild.LESSONS, SettingName.LESSONS_LEARNED to SharedChild.LEARNED)

internal fun sharedSettings(settings: Map<String, Any>): Map<String, String> = settings.filterKeys { it in FAMILY_SETTINGS }.mapValues { it.value.toString() }

/** Les choix de chaque enfant, par numéro de profil. */
internal fun childChoices(settings: Map<String, Any>): Map<Long, Map<String, String>> {
    val choices = HashMap<Long, MutableMap<String, String>>()
    fun add(child: String, key: String, value: String) {
        choices.getOrPut(child.toLongOrNull() ?: return) { mutableMapOf() }[key] = value
    }
    for ((setting, key) in CHILD_SETTINGS) entries(settings[setting]) { add(it.substringBefore(":"), key, it.substringAfter(":")) }
    for ((setting, prefix) in LESSON_SETTINGS) entries(settings[setting]) { add(it.substringBefore(":"), prefix + it.substringAfter(":").substringBefore("="), it.substringAfter("=")) }
    return choices
}

private inline fun entries(line: Any?, each: (String) -> Unit) = (line as? String).orEmpty().split(",").filter { ":" in it }.forEach(each)

/** Le chemin inverse : les réglages à écrire sur cet appareil, où l'enfant de clé `k` porte le numéro `ids[k]`. */
internal fun settingsOf(total: Shared, ids: Map<Long, Long>): Map<String, Any> {
    fun line(entry: (id: Long, choices: Map<String, Choice>) -> List<String>) = total.children.entries.flatMap { (key, child) -> entry(ids.getValue(key), child.choices) }.joinToString(",")
    val family = FAMILY_SETTINGS.mapNotNull { (name, read) -> total.settings[name]?.let { read(it.value) }?.let { name to it } }
    val children = CHILD_SETTINGS.map { (name, key) -> name to line { id, choices -> listOfNotNull(choices[key]?.let { "$id:${it.value}" }) } }
    val lessons = LESSON_SETTINGS.map { (name, prefix) ->
        name to line { id, choices -> choices.filterKeys { it.startsWith(prefix) }.map { (key, lessons) -> "$id:${key.removePrefix(prefix)}=${lessons.value}" } }
    }
    return (family + children + lessons).toMap()
}
