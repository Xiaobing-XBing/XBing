package io.github.mangi.eta.ui.screens.about

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateCheckerUrlTest {
    @Test
    fun apiAssetUrlIsAccepted() {
        assertTrue(
            AppUpdateChecker.isOfficialUpdateAssetUrl(
                "https://api.github.com/repos/Xiaobing-XBing/XBing/releases/assets/18379503283",
            ),
        )
    }

    @Test
    fun browserAssetUrlIsAccepted() {
        assertTrue(
            AppUpdateChecker.isOfficialUpdateAssetUrl(
                "https://github.com/Xiaobing-XBing/XBing/releases/download/v0.0.15/XBing-v0.0.15.apk",
            ),
        )
    }

    @Test
    fun otherRepositoriesAndHostsAreRejected() {
        assertFalse(
            AppUpdateChecker.isOfficialUpdateAssetUrl(
                "https://api.github.com/repos/Other/XBing/releases/assets/18379503283",
            ),
        )
        assertFalse(
            AppUpdateChecker.isOfficialUpdateAssetUrl(
                "https://example.com/repos/Xiaobing-XBing/XBing/releases/assets/18379503283",
            ),
        )
        assertFalse(
            AppUpdateChecker.isOfficialUpdateAssetUrl(
                "http://api.github.com/repos/Xiaobing-XBing/XBing/releases/assets/18379503283",
            ),
        )
    }

    @Test
    fun malformedApiAssetUrlIsRejected() {
        assertFalse(
            AppUpdateChecker.isOfficialUpdateAssetUrl(
                "https://api.github.com/repos/Xiaobing-XBing/XBing/releases/assets/",
            ),
        )
        assertFalse(
            AppUpdateChecker.isOfficialUpdateAssetUrl(
                "https://api.github.com/repos/Xiaobing-XBing/XBing/releases/assets/1/extra",
            ),
        )
    }
}
