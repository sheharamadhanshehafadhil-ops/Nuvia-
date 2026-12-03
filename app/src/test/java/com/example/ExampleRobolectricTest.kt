package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.repository.AppOwnerSecurity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("NUVIA AI", appName)
  }

  @Test
  fun `verify app owner security strictness`() {
    assertTrue(AppOwnerSecurity.isAuthorizedOwner("sheharamadhanshehafadhil@gmail.com"))
    assertTrue(AppOwnerSecurity.isAuthorizedOwner("SHEHARAMADHANSHEHAFADHIL@GMAIL.COM"))
    assertFalse(AppOwnerSecurity.isAuthorizedOwner("otheruser@gmail.com"))
    assertFalse(AppOwnerSecurity.isAuthorizedOwner("admin@nuvia.ai"))
    assertFalse(AppOwnerSecurity.isAuthorizedOwner(""))
    assertFalse(AppOwnerSecurity.isAuthorizedOwner(null))
  }
}
