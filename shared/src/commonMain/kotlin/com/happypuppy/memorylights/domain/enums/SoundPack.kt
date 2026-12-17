package com.happypuppy.memorylights.domain.enums

import com.happypuppy.memorylights.resources.Res
import com.happypuppy.memorylights.resources.sound_pack_custom_desc
import com.happypuppy.memorylights.resources.sound_pack_custom_name
import com.happypuppy.memorylights.resources.sound_pack_electronic_desc
import com.happypuppy.memorylights.resources.sound_pack_electronic_name
import com.happypuppy.memorylights.resources.sound_pack_funny_desc
import com.happypuppy.memorylights.resources.sound_pack_funny_name
import com.happypuppy.memorylights.resources.sound_pack_musical_desc
import com.happypuppy.memorylights.resources.sound_pack_musical_name
import com.happypuppy.memorylights.resources.sound_pack_nature_desc
import com.happypuppy.memorylights.resources.sound_pack_nature_name
import com.happypuppy.memorylights.resources.sound_pack_retro_desc
import com.happypuppy.memorylights.resources.sound_pack_retro_name
import com.happypuppy.memorylights.resources.sound_pack_scifi_desc
import com.happypuppy.memorylights.resources.sound_pack_scifi_name
import com.happypuppy.memorylights.resources.sound_pack_standard_desc
import com.happypuppy.memorylights.resources.sound_pack_standard_name
import org.jetbrains.compose.resources.StringResource

/**
 * Display strings live in `composeResources/values/strings.xml` so they can be translated;
 * resolve via `stringResource(soundPack.displayNameRes)` at the UI layer.
 */
enum class SoundPack(
    val displayNameRes: StringResource,
    val descriptionRes: StringResource,
    val resourcePrefix: String,
    val isAvailable: Boolean = true,
    val isBuiltIn: Boolean = true
) {
    STANDARD(Res.string.sound_pack_standard_name, Res.string.sound_pack_standard_desc, "standard"),
    FUNNY(Res.string.sound_pack_funny_name, Res.string.sound_pack_funny_desc, "funny"),
    ELECTRONIC(Res.string.sound_pack_electronic_name, Res.string.sound_pack_electronic_desc, "electronic"),
    RETRO(Res.string.sound_pack_retro_name, Res.string.sound_pack_retro_desc, "retro"),
    MUSICAL(Res.string.sound_pack_musical_name, Res.string.sound_pack_musical_desc, "musical"),
    NATURE(Res.string.sound_pack_nature_name, Res.string.sound_pack_nature_desc, "nature"),
    SCI_FI(Res.string.sound_pack_scifi_name, Res.string.sound_pack_scifi_desc, "scifi"),
    CUSTOM(
        displayNameRes = Res.string.sound_pack_custom_name,
        descriptionRes = Res.string.sound_pack_custom_desc,
        resourcePrefix = "custom",
        isAvailable = true,
        isBuiltIn = false
    );

    companion object {
        val builtInEntries: List<SoundPack> = entries.filter { it.isBuiltIn }
    }
}
