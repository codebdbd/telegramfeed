package com.telegramfeed.core.telegram.di

import com.telegramfeed.core.telegram.AuthorizationManager
import com.telegramfeed.core.telegram.AuthorizationManagerImpl
import com.telegramfeed.core.telegram.TelegramClientManager
import com.telegramfeed.core.telegram.TelegramClientManagerImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class TelegramModule {

    @Binds
    @Singleton
    abstract fun bindTelegramClientManager(
        impl: TelegramClientManagerImpl
    ): TelegramClientManager

    @Binds
    @Singleton
    abstract fun bindAuthorizationManager(
        impl: AuthorizationManagerImpl
    ): AuthorizationManager
}
