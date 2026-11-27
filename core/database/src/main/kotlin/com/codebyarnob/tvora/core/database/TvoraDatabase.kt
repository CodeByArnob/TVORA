package com.codebyarnob.tvora.core.database

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction

@Entity(tableName = "saved_devices")
data class SavedDeviceEntity(
    @PrimaryKey val id: String,
    val alias: String,
    val manufacturer: String,
    val model: String,
    val deviceName: String,
    val androidVersion: String,
    val sdkInt: Int,
    val osFlavor: String,
    val host: String,
    val adbPort: Int,
    val pairingPort: Int?,
    val lastConnectionMethod: String,
    val compatibilityStatus: String,
    val lastConnectedAtMillis: Long,
    val createdAtMillis: Long,
    val notes: String,
    val capabilitiesJson: String
)

@Entity(tableName = "restore_points")
data class RestorePointEntity(
    @PrimaryKey val id: String,
    val deviceId: String,
    val deviceName: String,
    val deviceModel: String,
    val androidVersion: String,
    val createdAtMillis: Long,
    val summary: String,
    val previousDefaultLauncher: String?
)

@Entity(
    tableName = "restore_point_items",
    foreignKeys = [
        ForeignKey(
            entity = RestorePointEntity::class,
            parentColumns = ["id"],
            childColumns = ["restorePointId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("restorePointId")]
)
data class RestorePointItemEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    val restorePointId: String,
    val packageName: String,
    val appLabel: String,
    val wasEnabled: Boolean,
    val wasInstalledForUser0: Boolean,
    val operationApplied: String
)

@Entity(
    tableName = "operation_history",
    indices = [Index("deviceId"), Index("sessionId"), Index("timestampMillis")]
)
data class OperationHistoryEntity(
    @PrimaryKey val id: String,
    val sessionId: String,
    val deviceId: String,
    val timestampMillis: Long,
    val packageName: String,
    val appLabel: String,
    val operationType: String,
    val commandExecuted: String,
    val previousState: String,
    val newState: String,
    val succeeded: Boolean,
    val verified: Boolean,
    val errorCode: String?,
    val errorMessage: String?
)

@Entity(
    tableName = "diagnostic_logs",
    indices = [Index("timestampMillis")]
)
data class DiagnosticLogEntity(
    @PrimaryKey val id: String,
    val timestampMillis: Long,
    val level: String,
    val category: String,
    val deviceId: String?,
    val message: String,
    val errorCode: String?
)

@Dao
interface SavedDeviceDao {
    @Query("SELECT * FROM saved_devices ORDER BY lastConnectedAtMillis DESC")
    fun observeAll(): kotlinx.coroutines.flow.Flow<List<SavedDeviceEntity>>

    @Query("SELECT * FROM saved_devices WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): SavedDeviceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(device: SavedDeviceEntity)

    @Query("UPDATE saved_devices SET alias = :alias, notes = :notes WHERE id = :id")
    suspend fun updateAliasAndNotes(id: String, alias: String, notes: String)

    @Query("DELETE FROM saved_devices WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM saved_devices")
    suspend fun deleteAll()
}

@Dao
interface RestorePointDao {
    @Query("SELECT * FROM restore_points ORDER BY createdAtMillis DESC")
    fun observeAllPoints(): kotlinx.coroutines.flow.Flow<List<RestorePointEntity>>

    @Query("SELECT * FROM restore_points WHERE deviceId = :deviceId ORDER BY createdAtMillis DESC")
    fun observeByDevice(deviceId: String): kotlinx.coroutines.flow.Flow<List<RestorePointEntity>>

    @Query("SELECT * FROM restore_point_items WHERE restorePointId = :restorePointId")
    suspend fun getItemsForPoint(restorePointId: String): List<RestorePointItemEntity>

    @Query("SELECT * FROM restore_points WHERE id = :id LIMIT 1")
    suspend fun getPointById(id: String): RestorePointEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPoint(point: RestorePointEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<RestorePointItemEntity>)

    @Transaction
    suspend fun insertFullRestorePoint(
        point: RestorePointEntity,
        items: List<RestorePointItemEntity>
    ) {
        insertPoint(point)
        insertItems(items)
    }

    @Query("DELETE FROM restore_points WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM restore_points")
    suspend fun deleteAll()
}

@Dao
interface OperationHistoryDao {
    @Query("SELECT * FROM operation_history ORDER BY timestampMillis DESC LIMIT :limit")
    fun observeRecent(limit: Int = 100): kotlinx.coroutines.flow.Flow<List<OperationHistoryEntity>>

    @Query("SELECT * FROM operation_history WHERE deviceId = :deviceId ORDER BY timestampMillis DESC")
    fun observeForDevice(deviceId: String): kotlinx.coroutines.flow.Flow<List<OperationHistoryEntity>>

    @Query("SELECT * FROM operation_history WHERE succeeded = 0 ORDER BY timestampMillis DESC LIMIT :limit")
    suspend fun getRecentFailures(limit: Int = 30): List<OperationHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<OperationHistoryEntity>)

    @Query("DELETE FROM operation_history")
    suspend fun deleteAll()
}

@Dao
interface DiagnosticLogDao {
    @Query("SELECT * FROM diagnostic_logs ORDER BY timestampMillis DESC LIMIT :limit")
    fun observeRecent(limit: Int = 200): kotlinx.coroutines.flow.Flow<List<DiagnosticLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: DiagnosticLogEntity)

    @Query("DELETE FROM diagnostic_logs WHERE timestampMillis < :cutoffMillis")
    suspend fun deleteOlderThan(cutoffMillis: Long)

    @Query("DELETE FROM diagnostic_logs")
    suspend fun deleteAll()
}

@Database(
    entities = [
        SavedDeviceEntity::class,
        RestorePointEntity::class,
        RestorePointItemEntity::class,
        OperationHistoryEntity::class,
        DiagnosticLogEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class TvoraDatabase : RoomDatabase() {
    abstract fun savedDeviceDao(): SavedDeviceDao
    abstract fun restorePointDao(): RestorePointDao
    abstract fun operationHistoryDao(): OperationHistoryDao
    abstract fun diagnosticLogDao(): DiagnosticLogDao
}
