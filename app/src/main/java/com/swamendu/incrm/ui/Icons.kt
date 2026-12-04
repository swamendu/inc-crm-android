package com.swamendu.incrm.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/** Small set of hand-built vectors so the APK needs no icon dependency. */
object AppIcons {

    private fun vector(name: String, path: String): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).addPath(
            pathData = PathParser().parsePathString(path).toNodes(),
            fill = SolidColor(Color.Black)
        ).build()

    val WhatsApp: ImageVector by lazy {
        vector(
            "whatsapp",
            "M12 2a10 10 0 0 0-8.6 15.1L2 22l5.1-1.3A10 10 0 1 0 12 2zm0 18a8 8 0 0 1-4.1-1.1l-.3-.2-3 .8.8-2.9-.2-.3A8 8 0 1 1 12 20z" +
                "M9.3 7.6c-.2 0-.5.1-.7.3-.3.3-.8.8-.8 1.9s.8 2.2 1 2.4c.1.2 1.6 2.6 4 3.5 2 .8 2.4.6 2.8.6.4 0 1.4-.6 1.6-1.1.2-.6.2-1 .1-1.1-.1-.1-.2-.2-.5-.3l-1.7-.8c-.2-.1-.4-.1-.6.1l-.7.9c-.1.2-.3.2-.5.1-.2-.1-1-.4-1.9-1.2-.7-.6-1.2-1.4-1.3-1.6-.1-.2 0-.4.1-.5l.4-.5c.1-.2.1-.3.2-.5 0-.2 0-.3-.1-.4l-.7-1.7c-.1-.3-.3-.3-.5-.3z"
        )
    }

    val Message: ImageVector by lazy {
        vector("message", "M20 2H4a2 2 0 0 0-2 2v18l4-4h14a2 2 0 0 0 2-2V4a2 2 0 0 0-2-2zM7 9h10v2H7V9zm0 4h7v2H7v-2z")
    }

    val Table: ImageVector by lazy {
        vector("table", "M4 4h16v16H4V4zm2 3v3h5V7H6zm7 0v3h5V7h-5zM6 12v3h5v-3H6zm7 0v3h5v-3h-5z")
    }

    val Document: ImageVector by lazy {
        vector(
            "document",
            "M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8l-6-6zm2 16H8v-2h8v2zm0-4H8v-2h8v2zm-3-5V3.5L18.5 9H13z"
        )
    }

    val Upload: ImageVector by lazy {
        vector("upload", "M12 3l5 5h-3v6h-4V8H7l5-5zM5 18h14v2H5v-2z")
    }

    val Download: ImageVector by lazy {
        vector("download", "M12 16l-5-5h3V5h4v6h3l-5 5zM5 18h14v2H5v-2z")
    }

    val Sort: ImageVector by lazy {
        vector("sort", "M8 4l4 4H9v8h3l-4 4-4-4h3V8H4l4-4zm8 16l-4-4h3V8h-3l4-4 4 4h-3v8h3l-4 4z")
    }

    val Filter: ImageVector by lazy {
        vector("filter", "M3 6h18v2H3V6zm3 5h12v2H6v-2zm3 5h6v2H9v-2z")
    }

    val Shield: ImageVector by lazy {
        vector("shield", "M12 2l8 3v6c0 5-3.4 9.4-8 11-4.6-1.6-8-6-8-11V5l8-3zm0 2.2L6 6.5V11c0 3.9 2.5 7.4 6 8.8 3.5-1.4 6-4.9 6-8.8V6.5l-6-2.3z")
    }
}
