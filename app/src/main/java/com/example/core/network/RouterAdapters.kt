package com.example.core.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class RouterTelemetrySnapshot(
    val reachable: Boolean,
    val protocolUsed: RouterProtocol,
    val modelName: String = "",
    val firmwareVersion: String = "",
    val uptimeSeconds: Long? = null,
    val totalBytesReceived: Long? = null,
    val totalBytesSent: Long? = null,
    val authVerified: Boolean = false,
    val statusMessage: String = ""
)

data class RouterCommandResult(
    val executedOnRouter: Boolean,
    val supported: Boolean,
    val messageAr: String,
    val messageEn: String
)

interface RouterAdapter {
    val protocol: RouterProtocol
    suspend fun verifyConnection(
        gatewayIp: String,
        username: String,
        password: String
    ): RouterTelemetrySnapshot

    suspend fun setDeviceBlocked(
        gatewayIp: String,
        username: String,
        password: String,
        mac: String,
        blocked: Boolean
    ): RouterCommandResult

    suspend fun applyWifiSettings(
        gatewayIp: String,
        username: String,
        password: String,
        ssid: String,
        wifiPassword: String,
        hidden: Boolean
    ): RouterCommandResult

    suspend fun applySpeedLimit(
        gatewayIp: String,
        username: String,
        password: String,
        mac: String,
        downloadMbps: Float,
        uploadMbps: Float
    ): RouterCommandResult
}

/**
 * Modular adapter for OpenWrt routers exposing the official `/ubus` JSON-RPC interface.
 */
class OpenWrtUbusAdapter : RouterAdapter {
    override val protocol: RouterProtocol = RouterProtocol.OPENWRT_UBUS
    private val client = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(4, TimeUnit.SECONDS)
        .build()

