package com.aritxonly.bdfun.infra.bili

import com.android.purebilibili.danmaku.parser.DanmakuProto
import com.aritxonly.bdfun.infra.bili.mapper.mapDanmakuReplyOrNull
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class DanmakuSegmentApiTest {
    @Test fun http304IsTreatedAsAuthoritativeEmptyWithoutRetry() = runBlocking {
        var calls = 0
        val http = mockHttp { chain ->
            calls++
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(304)
                .message("Not Modified")
                .header("bili-status-code", "-304")
                .body(ByteArray(0).toResponseBody())
                .build()
        }
        val result = fetchDanmakuSegmentResponse(http, cid = 100L, index = 13, log = { _, _ -> }, retryDelayMs = { 0L })
        assertEquals(DanmakuSegmentResponse.Empty, result)
        assertEquals(1, calls)
    }

    @Test fun http412LogsRiskControlAndFailsWithoutRetry() = runBlocking {
        var calls = 0
        val logs = mutableListOf<String>()
        val http = mockHttp { chain ->
            calls++
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(412)
                .message("Precondition Failed")
                .body(ByteArray(0).toResponseBody())
                .build()
        }
        val result = fetchDanmakuSegmentResponse(
            http = http,
            cid = 100L,
            index = 9,
            log = { tag, msg -> logs += "$tag:$msg" },
            retryDelayMs = { 0L },
        )
        assertEquals(DanmakuSegmentResponse.Failed, result)
        assertEquals(1, calls)
        assertTrue(logs.any { it.contains("risk control") && it.contains("http=412") })
    }

    @Test fun transientIoAnd5xxRetryAndRecoverPayload() = runBlocking {
        val payload = byteArrayOf(0x10, 0x00)
        var calls = 0
        val http = mockHttp { chain ->
            calls++
            if (calls == 1) throw IOException("connection reset")
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body(payload.toResponseBody("application/octet-stream".toMediaType()))
                .build()
        }
        val recoveredAfterIo = fetchDanmakuSegmentResponse(http, 100L, 9, { _, _ -> }, retryDelayMs = { 0L })
        assertTrue(recoveredAfterIo is DanmakuSegmentResponse.Payload)
        assertArrayEquals(payload, (recoveredAfterIo as DanmakuSegmentResponse.Payload).bytes)
        assertEquals(2, calls)

        var serverCalls = 0
        val serverHttp = mockHttp { chain ->
            serverCalls++
            if (serverCalls == 1) {
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(503)
                    .message("Service Unavailable")
                    .body(ByteArray(0).toResponseBody())
                    .build()
            } else {
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(payload.toResponseBody("application/octet-stream".toMediaType()))
                    .build()
            }
        }
        val recoveredAfter503 = fetchDanmakuSegmentResponse(serverHttp, 100L, 9, { _, _ -> }, retryDelayMs = { 0L })
        assertTrue(recoveredAfter503 is DanmakuSegmentResponse.Payload)
        assertEquals(2, serverCalls)
    }

    @Test fun http200WithNonZeroBiliStatusOrEmptyHtmlFailsWhileEmptyOctetStreamIsEmpty() = runBlocking {
        val riskHttp = mockHttp { chain ->
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .header("bili-status-code", "-352")
                .body("""{"code":-352}""".toResponseBody("application/json".toMediaType()))
                .build()
        }
        assertEquals(
            DanmakuSegmentResponse.Failed,
            fetchDanmakuSegmentResponse(riskHttp, 100L, 9, { _, _ -> }, retryDelayMs = { 0L }),
        )

        val emptyHtmlHttp = mockHttp { chain ->
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body(ByteArray(0).toResponseBody("text/html".toMediaType()))
                .build()
        }
        assertEquals(
            DanmakuSegmentResponse.Failed,
            fetchDanmakuSegmentResponse(emptyHtmlHttp, 100L, 9, { _, _ -> }, retryDelayMs = { 0L }),
        )

        val emptyProtoHttp = mockHttp { chain ->
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body(ByteArray(0).toResponseBody("application/octet-stream".toMediaType()))
                .build()
        }
        assertEquals(
            DanmakuSegmentResponse.Empty,
            fetchDanmakuSegmentResponse(emptyProtoHttp, 100L, 9, { _, _ -> }, retryDelayMs = { 0L }),
        )
    }

    @Test fun mapDanmakuReplyOrNullRejectsFailedEmptyReplyAndMapsValidEntries() {
        assertNull(mapDanmakuReplyOrNull(DanmakuProto.DanmakuSegReply(emptyList(), state = 0, parseFailed = true)))

        val emptyValid = mapDanmakuReplyOrNull(DanmakuProto.DanmakuSegReply(emptyList(), state = 0, parseFailed = false))
        assertNotNull(emptyValid)
        assertTrue(emptyValid!!.isEmpty())

        val partialValid = mapDanmakuReplyOrNull(
            DanmakuProto.DanmakuSegReply(
                elems = listOf(
                    DanmakuProto.DanmakuElem(id = 2L, progress = 20_000, mode = 1, content = "second"),
                    DanmakuProto.DanmakuElem(id = 1L, progress = 10_000, mode = 1, content = "first", midHash = "ABC"),
                ),
                state = 0,
                parseFailed = true,
            ),
            ownHash = "abc",
        )
        assertNotNull(partialValid)
        assertEquals(listOf(1L, 2L), partialValid!!.map { it.id })
        assertTrue(partialValid.first().self)
    }

    private fun mockHttp(handler: (okhttp3.Interceptor.Chain) -> Response): BiliHttpClient {
        val client = OkHttpClient.Builder().addInterceptor(handler).build()
        return BiliHttpClient(client, false) { _, _ -> }
    }
}
