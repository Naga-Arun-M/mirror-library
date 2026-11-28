package org.mirrorlibrary.app.ui.theme

import androidx.compose.ui.graphics.Color

private fun c(hex: Long) = Color(0xFF000000 or hex)
private fun ca(argb: Long) = Color(argb)

val Amoled = MirrorTheme(
    id = "amoled", name = "AMOLED",
    skyTop = c(0x000000), skyMid = c(0x0A0A0A), skyBottom = c(0x141414),
    moon = c(0xFFFFFF), moonShade = c(0xCCCCCC), gold = c(0xB5B5B5),
    ridges = listOf(c(0x262626), c(0x1C1C1C), c(0x121212), c(0x0A0A0A)),
    waveBase = c(0x0A0A0A), waveLine = c(0x333333), torii = c(0x777777),
    star = c(0xFFFFFF), mist = ca(0x00FFFFFF),
    surface = c(0x141414), onSurface = c(0xFFFFFF), onSurfaceDim = c(0x8C8C8C), lotus = c(0xAAAAAA),
)

val BlueMoon = MirrorTheme(
    id = "blue_moon", name = "Blue Moon",
    skyTop = c(0x0A0F2E), skyMid = c(0x1A1E5A), skyBottom = c(0x3C3B8C),
    moon = c(0xF6EAAA), moonShade = c(0xD7C47C), gold = c(0xC9A24A),
    ridges = listOf(c(0x4A4C98), c(0x2E3074), c(0x181B4E), c(0x0E1236)),
    waveBase = c(0x0E2147), waveLine = c(0x3E6E9E), torii = c(0xC23B32),
    star = c(0xF7F0D0), mist = ca(0x33B9B8E8),
    surface = c(0x10163F), onSurface = c(0xF1E8CF), onSurfaceDim = c(0xA9A8C8), lotus = c(0xE8A0BF),
)

val MoonlitJungle = MirrorTheme(
    id = "moonlit_jungle", name = "Moonlit Jungle",
    skyTop = c(0x04140F), skyMid = c(0x0A2A22), skyBottom = c(0x14463A),
    moon = c(0xD8F0C8), moonShade = c(0xA9CBA0), gold = c(0xE1C16E),
    ridges = listOf(c(0x1F5C4A), c(0x15443A), c(0x0D2E28), c(0x07191A)),
    waveBase = c(0x08241F), waveLine = c(0x2E7A68), torii = c(0xE0A93C),
    star = c(0xF2F7C8), mist = ca(0x3399CCAA),
    surface = c(0x0B1F1B), onSurface = c(0xE6F2DC), onSurfaceDim = c(0x8DB5A3), lotus = c(0xF2B8A0),
)

val DarkGalaxy = MirrorTheme(
    id = "dark_galaxy", name = "Dark Galaxy",
    skyTop = c(0x05030F), skyMid = c(0x160B33), skyBottom = c(0x2B1250),
    moon = c(0xC9B8FF), moonShade = c(0x9A86E0), gold = c(0xB993FF),
    ridges = listOf(c(0x3A2A78), c(0x281B5C), c(0x160F3A), c(0x0B0722)),
    waveBase = c(0x0C0724), waveLine = c(0x5B46A8), torii = c(0xB65CFF),
    star = c(0xFFFFFF), mist = ca(0x337F6BDD),
    surface = c(0x0F0A24), onSurface = c(0xECE6FF), onSurfaceDim = c(0xA69CD0), lotus = c(0xE49CFF),
)

val OceanWave = MirrorTheme(
    id = "ocean_wave", name = "Ocean Wave",
    skyTop = c(0x081A33), skyMid = c(0x12396B), skyBottom = c(0x2F6C9E),
    moon = c(0xF3F1E6), moonShade = c(0xD3D1C0), gold = c(0xE8E4D0),
    ridges = listOf(c(0x3E7DB0), c(0x285C8F), c(0x173F6C), c(0x0B2447)),
    waveBase = c(0x0A2A52), waveLine = c(0xC5DFF0), torii = c(0xE86A4E),
    star = c(0xF4F4F0), mist = ca(0x33FFFFFF),
    surface = c(0x0B2342), onSurface = c(0xF2F4F0), onSurfaceDim = c(0x9DB8D0), lotus = c(0xF0B8A8),
)

