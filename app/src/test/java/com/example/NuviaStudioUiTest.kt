package com.example

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.ui.screens.studio.NuviaAiStudioScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.MainViewModel
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NuviaStudioUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var viewModel: MainViewModel

    @Before
    fun setUp() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        if (FirebaseApp.getApps(app).isEmpty()) {
            FirebaseApp.initializeApp(
                app,
                FirebaseOptions.Builder()
                    .setProjectId("gen-lang-client-0692718582")
                    .setApplicationId("1:611550224195:android:test")
                    .setApiKey("test-api-key")
                    .build()
            )
        }
        viewModel = MainViewModel(app)
    }

    @Test
    fun `nuvia ai studio switches subtabs and accepts image prompt and resolution selection`() {
        composeTestRule.setContent {
            MyApplicationTheme {
                NuviaAiStudioScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("studio_tab_create_image").assertIsDisplayed()
        composeTestRule.onNodeWithTag("studio_tab_edit_image").assertIsDisplayed()
        composeTestRule.onNodeWithTag("studio_tab_create_video").assertIsDisplayed()
        composeTestRule.onNodeWithTag("studio_tab_history").assertIsDisplayed()
        composeTestRule.onNodeWithTag("studio_tab_settings").assertIsDisplayed()

        composeTestRule.onNodeWithTag("studio_image_prompt_input")
            .performTextInput("Kilimanjaro sunrise")
        composeTestRule.onNodeWithTag("studio_create_image_list")
            .performScrollToNode(hasTestTag("studio_ar_16:9"))
        composeTestRule.onNodeWithTag("studio_ar_16:9").performClick()
        composeTestRule.onNodeWithTag("studio_create_image_list")
            .performScrollToNode(hasTestTag("studio_res_2K"))
        composeTestRule.onNodeWithTag("studio_res_2K").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("studio_create_image_list")
            .performScrollToNode(hasTestTag("studio_generate_image_btn"))
        composeTestRule.onNodeWithTag("studio_generate_image_btn")
            .assertIsDisplayed()

        composeTestRule.onNodeWithTag("studio_tab_edit_image").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("studio_edit_pick_photo_btn").assertIsDisplayed()

        composeTestRule.onNodeWithTag("studio_tab_settings").performClick()
        composeTestRule.waitForIdle()
    }
}
