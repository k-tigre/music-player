package by.tigre.music.player.presentation

import android.content.ComponentName
import android.content.Context
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.test.core.app.ApplicationProvider
import by.tigre.media.platform.player.view.PlayerView
import by.tigre.media.platform.tools.platform.compose.AppTheme
import by.tigre.music.player.marketing.MarketingScreenshotCoilScope
import by.tigre.music.player.marketing.MarketingScreenshotFixtures
import by.tigre.music.player.marketing.MarketingScreenshotLocale
import by.tigre.music.player.marketing.ScreenshotTestActivity
import org.jetbrains.compose.resources.PreviewContextConfigurationEffect
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The square cover must never squeeze out the track title or run into the seek bar. */
abstract class PlayerViewLayoutTestBase {
    @get:Rule(order = 0)
    val registerActivityRule: TestWatcher = object : TestWatcher() {
        override fun starting(description: Description) {
            val context: Context = ApplicationProvider.getApplicationContext()
            Shadows.shadowOf(context.packageManager).addActivityIfNotPresent(
                ComponentName(context.packageName, ScreenshotTestActivity::class.java.name),
            )
        }
    }

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<ScreenshotTestActivity>()

    @Test
    fun titleKeepsItsHeightAndStaysAboveSeekBar() {
        val locale = MarketingScreenshotLocale.En
        val component = MarketingScreenshotFixtures.playerComponent(composeRule.activity, locale)
        composeRule.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) {
                PreviewContextConfigurationEffect()
                MarketingScreenshotCoilScope {
                    AppTheme(dynamicColor = false) {
                        PlayerView(
                            component = component,
                            config = MarketingScreenshotFixtures.playerViewConfig(locale),
                        ).Draw(Modifier.fillMaxSize())
                    }
                }
            }
        }
        composeRule.waitForIdle()

        val title = composeRule.onNodeWithText(component.currentItem.value!!.title).getUnclippedBoundsInRoot()
        val position = composeRule.onNodeWithText(component.position.value.current).getUnclippedBoundsInRoot()
        assertTrue("title is squeezed: $title", title.height > 24.dp)
        assertTrue("title $title overlaps position $position", title.bottom <= position.top)
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class PlayerViewLayoutTallTest : PlayerViewLayoutTestBase()

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "en-rUS-w360dp-h640dp-xxhdpi")
class PlayerViewLayoutSmallTest : PlayerViewLayoutTestBase()
