package com.example.core.network

enum class RouterProtocol(val displayName: String) {
    TR064("TR-064 SOAP"),
    OPENWRT_UBUS("OpenWrt ubus"),
    HTTP_ADMIN_PROBE("Local HTTP/HTTPS Admin"),
    UNKNOWN("Auto Detect")
}

data class RouterCapabilities(
    val supportsDeviceList: Boolean,
    val supportsBlockDevice: Boolean,
    val supportsPauseInternet: Boolean,
    val supportsSpeedLimit: Boolean,
    val supportsUsageLimit: Boolean,
    val supportsWifiSettings: Boolean,
    val supportsGuestNetwork: Boolean,
    val supportsParentalDns: Boolean,
    val supportsReboot: Boolean,
    val supportsTrafficCounters: Boolean,
    val protocolNoteAr: String,
    val protocolNoteEn: String
)

data class RouterVendorSpec(
    val id: String,
    val name: String,
    val regionNote: String,
    val defaultGateways: List<String>,
    val primaryProtocol: RouterProtocol,
    val testedModels: List<String>,
    val signatureKeywords: List<String>,
    val capabilities: RouterCapabilities
)

/**
 * Router Compatibility Engine recognizing 12 major router vendors / ISP brands.
 * Never fakes unsupported features: explicitly reports protocol capabilities per vendor/model.
 */
