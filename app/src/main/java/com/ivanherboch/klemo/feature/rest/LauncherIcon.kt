package com.ivanherboch.klemo.feature.rest

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED
import android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED
import android.os.Build
import com.ivanherboch.klemo.KlemoApp
import com.ivanherboch.klemo.data.KlemoSettings
import com.ivanherboch.klemo.data.ProfileRepository
import com.ivanherboch.klemo.data.SettingsRepository
import com.ivanherboch.klemo.data.activeProfileFlow
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Les deux icônes de Klémo : deux entrées du manifeste vers la même activité, une seule allumée à la fois. Leurs noms ne changent jamais. */
enum class IconFace(val entry: String) {
    /** Porte le nom de l'activité d'avant la 0.26.0 : le raccourci déjà posé chez les familles y est attaché. */
    AWAKE("com.ivanherboch.klemo.MainActivity"),
    ASLEEP("com.ivanherboch.klemo.SleepingLeo"),
}

/**
 * Quand Léo dort, l'icône de Klémo dort aussi : l'enfant voit qu'il faut attendre avant même d'ouvrir l'application.
 *
 * Android ferme une application dont l'icône est échangée. L'échange se fait donc toujours en l'absence de l'enfant : dès qu'il a quitté Klémo si rien
 * n'était commencé, plus tard sinon ([busy]). La fin de la pause est confiée à une alarme, qui n'a besoin ni d'un Klémo ouvert, ni d'une autorisation.
 */
class LauncherIcon(
    private val context: Context,
    private val profileRepo: ProfileRepository,
    private val settingsRepo: SettingsRepository,
    private val scope: CoroutineScope,
    private val clockMs: () -> Long = System::currentTimeMillis,
    private val zone: ZoneId = ZoneId.systemDefault(),
) {
    private val packages: PackageManager get() = context.packageManager

    @Volatile
    private var inFront = false

    /** Un jeu, une page ou l'Espace parents est ouvert : le fermer ferait perdre quelque chose. */
    @Volatile
    var busy = false

    fun onShown() {
        inFront = true
    }

    /** L'enfant quitte Klémo, ou l'écran s'éteint. */
    fun onLeft() {
        inFront = false
        val wait = busy
        scope.launch {
            // Le temps que tout s'enregistre, ou qu'il revienne aussitôt.
            delay(SETTLE_MS)
            follow(wait)
        }
    }

    /** Accorde l'icône au sommeil de Léo et programme le prochain changement. [wait] : ce qui est ouvert passe d'abord. */
    suspend fun follow(wait: Boolean = false) {
        if (inFront) return
        val restUntil = restUntil()
        val face = if (restUntil == null) IconFace.AWAKE else IconFace.ASLEEP
        val change = face != shown()
        callBackAt(if (change && wait) clockMs() + LATER_MS else restUntil)
        // Relu au dernier moment : l'enfant a pu rouvrir Klémo pendant ces lectures, et l'échange le fermerait devant lui.
        if (change && !wait && !inFront) show(face)
    }

    /** Fin de la pause en cours ; nul si Léo est réveillé, ou si son icône ne doit pas changer. */
    private suspend fun restUntil(): Long? {
        val now = activeProfileFlow(profileRepo, settingsRepo).first()
        if (!sleepsWith(now.settings)) return null
        return settingsRepo.playTime(now.active?.id ?: return null).at(clockMs(), now.settings.playRule, zone).takeIf { it.isResting }?.restUntil
    }

    private fun sleepsWith(settings: KlemoSettings) = settings.iconSleeps ?: !homeDropsIcons()

    /** Vrai si l'écran d'accueil du téléphone est de ceux qui retirent un raccourci dont l'icône change : l'enfant ne trouverait plus Klémo. */
    fun homeDropsIcons(): Boolean {
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        return packages.resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName in DROPPING_HOMES
    }

    private fun name(face: IconFace) = ComponentName(context.packageName, face.entry)

    fun shown(): IconFace =
        if (packages.getComponentEnabledSetting(name(IconFace.ASLEEP)) == COMPONENT_ENABLED_STATE_ENABLED) IconFace.ASLEEP else IconFace.AWAKE

    /**
     * Échange les deux icônes, en dernier : sans `DONT_KILL_APP`, Android ferme aussitôt Klémo, mais prévient aussitôt l'écran d'accueil. Avec, il attendrait
     * dix secondes, pendant lesquelles l'ancienne icône ne s'ouvre plus et un enfant revenu jouer serait mis dehors.
     */
    private fun show(face: IconFace) {
        val other = IconFace.entries.first { it != face }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packages.setComponentEnabledSettings(
                listOf(
                    PackageManager.ComponentEnabledSetting(name(face), COMPONENT_ENABLED_STATE_ENABLED, 0),
                    PackageManager.ComponentEnabledSetting(name(other), COMPONENT_ENABLED_STATE_DISABLED, 0),
                ),
            )
        } else {
            // La nouvelle d'abord : Klémo a toujours au moins une icône.
            packages.setComponentEnabledSetting(name(face), COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP)
            packages.setComponentEnabledSetting(name(other), COMPONENT_ENABLED_STATE_DISABLED, 0)
        }
    }

    /** Une seule alarme à la fois. Sans l'autorisation des réveille-matin, Android la donne à dix minutes près ; elle n'allume jamais l'écran. */
    private fun callBackAt(atMs: Long?) {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        val call = PendingIntent.getBroadcast(context, 0, Intent(context, IconReceiver::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        if (atMs == null) alarms.cancel(call) else alarms.setWindow(AlarmManager.RTC, atMs, WINDOW_MS, call)
    }

    companion object {
        const val SETTLE_MS = 1_000L
        const val LATER_MS = 600_000L
        const val WINDOW_MS = 600_000L

        /** Pixel, Android d'origine, LineageOS et Lawnchair (vu dans leur code : `PackageUpdatedTask`), Niagara (signalé par ses utilisateurs). */
        private val DROPPING_HOMES = setOf(
            "com.google.android.apps.nexuslauncher", "com.android.launcher3", "org.lineageos.trebuchet", "app.lawnchair", "app.lawnchair.play", "bitpit.launcher",
        )
    }
}

/** La pause est finie, l'appareil redémarre ou Klémo vient d'être mis à jour : l'icône se remet d'accord avec Léo. */
class IconReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val container = (context.applicationContext as KlemoApp).container
        val pending = goAsync()
        container.scope.launch {
            try {
                container.launcherIcon.follow()
            } finally {
                pending?.finish()
            }
        }
    }
}
