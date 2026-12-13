package com.example.ui.theme

import androidx.compose.ui.graphics.Color

val LezonBg = Color(0xFF08080D)
val LezonPanel = Color(0xFF12121B)
val LezonPanel2 = Color(0xFF1A1A28)
val LezonSkeletonBase = Color(0xFF1E1E2B)
val LezonSkeletonHighlight = Color(0xFF2D2D40)
val LezonLine = Color(0x1FFFFFFF)
val LezonText = Color(0xFFFFFFFF)
val LezonMuted = Color(0xFFB9B9C9)
val LezonLime = Color(0xFFB6FF2E)
val LezonGreenMint = Color(0xFF54E07A)
val LezonPurple = Color(0xFF8B3DFF)
val LezonPink = Color(0xFFFF3D8A)
val LezonBlue = Color(0xFF35C4FF)
val LezonVerifiedBlue = Color(0xFF1D9BF0)
val LezonOrange = Color(0xFFFF9F2E)
val LezonDanger = Color(0xFFFF4757)
val LezonNoticeBg = Color(0x14B6FF2E)
val LezonNoticeBorder = Color(0x59B6FF2E)
val LezonNoticeText = Color(0xFFEAFFC4)
val LezonReportBg = Color(0x12FF4757)
val LezonReportBorder = Color(0x59FF4757)
val LezonDarkText = Color(0xFF101018)

fun avatarBackgroundColor(colorKey: String): Color = when (colorKey) {
    "purple" -> LezonPurple
    "pink" -> LezonPink
    "blue" -> LezonBlue
    "orange" -> LezonOrange
    else -> LezonLime
}

fun avatarContentColor(colorKey: String): Color = when (colorKey) {
    "purple", "pink" -> LezonText
    else -> LezonDarkText
}
