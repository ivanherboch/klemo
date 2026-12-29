package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.Form
import org.junit.Assert

/*
 * Les vérifications de JUnit, avec un message qui ne s'écrit que si elles échouent. Décrire un jeu prend bien plus longtemps que le vérifier,
 * et certains tests en vérifient des dizaines de milliers.
 */

internal inline fun assertTrue(ok: Boolean, message: () -> String) {
    if (!ok) Assert.fail(message())
}

internal inline fun assertFalse(wrong: Boolean, message: () -> String) = assertTrue(!wrong, message)

/** Pas « assertEquals » : entre deux textes, JUnit prendrait le premier pour son message, et le message pour la valeur obtenue. */
internal inline fun <T> verifyEquals(expected: T, actual: T, message: () -> String) {
    if (expected != actual) Assert.assertEquals(message(), expected, actual)
}

/** Ce qui distingue une carte d'une autre pour l'enfant : ni la couleur d'une forme, ni la façon de poser une collection. */
internal fun meaning(face: Face): Any = when (face) {
    is Face.Group -> face.count
    is Face.Figure -> if (face.form == Form.DISC) face.form to face.color else face.form
    is Face.Pencil -> face.length
    is Face.PencilRow -> face.pencils.map { it.length }
    else -> face
}