    private fun login(gatewayIp: String, username: String, password: String): String? {
        val body = JSONObject().apply {
            put("jsonrpc", "2.0")
            put("id", 1)
            put("method", "call")
            put(
                "params",
                JSONArray()
                    .put("00000000000000000000000000000000")
                    .put("session")
                    .put("login")
                    .put(JSONObject().put("username", username).put("password", password))
            )
        }
        val req = Request.Builder()
            .url("http://$gatewayIp/ubus")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()
        return runCatching {
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return null
                val json = JSONObject(res.body?.string().orEmpty())
                val resultArr = json.optJSONArray("result") ?: return null
                if (resultArr.optInt(0, -1) != 0) return null
                resultArr.optJSONObject(1)?.optString("ubus_rpc_session")
            }
        }.getOrNull()
    }

    override suspend fun verifyConnection(
        gatewayIp: String,
        username: String,
        password: String
    ): RouterTelemetrySnapshot = withContext(Dispatchers.IO) {
        val sessionId = login(gatewayIp, username, password)
            ?: return@withContext RouterTelemetrySnapshot(
                reachable = false,
                protocolUsed = protocol,
                authVerified = false,
                statusMessage = "OpenWrt ubus login failed or unavailable"
            )

        val boardBody = JSONObject().apply {
            put("jsonrpc", "2.0")
            put("id", 2)
            put("method", "call")
            put("params", JSONArray().put(sessionId).put("system").put("board").put(JSONObject()))
        }
        val modelAndFw = runCatching {
            val req = Request.Builder()
                .url("http://$gatewayIp/ubus")
                .post(boardBody.toString().toRequestBody("application/json".toMediaType()))
                .build()
            client.newCall(req).execute().use { res ->
                val data = JSONObject(res.body?.string().orEmpty())
                    .optJSONArray("result")
                    ?.optJSONObject(1)
                val model = data?.optString("model").orEmpty()
                val release = data?.optJSONObject("release")?.optString("description").orEmpty()
                model to release
            }
        }.getOrDefault("" to "")

        RouterTelemetrySnapshot(
            reachable = true,
            protocolUsed = protocol,
            modelName = modelAndFw.first,
            firmwareVersion = modelAndFw.second,
            authVerified = true,
            statusMessage = "Authenticated via OpenWrt ubus"
        )
    }

    override suspend fun setDeviceBlocked(
        gatewayIp: String,
        username: String,
        password: String,
        mac: String,
        blocked: Boolean
    ): RouterCommandResult = withContext(Dispatchers.IO) {
        val session = login(gatewayIp, username, password)
            ?: return@withContext RouterCommandResult(
                executedOnRouter = false,
                supported = true,
                messageAr = "تعذر تسجيل الدخول إلى OpenWrt ubus لتنفيذ الحظر.",
                messageEn = "Failed to authenticate with OpenWrt ubus."
            )
        // Validate MAC strictly before sending UCI rule
        val cleanMac = mac.trim().uppercase()
        if (!Regex("^([0-9A-F]{2}:){5}[0-9A-F]{2}$").matches(cleanMac)) {
            return@withContext RouterCommandResult(
                executedOnRouter = false,
                supported = true,
                messageAr = "عنوان MAC غير صالح.",
                messageEn = "Invalid MAC address format."
            )
        }
        val ruleName = "salahovich_block_${cleanMac.replace(":", "")}"
        val uciCall = JSONObject().apply {
            put("jsonrpc", "2.0")
            put("id", 3)
            put("method", "call")
            put(
                "params",
                JSONArray()
                    .put(session)
                    .put("uci")
                    .put(if (blocked) "set" else "delete")
                    .put(
                        JSONObject()
                            .put("config", "firewall")
                            .put("section", ruleName)
                            .apply {
                                if (blocked) {
                                    put("values", JSONObject().put("name", ruleName).put("src", "lan").put("src_mac", cleanMac).put("target", "REJECT"))
                                }
                            }
                    )
            )
        }
        val ok = runCatching {
            val req = Request.Builder()
                .url("http://$gatewayIp/ubus")
                .post(uciCall.toString().toRequestBody("application/json".toMediaType()))
                .build()
            client.newCall(req).execute().use { it.isSuccessful }
        }.getOrDefault(false)

        if (ok) {
            RouterCommandResult(
                executedOnRouter = true,
                supported = true,
                messageAr = if (blocked) "تم إرسال قاعدة حظر الجهاز إلى الراوتر." else "تم إرسال إلغاء الحظر إلى الراوتر.",
                messageEn = if (blocked) "Firewall block rule sent to OpenWrt." else "Firewall block rule removed."
            )
        } else {
            RouterCommandResult(
                executedOnRouter = false,
                supported = true,
                messageAr = "لم يقبل الراوتر أمر الجدار الناري.",
                messageEn = "Router rejected firewall rule command."
            )
        }
    }

    override suspend fun applyWifiSettings(
        gatewayIp: String,
        username: String,
        password: String,
        ssid: String,
        wifiPassword: String,
        hidden: Boolean
    ): RouterCommandResult = RouterCommandResult(
        executedOnRouter = false,
        supported = true,
        messageAr = "يتطلب تطبيق Wi-Fi عبر OpenWrt مطابقة اسم واجهة radio (مثلاً default_radio0) وإعادة التحميل uci commit.",
        messageEn = "Applying Wi-Fi on OpenWrt requires matching your wireless section name before uci commit."
    )

    override suspend fun applySpeedLimit(
        gatewayIp: String,
        username: String,
        password: String,
        mac: String,
        downloadMbps: Float,
        uploadMbps: Float
    ): RouterCommandResult = RouterCommandResult(
        executedOnRouter = false,
        supported = false,
        messageAr = "تحديد السرعة الفردي يتطلب حزمة SQM/tc مثبتة على OpenWrt.",
        messageEn = "Per-device speed shaping requires SQM/tc package configured on OpenWrt."
    )
}

/**
 * Modular TR-064 SOAP adapter for compatible routers exposing port 49000.
 */
