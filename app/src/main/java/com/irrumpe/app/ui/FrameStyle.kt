package com.irrumpe.app.ui

/**
 * Los marcos disponibles. `id` es lo que se guarda en preferencias: no lo cambies
 * si ya hay gente usando la app. Colores en ARGB.
 */
enum class FrameStyle(
    val id: String,
    val label: String,
    val accent: Int,
    val accentAlt: Int,
    val card: Int,
    val onCard: Int,
    val onCardMuted: Int,
    val onAccent: Int,
    val scrim: Int,
    val titleFont: String,
) {
    AURORA(
        id = "aurora", label = "Aurora",
        accent = 0xFF8B5CF6.toInt(), accentAlt = 0xFF22D3EE.toInt(),
        card = 0xFF17142E.toInt(), onCard = 0xFFF4F2FF.toInt(), onCardMuted = 0xFFB4AFD4.toInt(),
        onAccent = 0xFF0B0A14.toInt(), scrim = 0xEB0B0A18.toInt(), titleFont = "sans-serif",
    ),
    ORO(
        id = "oro", label = "Oro Real",
        accent = 0xFFF5C76B.toInt(), accentAlt = 0xFFC99A45.toInt(),
        card = 0xFF1B150B.toInt(), onCard = 0xFFFFF3D6.toInt(), onCardMuted = 0xFFCDBB90.toInt(),
        onAccent = 0xFF1B150B.toInt(), scrim = 0xF0100C05.toInt(), titleFont = "serif",
    ),
    NEON(
        id = "neon", label = "Neón",
        accent = 0xFFFF2BD6.toInt(), accentAlt = 0xFF00E5FF.toInt(),
        card = 0xFF120D20.toInt(), onCard = 0xFFFFFFFF.toInt(), onCardMuted = 0xFFC0B8E0.toInt(),
        onAccent = 0xFF0B0614.toInt(), scrim = 0xF2060410.toInt(), titleFont = "sans-serif-condensed",
    ),
    JARDIN(
        id = "jardin", label = "Jardín",
        accent = 0xFF2F7D4A.toInt(), accentAlt = 0xFF1F6B55.toInt(),
        card = 0xFFFBF6EC.toInt(), onCard = 0xFF1F2B1F.toInt(), onCardMuted = 0xFF56665A.toInt(),
        onAccent = 0xFFFFFFFF.toInt(), scrim = 0xEB0D1C15.toInt(), titleFont = "serif",
    );

    companion object {
        fun fromId(id: String?): FrameStyle = entries.firstOrNull { it.id == id } ?: AURORA
    }
}
