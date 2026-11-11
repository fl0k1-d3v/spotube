/*
 * Copyright (C) 2026 Kingkor Roy Tirtho and Spotube Contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.spotube.spotube.core.ui.theming

import androidx.compose.ui.graphics.Color
import org.spotube.millennium.theme.MillenniumColorSchemes
import org.spotube.millennium.theme.MillenniumColors
import org.spotube.millennium.theme.MillenniumLimeDarkColors
import org.spotube.millennium.theme.MillenniumLimeLightColors
import org.spotube.millennium.theme.MillenniumPalette
import org.spotube.millennium.theme.resolve
import org.spotube.spotube.modules.settings.AppPalette

// Millennium only knows Blue/Orange/Lime. App-only palettes are fed through the Blue slot of
// a custom MillenniumColorSchemes. They start from the Lime scheme because its neutrals are
// plain zinc grays with no hue.

private val MonochromeLightColors = MillenniumLimeLightColors.copy(
    accent = Color(0xFF18181B),
    accentTop = Color(0xFF3F3F46),
    accentBottom = Color(0xFF18181B),
    onAccent = Color(0xFFFAFAFA),
    success = Color(0xFF166534)
)

private val MonochromeDarkColors = MillenniumLimeDarkColors.copy(
    accent = Color(0xFFE4E4E7),
    accentTop = Color(0xFFFAFAFA),
    accentBottom = Color(0xFFD4D4D8),
    onAccent = Color(0xFF09090B),
    success = Color(0xFF86EFAC)
)

private val OliveLightColors = MillenniumLimeLightColors.copy(
    accent = Color(0xFF3F461B),
    accentTop = Color(0xFF566030),
    accentBottom = Color(0xFF343A15),
    onAccent = Color(0xFFF7F7EE),
    success = Color(0xFF3F461B)
)

private val OliveDarkColors = MillenniumLimeDarkColors.copy(
    accent = Color(0xFF8C9752),
    accentTop = Color(0xFF8C9752),
    accentBottom = Color(0xFF5F6A2E),
    onAccent = Color(0xFF141806),
    success = Color(0xFF8C9752)
)

private val DefaultSchemes = MillenniumColorSchemes()
private val MonochromeSchemes =
    MillenniumColorSchemes(light = MonochromeLightColors, dark = MonochromeDarkColors)
private val OliveSchemes = MillenniumColorSchemes(light = OliveLightColors, dark = OliveDarkColors)

/** The Millennium palette slot this app palette renders through. */
val AppPalette.millenniumPalette: MillenniumPalette
    get() = when (this) {
        AppPalette.Orange -> MillenniumPalette.Orange
        AppPalette.Lime -> MillenniumPalette.Lime
        AppPalette.Blue, AppPalette.Monochrome, AppPalette.Olive -> MillenniumPalette.Blue
    }

/** Color schemes to hand to [org.spotube.millennium.theme.MillenniumThemeConfig]. */
val AppPalette.colorSchemes: MillenniumColorSchemes
    get() = when (this) {
        AppPalette.Monochrome -> MonochromeSchemes
        AppPalette.Olive -> OliveSchemes
        AppPalette.Blue, AppPalette.Orange, AppPalette.Lime -> DefaultSchemes
    }

fun AppPalette.colors(dark: Boolean): MillenniumColors =
    colorSchemes.resolve(millenniumPalette, dark = dark)
