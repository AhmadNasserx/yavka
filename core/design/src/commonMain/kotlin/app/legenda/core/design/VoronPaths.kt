package app.legenda.core.design

import androidx.compose.ui.graphics.Color

internal enum class VoronPart {
    LEG_LEFT, LEG_RIGHT, FOOT_LEFT, FOOT_RIGHT, TAIL, BODY, BIB, WING_LEFT, WING_RIGHT, TUFT, HEAD, EYE_LEFT, PUPIL_LEFT, EYE_RIGHT, PUPIL_RIGHT, BEAK_BOTTOM, BEAK_TOP, MOUTH, TONGUE,
}

internal class VoronLayerSpec(val part: VoronPart, val color: Color, val d: String)

private const val LEG_LEFT =
    "M81,196 L88,196 L88,207 L81,207 Z"

private const val LEG_LEFT_GLAD =
    "M81 187 L88 187 L88 198 L81 198 Z"

private const val LEG_RIGHT =
    "M119,196 L112,196 L112,207 L119,207 Z"

private const val LEG_RIGHT_GLAD =
    "M119 187 L112 187 L112 198 L119 198 Z"

private const val FOOT_LEFT =
    "M70,212 C69,206 74,203 79,205 C81,201 88,201 90,205 C95,203 100,206 99,212 Z"

private const val FOOT_LEFT_GLAD =
    "M70 203 C69 197 74 194 79 196 C81 192 88 192 90 196 C95 194 100 197 99 203 Z"

private const val FOOT_RIGHT =
    "M130,212 C131,206 126,203 121,205 C119,201 112,201 110,205 C105,203 100,206 101,212 Z"

private const val FOOT_RIGHT_GLAD =
    "M130 203 C131 197 126 194 121 196 C119 192 112 192 110 196 C105 194 100 197 101 203 Z"

private const val TAIL =
    "M122,168 L138,182 L166,194 L155,198 L163,207 L146,205 L147,211 L106,189 Z"

/** The tail as it is drawn in the glad art, which is shifted 9 units up. */
private const val TAIL_GLAD =
    "M122 159 L138 173 L166 185 L155 189 L163 198 L146 196 L147 202 L106 180 Z"

private const val BODY =
    "M100,122 C130,122 146,146 145,172 C144,193 126,203 100,203 C74,203 56,193 55,172 C54,146 70,122 100,122 Z"

private const val BODY_GLAD =
    "M100 113 C130 113 146 137 145 163 C144 184 126 194 100 194 C74 194 56 184 55 163 C54 137 70 113 100 113 Z"

private const val BIB =
    "M66,136 C88,144 112,144 134,136 L129,154 L121,149 L115,164 L107,155 L100,171 L93,155 L85,164 L79,149 L71,154 Z"

private const val BIB_GLAD =
    "M66 127 C88 135 112 135 134 127 L129 145 L121 140 L115 155 L107 146 L100 162 L93 146 L85 155 L79 140 L71 145 Z"

private const val WING_LEFT =
    "M66.000,140.000 C49.000,144.000 38.000,160.000 38.000,181.000 L47.000,176.000 L48.000,188.000 L57.000,180.000 L61.000,189.000 C70.000,176.000 73.000,156.000 66.000,140.000 Z"

private const val WING_RIGHT =
    "M134.000,140.000 C151.000,144.000 162.000,160.000 162.000,181.000 L153.000,176.000 L152.000,188.000 L143.000,180.000 L139.000,189.000 C130.000,176.000 127.000,156.000 134.000,140.000 Z"

private const val TUFT =
    "M80,36 C75,24 79,12 90,5 C89,13 92,17 97,17 C98,9 104,3 113,1 C109,9 111,14 117,16 C122,21 124,28 122,37 Z"

private const val TUFT_GLAD =
    "M80 27 C75 15 79 3 90 -4 C89 4 92 8 97 8 C98 0 104 -6 113 -8 C109 0 111 5 117 7 C122 12 124 19 122 28 Z"

