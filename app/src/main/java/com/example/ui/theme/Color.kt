package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.data.model.GameType
import com.example.data.model.PackId

object PassPlayColors {
    val BgDark = Color(0xFF0E0720)
    val BgMid = Color(0xFF1A0B3B)
    val BgElevated = Color(0xFF211044)
    val SurfaceCard = Color(0xFF241046)
    val SurfaceCardLight = Color(0xFF31185E)
    val NeonViolet = Color(0xFF8B5CF6)
    val NeonPink = Color(0xFFFF3D9A)
    val NeonCyan = Color(0xFF22D3EE)
    val NeonLime = Color(0xFFA3E635)
    val NeonAmber = Color(0xFFFBBF24)
    val Danger = Color(0xFFFB7185)
    val TextPrimary = Color(0xFFF5F3FF)
    val TextMuted = Color(0xFFB8A9E8)
    val OutlineGlow = Color(0x558B5CF6)
    val Gold = Color(0xFFFACC15)
    val Silver = Color(0xFFE2E8F0)
    val Bronze = Color(0xFFFB923C)

    fun gameGradientColors(gameType: GameType): List<Color> = when (gameType) {
        GameType.GUESS_WORD -> listOf(NeonViolet, NeonPink)
        GameType.TRUTH_OR_DARE -> listOf(NeonPink, NeonAmber)
        GameType.WHO_KNOWS_BEST -> listOf(NeonCyan, NeonViolet)
        GameType.SECRET_IDENTITY -> listOf(NeonLime, NeonCyan)
        GameType.WOULD_YOU_RATHER -> listOf(NeonAmber, NeonPink)
        GameType.CUSTOM_QUESTIONS -> listOf(NeonViolet, NeonCyan)
    }

    fun gameGradient(gameType: GameType): Brush =
        Brush.linearGradient(gameGradientColors(gameType))

    fun packGradientColors(packId: PackId): List<Color> = when (packId) {
        PackId.CLASSIC -> listOf(NeonViolet, NeonPink)
        PackId.COLLEGE -> listOf(Color(0xFF06B6D4), Color(0xFF8B5CF6))
        PackId.COUPLES -> listOf(Color(0xFFFF3D9A), Color(0xFFF472B6))
        PackId.FAMILY -> listOf(Color(0xFFF59E0B), Color(0xFFFB923C))
        PackId.SPICY -> listOf(Color(0xFFEF4444), Color(0xFFFF3D9A))
    }
}
