package com.ivanherboch.klemo

import androidx.compose.material.icons.Icons
import androidx.compose.ui.graphics.vector.ImageVector
import com.ivanherboch.klemo.ui.icons.ContentCopy as GenContentCopy
import com.ivanherboch.klemo.ui.icons.DeleteOutline as GenDeleteOutline
import com.ivanherboch.klemo.ui.icons.DoorFront as GenDoorFront
import com.ivanherboch.klemo.ui.icons.Download as GenDownload
import com.ivanherboch.klemo.ui.icons.GraphicEq as GenGraphicEq
import com.ivanherboch.klemo.ui.icons.Hearing as GenHearing
import com.ivanherboch.klemo.ui.icons.RecordVoiceOver as GenRecordVoiceOver
import com.ivanherboch.klemo.ui.icons.RestartAlt as GenRestartAlt
import com.ivanherboch.klemo.ui.icons.Stop as GenStop
import com.ivanherboch.klemo.ui.icons.SystemUpdate as GenSystemUpdate
import com.ivanherboch.klemo.ui.icons.ThumbDown as GenThumbDown
import com.ivanherboch.klemo.ui.icons.ThumbUp as GenThumbUp
import com.ivanherboch.klemo.ui.icons.Upload as GenUpload
import com.ivanherboch.klemo.ui.icons.VolumeOff as GenVolumeOff
import com.ivanherboch.klemo.ui.icons.VolumeUp as GenVolumeUp
import com.ivanherboch.klemo.ui.icons.VpnKey as GenVpnKey
import org.junit.Assert.assertEquals
import org.junit.Test

/** Vérifie que chaque icône générée dans KlemoIcons.kt est identique à l'icône Material officielle. */
class KlemoIconsTest {
    private fun check(name: String, generated: ImageVector, family: String, clsName: String, receiver: Any) {
        val cls = Class.forName("androidx.compose.material.icons.$family.${clsName}Kt")
        val official = cls.getMethod("get$clsName", receiver.javaClass).invoke(null, receiver) as ImageVector
        assertEquals("$name : autoMirror", official.autoMirror, generated.autoMirror)
        assertEquals("$name : nombre de nœuds", official.root.size, generated.root.size)
        assertEquals("$name : nom", official.name, generated.name)
    }

    @Test
    fun generatedIconsMatchMaterialOfficial() {
        check("VolumeOff", Icons.AutoMirrored.Rounded.GenVolumeOff, "automirrored.rounded", "VolumeOff", Icons.AutoMirrored.Rounded)
        check("VolumeUp", Icons.AutoMirrored.Rounded.GenVolumeUp, "automirrored.rounded", "VolumeUp", Icons.AutoMirrored.Rounded)
        check("ContentCopy", Icons.Rounded.GenContentCopy, "rounded", "ContentCopy", Icons.Rounded)
        check("DeleteOutline", Icons.Rounded.GenDeleteOutline, "rounded", "DeleteOutline", Icons.Rounded)
        check("DoorFront", Icons.Rounded.GenDoorFront, "rounded", "DoorFront", Icons.Rounded)
        check("Download", Icons.Rounded.GenDownload, "rounded", "Download", Icons.Rounded)
        check("GraphicEq", Icons.Rounded.GenGraphicEq, "rounded", "GraphicEq", Icons.Rounded)
        check("Hearing", Icons.Rounded.GenHearing, "rounded", "Hearing", Icons.Rounded)
        check("RecordVoiceOver", Icons.Rounded.GenRecordVoiceOver, "rounded", "RecordVoiceOver", Icons.Rounded)
        check("RestartAlt", Icons.Rounded.GenRestartAlt, "rounded", "RestartAlt", Icons.Rounded)
        check("Stop", Icons.Rounded.GenStop, "rounded", "Stop", Icons.Rounded)
        check("SystemUpdate", Icons.Rounded.GenSystemUpdate, "rounded", "SystemUpdate", Icons.Rounded)
        check("ThumbDown", Icons.Rounded.GenThumbDown, "rounded", "ThumbDown", Icons.Rounded)
        check("ThumbUp", Icons.Rounded.GenThumbUp, "rounded", "ThumbUp", Icons.Rounded)
        check("Upload", Icons.Rounded.GenUpload, "rounded", "Upload", Icons.Rounded)
        check("VpnKey", Icons.Rounded.GenVpnKey, "rounded", "VpnKey", Icons.Rounded)
    }
}