private const val TUFT_ASLEEP =
    "M78.078 52.779 C70.323 42.345 71.302 29.734 80.281 20.281 C81.246 28.285 85.125 31.44 89.976 30.231 C89.011 22.226 93.382 14.953 101.63 10.835 C99.685 19.565 102.835 23.933 109.14 24.422 C115.202 28.064 118.836 34.372 119.072 43.589 Z"

private const val HEAD =
    "M100,30 C141,30 168,54 168,87 C168,97 165,106 160,113 L171,117 L156,122 L163,131 L146,130 C133,137 117,140 100,140 C83,140 67,137 54,130 L37,131 L44,122 L29,117 L40,113 C35,106 32,97 32,87 C32,54 59,30 100,30 Z"

private const val HEAD_GLAD =
    "M100 21 C141 21 168 45 168 78 C168 88 165 97 160 104 L171 108 L156 113 L163 122 L146 121 C133 128 117 131 100 131 C83 131 67 128 54 121 L37 122 L44 113 L29 108 L40 104 C35 97 32 88 32 78 C32 45 59 21 100 21 Z"

private const val HEAD_ASLEEP =
    "M100 39 C141 39 168 63 168 96 C168 106 165 115 160 122 L171 126 L156 131 L163 140 L146 139 C133 146 117 149 100 149 C83 149 67 146 54 139 L37 140 L44 131 L29 126 L40 122 C35 115 32 106 32 96 C32 63 59 39 100 39 Z"

private const val EYE_LEFT =
    "M51,84 a21,21 0 1,0 42,0 a21,21 0 1,0 -42,0 Z"

private const val EYE_LEFT_GLAD =
    "M52 81 C57 55 87 55 92 81 C90 85 86 84 85 81 C81 67 63 67 59 81 C58 84 54 85 52 81 Z"

private const val EYE_LEFT_ALERT =
    "M48,82 a24,24 0 1,0 48,0 a24,24 0 1,0 -48,0 Z"

private const val EYE_LEFT_ASLEEP =
    "M52 91 C57 111 87 111 92 91 C90 87 86 88 85 91 C81 101 63 101 59 91 C58 88 54 87 52 91 Z"

private const val PUPIL_LEFT =
    "M72 72.52 a7.38 7.38 0 0 1 3.895 13.735 L79.175 96.3 L64.825 96.3 L68.105 86.255 A7.38 7.38 0 0 1 72 72.52 Z"

private const val PUPIL_LEFT_ALERT =
    "M72 72.2 a6.3 6.3 0 0 1 3.325 11.725 L78.125 92.5 L65.875 92.5 L68.675 83.925 A6.3 6.3 0 0 1 72 72.2 Z"

private const val EYE_RIGHT =
    "M107,84 a21,21 0 1,0 42,0 a21,21 0 1,0 -42,0 Z"

private const val EYE_RIGHT_GLAD =
    "M108 81 C113 55 143 55 148 81 C146 85 142 84 141 81 C137 67 119 67 115 81 C114 84 110 85 108 81 Z"

private const val EYE_RIGHT_ALERT =
    "M104,82 a24,24 0 1,0 48,0 a24,24 0 1,0 -48,0 Z"

private const val EYE_RIGHT_ASLEEP =
    "M108 91 C113 111 143 111 148 91 C146 87 142 88 141 91 C137 101 119 101 115 91 C114 88 110 87 108 91 Z"

private const val PUPIL_RIGHT =
    "M128 72.52 a7.38 7.38 0 0 1 3.895 13.735 L135.175 96.3 L120.825 96.3 L124.105 86.255 A7.38 7.38 0 0 1 128 72.52 Z"

private const val PUPIL_RIGHT_ALERT =
    "M128 72.2 a6.3 6.3 0 0 1 3.325 11.725 L134.125 92.5 L121.875 92.5 L124.675 83.925 A6.3 6.3 0 0 1 128 72.2 Z"

