package com.codebyarnob.tvora.core.discovery

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class DiscoveryDeduplicationTest {

    @Test
    fun `merging multiple mDNS service types on same host prevents duplicate TV entries`() {
        val first = AndroidTvDiscoveryRepository.mergeDiscoveredDevice(
            existing = null,
            host = "192.168.1.50",
            serviceName = "adb-12345",
            serviceType = AndroidTvDiscoveryRepository.SERVICE_ADB_TLS_PAIRING,
            port = 37625,
            nowMillis = 1000L
        )
        assertThat(first.requiresPairing).isTrue()
        assertThat(first.pairingPort).isEqualTo(37625)

        val second = AndroidTvDiscoveryRepository.mergeDiscoveredDevice(
            existing = first,
            host = "192.168.1.50",
            serviceName = "Living Room Google TV",
            serviceType = AndroidTvDiscoveryRepository.SERVICE_GOOGLE_CAST,
            port = 8009,
            nowMillis = 2000L
        )
        assertThat(second.displayName).isEqualTo("Living Room Google TV")
        assertThat(second.id).isEqualTo("192.168.1.50")

        val third = AndroidTvDiscoveryRepository.mergeDiscoveredDevice(
            existing = second,
            host = "192.168.1.50",
            serviceName = "adb-12345",
            serviceType = AndroidTvDiscoveryRepository.SERVICE_ADB_TLS_CONNECT,
            port = 41593,
            nowMillis = 3000L
        )
        assertThat(third.displayName).isEqualTo("Living Room Google TV")
        assertThat(third.adbPort).isEqualTo(41593)
        assertThat(third.pairingPort).isEqualTo(37625)
        assertThat(third.requiresPairing).isFalse()
    }
}
