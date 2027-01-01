package com.aritxonly.bdfun.core.domain

/** Media3 1.6.1 的 HEVC 配置解析错误；交给播放页换同档 AVC，而不是降档。 */
const val MALFORMED_HEVC_CONFIG_FAILURE = "ERROR_CODE_MALFORMED_HEVC_CONFIG"

/**
 * 部分 B 站 HEVC 流的 hvcC 带有三维参考 SEI，Media3 1.6.1 的 HevcConfig 会在
 * layerInfos 为空时取 [0]，抛出 IndexOutOfBoundsException。沿 cause 链检查，
 * 避免把普通的越界异常误判为编码配置问题。
 */
fun Throwable.isMalformedHevcConfigFailure(): Boolean {
    var current: Throwable? = this
    var depth = 0
    while (current != null && depth++ < 16) {
        if (current is IndexOutOfBoundsException && current.stackTrace.any {
                it.className == "androidx.media3.extractor.HevcConfig" &&
                    (it.methodName == "parseImpl" || it.methodName == "parseLayered")
            }
        ) return true
        current = current.cause
    }
    return false
}
