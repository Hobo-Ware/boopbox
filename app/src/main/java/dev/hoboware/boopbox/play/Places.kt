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

private const val KEPT_PLACES = 3

object Places {
    private val kept = LinkedHashMap<String, ImageBitmap>(KEPT_PLACES, 0.75f, true)

    fun file(name: String, theme: String) = if (theme == Art.BASE) "place/$name.webp" else "place/$theme/$name.webp"

    @Synchronized
    fun kept(name: String, theme: String): ImageBitmap? = kept[file(name, theme)]

    @Synchronized
    private fun keep(file: String, image: ImageBitmap) {
        kept[file] = image
        if (kept.size > KEPT_PLACES) kept.remove(kept.keys.first())
    }

    suspend fun load(context: Context, name: String, theme: String): ImageBitmap =
        kept(name, theme) ?: withContext(Dispatchers.IO) {
            val file = file(name, theme)
            context.assets.open(file).use { BitmapFactory.decodeStream(it) }.asImageBitmap().also { keep(file, it) }
        }
}

@Composable
fun rememberPlace(name: String, theme: String): ImageBitmap? {
    val context = LocalContext.current
    var place by remember(name, theme) { mutableStateOf(Places.kept(name, theme)) }
    LaunchedEffect(name, theme) { if (place == null) place = Places.load(context, name, theme) }
    return place
}
