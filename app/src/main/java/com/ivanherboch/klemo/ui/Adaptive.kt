package com.ivanherboch.klemo.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable

/** Choisit une valeur selon l'appareil : téléphone ou tablette. */
@Composable
@ReadOnlyComposable
fun <T> adaptive(phone: T, tablet: T): T = if (LocalIsTablet.current) tablet else phone

/** Même chose, avec une valeur resserrée pour les écrans très peu hauts (téléphone couché). */
@Composable
@ReadOnlyComposable
fun <T> adaptive(phone: T, compact: T, tablet: T): T =
    if (LocalCompactHeight.current) compact else adaptive(phone, tablet)
