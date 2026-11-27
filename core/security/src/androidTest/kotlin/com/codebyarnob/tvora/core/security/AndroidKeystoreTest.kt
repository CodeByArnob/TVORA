package com.codebyarnob.tvora.core.security

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AndroidKeystoreTest {

    @Test
    fun keystoreGeneratesPersistsRotatesAndClearsAdbIdentity() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val provider = AndroidKeystoreKeyStoreProvider(context)
        provider.clearKeys()

        val first = provider.getOrCreateKeyPair()
        val loaded = provider.getOrCreateKeyPair()
        assertThat(loaded.fingerprintSha256).isEqualTo(first.fingerprintSha256)
        assertThat(loaded.privateKeyPkcs8).isEqualTo(first.privateKeyPkcs8)

        val rotated = provider.rotateKeyPair()
        assertThat(rotated.fingerprintSha256).isNotEqualTo(first.fingerprintSha256)

        provider.clearKeys()
    }
}
