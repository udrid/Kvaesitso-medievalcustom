package de.mm20.launcher2.ui.launcher.scaffold

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import de.mm20.launcher2.preferences.SearchBarStyle
import de.mm20.launcher2.preferences.WidgetScreenTarget
import de.mm20.launcher2.ui.component.SearchBar
import de.mm20.launcher2.ui.component.SearchBarLevel
import de.mm20.launcher2.ui.launcher.scaffold.components.SearchComponent
import de.mm20.launcher2.ui.launcher.scaffold.components.WidgetsComponent
import de.mm20.launcher2.ui.medieval.MedievalHomeComponent
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** T26: Home pressed while searching landed on the old search page, because the hidden bar took the cursor. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class HiddenBarFocusTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val search = mockk<SearchComponent>(relaxed = true) { every { showSearchBar } returns true }

    private fun config(style: SearchBarStyle) = ScaffoldConfiguration(
        homeComponent = MedievalHomeComponent, searchComponent = search, backgroundColor = Color.Black, searchBarStyle = style,
    )

    @Test fun onlyABarThatShowsMayTakeTheCursor() {
        val hidden = config(SearchBarStyle.Hidden)
        assertFalse(hidden.searchBarCanFocus(null))
        assertFalse(hidden.searchBarCanFocus(WidgetsComponent.forTarget(WidgetScreenTarget.Default)))
        assertTrue(hidden.searchBarCanFocus(search))
        assertTrue(config(SearchBarStyle.Transparent).searchBarCanFocus(null))
    }

    /** The cursor leaves a field that goes away; counts how often the launcher's bar then got it. */
    private fun barFocusedAfterFieldCloses(canFocus: Boolean): Int {
        var taken = 0
        var open by mutableStateOf(true)
        val field = FocusRequester()
        lateinit var focus: FocusManager
        rule.setContent {
            focus = LocalFocusManager.current
            Column {
                SearchBar(style = SearchBarStyle.Hidden, level = SearchBarLevel.Resting, value = "", onValueChange = {}, canFocus = canFocus, onFocus = { taken++ })
                if (open) BasicTextField("ca", {}, Modifier.focusRequester(field))
            }
        }
        rule.runOnIdle { field.requestFocus() }
        rule.runOnIdle { focus.clearFocus(); open = false }
        rule.runOnIdle { focus.moveFocus(FocusDirection.Next) } // what Android does when it looks for a new place for the cursor
        rule.waitForIdle()
        return taken
    }

    @Test fun aBarThatMayNotIsPassedOver() = assertEquals(0, barFocusedAfterFieldCloses(canFocus = false))

    @Test fun aBarThatMayStillWorks() = assertTrue(barFocusedAfterFieldCloses(canFocus = true) > 0)
}
