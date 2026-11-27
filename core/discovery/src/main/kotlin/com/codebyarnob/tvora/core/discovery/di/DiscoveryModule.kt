package com.codebyarnob.tvora.core.discovery.di

import com.codebyarnob.tvora.core.discovery.AndroidTvDiscoveryRepository
import com.codebyarnob.tvora.core.model.TvDiscoveryRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DiscoveryModule {
    @Binds
    @Singleton
    abstract fun bindTvDiscoveryRepository(
        impl: AndroidTvDiscoveryRepository
    ): TvDiscoveryRepository
}
