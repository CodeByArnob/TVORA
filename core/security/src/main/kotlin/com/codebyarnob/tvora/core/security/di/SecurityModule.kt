package com.codebyarnob.tvora.core.security.di

import com.codebyarnob.tvora.core.adb.PureKotlinAdbConnectionManager
import com.codebyarnob.tvora.core.model.AdbConnectionManager
import com.codebyarnob.tvora.core.model.AdbKeyStoreProvider
import com.codebyarnob.tvora.core.security.AndroidKeystoreKeyStoreProvider
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class SecurityModule {
    @Binds
    @Singleton
    abstract fun bindAdbKeyStoreProvider(
        impl: AndroidKeystoreKeyStoreProvider
    ): AdbKeyStoreProvider

    companion object {
        @Provides
        @Singleton
        fun provideAdbConnectionManager(
            keyStoreProvider: AdbKeyStoreProvider
        ): AdbConnectionManager = PureKotlinAdbConnectionManager(keyStoreProvider)
    }
}
