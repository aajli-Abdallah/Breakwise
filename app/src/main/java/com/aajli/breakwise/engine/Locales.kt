package com.aajli.breakwise.engine

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/** In-app language ("system", "en", "fr"). */
object Locales {
    fun wrap(base: Context, tag: String): Context {
        if (tag.isEmpty() || tag == "system") return base
        val cfg = Configuration(base.resources.configuration)
        cfg.setLocale(Locale(tag))
        return base.createConfigurationContext(cfg)
    }

    /** Context whose strings use the chosen language (for notifications and stored names). */
    fun localized(ctx: Context): Context = wrap(ctx, AppPrefs.get(ctx).language.value)
}
