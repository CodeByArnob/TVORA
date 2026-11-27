package com.codebyarnob.tvora.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TvoraDatabaseTest {

    private lateinit var db: TvoraDatabase

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, TvoraDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun closeDb() {
        db.close()
    }

    @Test
    fun restorePointCascadeDeletesItemsAndSavedDevicesUpdateCleanly() = runTest {
        val savedDao = db.savedDeviceDao()
        savedDao.upsert(
            SavedDeviceEntity(
                id = "tv1",
                alias = "Living Room",
                manufacturer = "Sony",
                model = "BRAVIA",
                deviceName = "Living Room",
                androidVersion = "12",
                sdkInt = 31,
                osFlavor = "GOOGLE_TV",
                host = "192.168.1.25",
                adbPort = 5555,
                pairingPort = null,
                lastConnectionMethod = "LEGACY_TCP",
                compatibilityStatus = "PARTIALLY_SUPPORTED",
                lastConnectedAtMillis = 1000L,
                createdAtMillis = 1000L,
                notes = "",
                capabilitiesJson = "[]"
            )
        )
        savedDao.updateAliasAndNotes("tv1", "Den TV", "Verified")
        assertThat(savedDao.getById("tv1")?.alias).isEqualTo("Den TV")

        val rpDao = db.restorePointDao()
        rpDao.insertFullRestorePoint(
            point = RestorePointEntity("rp1", "tv1", "Den TV", "Sony BRAVIA", "12", 2000L, "Test", null),
            items = listOf(
                RestorePointItemEntity(
                    restorePointId = "rp1",
                    packageName = "com.sony.dtv.promotions",
                    appLabel = "Sony Promotions",
                    wasEnabled = true,
                    wasInstalledForUser0 = true,
                    operationApplied = "DISABLE_FOR_USER"
                )
            )
        )
        assertThat(rpDao.getItemsForPoint("rp1")).hasSize(1)

        rpDao.deleteById("rp1")
        assertThat(rpDao.getItemsForPoint("rp1")).isEmpty()
        assertThat(rpDao.observeAllPoints().first()).isEmpty()
    }
}
