package me.dizzykitty3.androidtoolkitty.utils

import android.app.Activity
import android.app.SearchManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import me.dizzykitty3.androidtoolkitty.GOOGLE_MAPS
import me.dizzykitty3.androidtoolkitty.GOOGLE_PLAY
import me.dizzykitty3.androidtoolkitty.R
import me.dizzykitty3.androidtoolkitty.S_DISPLAY
import me.dizzykitty3.androidtoolkitty.appcomponents.ClearClipboardActivity
import me.dizzykitty3.androidtoolkitty.utils.IntentUtils.checkOnGoogleMaps
import me.dizzykitty3.androidtoolkitty.utils.IntentUtils.checkOnMarket
import me.dizzykitty3.androidtoolkitty.utils.IntentUtils.openAppDetailSettings
import me.dizzykitty3.androidtoolkitty.utils.IntentUtils.openAppLanguageSetting
import me.dizzykitty3.androidtoolkitty.utils.IntentUtils.openScreen
import me.dizzykitty3.androidtoolkitty.utils.IntentUtils.openSearch
import me.dizzykitty3.androidtoolkitty.utils.IntentUtils.openSystemShortcut
import me.dizzykitty3.androidtoolkitty.utils.IntentUtils.openURL
import me.dizzykitty3.androidtoolkitty.utils.IntentUtils.searchOnVideoPlatform
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowToast

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class IntentUtilsTest {
    @Test
    fun customSearch_encodesOnlyTheQuery() {
        val engine = SearchTarget.Custom("test", "Example", "https://example.org/?q={query}&lang=en")
        assertEquals("https://example.org/?q=a%20%26%20b&lang=en", engine.url("a & b"))
        assertEquals("q=%23", engine.copy(template = "q=%s").url("#"))
        assertEquals("q=%2B", engine.copy(template = "q=").url("+"))
    }


    @After
    fun resetToasts() {
        ShadowToast.reset()
    }

    @Test
    fun openSearch_usesWebSearchIntentForGoogle() {
        val activity = activity()

        activity.openSearch("tool kitty", SearchEngine.GOOGLE)

        val intent = shadowOf(activity).nextStartedActivity
        assertEquals(Intent.ACTION_WEB_SEARCH, intent.action)
        assertEquals("tool kitty", intent.getStringExtra(SearchManager.QUERY))
    }

    @Test
    fun openSearch_usesSelectedSearchEngineUrl() {
        val activity = activity()

        activity.openSearch("tool kitty", SearchEngine.DUCKDUCKGO)

        val intent = shadowOf(activity).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals(Uri.parse("https://duckduckgo.com/?q=tool kitty"), intent.data)
    }

    @Test
    fun searchActions_useTheSelectedEngineAndVideoPlatformUris() {
        val activity = activity()

        activity.openSearch("tool kitty", SearchEngine.BING)
        val bingIntent = shadowOf(activity).nextStartedActivity
        assertEquals(Uri.parse("https://bing.com/search?q=tool kitty"), bingIntent.data)

        activity.openSearch("tool kitty", SearchEngine.ECOSIA)
        val ecosiaIntent = shadowOf(activity).nextStartedActivity
        assertEquals(Uri.parse("https://www.ecosia.org/search?q=tool kitty"), ecosiaIntent.data)

        activity.searchOnVideoPlatform("tool kitty", VideoSearchEngine.YOUTUBE)
        val youtubeIntent = shadowOf(activity).nextStartedActivity
        assertEquals(
            Uri.parse("https://youtube.com/results?search_query=tool kitty"),
            youtubeIntent.data
        )
    }

    @Test
    fun videoSearch_marketAndMapsUseTheirExpectedUrisAndPackages() {
        val activity = activity()

        activity.searchOnVideoPlatform("tool kitty", VideoSearchEngine.BILIBILI)
        val videoIntent = shadowOf(activity).nextStartedActivity
        assertEquals(Uri.parse("bilibili://search?keyword=tool kitty"), videoIntent.data)

        activity.checkOnMarket("me.dizzykitty3.androidtoolkitty")
        val marketIntent = shadowOf(activity).nextStartedActivity
        assertEquals(
            Uri.parse("market://details?id=me.dizzykitty3.androidtoolkitty"),
            marketIntent.data
        )
        assertEquals(GOOGLE_PLAY, marketIntent.`package`)

        activity.checkOnGoogleMaps("25.03", "121.56")
        val mapsIntent = shadowOf(activity).nextStartedActivity
        assertEquals(Uri.parse("geo:25.03,121.56?q=25.03,121.56"), mapsIntent.data)
        assertEquals(GOOGLE_MAPS, mapsIntent.`package`)
    }

    @Test
    fun openUrl_addsHttpsSchemeBeforeLaunchingViewIntent() {
        val activity = activity()

        activity.openURL("android-toolkitty.dev")

        val intent = shadowOf(activity).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals(Uri.parse("https://android-toolkitty.dev"), intent.data)
    }

    @Test
    fun openUrl_preservesExistingSchemeAndMarketDetailsDropWhitespace() {
        val urlActivity = activity()
        urlActivity.openURL("custom://toolkitty")
        assertEquals(
            Uri.parse("custom://toolkitty"),
            shadowOf(urlActivity).nextStartedActivity.data,
        )

        val marketActivity = activity()
        marketActivity.checkOnMarket(" me. dizzy kitty ")
        assertEquals(
            Uri.parse("market://details?id=me.dizzykitty"),
            shadowOf(marketActivity).nextStartedActivity.data,
        )
    }

    @Test
    fun searchAndUrlActions_ignoreBlankInput() {
        val activity = activity()

        activity.openSearch("   ", SearchEngine.BING)
        activity.searchOnVideoPlatform("", VideoSearchEngine.BILIBILI)
        activity.openURL("\t")

        assertNull(shadowOf(activity).nextStartedActivity)
    }

    @Test
    @Config(sdk = [32])
    fun appLanguageSettings_beforeAndroid13_doesNotLaunchActivity() {
        val activity = activity()

        activity.openAppLanguageSetting()

        assertNull(shadowOf(activity).nextStartedActivity)
        assertEquals(0, ShadowToast.shownToastCount())
    }

    @Test
    @Config(sdk = [33])
    fun appLanguageSettings_onAndroid13_opensSettingsForCurrentPackage() {
        val activity = activity()

        activity.openAppLanguageSetting()

        val intent = requireNotNull(shadowOf(activity).nextStartedActivity)
        assertEquals(android.provider.Settings.ACTION_APP_LOCALE_SETTINGS, intent.action)
        assertEquals(Uri.parse("package:${activity.packageName}"), intent.data)
        assertEquals(Intent.FLAG_ACTIVITY_NEW_TASK, intent.flags)
        assertNull(shadowOf(activity).nextStartedActivity)
    }

    @Test
    fun appSettingsActions_useTheCurrentApplicationPackage() {
        val detailActivity = activity()
        detailActivity.openAppDetailSettings()
        val detailIntent = shadowOf(detailActivity).nextStartedActivity
        assertEquals(
            android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            detailIntent.action
        )
        assertEquals(Uri.parse("package:${detailActivity.packageName}"), detailIntent.data)

        val languageActivity = activity()
        languageActivity.openAppLanguageSetting()
        val languageIntent = shadowOf(languageActivity).nextStartedActivity
        assertEquals(android.provider.Settings.ACTION_APP_LOCALE_SETTINGS, languageIntent.action)
        assertEquals(Uri.parse("package:${languageActivity.packageName}"), languageIntent.data)
    }

    @Test
    fun openSystemShortcut_delegatesToTheResolvedSettingsIntent() {
        val activity = activity()

        activity.openSystemShortcut(S_DISPLAY)

        assertEquals(
            android.provider.Settings.ACTION_DISPLAY_SETTINGS,
            shadowOf(activity).nextStartedActivity.action,
        )
    }

    @Test
    fun openScreen_startsTheRequestedActivityComponent() {
        val activity = activity()

        activity.openScreen(ClearClipboardActivity::class.java)

        assertEquals(
            ComponentName(activity, ClearClipboardActivity::class.java),
            shadowOf(activity).nextStartedActivity.component,
        )
    }

    @Test
    fun marketAndMapsActions_handleSearchAndBlankInput() {
        val marketActivity = activity()
        marketActivity.checkOnMarket("tool kitty", isGooglePlay = false)
        val marketIntent = shadowOf(marketActivity).nextStartedActivity
        assertEquals(Uri.parse("market://search?q=tool kitty"), marketIntent.data)
        assertNull(marketIntent.`package`)

        val blankActivity = activity()
        blankActivity.checkOnMarket("", isGooglePlay = false)
        blankActivity.checkOnGoogleMaps("", "121.5654")
        assertNull(shadowOf(blankActivity).nextStartedActivity)
    }

    @Test
    fun bilibiliSearch_fallsBackToWebWhenTheAppIntentCannotBeHandled() {
        val context = BilibiliUnavailableContext(RuntimeEnvironment.getApplication())

        context.searchOnVideoPlatform("tool kitty", VideoSearchEngine.BILIBILI)

        assertEquals(2, context.startActivityCallCount)
        assertEquals(Intent.ACTION_VIEW, context.fallbackIntent?.action)
        assertEquals(
            Uri.parse("https://m.bilibili.com/search?keyword=tool kitty"),
            context.fallbackIntent?.data,
        )
    }

    @Test
    fun mapsIntent_fallsBackToTheGooglePlayListingWhenMapsIsUnavailable() {
        val context = MapsUnavailableContext(RuntimeEnvironment.getApplication())

        context.checkOnGoogleMaps("25.0330", "121.5654")

        assertEquals(2, context.startedIntents.size)
        assertEquals(GOOGLE_MAPS, context.startedIntents.first().`package`)
        assertEquals(
            Uri.parse("market://details?id=$GOOGLE_MAPS"),
            context.startedIntents.last().data,
        )
        assertEquals(GOOGLE_PLAY, context.startedIntents.last().`package`)
    }

    @Test
    fun marketIntent_showsAnErrorWhenGooglePlayIsUnavailable() {
        val context = UnavailableActivitiesContext(RuntimeEnvironment.getApplication())

        context.checkOnMarket("me.dizzykitty3.androidtoolkitty")

        assertEquals(1, context.startedIntents.size)
        assertEquals(GOOGLE_PLAY, context.startedIntents.single().`package`)
        assertEquals(
            context.getString(R.string.google_play_not_installed),
            ShadowToast.getTextOfLatestToast(),
        )
    }

    @Test
    fun genericViewIntent_showsAnOemErrorWhenNoHandlerIsAvailable() {
        val context = UnavailableActivitiesContext(RuntimeEnvironment.getApplication())

        context.openURL("toolkitty.example")

        assertEquals(1, context.startedIntents.size)
        assertEquals(Uri.parse("https://toolkitty.example"), context.startedIntents.single().data)
        assertEquals(
            context.getString(R.string.oem_removed, StringUtils.manufacturer),
            ShadowToast.getTextOfLatestToast(),
        )
    }

    private fun activity(): Activity = Robolectric.buildActivity(Activity::class.java).setup().get()

    @Test
    fun mapsIntent_stopsAfterMarketFallbackFailsAndShowsMapsError() {
        val context = UnavailableActivitiesContext(RuntimeEnvironment.getApplication())

        context.checkOnGoogleMaps("25.0330", "121.5654")

        assertEquals(listOf(GOOGLE_MAPS, GOOGLE_PLAY), context.startedIntents.map { it.`package` })
        assertEquals(
            Uri.parse("market://details?id=$GOOGLE_MAPS"),
            context.startedIntents.last().data,
        )
        assertEquals(
            context.getString(R.string.google_maps_not_installed),
            ShadowToast.getTextOfLatestToast(),
        )
    }

    @Test
    fun bilibiliSearch_stopsAfterWebFallbackFailsAndShowsError() {
        val context = UnavailableActivitiesContext(RuntimeEnvironment.getApplication())

        context.searchOnVideoPlatform("tool kitty", VideoSearchEngine.BILIBILI)

        assertEquals(
            listOf(
                "bilibili://search?keyword=tool kitty",
                "https://m.bilibili.com/search?keyword=tool kitty",
            ),
            context.startedIntents.map { it.dataString },
        )
        assertEquals(
            context.getString(R.string.oem_removed, StringUtils.manufacturer),
            ShadowToast.getTextOfLatestToast(),
        )
    }

    private class BilibiliUnavailableContext(baseContext: Context) : ContextWrapper(baseContext) {
        var startActivityCallCount = 0
            private set
        var fallbackIntent: Intent? = null
            private set

        override fun startActivity(intent: Intent) {
            startActivityCallCount++
            if (startActivityCallCount == 1) throw ActivityNotFoundException()
            fallbackIntent = Intent(intent)
        }
    }

    private class MapsUnavailableContext(baseContext: Context) : ContextWrapper(baseContext) {
        val startedIntents = mutableListOf<Intent>()

        override fun startActivity(intent: Intent) {
            startedIntents += Intent(intent)
            if (intent.`package` == GOOGLE_MAPS) throw ActivityNotFoundException()
        }
    }

    private class UnavailableActivitiesContext(baseContext: Context) : ContextWrapper(baseContext) {
        val startedIntents = mutableListOf<Intent>()

        override fun startActivity(intent: Intent) {
            startedIntents += Intent(intent)
            throw ActivityNotFoundException()
        }
    }
}
