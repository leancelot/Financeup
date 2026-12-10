package com.example.di

import android.content.Context
import com.example.BuildConfig
import com.example.core.ai.TransactionAiExtractor
import com.example.core.database.FinanceDatabase
import com.example.core.datastore.PreferencesRepository
import com.example.core.drive.DriveApiService
import com.example.core.drive.DriveAuthManager
import com.example.core.drive.DriveBackupRepository
import com.example.core.repository.FinanceRepository
import com.example.core.repository.RoomFinanceRepository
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
}
