package io.github.mangi.eta.agent.auth

import android.content.Context
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DeepSeekOAuthTest {
    private val context: Context = RuntimeEnvironment.getApplication()

    @Test
    fun deviceIdIsAPersistedRandomUuid() {
        context.getSharedPreferences("xbing_deepseek_auth", Context.MODE_PRIVATE).edit().clear().commit()

        val first = DeepSeekOAuth.deviceId(context)
        val second = DeepSeekOAuth.deviceId(context)

        assertEquals(first, second)
        assertEquals(first, UUID.fromString(first).toString())
    }

    @Test
    fun clientHeadersUseDshClientIdentity() {
        val headers = DeepSeekOAuth.clientHeaders()

        assertEquals("web", headers["x-client-platform"])
        assertEquals(DeepSeekOAuth.CLIENT_VERSION, headers["x-client-version"])
        assertEquals("", headers["x-client-bundle-id"])
        assertTrue(headers["x-client-version"] != "0.6")
    }
}
