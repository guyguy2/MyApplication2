package com.happypuppy.memorylights.domain.enums

import com.happypuppy.memorylights.domain.GameConstants
import com.happypuppy.memorylights.resources.Res
import com.happypuppy.memorylights.resources.custom_slot_error
import com.happypuppy.memorylights.resources.custom_slot_melody
import com.happypuppy.memorylights.resources.simon_blue
import com.happypuppy.memorylights.resources.simon_green
import com.happypuppy.memorylights.resources.simon_orange
import com.happypuppy.memorylights.resources.simon_purple
import com.happypuppy.memorylights.resources.simon_red
import com.happypuppy.memorylights.resources.simon_yellow
import org.jetbrains.compose.resources.StringResource

/**
 * Recordable custom sound slots persisted under app-private `custom_sounds/<fileName>`.
 */
enum class CustomSoundSlot(
    val fileName: String,
    val displayNameRes: StringResource,
    val button: SimonButton? = null,
    val isError: Boolean = false,
    val isMelody: Boolean = false
) {
    GREEN("green.wav", Res.string.simon_green, button = SimonButton.GREEN),
    RED("red.wav", Res.string.simon_red, button = SimonButton.RED),
    YELLOW("yellow.wav", Res.string.simon_yellow, button = SimonButton.YELLOW),
    BLUE("blue.wav", Res.string.simon_blue, button = SimonButton.BLUE),
    PURPLE("purple.wav", Res.string.simon_purple, button = SimonButton.PURPLE),
    ORANGE("orange.wav", Res.string.simon_orange, button = SimonButton.ORANGE),
    ERROR("error.wav", Res.string.custom_slot_error, isError = true),
    MELODY("melody.wav", Res.string.custom_slot_melody, isMelody = true);

    val minDurationMs: Long
        get() = if (isError) GameConstants.CUSTOM_ERROR_MIN_DURATION_MS
        else GameConstants.CUSTOM_PAD_MIN_DURATION_MS

    val maxDurationMs: Long
        get() = if (isError) GameConstants.CUSTOM_ERROR_MAX_DURATION_MS
        else GameConstants.CUSTOM_PAD_MAX_DURATION_MS

    companion object {
        val standardPadSlots: List<CustomSoundSlot> = listOf(GREEN, RED, YELLOW, BLUE)
        val plusPadSlots: List<CustomSoundSlot> = listOf(PURPLE, ORANGE)
        val padSlots: List<CustomSoundSlot> = standardPadSlots + plusPadSlots

        fun fromButton(button: SimonButton): CustomSoundSlot = when (button) {
            SimonButton.GREEN -> GREEN
            SimonButton.RED -> RED
            SimonButton.YELLOW -> YELLOW
            SimonButton.BLUE -> BLUE
            SimonButton.PURPLE -> PURPLE
            SimonButton.ORANGE -> ORANGE
        }

        fun melodyPitchRateFor(button: SimonButton): Float {
            val index = when (button) {
                SimonButton.GREEN -> 0
                SimonButton.RED -> 1
                SimonButton.YELLOW -> 2
                SimonButton.BLUE -> 3
                SimonButton.PURPLE -> 4
                SimonButton.ORANGE -> 5
            }
            return GameConstants.CUSTOM_MELODY_PITCH_RATES[index]
        }
    }
}
