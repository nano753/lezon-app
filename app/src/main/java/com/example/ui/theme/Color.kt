package com.example.ui.theme

import androidx.compose.ui.graphics.Color

val LezonBg = Color(0xFF0D110E)
val LezonPanel = Color(0xFF151C17)
val LezonPanel2 = Color(0xFF1C261F)
val LezonSkeletonBase = Color(0xFF223028)
val LezonSkeletonHighlight = Color(0xFF2E4034)
val LezonLine = Color(0xFF29352D)
val LezonText = Color(0xFFF3F7F1)
val LezonMuted = Color(0xFF9BA99E)
val LezonLime = Color(0xFFC7F36B)
val LezonGreenMint = Color(0xFF54E07A)
val LezonPurple = Color(0xFF8B3DFF)
val LezonPink = Color(0xFFFF3D8A)
val LezonBlue = Color(0xFF35C4FF)
val LezonVerifiedBlue = Color(0xFF1D9BF0)
val LezonOrange = Color(0xFFFF9F2E)
val LezonDanger = Color(0xFFFF4757)
val LezonNoticeBg = Color(0x14C7F36B)
val LezonNoticeBorder = Color(0x59C7F36B)
val LezonNoticeText = Color(0xFFEAFFC4)
val LezonReportBg = Color(0x12FF4757)
val LezonReportBorder = Color(0x59FF4757)
val LezonDarkText = Color(0xFF141A10)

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