object RouterCompatibilityEngine {
    val supportedVendors: List<RouterVendorSpec> = listOf(
        RouterVendorSpec(
            id = "we",
            name = "WE / Telecom Egypt",
            regionNote = "Egypt ISP",
            defaultGateways = listOf("192.168.1.1"),
            primaryProtocol = RouterProtocol.HTTP_ADMIN_PROBE,
            testedModels = listOf("Huawei HG630 V2", "Huawei DG8045", "ZTE H168N", "ZTE H188A", "ZTE F670L"),
            signatureKeywords = listOf("we", "telecom egypt", "hg630", "dg8045", "h168n", "h188a", "f670", "tedata"),
            capabilities = RouterCapabilities(
                supportsDeviceList = true,
                supportsBlockDevice = false,
                supportsPauseInternet = false,
                supportsSpeedLimit = false,
                supportsUsageLimit = false,
                supportsWifiSettings = false,
                supportsGuestNetwork = false,
                supportsParentalDns = false,
                supportsReboot = false,
                supportsTrafficCounters = true,
                protocolNoteAr = "أجهزة WE تستخدم واجهة ويب محمية بمفاتيح CSRF وتُغلق TR-064 محلياً غالباً. يتم التحقق من الاتصال وعرض الحالة بصدق دون تنفيذ أوامر وهمية.",
                protocolNoteEn = "WE ISP firmware often locks TR-064 locally and enforces CSRF web tokens. Capabilities are probed honestly without mocking unsupported actions."
            )
        ),
        RouterVendorSpec(
            id = "vodafone",
            name = "Vodafone",
            regionNote = "Egypt / EU ISP",
            defaultGateways = listOf("192.168.1.1", "192.168.0.1"),
            primaryProtocol = RouterProtocol.HTTP_ADMIN_PROBE,
            testedModels = listOf("Vodafone HG531", "Vodafone DG8045", "EasyBox", "Vodafone Station"),
            signatureKeywords = listOf("vodafone", "easybox", "hg531", "vf-"),
            capabilities = RouterCapabilities(
                supportsDeviceList = true,
                supportsBlockDevice = false,
                supportsPauseInternet = false,
                supportsSpeedLimit = false,
                supportsUsageLimit = false,
                supportsWifiSettings = false,
                supportsGuestNetwork = false,
                supportsParentalDns = false,
                supportsReboot = false,
                supportsTrafficCounters = false,
                protocolNoteAr = "بعض موديلات Vodafone تدعم فقط واجهة الإدارة عبر المتصفح؛ تظهر الميزات المدعومة فقط بعد فحص Firmware الفعلي.",
                protocolNoteEn = "Many Vodafone ISP routers restrict programmatic APIs to the web UI; only verified firmware capabilities are marked supported."
            )
        ),
        RouterVendorSpec(
            id = "orange",
            name = "Orange",
            regionNote = "Egypt / MENA / EU ISP",
            defaultGateways = listOf("192.168.1.1", "192.168.0.1"),
            primaryProtocol = RouterProtocol.HTTP_ADMIN_PROBE,
            testedModels = listOf("Livebox", "Orange HG630", "ZTE H168N Orange"),
            signatureKeywords = listOf("orange", "livebox", "mobinil"),
            capabilities = RouterCapabilities(
                supportsDeviceList = true,
                supportsBlockDevice = false,
                supportsPauseInternet = false,
                supportsSpeedLimit = false,
                supportsUsageLimit = false,
                supportsWifiSettings = false,
                supportsGuestNetwork = false,
                supportsParentalDns = false,
                supportsReboot = false,
                supportsTrafficCounters = false,
                protocolNoteAr = "تعتمد أجهزة Orange على بروتوكولات إدارة خاصة بكل موديل. يتحقق المحرك من البوابة والمنافذ المتاحة محلياً.",
                protocolNoteEn = "Orange routers vary by model firmware. The engine probes available local ports and web headers first."
            )
        ),
        RouterVendorSpec(
            id = "etisalat",
            name = "Etisalat / e&",
            regionNote = "Egypt / UAE ISP",
            defaultGateways = listOf("192.168.1.1", "192.168.0.1"),
            primaryProtocol = RouterProtocol.HTTP_ADMIN_PROBE,
            testedModels = listOf("D-Link DSL-2750U", "Huawei HG633", "ZTE H188A e&"),
            signatureKeywords = listOf("etisalat", "e&", "hg633", "dsl-2750"),
            capabilities = RouterCapabilities(
                supportsDeviceList = true,
                supportsBlockDevice = false,
                supportsPauseInternet = false,
                supportsSpeedLimit = false,
                supportsUsageLimit = false,
                supportsWifiSettings = false,
                supportsGuestNetwork = false,
                supportsParentalDns = false,
                supportsReboot = false,
                supportsTrafficCounters = false,
                protocolNoteAr = "يدعم الفحص المحلي للراوتر وتنبيه المستخدم بوضوح لأي خاصية غير متاحة عبر واجهة برمجية مفتوحة.",
                protocolNoteEn = "Performs local gateway probing and clearly labels features unavailable via an open API."
            )
        ),
        RouterVendorSpec(
            id = "tplink",
            name = "TP-Link",
            regionNote = "Global",
            defaultGateways = listOf("192.168.0.1", "192.168.1.1"),
            primaryProtocol = RouterProtocol.TR064,
            testedModels = listOf("Archer AX55", "Archer C6", "Archer VR400", "TL-WR840N"),
            signatureKeywords = listOf("tp-link", "tplink", "archer", "wr840", "vr400", "vr600"),
            capabilities = RouterCapabilities(
                supportsDeviceList = true,
                supportsBlockDevice = false,
                supportsPauseInternet = false,
                supportsSpeedLimit = false,
                supportsUsageLimit = false,
                supportsWifiSettings = true,
                supportsGuestNetwork = false,
                supportsParentalDns = false,
                supportsReboot = true,
                supportsTrafficCounters = true,
                protocolNoteAr = "يدعم TR-064 عند تفعيله من إعدادات الراوتر، كما يعمل مع OpenWrt بالكامل على الموديلات المتوافقة.",
                protocolNoteEn = "Supports TR-064 when enabled in router settings, and full API control on OpenWrt-flashed units."
            )
        ),
        RouterVendorSpec(
            id = "huawei",
            name = "Huawei",
            regionNote = "Global / Fiber / 4G",
            defaultGateways = listOf("192.168.1.1", "192.168.3.1", "192.168.8.1"),
            primaryProtocol = RouterProtocol.HTTP_ADMIN_PROBE,
            testedModels = listOf("AX3 Pro", "EG8145V5", "B315", "HG8245H"),
            signatureKeywords = listOf("huawei", "hirouter", "ax3", "eg8145", "hg8245", "b315", "b535"),
            capabilities = RouterCapabilities(
                supportsDeviceList = true,
                supportsBlockDevice = false,
                supportsPauseInternet = false,
                supportsSpeedLimit = false,
                supportsUsageLimit = false,
                supportsWifiSettings = false,
                supportsGuestNetwork = false,
                supportsParentalDns = false,
                supportsReboot = false,
                supportsTrafficCounters = true,
                protocolNoteAr = "أجهزة Huawei HiLink/ONT تتطلب مصادقة جلسة مشفرة وCSRF. يتم قراءة المعلومات المتاحة وفحص التوافق أولاً.",
                protocolNoteEn = "Huawei HiLink/ONT devices require encrypted session/CSRF auth. Available telemetry is probed without faking writes."
            )
        ),
        RouterVendorSpec(
            id = "zte",
            name = "ZTE",
            regionNote = "Global / ISP",
            defaultGateways = listOf("192.168.1.1"),
            primaryProtocol = RouterProtocol.HTTP_ADMIN_PROBE,
            testedModels = listOf("ZXHN H168N", "ZXHN H188A", "F670L", "F609"),
            signatureKeywords = listOf("zte", "zxhn", "f609", "f660", "h108n", "h298a"),
            capabilities = RouterCapabilities(
                supportsDeviceList = true,
                supportsBlockDevice = false,
                supportsPauseInternet = false,
                supportsSpeedLimit = false,
                supportsUsageLimit = false,
                supportsWifiSettings = false,
                supportsGuestNetwork = false,
                supportsParentalDns = false,
                supportsReboot = false,
                supportsTrafficCounters = true,
                protocolNoteAr = "موديلات ZTE ZXHN تدعم قراءة بيانات الشبكة عند فتح TR-064/UPnP، بينما تقيّد واجهة الويب التحكم التلقائي في بعض الإصدارات.",
                protocolNoteEn = "ZTE ZXHN models expose telemetry when TR-064/UPnP is enabled; newer web UI builds restrict headless control."
            )
        ),
        RouterVendorSpec(
            id = "dlink",
            name = "D-Link",
            regionNote = "Global",
            defaultGateways = listOf("192.168.0.1", "192.168.1.1"),
            primaryProtocol = RouterProtocol.TR064,
            testedModels = listOf("DIR-842", "DIR-825", "DSL-2750U", "DIR-615"),
            signatureKeywords = listOf("d-link", "dlink", "dir-", "dsl-"),
            capabilities = RouterCapabilities(
                supportsDeviceList = true,
                supportsBlockDevice = false,
                supportsPauseInternet = false,
                supportsSpeedLimit = false,
                supportsUsageLimit = false,
                supportsWifiSettings = true,
                supportsGuestNetwork = false,
                supportsParentalDns = false,
                supportsReboot = true,
                supportsTrafficCounters = true,
                protocolNoteAr = "يتعرف التطبيق على واجهات D-Link المحلية ويفحص دعم TR-064/HNAP.",
                protocolNoteEn = "Detects D-Link local web headers and probes TR-064/HNAP availability."
            )
        ),
        RouterVendorSpec(
            id = "tenda",
            name = "Tenda",
            regionNote = "Global",
            defaultGateways = listOf("192.168.0.1"),
            primaryProtocol = RouterProtocol.HTTP_ADMIN_PROBE,
            testedModels = listOf("AC10", "AC1200", "F3", "N301"),
            signatureKeywords = listOf("tenda", "ac10", "n301", "rx3"),
            capabilities = RouterCapabilities(
                supportsDeviceList = true,
                supportsBlockDevice = false,
                supportsPauseInternet = false,
                supportsSpeedLimit = false,
                supportsUsageLimit = false,
                supportsWifiSettings = false,
                supportsGuestNetwork = false,
                supportsParentalDns = false,
                supportsReboot = false,
                supportsTrafficCounters = false,
                protocolNoteAr = "يتم اكتشاف Tenda عبر عنوان البوابة وترويسات HTTP المحلية.",
                protocolNoteEn = "Detected via gateway IP and local HTTP response signatures."
            )
        ),
        RouterVendorSpec(
            id = "xiaomi",
            name = "Xiaomi",
            regionNote = "Global / MiWiFi",
            defaultGateways = listOf("192.168.31.1"),
            primaryProtocol = RouterProtocol.HTTP_ADMIN_PROBE,
            testedModels = listOf("AX3000", "AX1800", "Mi Router 4A", "BE3600"),
            signatureKeywords = listOf("xiaomi", "miwifi", "mi router", "redmi router"),
            capabilities = RouterCapabilities(
                supportsDeviceList = true,
                supportsBlockDevice = false,
                supportsPauseInternet = false,
                supportsSpeedLimit = false,
                supportsUsageLimit = false,
                supportsWifiSettings = false,
                supportsGuestNetwork = false,
                supportsParentalDns = false,
                supportsReboot = false,
                supportsTrafficCounters = true,
                protocolNoteAr = "أجهزة Xiaomi تعمل عادة على 192.168.31.1. يدعم التطبيق الموديلات المثبت عليها OpenWrt بشكل كامل.",
                protocolNoteEn = "Xiaomi routers typically use 192.168.31.1. Full control is supported on OpenWrt-enabled units."
            )
        ),
        RouterVendorSpec(
            id = "asus",
            name = "ASUS",
            regionNote = "Global / AsusWRT",
            defaultGateways = listOf("192.168.50.1", "192.168.1.1"),
            primaryProtocol = RouterProtocol.HTTP_ADMIN_PROBE,
            testedModels = listOf("RT-AX55", "RT-AX82U", "RT-AC68U", "TUF-AX3000"),
            signatureKeywords = listOf("asus", "asuswrt", "rt-ax", "rt-ac", "tuf-ax"),
            capabilities = RouterCapabilities(
                supportsDeviceList = true,
                supportsBlockDevice = false,
                supportsPauseInternet = false,
                supportsSpeedLimit = false,
                supportsUsageLimit = false,
                supportsWifiSettings = true,
                supportsGuestNetwork = false,
                supportsParentalDns = false,
                supportsReboot = true,
                supportsTrafficCounters = true,
                protocolNoteAr = "أجهزة ASUS تدعم فحص AsusWRT/TR-064 المحلي وإدارة الشبكة عند السماح عبر HTTPS.",
                protocolNoteEn = "ASUS routers support local header probing and AsusWRT/TR-064 checks when enabled."
            )
        ),
        RouterVendorSpec(
            id = "nokia",
            name = "Nokia",
            regionNote = "Fiber ONT / Beacon",
            defaultGateways = listOf("192.168.1.1", "192.168.18.1"),
            primaryProtocol = RouterProtocol.HTTP_ADMIN_PROBE,
            testedModels = listOf("Nokia G-140W-C", "Nokia G-2425G-A", "Beacon 1", "Beacon 2"),
            signatureKeywords = listOf("nokia", "alcatel", "g-140w", "g-2425", "beacon"),
            capabilities = RouterCapabilities(
                supportsDeviceList = true,
                supportsBlockDevice = false,
                supportsPauseInternet = false,
                supportsSpeedLimit = false,
                supportsUsageLimit = false,
                supportsWifiSettings = false,
                supportsGuestNetwork = false,
                supportsParentalDns = false,
                supportsReboot = false,
                supportsTrafficCounters = false,
                protocolNoteAr = "أجهزة Nokia Fiber ONT تتطلب صلاحيات مشغل الشبكة لتفعيل TR-069. يتحقق التطبيق من الميزات المحلية المتاحة فقط.",
                protocolNoteEn = "Nokia ONT devices restrict TR-069 to ISP credentials. Only available local diagnostics are reported."
            )
        )
    )