class Tr064RouterAdapter : RouterAdapter {
    override val protocol: RouterProtocol = RouterProtocol.TR064
    private val client = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(4, TimeUnit.SECONDS)
        .build()

    override suspend fun verifyConnection(
        gatewayIp: String,
        username: String,
        password: String
    ): RouterTelemetrySnapshot = withContext(Dispatchers.IO) {
        val soap = """
            <?xml version="1.0" encoding="utf-8"?>
            <s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/" s:encodingStyle="http://schemas.xmlsoap.org/soap/encoding/">
              <s:Body><u:GetInfo xmlns:u="urn:dslforum-org:service:DeviceInfo:1"/></s:Body>
            </s:Envelope>
        """.trimIndent()
        val req = Request.Builder()
            .url("http://$gatewayIp:49000/upnp/control/deviceinfo")
            .header("SOAPAction", "\"urn:dslforum-org:service:DeviceInfo:1#GetInfo\"")
            .header("Authorization", Credentials.basic(username, password))
            .post(soap.toRequestBody("text/xml; charset=utf-8".toMediaType()))
            .build()
        runCatching {
            client.newCall(req).execute().use { res ->
                val xml = res.body?.string().orEmpty()
                val model = extractXmlTag(xml, "NewModelName")
                val fw = extractXmlTag(xml, "NewSoftwareVersion")
                val up = extractXmlTag(xml, "NewUpTime").toLongOrNull()
                RouterTelemetrySnapshot(
                    reachable = res.code != 0,
                    protocolUsed = protocol,
                    modelName = model,
                    firmwareVersion = fw,
                    uptimeSeconds = up,
                    authVerified = res.isSuccessful,
                    statusMessage = if (res.isSuccessful) "Verified via TR-064" else "TR-064 HTTP ${res.code}"
                )
            }
        }.getOrElse {
            RouterTelemetrySnapshot(
                reachable = false,
                protocolUsed = protocol,
                authVerified = false,
                statusMessage = it.localizedMessage ?: "TR-064 port 49000 unreachable"
            )
        }
    }

    override suspend fun setDeviceBlocked(
        gatewayIp: String,
        username: String,
        password: String,
        mac: String,
        blocked: Boolean
    ): RouterCommandResult = RouterCommandResult(
        executedOnRouter = false,
        supported = false,
        messageAr = "بروتوكول TR-064 القياسي لا يدعم حظر أجهزة MAC بدون ملحق خاص من الشركة المصنعة.",
        messageEn = "Standard TR-064 does not expose MAC blocking without vendor-specific extensions."
    )

    override suspend fun applyWifiSettings(
        gatewayIp: String,
        username: String,
        password: String,
        ssid: String,
        wifiPassword: String,
        hidden: Boolean
    ): RouterCommandResult = RouterCommandResult(
        executedOnRouter = false,
        supported = false,
        messageAr = "تم حفظ الإعدادات للمراجعة؛ يتطلب التعديل الفعلي تفعيل TR-064 WLANConfiguration الموثّق.",
        messageEn = "Requires authenticated TR-064 WLANConfiguration write support enabled on the router."
    )

    override suspend fun applySpeedLimit(
        gatewayIp: String,
        username: String,
        password: String,
        mac: String,
        downloadMbps: Float,
        uploadMbps: Float
    ): RouterCommandResult = RouterCommandResult(
        executedOnRouter = false,
        supported = false,
        messageAr = "الراوتر الحالي لا يوفر واجهة QoS قياسية عبر TR-064.",
        messageEn = "This router does not expose per-device QoS via standard TR-064."
    )

    private fun extractXmlTag(xml: String, tag: String): String {
        return Regex("<$tag>(.*?)</$tag>", RegexOption.DOT_MATCHES_ALL)
            .find(xml)?.groupValues?.getOrNull(1)?.trim().orEmpty()
    }
}

