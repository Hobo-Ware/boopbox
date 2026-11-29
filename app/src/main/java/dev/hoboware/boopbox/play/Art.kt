package dev.hoboware.boopbox.play

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

object Art {
    private val images = mutableStateMapOf<String, ImageBitmap>()

    operator fun get(name: String): ImageBitmap? = images[name]

    fun load(context: Context) {
        val files = context.assets.list("img").orEmpty().filter { it.endsWith(".webp") }
        val loaded = files.associate { file ->
            file.removeSuffix(".webp") to context.assets.open("img/$file").use { BitmapFactory.decodeStream(it) }.asImageBitmap()
        }
        images.putAll(loaded)
    }
}