private const val BEAK_BOTTOM =
    "M84,109 L116,109 C114,120 107,127 100,127 C93,127 86,120 84,109 Z"

private const val BEAK_BOTTOM_ASLEEP =
    "M84 118 L116 118 C114 129 107 136 100 136 C93 136 86 129 84 118 Z"

private const val BEAK_TOP =
    "M100,88 C108,88 118,98 120,108 C113,113 106,113.500 100,121 C94,113.500 87,113 80,108 C82,98 92,88 100,88 Z"

private const val BEAK_TOP_GLAD =
    "M100 79 C108 79 118 89 120 99 C113 104 106 104.5 100 112 C94 104.5 87 104 80 99 C82 89 92 79 100 79 Z"

private const val BEAK_TOP_ASLEEP =
    "M100 97 C108 97 118 107 120 117 C113 122 106 122.5 100 130 C94 122.5 87 122 80 117 C82 107 92 97 100 97 Z"

private const val MOUTH =
    "M84,108 L116,108 C115,124 108,133 100,133 C92,133 85,124 84,108 Z"

private const val MOUTH_GLAD =
    "M84 99 L116 99 C115 115 108 124 100 124 C92 124 85 115 84 99 Z"

private const val TONGUE =
    "M91,125 C94,121 106,121 109,125 C107,130 104,132.500 100,132.500 C96,132.500 93,130 91,125 Z"

private const val TONGUE_GLAD =
    "M91 116 C94 112 106 112 109 116 C107 121 104 123.5 100 123.5 C96 123.5 93 121 91 116 Z"

/** The wings are always the idle paths, drawn last so they sit in front of the head. */
internal val voronIdleLayers = listOf(
    VoronLayerSpec(VoronPart.LEG_LEFT, Color(0xFFC98A12), LEG_LEFT),
    VoronLayerSpec(VoronPart.LEG_RIGHT, Color(0xFFC98A12), LEG_RIGHT),
    VoronLayerSpec(VoronPart.FOOT_LEFT, Color(0xFFF2B51D), FOOT_LEFT),
    VoronLayerSpec(VoronPart.FOOT_RIGHT, Color(0xFFF2B51D), FOOT_RIGHT),
    VoronLayerSpec(VoronPart.TAIL, Color(0xFF17171A), TAIL),
    VoronLayerSpec(VoronPart.BODY, Color(0xFF17171A), BODY),
    VoronLayerSpec(VoronPart.BIB, Color(0xFF45454C), BIB),
    VoronLayerSpec(VoronPart.TUFT, Color(0xFF17171A), TUFT),
    VoronLayerSpec(VoronPart.HEAD, Color(0xFF17171A), HEAD),
    VoronLayerSpec(VoronPart.EYE_LEFT, Color(0xFFF5F5F2), EYE_LEFT),
    VoronLayerSpec(VoronPart.PUPIL_LEFT, Color(0xFF17171A), PUPIL_LEFT),
    VoronLayerSpec(VoronPart.EYE_RIGHT, Color(0xFFF5F5F2), EYE_RIGHT),
    VoronLayerSpec(VoronPart.PUPIL_RIGHT, Color(0xFF17171A), PUPIL_RIGHT),
    VoronLayerSpec(VoronPart.BEAK_BOTTOM, Color(0xFFC98A12), BEAK_BOTTOM),
    VoronLayerSpec(VoronPart.BEAK_TOP, Color(0xFFF2B51D), BEAK_TOP),
    VoronLayerSpec(VoronPart.WING_LEFT, Color(0xFF45454C), WING_LEFT),
    VoronLayerSpec(VoronPart.WING_RIGHT, Color(0xFF45454C), WING_RIGHT),
)