/**
 * Safe probing adapter for consumer/ISP routers (WE, Vodafone, Orange, Etisalat, Huawei, ZTE,
 * TP-Link, D-Link, Tenda, Xiaomi, ASUS, Nokia). Probes reachability and auth without faking writes.
 */
class HttpAdminProbeAdapter : RouterAdapter {
    override val protocol: RouterProtocol = RouterProtocol.HTTP_ADMIN_PROBE
    private val client = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(4, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    override suspend fun verifyConnection(
        gatewayIp: String,
        username: String,
        password: String
    ): RouterTelemetrySnapshot = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url("http://$gatewayIp/")
            .apply {
                if (username.isNotBlank()) {
                    header("Authorization", Credentials.basic(username, password))
                }
            }
            .build()
        runCatching {
            client.newCall(req).execute().use { res ->
                val server = res.header("Server").orEmpty()
                val title = Regex("<title>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                    .find(res.body?.string()?.take(4096).orEmpty())
                    ?.groupValues?.getOrNull(1)?.trim().orEmpty()
                val verified = res.code in 200..299
                RouterTelemetrySnapshot(
                    reachable = true,
                    protocolUsed = protocol,
                    modelName = title.ifBlank { server },
                    authVerified = verified,
                    statusMessage = "HTTP ${res.code} ${server}".trim()
                )
            }
        }.getOrElse {
            RouterTelemetrySnapshot(
                reachable = false,
                protocolUsed = protocol,
                authVerified = false,
                statusMessage = it.localizedMessage ?: "Gateway unreachable"
            )
        }
    }

    override suspend fun setDeviceBlocked(
        gatewayIp: String,
        username: String,
        password: String,
        mac: String,
        blocked: Boolean
    ): RouterCommandResult = RouterCommandResult(
        executedOnRouter = false,
        supported = false,
        messageAr = "هذا الموديل لا يوفر واجهة برمجية موثقة لحظر الأجهزة تلقائياً. تم تسجيل الحالة محلياً فقط، ويمكنك فتح صفحة الراوتر الرسمية لتطبيقها.",
        messageEn = "This router model does not expose a documented API for MAC blocking. Marked locally only; open the router web page to apply."
    )

    override suspend fun applyWifiSettings(
        gatewayIp: String,
        username: String,
        password: String,
        ssid: String,
        wifiPassword: String,
        hidden: Boolean
    ): RouterCommandResult = RouterCommandResult(
        executedOnRouter = false,
        supported = false,
        messageAr = "تعديل Wi-Fi تلقائياً غير مدعوم لهذا الإصدار من Firmware. افتح صفحة الإدارة الرسمية لإكمال التعديل بأمان.",
        messageEn = "Automated Wi-Fi edits are unsupported on this firmware API. Open the official admin page to apply safely."
    )

    override suspend fun applySpeedLimit(
        gatewayIp: String,
        username: String,
        password: String,
        mac: String,
        downloadMbps: Float,
        uploadMbps: Float
    ): RouterCommandResult = RouterCommandResult(
        executedOnRouter = false,
        supported = false,
        messageAr = "تحديد السرعة الفردي (QoS) غير متاح عبر واجهة هذا الراوتر. تم حفظ التخطيط محلياً فقط.",
        messageEn = "Per-device QoS shaping is unavailable via this router's API. Target saved locally only."
    )
}

object RouterAdapterRegistry {
    private val adapters: Map<RouterProtocol, RouterAdapter> = mapOf(
        RouterProtocol.OPENWRT_UBUS to OpenWrtUbusAdapter(),
        RouterProtocol.TR064 to Tr064RouterAdapter(),
        RouterProtocol.HTTP_ADMIN_PROBE to HttpAdminProbeAdapter()
    )

    fun getAdapter(protocol: RouterProtocol): RouterAdapter =
        adapters[protocol] ?: adapters.getValue(RouterProtocol.HTTP_ADMIN_PROBE)
}
