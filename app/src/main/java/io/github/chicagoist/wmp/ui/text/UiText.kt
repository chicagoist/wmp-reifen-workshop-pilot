package io.github.chicagoist.wmp.ui.text

import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource

/**
 * A sentence a screen shows.
 *
 * The view models keep the wording as a resource and not as an English
 * sentence, so the text follows the phone language. [Raw] carries a line that
 * came from a data source or a file: it is shown as it arrived, because the
 * app cannot translate the words of another system. [Joined] puts two of them
 * in one line, for example a translated sentence and a technical reason.
 */
sealed interface UiText {
    data class Res(@StringRes val id: Int, val args: List<Any> = emptyList()) : UiText

    /** A sentence whose form depends on a count, such as `1 customer`. */
    data class Plural(
        @PluralsRes val id: Int,
        val count: Int,
        val args: List<Any> = emptyList(),
    ) : UiText

    data class Raw(val text: String) : UiText

    data class Joined(val parts: List<UiText>) : UiText
}

/** Shorthand for a resource with its format arguments. */
fun res(@StringRes id: Int, vararg args: Any): UiText = UiText.Res(id, args.toList())

/** Shorthand for a counted resource. The count is also the first argument. */
fun amount(@PluralsRes id: Int, count: Int, vararg args: Any): UiText =
    UiText.Plural(id, count, args.toList())

/** One sentence from a list of them, so a single item stays a plain resource. */
fun joined(parts: List<UiText>): UiText = if (parts.size == 1) parts.single() else UiText.Joined(parts)

/** The line as text in the language of the phone. */
@Composable
fun UiText.asString(): String = when (this) {
    is UiText.Res ->
        if (args.isEmpty()) {
            stringResource(id)
        } else {
            stringResource(id, *args.toTypedArray())
        }

    is UiText.Plural ->
        if (args.isEmpty()) {
            pluralStringResource(id, count, count)
        } else {
            pluralStringResource(id, count, *args.toTypedArray())
        }

    is UiText.Raw -> text
    is UiText.Joined -> parts.map { part -> part.asString() }.joinToString(" ")
}
