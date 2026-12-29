package by.tigre.music.player.presentation

import android.content.ComponentName
import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.test.core.app.ApplicationProvider
import by.tigre.media.platform.tools.platform.compose.view.SheetLayerRole
import by.tigre.media.platform.tools.platform.compose.view.SheetStackAnimation
import by.tigre.media.platform.tools.platform.compose.view.SheetState
import by.tigre.media.platform.tools.platform.compose.view.sheetDraggable
import by.tigre.music.player.marketing.ScreenshotTestActivity
import com.arkivanov.decompose.Child
import com.arkivanov.decompose.router.stack.ChildStack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Pulling the full player down closes it, the screen below shows up while it is held. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w411dp-h891dp-420dpi")
class PlayerSheetGestureTest {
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

    private val main = Child.Created(MAIN, MAIN)
    private val player = Child.Created(PLAYER, PLAYER)
    private var stack by mutableStateOf(ChildStack(active = player, backStack = listOf(main)))
    private val sheet = SheetState(onClose = { stack = ChildStack(active = main) })

    @Before
    fun showPlayer() {
        val animation = SheetStackAnimation<String, String>(sheet) {
            if (it == PLAYER) SheetLayerRole.Sheet else SheetLayerRole.Base
        }
        composeRule.setContent {
            animation(stack, Modifier.fillMaxSize()) { child ->
                val gesture = if (child.instance == PLAYER) Modifier.sheetDraggable() else Modifier
                Box(Modifier.fillMaxSize().testTag(child.instance).then(gesture))
            }
        }
    }

    @Test
    fun quickShortFlickClosesPlayer() {
        composeRule.onNodeWithTag(PLAYER).performTouchInput {
            swipe(Offset(centerX, 500f), Offset(centerX, 700f), durationMillis = 60)
        }
        assertOnly(MAIN, gone = PLAYER)
    }

    @Test
    fun longSlowPullClosesPlayer() {
        composeRule.onNodeWithTag(PLAYER).performTouchInput {
            swipe(Offset(centerX, 500f), Offset(centerX, 1100f), durationMillis = 3_000)
        }
        assertOnly(MAIN, gone = PLAYER)
    }

    @Test
    fun shortSlowPullSpringsBack() {
        composeRule.onNodeWithTag(PLAYER).performTouchInput {
            swipe(Offset(centerX, 500f), Offset(centerX, 650f), durationMillis = 1_500)
        }
        assertOnly(PLAYER, gone = MAIN)
    }

    @Test
    fun screenBelowIsShownOnlyWhilePlayerIsHeldDown() {
        val node = composeRule.onNodeWithTag(PLAYER)
        composeRule.onNodeWithTag(MAIN).assertDoesNotExist()
        node.performTouchInput {
            down(Offset(centerX, 500f))
            moveBy(Offset(0f, viewConfiguration.touchSlop + 100f), delayMillis = 500)
        }
        composeRule.onNodeWithTag(MAIN).assertExists()
        assertTrue("player is not pulled", sheet.isPeeking)

        node.performTouchInput {
            advanceEventTime(500)
            up()
        }
        assertOnly(PLAYER, gone = MAIN)
    }

    private fun assertOnly(shown: String, gone: String) {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(shown).assertIsDisplayed()
        composeRule.onNodeWithTag(gone).assertDoesNotExist()
        assertEquals(0f, sheet.dragFraction, 0f)
    }

    private companion object {
        const val MAIN = "main"
        const val PLAYER = "player"
    }
}
