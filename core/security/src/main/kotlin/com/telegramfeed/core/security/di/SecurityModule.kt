package com.telegramfeed.core.security.di

import com.telegramfeed.core.security.BiometricAuthManager
import com.telegramfeed.core.security.CredentialManager
import com.telegramfeed.core.security.KeystoreManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object SecurityModule {

    @Provides
    @Singleton
    fun provideKeystoreManager(): KeystoreManager = KeystoreManager()
}
