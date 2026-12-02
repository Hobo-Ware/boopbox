package dev.hoboware.boopbox

import dev.hoboware.boopbox.play.Language
import java.io.File

internal fun File.voiceDir(language: Language) =
    if (language == Language.EN) File(this, "voice") else File(this, "voice/${language.id}")