val LotusLake = MirrorTheme(
    id = "lotus_lake", name = "Lotus Lake",
    skyTop = c(0x070B16), skyMid = c(0x0E1A30), skyBottom = c(0x1A2D4A),
    moon = c(0xE9E4F5), moonShade = c(0xC7C0DC), gold = c(0xE58FB5),
    ridges = listOf(c(0x2B3E66), c(0x1D2D4D), c(0x121E38), c(0x0A1226)),
    waveBase = c(0x0A1A2E), waveLine = c(0x4E7FA3), torii = c(0xD0709A),
    star = c(0xE6ECFF), mist = ca(0x337FA6C8),
    surface = c(0x0C1627), onSurface = c(0xEDEBF5), onSurfaceDim = c(0x9AA6C6), lotus = c(0xF29BC4),
)

val DesertNight = MirrorTheme(
    id = "desert_night", name = "Desert Night",
    skyTop = c(0x14112E), skyMid = c(0x3A2A6A), skyBottom = c(0x8A5A8A),
    moon = c(0xF6E3B0), moonShade = c(0xD8BF84), gold = c(0xE0B060),
    ridges = listOf(c(0xB07A6A), c(0x7C5470), c(0x4C3466), c(0x2A1C46)),
    waveBase = c(0x2A1C46), waveLine = c(0x6E4F86), torii = c(0xE0B060),
    star = c(0xFFF0D0), mist = ca(0x33E8B89A),
    surface = c(0x1A1438), onSurface = c(0xF6EBD6), onSurfaceDim = c(0xBBA5C0), lotus = c(0xE7A99A),
)

val Pleroma = MirrorTheme(
    id = "pleroma", name = "Pleroma",
    skyTop = c(0x000000), skyMid = c(0x120C02), skyBottom = c(0x2B1A04),
    moon = c(0xFFE08A), moonShade = c(0xE0B84A), gold = c(0xF0B93A),
    ridges = listOf(c(0x3A2606), c(0x241603), c(0x140C01), c(0x080500)),
    waveBase = c(0x100A01), waveLine = c(0x6B4A10), torii = c(0xF0B93A),
    star = c(0xFFE9B0), mist = ca(0x33F0B93A),
    surface = c(0x0D0801), onSurface = c(0xFBEFD0), onSurfaceDim = c(0xC2A56A), lotus = c(0xF4C26A),
)

val EmberTemple = MirrorTheme(
    id = "ember_temple", name = "Ember Temple",
    skyTop = c(0x120C0C), skyMid = c(0x2A1414), skyBottom = c(0x4A1F1A),
    moon = c(0xF2D8B0), moonShade = c(0xD1B088), gold = c(0xD4543A),
    ridges = listOf(c(0x5A2C26), c(0x3E1E1C), c(0x2A1414), c(0x160A0A)),
    waveBase = c(0x1A0E0E), waveLine = c(0x7A3A30), torii = c(0xD4402F),
    star = c(0xFFD9A0), mist = ca(0x33C89078),
    surface = c(0x1C1010), onSurface = c(0xF5E6D6), onSurfaceDim = c(0xB89C8E), lotus = c(0xF0A58C),
)

val PaperSun = MirrorTheme(
    id = "paper_sun", name = "Paper Sun", light = true,
    skyTop = c(0xF6EEDB), skyMid = c(0xECE0C2), skyBottom = c(0xDCCBA2),
    moon = c(0xF2B84B), moonShade = c(0xD99A2B), gold = c(0x8A5A1E),
    ridges = listOf(c(0xB9AE92), c(0x9C9276), c(0x7C745E), c(0x5C5646)),
    waveBase = c(0xD6C8A6), waveLine = c(0x8E8466), torii = c(0xC23B32),
    star = c(0xC9B98F), mist = ca(0x44FFFFFF),
    surface = c(0xFBF5E6), onSurface = c(0x2A2438), onSurfaceDim = c(0x6E6552), lotus = c(0xD98BA8),
)

val allThemes = listOf(
    Amoled, BlueMoon, MoonlitJungle, DarkGalaxy, OceanWave, LotusLake, DesertNight, Pleroma, EmberTemple, PaperSun,
)

fun themeById(id: String): MirrorTheme = allThemes.firstOrNull { it.id == id } ?: Amoled
