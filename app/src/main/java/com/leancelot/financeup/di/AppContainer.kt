package com.leancelot.financeup.di

import android.content.Context
import com.leancelot.financeup.BuildConfig
import com.leancelot.financeup.core.ai.TransactionAiExtractor
import com.leancelot.financeup.core.avisos.SystemNoticesRepository
import com.leancelot.financeup.core.database.FinanceDatabase
import com.leancelot.financeup.core.datastore.PreferencesRepository
import com.leancelot.financeup.core.drive.DriveApiService
import com.leancelot.financeup.core.drive.DriveAuthManager
import com.leancelot.financeup.core.drive.DriveBackupRepository
import com.leancelot.financeup.core.repository.FinanceRepository
import com.leancelot.financeup.core.repository.RoomFinanceRepository
import com.squareup.moshi.Moshi
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Container modular de dependencias de aplicacao (sem reflexao pesada).
 */
class AppContainer(context: Context) {
  private val appContext = context.applicationContext

  val moshi: Moshi by lazy {
    Moshi.Builder().build()
  }

  private val database: FinanceDatabase by lazy {
    FinanceDatabase.getInstance(appContext)
  }

  val preferencesRepository: PreferencesRepository by lazy {
    PreferencesRepository(appContext)
  }

  val financeRepository: FinanceRepository by lazy {
    RoomFinanceRepository(
      categoryDao = database.categoryDao(),
      walletAccountDao = database.walletAccountDao(),
      creditCardDao = database.creditCardDao(),
      savingsGoalDao = database.savingsGoalDao(),
      transactionDao = database.transactionDao(),
      pendingDao = database.pendingNotificationDao(),
      atomicDao = database.atomicFinanceDao(),
    )
  }

  private val okHttpClient: OkHttpClient by lazy {
    val logging = HttpLoggingInterceptor().apply {
      redactHeader("Authorization")
      redactHeader("Cookie")
      level = if (BuildConfig.DEBUG) {
        HttpLoggingInterceptor.Level.BASIC
      } else {
        HttpLoggingInterceptor.Level.NONE
      }
    }
    OkHttpClient.Builder()
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(20, TimeUnit.SECONDS)
      .writeTimeout(20, TimeUnit.SECONDS)
      .addInterceptor(logging)
      .build()
  }

  private val driveApiService: DriveApiService by lazy {
    Retrofit.Builder()
      .baseUrl("https://www.googleapis.com/")
      .client(okHttpClient)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()
      .create(DriveApiService::class.java)
  }

  val driveAuthManager: DriveAuthManager by lazy {
    DriveAuthManager(appContext)
  }

  val driveBackupRepository: DriveBackupRepository by lazy {
    DriveBackupRepository(
      driveApi = driveApiService,
      authManager = driveAuthManager,
      financeRepository = financeRepository,
      preferencesRepository = preferencesRepository,
      moshi = moshi,
    )
  }

  val transactionAiExtractor: TransactionAiExtractor by lazy {
    TransactionAiExtractor()
  }

  val systemNoticesRepository: SystemNoticesRepository by lazy {
    SystemNoticesRepository(preferencesRepository)
  }
}
