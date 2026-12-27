package com.dado.prezzicarburante.data.settings

internal enum class ThemePreference(val code: String) {
    System("system"), Light("light"), Dark("dark"),
}

internal enum class PreferredFuel(val portalId: Long) {
    Petrol(1), Diesel(2), Lpg(4), Methane(3),
}

internal enum class PreferredServiceMode(val code: String) {
    Both("x"), Self("1"), Served("0"),
}

internal val fillUpTenthsRange = 1..9999

internal data class AppSettings(
    val theme: ThemePreference = ThemePreference.System,
    val fuel: PreferredFuel = PreferredFuel.Petrol,
    val radiusKm: Int = 10,
    val mode: PreferredServiceMode = PreferredServiceMode.Both,
    val lpgMode: PreferredServiceMode = PreferredServiceMode.Served,
    val useDeviceColors: Boolean = false,
    val defaultMunicipalityIstatCode: String? = null,
    val fillUpTenths: Int? = null,
)
