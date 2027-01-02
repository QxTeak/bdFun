package com.aritxonly.bdfun.infra.bili

import org.junit.Assert.*
import org.junit.Test
import org.json.JSONObject

class PhoneClientIdentityTest {
    private val signer = AppRequestSigner({ it }, { 1700000000000L })

    @Test fun phoneMetadataAndMigrationPreserveDeviceIdentifiers() {
        assertEquals(9170300, PhoneClientIdentity.build)
        assertTrue(PhoneClientIdentity.userAgent.contains("BiliDroid/9.17.0"))
        assertTrue(PhoneClientIdentity.userAgent.contains("mobi_app/android"))
        assertFalse(PhoneClientIdentity.userAgent.contains("android_hd"))
        assertTrue(legacyAccountCookieNames.containsAll(listOf("SESSDATA", "bili_jct", "DedeUserID", "access_key")))
        assertFalse(legacyAccountCookieNames.any { it in setOf("buvid3", "buvid4", "b_nut") })
    }

    @Test fun loginTokenMustComeFromCurrentResponse() {
        assertEquals("", loginAccessToken(JSONObject()))
        assertEquals("", loginAccessToken(JSONObject().put("access_token", " ")).trim())
        assertEquals("nested", loginAccessToken(JSONObject().put("token_info", JSONObject().put("access_token", "nested"))))
        assertEquals("direct", loginAccessToken(JSONObject().put("access_token", "direct")))
    }

    @Test fun qrGenerationUsesPhoneIdentityAndAccountSigningKey() {
        val params = PhoneClientIdentity.qrParams(signer)
        assertEquals("android", params["mobi_app"])
        assertEquals("android", params["platform"])
        assertEquals("0", params["local_id"])
        assertEquals(BILI_ACCOUNT_KEY, params["appkey"])
        assertNotEquals(BILI_TV_APP_KEY, params["appkey"])
        assertFalse(params.containsKey("access_key"))
        assertFalse(params.containsKey("auth_code"))
        assertTrue(PhoneClientIdentity.userAgent.contains("mobi_app/${params["mobi_app"]}"))
        verifySignature(params)
    }

    @Test fun pollingKeepsQrKeyAndSameSigningIdentityWithoutAccountCredentials() {
        val params = PhoneClientIdentity.qrParams(signer, "test-code")
        assertEquals("test-code", params["auth_code"])
        assertEquals(BILI_ACCOUNT_KEY, params["appkey"])
        assertEquals(setOf("auth_code", "local_id", "appkey", "ts", "sign"), params.keys)
        verifySignature(params)
    }

    private fun verifySignature(params: Map<String, String>) {
        val query = params.filterKeys { it != "sign" }.toSortedMap().entries.joinToString("&") { "${it.key}=${it.value}" }
        assertEquals(WbiSigner.md5(query + BILI_ACCOUNT_SEC), params["sign"])
    }
}
