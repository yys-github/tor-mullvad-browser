package org.mozilla.fenix.torbrowser

import androidx.test.ext.junit.runners.AndroidJUnit4
import junit.framework.TestCase.assertFalse
import mozilla.components.support.test.TorBrowserTest
import mozilla.components.support.test.robolectric.testContext
import org.junit.Test
import org.junit.runner.RunWith
import org.mozilla.fenix.components.DefaultHomepageAsANewTabPreferenceRepository
import org.mozilla.fenix.utils.Settings

@TorBrowserTest
@RunWith(AndroidJUnit4::class)
class HomepageAsANewTabPreferenceDisabledTest {

    /**
      Mostly taken from `DefaultHomepageAsANewTabPreferenceRepositoryTest` and adapted to make sense for tor
     */
    @Test
    fun `WHEN homepage as a new tab enabled getter is called THEN default to returning false`() {
        val settings = Settings(testContext)
        val repository = DefaultHomepageAsANewTabPreferenceRepository(settings)

        assertFalse(settings.enableHomepageAsNewTab)
        assertFalse(repository.getHomepageAsANewTabEnabled())
    }

}
