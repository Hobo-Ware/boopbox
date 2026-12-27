package dev.hoboware.boopbox.play

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val KEPT_STICKERS = 40

object Stickers {
    private val kept = object : LinkedHashMap<String, ImageBitmap>(KEPT_STICKERS, 0.75f, true) {
        override fun removeEldestEntry(eldest: Map.Entry<String, ImageBitmap>) = size > KEPT_STICKERS
    }

    fun names(context: Context): List<String> =
        context.assets.list("sticker").orEmpty().filter { it.endsWith(".webp") }.map { it.removeSuffix(".webp") }

    fun kept(name: String): ImageBitmap? = synchronized(kept) { kept[name] }

    suspend fun load(context: Context, name: String): ImageBitmap =
        kept(name) ?: withContext(Dispatchers.IO) {
            context.assets.open("sticker/$name.webp").use { BitmapFactory.decodeStream(it) }.asImageBitmap()
                .also { synchronized(kept) { kept[name] = it } }
        }
}

@Composable
fun rememberSticker(name: String): ImageBitmap? {
    val context = LocalContext.current
    var image by remember(name) { mutableStateOf(Stickers.kept(name)) }
    LaunchedEffect(name) { if (image == null) image = Stickers.load(context, name) }
    return image
}