internal val voronTalkLayers = listOf(
    VoronLayerSpec(VoronPart.LEG_LEFT, Color(0xFFC98A12), LEG_LEFT),
    VoronLayerSpec(VoronPart.LEG_RIGHT, Color(0xFFC98A12), LEG_RIGHT),
    VoronLayerSpec(VoronPart.FOOT_LEFT, Color(0xFFF2B51D), FOOT_LEFT),
    VoronLayerSpec(VoronPart.FOOT_RIGHT, Color(0xFFF2B51D), FOOT_RIGHT),
    VoronLayerSpec(VoronPart.TAIL, Color(0xFF17171A), TAIL),
    VoronLayerSpec(VoronPart.BODY, Color(0xFF17171A), BODY),
    VoronLayerSpec(VoronPart.BIB, Color(0xFF45454C), BIB),
    VoronLayerSpec(VoronPart.TUFT, Color(0xFF17171A), TUFT),
    VoronLayerSpec(VoronPart.HEAD, Color(0xFF17171A), HEAD),
    VoronLayerSpec(VoronPart.EYE_LEFT, Color(0xFFF5F5F2), EYE_LEFT),
    VoronLayerSpec(VoronPart.PUPIL_LEFT, Color(0xFF17171A), PUPIL_LEFT),
    VoronLayerSpec(VoronPart.EYE_RIGHT, Color(0xFFF5F5F2), EYE_RIGHT),
    VoronLayerSpec(VoronPart.PUPIL_RIGHT, Color(0xFF17171A), PUPIL_RIGHT),
    VoronLayerSpec(VoronPart.MOUTH, Color(0xFF8E2413), MOUTH),
    VoronLayerSpec(VoronPart.TONGUE, Color(0xFFE8836E), TONGUE),
    VoronLayerSpec(VoronPart.BEAK_TOP, Color(0xFFF2B51D), BEAK_TOP),
    VoronLayerSpec(VoronPart.WING_LEFT, Color(0xFF45454C), WING_LEFT),
    VoronLayerSpec(VoronPart.WING_RIGHT, Color(0xFF45454C), WING_RIGHT),
)

internal val voronGladLayers = listOf(
    VoronLayerSpec(VoronPart.LEG_LEFT, Color(0xFFC98A12), LEG_LEFT_GLAD),
    VoronLayerSpec(VoronPart.LEG_RIGHT, Color(0xFFC98A12), LEG_RIGHT_GLAD),
    VoronLayerSpec(VoronPart.FOOT_LEFT, Color(0xFFF2B51D), FOOT_LEFT_GLAD),
    VoronLayerSpec(VoronPart.FOOT_RIGHT, Color(0xFFF2B51D), FOOT_RIGHT_GLAD),
    VoronLayerSpec(VoronPart.TAIL, Color(0xFF17171A), TAIL_GLAD),
    VoronLayerSpec(VoronPart.BODY, Color(0xFF17171A), BODY_GLAD),
    VoronLayerSpec(VoronPart.BIB, Color(0xFF45454C), BIB_GLAD),
    VoronLayerSpec(VoronPart.TUFT, Color(0xFF17171A), TUFT_GLAD),
    VoronLayerSpec(VoronPart.HEAD, Color(0xFF17171A), HEAD_GLAD),
    VoronLayerSpec(VoronPart.EYE_LEFT, Color(0xFFF5F5F2), EYE_LEFT_GLAD),
    VoronLayerSpec(VoronPart.EYE_RIGHT, Color(0xFFF5F5F2), EYE_RIGHT_GLAD),
    VoronLayerSpec(VoronPart.MOUTH, Color(0xFF8E2413), MOUTH_GLAD),
    VoronLayerSpec(VoronPart.TONGUE, Color(0xFFE8836E), TONGUE_GLAD),
    VoronLayerSpec(VoronPart.BEAK_TOP, Color(0xFFF2B51D), BEAK_TOP_GLAD),
    VoronLayerSpec(VoronPart.WING_LEFT, Color(0xFF45454C), WING_LEFT),
    VoronLayerSpec(VoronPart.WING_RIGHT, Color(0xFF45454C), WING_RIGHT),
)

