package com.deniscerri.ytdl.ui.spattube

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/** Small icon set drawn from path data, so the screens need no extra icon library. */
object SpattubeIcons {
    private fun icon(name: String, path: String): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
            .addPath(PathParser().parsePathString(path).toNodes(), fill = SolidColor(Color.Black))
            .build()

    val Download by lazy { icon("download", "M5,20h14v-2H5V20z M19,9h-4V3H9v6H5l7,7L19,9z") }
    val Queue by lazy { icon("queue", "M3,13h2v-2H3V13z M3,17h2v-2H3V17z M3,9h2V7H3V9z M7,13h14v-2H7V13z M7,17h14v-2H7V17z M7,7v2h14V7H7z") }
    val Library by lazy { icon("library", "M10,4H4C2.9,4 2.01,4.9 2.01,6L2,18c0,1.1 0.9,2 2,2h16c1.1,0 2,-0.9 2,-2V8c0,-1.1 -0.9,-2 -2,-2h-8L10,4z") }
    val Settings by lazy { icon("settings", "M19.14,9.40 L19.73,10.36 L21.88,10.44 L21.88,13.56 L19.73,13.64 L19.14,14.60 L18.89,15.21 L18.63,16.30 L20.09,17.88 L17.88,20.09 L16.30,18.63 L15.21,18.89 L14.60,19.14 L13.64,19.73 L13.56,21.88 L10.44,21.88 L10.36,19.73 L9.40,19.14 L8.79,18.89 L7.70,18.63 L6.12,20.09 L3.91,17.88 L5.37,16.30 L5.11,15.21 L4.86,14.60 L4.27,13.64 L2.12,13.56 L2.12,10.44 L4.27,10.36 L4.86,9.40 L5.11,8.79 L5.37,7.70 L3.91,6.12 L6.12,3.91 L7.70,5.37 L8.79,5.11 L9.40,4.86 L10.36,4.27 L10.44,2.12 L13.56,2.12 L13.64,4.27 L14.60,4.86 L15.21,5.11 L16.30,5.37 L17.88,3.91 L20.09,6.12 L18.63,7.70 L18.89,8.79 Z M15.3,12 C15.3,10.18 13.82,8.7 12,8.7 C10.18,8.7 8.7,10.18 8.7,12 C8.7,13.82 10.18,15.3 12,15.3 C13.82,15.3 15.3,13.82 15.3,12 Z") }
    val Back by lazy { icon("back", "M20,11H7.83l5.59,-5.59L12,4l-8,8 8,8 1.41,-1.41L7.83,13H20v-2z") }
    val Pause by lazy { icon("pause", "M6,19h4V5H6V19z M14,5v14h4V5H14z") }
    val Play by lazy { icon("play", "M8,5v14l11,-7z") }
    val Close by lazy { icon("close", "M19,6.41L17.59,5 12,10.59 6.41,5 5,6.41 10.59,12 5,17.59 6.41,19 12,13.41 17.59,19 19,17.59 13.41,12z") }
    val Retry by lazy { icon("retry", "M17.65,6.35C16.2,4.9 14.21,4 12,4c-4.42,0 -7.99,3.58 -7.99,8s3.57,8 7.99,8c3.73,0 6.84,-2.55 7.73,-6h-2.08c-0.82,2.33 -3.04,4 -5.65,4 -3.31,0 -6,-2.69 -6,-6s2.69,-6 6,-6c1.66,0 3.14,0.69 4.22,1.78L13,11h7V4l-2.35,2.35z") }
    val Delete by lazy { icon("delete", "M6,19c0,1.1 0.9,2 2,2h8c1.1,0 2,-0.9 2,-2V7H6v12z M19,4h-3.5l-1,-1h-5l-1,1H5v2h14V4z") }
    val Share by lazy { icon("share", "M18,16.08c-0.76,0 -1.44,0.3 -1.96,0.77L8.91,12.7c0.05,-0.23 0.09,-0.46 0.09,-0.7s-0.04,-0.47 -0.09,-0.7l7.05,-4.11c0.54,0.5 1.25,0.81 2.04,0.81 1.66,0 3,-1.34 3,-3s-1.34,-3 -3,-3 -3,1.34 -3,3c0,0.24 0.04,0.47 0.09,0.7L8.04,9.81C7.5,9.31 6.79,9 6,9c-1.66,0 -3,1.34 -3,3s1.34,3 3,3c0.79,0 1.5,-0.31 2.04,-0.81l7.12,4.16c-0.05,0.21 -0.08,0.43 -0.08,0.65 0,1.61 1.31,2.92 2.92,2.92 1.61,0 2.92,-1.31 2.92,-2.92s-1.31,-2.92 -2.92,-2.92z") }
    val Open by lazy { icon("open", "M19,19H5V5h7V3H5C3.89,3 3,3.9 3,5v14c0,1.1 0.89,2 2,2h14c1.1,0 2,-0.9 2,-2v-7h-2V19z M14,3v2h3.59l-9.83,9.83 1.41,1.41L19,6.41V10h2V3H14z") }
}
