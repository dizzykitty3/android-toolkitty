package me.dizzykitty3.androidtoolkitty.utils

import android.content.Context
import android.net.Uri
import kotlinx.serialization.Serializable
import me.dizzykitty3.androidtoolkitty.utils.IntentUtils.openSearch
import me.dizzykitty3.androidtoolkitty.utils.IntentUtils.openURL
import me.dizzykitty3.androidtoolkitty.utils.IntentUtils.searchOnVideoPlatform

sealed interface SearchTarget {
    val id: String
    fun label(context: Context): String
    fun search(context: Context, query: String)

    data class Web(val engine: SearchEngine) : SearchTarget {
        override val id get() = engine.name
        override fun label(context: Context) = context.getString(engine.title)
        override fun search(context: Context, query: String) = context.openSearch(query, engine)
    }

    data class Video(val engine: VideoSearchEngine) : SearchTarget {
        override val id get() = engine.name
        override fun label(context: Context) = context.getString(engine.title)
        override fun search(context: Context, query: String) = context.searchOnVideoPlatform(query, engine)
    }

    @Serializable
    data class Custom(override val id: String, val name: String, val template: String) : SearchTarget {
        override fun label(context: Context) = name
        override fun search(context: Context, query: String) = context.openURL(url(query))

        fun url(query: String): String {
            val encoded = Uri.encode(query)
            return when {
                "{query}" in template -> template.replace("{query}", encoded)
                "%s" in template -> template.replace("%s", encoded)
                else -> template + encoded
            }
        }
    }

    companion object {
        val builtIns = SearchEngine.entries.map { Web(it) } + VideoSearchEngine.entries.map { Video(it) }
    }
}