internal val voronAlertLayers = listOf(
    VoronLayerSpec(VoronPart.LEG_LEFT, Color(0xFFC98A12), LEG_LEFT),
    VoronLayerSpec(VoronPart.LEG_RIGHT, Color(0xFFC98A12), LEG_RIGHT),
    VoronLayerSpec(VoronPart.FOOT_LEFT, Color(0xFFF2B51D), FOOT_LEFT),
    VoronLayerSpec(VoronPart.FOOT_RIGHT, Color(0xFFF2B51D), FOOT_RIGHT),
    VoronLayerSpec(VoronPart.TAIL, Color(0xFF17171A), TAIL),
    VoronLayerSpec(VoronPart.BODY, Color(0xFF17171A), BODY),
    VoronLayerSpec(VoronPart.BIB, Color(0xFF45454C), BIB),
    VoronLayerSpec(VoronPart.TUFT, Color(0xFF17171A), TUFT),
    VoronLayerSpec(VoronPart.HEAD, Color(0xFF17171A), HEAD),
    VoronLayerSpec(VoronPart.EYE_LEFT, Color(0xFFF5F5F2), EYE_LEFT_ALERT),
    VoronLayerSpec(VoronPart.PUPIL_LEFT, Color(0xFF17171A), PUPIL_LEFT_ALERT),
    VoronLayerSpec(VoronPart.EYE_RIGHT, Color(0xFFF5F5F2), EYE_RIGHT_ALERT),
    VoronLayerSpec(VoronPart.PUPIL_RIGHT, Color(0xFF17171A), PUPIL_RIGHT_ALERT),
    VoronLayerSpec(VoronPart.BEAK_BOTTOM, Color(0xFFC98A12), BEAK_BOTTOM),
    VoronLayerSpec(VoronPart.BEAK_TOP, Color(0xFFF2B51D), BEAK_TOP),
    VoronLayerSpec(VoronPart.WING_LEFT, Color(0xFF45454C), WING_LEFT),
    VoronLayerSpec(VoronPart.WING_RIGHT, Color(0xFF45454C), WING_RIGHT),
)

internal val voronAsleepLayers = listOf(
    VoronLayerSpec(VoronPart.LEG_LEFT, Color(0xFFC98A12), LEG_LEFT),
    VoronLayerSpec(VoronPart.LEG_RIGHT, Color(0xFFC98A12), LEG_RIGHT),
    VoronLayerSpec(VoronPart.FOOT_LEFT, Color(0xFFF2B51D), FOOT_LEFT),
    VoronLayerSpec(VoronPart.FOOT_RIGHT, Color(0xFFF2B51D), FOOT_RIGHT),
    VoronLayerSpec(VoronPart.TAIL, Color(0xFF17171A), TAIL),
    VoronLayerSpec(VoronPart.BODY, Color(0xFF17171A), BODY),
    VoronLayerSpec(VoronPart.BIB, Color(0xFF45454C), BIB),
    VoronLayerSpec(VoronPart.TUFT, Color(0xFF17171A), TUFT_ASLEEP),
    VoronLayerSpec(VoronPart.HEAD, Color(0xFF17171A), HEAD_ASLEEP),
    VoronLayerSpec(VoronPart.EYE_LEFT, Color(0xFFF5F5F2), EYE_LEFT_ASLEEP),
    VoronLayerSpec(VoronPart.EYE_RIGHT, Color(0xFFF5F5F2), EYE_RIGHT_ASLEEP),
    VoronLayerSpec(VoronPart.BEAK_BOTTOM, Color(0xFFC98A12), BEAK_BOTTOM_ASLEEP),
    VoronLayerSpec(VoronPart.BEAK_TOP, Color(0xFFF2B51D), BEAK_TOP_ASLEEP),
    VoronLayerSpec(VoronPart.WING_LEFT, Color(0xFF45454C), WING_LEFT),
    VoronLayerSpec(VoronPart.WING_RIGHT, Color(0xFF45454C), WING_RIGHT),
)
