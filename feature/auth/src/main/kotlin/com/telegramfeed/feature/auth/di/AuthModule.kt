package com.telegramfeed.feature.auth.di

import com.telegramfeed.core.database.dao.AccountDao
import com.telegramfeed.core.database.entity.AccountEntity
import com.telegramfeed.core.model.Account
import com.telegramfeed.core.model.AuthState
import com.telegramfeed.core.telegram.AuthorizationManager as CoreAuthManager
import com.telegramfeed.core.telegram.AuthStep
import com.telegramfeed.feature.auth.AccountRepository
import com.telegramfeed.feature.auth.AuthorizationManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AuthModule {

    @Provides
    @Singleton
    fun provideAuthorizationManager(
        coreManager: CoreAuthManager,
    ): AuthorizationManager {
        return object : AuthorizationManager {
            override val authStateFlow: Flow<AuthState> = coreManager.state.map { step ->
                when (step) {
                    is AuthStep.Idle -> AuthState.Unauthenticated
                    is AuthStep.WaitPhone -> AuthState.WaitPhoneNumber
                    is AuthStep.WaitCode -> AuthState.WaitCode
                    is AuthStep.WaitPassword -> AuthState.WaitPassword
                    is AuthStep.Authorized -> AuthState.Authorized
                    is AuthStep.Error -> AuthState.Unauthenticated
                }
            }

            override suspend fun setPhoneNumber(phone: String) {
                coreManager.startAuth("default_account")
                coreManager.submitPhone(phone)
            }

            override suspend fun checkAuthenticationCode(code: String) {
                coreManager.submitCode(code)
            }

            override suspend fun checkAuthenticationPassword(password: String) {
                coreManager.submitPassword(password)
            }

            override suspend fun reset() {
                coreManager.startAuth("default_account")
            }
        }
    }

    @Provides
    @Singleton
    fun provideAccountRepository(
        accountDao: AccountDao,
    ): AccountRepository {
        return object : AccountRepository {
            override suspend fun getActiveAccount(): Account? {
                val list = accountDao.getAll().firstOrNull() ?: emptyList()
                val active = list.firstOrNull { it.active } ?: list.firstOrNull()
                return active?.let {
                    Account(
                        localAccountId = it.localAccountId,
                        telegramUserId = it.telegramUserId,
                        alias = it.alias,
                        active = it.active,
                        authState = AuthState.Authorized,
                        tdlibDataPath = it.tdlibDataPath,
                        createdAt = it.createdAt,
                    )
                }
            }

            override suspend fun upsertAccount(account: Account) {
                accountDao.upsert(
                    AccountEntity(
                        localAccountId = account.localAccountId,
                        telegramUserId = account.telegramUserId,
                        alias = account.alias,
                        active = account.active,
                        authState = account.authState.toString(),
                        tdlibDataPath = account.tdlibDataPath,
                        createdAt = account.createdAt,
                    )
                )
            }
        }
    }
}