    val openWrtCapabilities = RouterCapabilities(
        supportsDeviceList = true,
        supportsBlockDevice = true,
        supportsPauseInternet = true,
        supportsSpeedLimit = false,
        supportsUsageLimit = false,
        supportsWifiSettings = true,
        supportsGuestNetwork = true,
        supportsParentalDns = true,
        supportsReboot = true,
        supportsTrafficCounters = true,
        protocolNoteAr = "متصل عبر OpenWrt ubus JSON-RPC الرسمي! يدعم قراءة الأجهزة، الحظر، إعدادات Wi-Fi، وإعادة التشغيل فعلياً.",
        protocolNoteEn = "Connected via official OpenWrt ubus JSON-RPC API with live host discovery, firewall block, Wi-Fi info, and reboot support."
    )

    fun findById(vendorId: String): RouterVendorSpec =
        supportedVendors.firstOrNull { it.id.equals(vendorId, ignoreCase = true) }
            ?: supportedVendors.first()

    fun detectFromBanner(bannerText: String, gatewayIp: String): RouterVendorSpec {
        val lower = bannerText.lowercase()
        val byKeyword = supportedVendors.firstOrNull { spec ->
            spec.signatureKeywords.any { kw -> lower.contains(kw) }
        }
        if (byKeyword != null) return byKeyword

        return when (gatewayIp) {
            "192.168.31.1" -> findById("xiaomi")
            "192.168.50.1" -> findById("asus")
            "192.168.18.1" -> findById("nokia")
            "192.168.3.1", "192.168.8.1" -> findById("huawei")
            "192.168.0.1" -> findById("tplink")
            else -> findById("we")
        }
    }

    fun getCapabilities(vendorId: String, protocol: RouterProtocol): RouterCapabilities {
        return when (protocol) {
            RouterProtocol.OPENWRT_UBUS -> openWrtCapabilities
            else -> findById(vendorId).capabilities
        }
    }
}
