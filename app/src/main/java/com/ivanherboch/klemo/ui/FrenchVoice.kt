package com.ivanherboch.klemo.ui

import android.content.Context
import android.widget.Toast
import com.ivanherboch.klemo.voice.AndroidVoice

/** Ouvre l'installation d'une voix française dans les réglages d'Android, ou dit pourquoi ce n'est pas possible. */
fun openFrenchVoiceInstaller(context: Context) {
    if (!AndroidVoice.openInstallFrenchVoice(context)) {
        Toast.makeText(context, "Impossible d'ouvrir les paramètres de synthèse vocale.", Toast.LENGTH_SHORT).show()
    }
}
