package com.example

import com.example.core.network.RouterCompatibilityEngine
import com.example.core.network.RouterProtocol
import com.example.core.security.KeystoreCrypto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RouterEngineUnitTest {
    @Test
    fun compatibilityEngine_catalogsAllTwelveBrands() {
        val ids = RouterCompatibilityEngine.supportedVendors.map { it.id }.toSet()
        val expected = setOf(
            "we", "vodafone", "orange", "etisalat", "tplink", "huawei",
            "zte", "dlink", "tenda", "xiaomi", "asus", "nokia"
        )
        assertEquals(expected, ids)
    }

    @Test
    fun detectFromBanner_identifiesCommonVendorsAndGateways() {
        assertEquals("we", RouterCompatibilityEngine.detectFromBanner("WE HG630 V2", "192.168.1.1").id)
        assertEquals("vodafone", RouterCompatibilityEngine.detectFromBanner("Vodafone Station", "192.168.0.1").id)
        assertEquals("orange", RouterCompatibilityEngine.detectFromBanner("Orange Livebox", "192.168.1.1").id)
        assertEquals("etisalat", RouterCompatibilityEngine.detectFromBanner("Etisalat HG633", "192.168.1.1").id)
        assertEquals("tplink", RouterCompatibilityEngine.detectFromBanner("TP-Link Archer AX55", "192.168.0.1").id)
        assertEquals("xiaomi", RouterCompatibilityEngine.detectFromBanner("", "192.168.31.1").id)
        assertEquals("asus", RouterCompatibilityEngine.detectFromBanner("", "192.168.50.1").id)
        assertEquals("nokia", RouterCompatibilityEngine.detectFromBanner("Nokia G-140W-C", "192.168.1.1").id)
    }

    @Test
    fun openWrtProtocol_enablesFullCapabilities() {
        val openWrt = RouterCompatibilityEngine.getCapabilities("xiaomi", RouterProtocol.OPENWRT_UBUS)
        assertTrue(openWrt.supportsBlockDevice)
        assertTrue(openWrt.supportsWifiSettings)
        assertTrue(openWrt.supportsParentalDns)

        val weHttp = RouterCompatibilityEngine.getCapabilities("we", RouterProtocol.HTTP_ADMIN_PROBE)
        assertFalse(weHttp.supportsBlockDevice)
        assertFalse(weHttp.supportsSpeedLimit)
    }

    @Test
    fun pinAndMacHashing_areDeterministicAndNormalized() {
        assertEquals(KeystoreCrypto.hashPin("1234"), KeystoreCrypto.hashPin("1234"))
        assertNotEquals(KeystoreCrypto.hashPin("1234"), KeystoreCrypto.hashPin("4321"))
        assertEquals(
            KeystoreCrypto.hashMac("AA:BB:CC:DD:EE:FF"),
            KeystoreCrypto.hashMac("  aa:bb:cc:dd:ee:ff ")
        )
    }
}
