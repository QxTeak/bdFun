package com.aritxonly.bdfun.infra.bili

/** 扫码签发与 IM gRPC 使用同一手机端身份。 */
internal object PhoneClientIdentity {
    const val mobiApp = "android"
    const val build = 9170300
    const val version = "9.17.0"
    const val userAgent = "Mozilla/5.0 BiliDroid/$version (bbcallen@gmail.com) os/android model/android mobi_app/android build/$build channel/master innerVer/$build osVer/15 network/2"

    fun qrParams(signer: AppRequestSigner, authCode: String? = null): Map<String, String> {
        val params = mutableMapOf("local_id" to "0")
        if (authCode == null) {
            params["platform"] = "android"
            params["mobi_app"] = mobiApp
        } else {
            params["auth_code"] = authCode
        }
        signer.sign(params, BILI_ACCOUNT_KEY, BILI_ACCOUNT_SEC, null)
        return params
    }
}
