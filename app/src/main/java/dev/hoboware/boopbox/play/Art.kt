package dev.hoboware.boopbox.play

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object Art {
    const val BASE = "felt"

    private val base = mutableStateMapOf<String, ImageBitmap>()
    private val themed = mutableStateMapOf<String, ImageBitmap>()
    private var theme = BASE

    operator fun get(name: String): ImageBitmap? = themed[name] ?: base[name]

    fun load(context: Context) {
        base.putAll(read(context, "img"))
    }

    suspend fun useTheme(context: Context, id: String) {
        if (id == theme) return
        val set = if (id == BASE) emptyMap() else withContext(Dispatchers.IO) { read(context, "img/$id") }
        themed.clear()
        themed.putAll(set)
        theme = id
    }

    private fun read(context: Context, dir: String): Map<String, ImageBitmap> =
        context.assets.list(dir).orEmpty().filter { it.endsWith(".webp") }.associate { file ->
            file.removeSuffix(".webp") to context.assets.open("$dir/$file").use { BitmapFactory.decodeStream(it) }.asImageBitmap()
        }
}
