package com.codebyarnob.tvora.core.database.di

import android.content.Context
import androidx.room.Room
import com.codebyarnob.tvora.core.database.DiagnosticLogDao
import com.codebyarnob.tvora.core.database.OperationHistoryDao
import com.codebyarnob.tvora.core.database.RestorePointDao
import com.codebyarnob.tvora.core.database.SavedDeviceDao
import com.codebyarnob.tvora.core.database.TvoraDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideTvoraDatabase(
        @ApplicationContext context: Context
    ): TvoraDatabase = Room.databaseBuilder(
        context,
        TvoraDatabase::class.java,
        "tvora_local.db"
    ).build()

    @Provides
    fun provideSavedDeviceDao(db: TvoraDatabase): SavedDeviceDao = db.savedDeviceDao()

    @Provides
    fun provideRestorePointDao(db: TvoraDatabase): RestorePointDao = db.restorePointDao()

    @Provides
    fun provideOperationHistoryDao(db: TvoraDatabase): OperationHistoryDao = db.operationHistoryDao()

    @Provides
    fun provideDiagnosticLogDao(db: TvoraDatabase): DiagnosticLogDao = db.diagnosticLogDao()
}
