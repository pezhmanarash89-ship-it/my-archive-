package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `read Persian app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("آرشیو من", appName)
    }

    @Test
    fun `bottom navigation switches main tabs`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_home").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_archive").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("fab_create_category").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_finance").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("finance_add_income_button").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_search").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("global_search_input").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_backup_row").assertIsDisplayed()
    }

    @Test
    fun `record and transaction forms and gallery expose photo upload controls`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("stat_attachments").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pick_images_button").assertIsDisplayed()
        composeRule.onNodeWithTag("pick_image_files_button").assertIsDisplayed()
        composeRule.onNodeWithTag("camera_capture_button").assertIsDisplayed()
        composeRule.onNodeWithTag("pick_documents_button").assertIsDisplayed()

        composeRule.onNodeWithTag("top_bar_back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_create_record").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("form_pick_gallery_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("form_pick_image_file_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("form_camera_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("form_pick_document_button").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("top_bar_back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_finance").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("finance_add_income_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("form_pick_gallery_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("form_pick_image_file_button").performScrollTo().assertIsDisplayed()
    }
}
