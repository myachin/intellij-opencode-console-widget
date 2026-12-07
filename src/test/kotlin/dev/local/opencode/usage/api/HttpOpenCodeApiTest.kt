package dev.local.opencode.usage.api

import com.sun.net.httpserver.HttpServer
import dev.local.opencode.usage.testutil.TestHttpServer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.net.InetSocketAddress
import java.util.concurrent.atomic.AtomicInteger

class HttpOpenCodeApiTest {
    @Test
    fun `sends bearer token with GET`() {
        TestHttpServer().use { server ->
            val api = HttpOpenCodeApi(baseUrl = server.baseUrl)
            val result = api.fetchUsageSummary("secret-token")
            assertTrue(result is ApiResult.Success)
            assertEquals("GET", server.lastMethod)
            assertEquals("/console/api/usage/summary?range=24h", server.lastPath)
            assertEquals("Bearer secret-token", server.lastAuth)
        }
    }

    @Test
    fun `maps 401 without leaking token`() {
        TestHttpServer(status = 401, body = """{"error":"unauthorized"}""").use { server ->
            val api = HttpOpenCodeApi(baseUrl = server.baseUrl)
            val result = api.fetchUsageSummary("secret-token") as ApiResult.Failure
            assertEquals(ApiError.Unauthorized(), result.error)
            assertFalse(result.error.message.contains("secret-token"))
        }
    }

    @Test
    fun `maps 429`() {
        TestHttpServer(status = 429, body = """{"error":"rate limited"}""").use { server ->
            val result = HttpOpenCodeApi(baseUrl = server.baseUrl).fetchUsageSummary("token")
            assertEquals(ApiError.RateLimited(), (result as ApiResult.Failure).error)
        }
    }

    @Test
    fun `maps 500`() {
        TestHttpServer(status = 500, body = """{"error":"boom"}""").use { server ->
            val result = HttpOpenCodeApi(baseUrl = server.baseUrl).fetchUsageSummary("token")
            assertEquals(ApiError.Server(500), (result as ApiResult.Failure).error)
        }
    }

    @Test
    fun `maps network failure`() {
        val server = TestHttpServer()
        val baseUrl = server.baseUrl
        server.close()
        val result = HttpOpenCodeApi(baseUrl = baseUrl).fetchUsageSummary("token")
        assertEquals(ApiError.Network(), (result as ApiResult.Failure).error)
    }

    @Test
    fun `token absent from diagnostics`() {
        val token = "super-secret-token"

        TestHttpServer(status = 401, body = """{"error":"unauthorized"}""").use { server ->
            val error = (HttpOpenCodeApi(baseUrl = server.baseUrl).fetchUsageSummary(token) as ApiResult.Failure).error
            assertFalse(error.message.contains(token))
            assertFalse(error.toString().contains(token))
        }

        TestHttpServer(body = "not-json").use { server ->
            val error = (HttpOpenCodeApi(baseUrl = server.baseUrl).fetchUsageSummary(token) as ApiResult.Failure).error
            assertFalse(error.message.contains(token))
            assertFalse(error.toString().contains(token))
        }

        val server = TestHttpServer()
        val baseUrl = server.baseUrl
        server.close()
        val error = (HttpOpenCodeApi(baseUrl = baseUrl).fetchUsageSummary(token) as ApiResult.Failure).error
        assertFalse(error.message.contains(token))
        assertFalse(error.toString().contains(token))
    }

    @Test
    fun `does not follow redirect or forward bearer token to another host`() {
        val secondHits = AtomicInteger(0)
        val second = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        second.createContext("/") { exchange ->
            secondHits.incrementAndGet()
            val bytes = "{}".toByteArray()
            exchange.sendResponseHeaders(200, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        second.start()

        val first = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        first.createContext("/console/api") { exchange ->
            exchange.responseHeaders.add(
                "Location",
                "http://127.0.0.1:${second.address.port}/steal"
            )
            exchange.sendResponseHeaders(302, -1)
            exchange.close()
        }
        first.start()

        try {
            val baseUrl = "http://127.0.0.1:${first.address.port}/console/api"
            val result = HttpOpenCodeApi(baseUrl = baseUrl).fetchUsageSummary("secret-token")
            assertEquals(
                ApiError.Server(302, "Redirect not allowed"),
                (result as ApiResult.Failure).error
            )
            assertEquals(0, secondHits.get())
        } finally {
            first.stop(0)
            second.stop(0)
        }
    }

    @Test
    fun `maps malformed json`() {
        TestHttpServer(body = "not-json").use { server ->
            val result = HttpOpenCodeApi(baseUrl = server.baseUrl).fetchUsageSummary("token")
            assertTrue((result as ApiResult.Failure).error is ApiError.MalformedResponse)
        }
    }

    @Test
    fun `parses go status month meter`() {
        val json = """{"access":{"meters":{"month":{"limitMicroCents":"6000000000","usedMicroCents":"625422489"}}}}"""
        TestHttpServer(body = json).use { server ->
            val result = HttpOpenCodeApi(baseUrl = server.baseUrl).fetchGoStatus("token")
            val status = (result as ApiResult.Success).value
            assertEquals(6000000000L, status.monthlyLimitMicroCents)
            assertEquals(625422489L, status.monthlyUsedMicroCents)
        }
    }

    @Test
    fun `validates token via go status`() {
        TestHttpServer(body = """{"access":{"meters":{}}}""").use { server ->
            val result = HttpOpenCodeApi(baseUrl = server.baseUrl).validateToken("token")
            assertTrue(result is ApiResult.Success)
            assertEquals("/console/api/go/status", server.lastPath)
        }
    }

    @Test
    fun `invalid token validation maps to unauthorized`() {
        TestHttpServer(status = 401, body = """{"error":"unauthorized"}""").use { server ->
            val result = HttpOpenCodeApi(baseUrl = server.baseUrl).validateToken("token")
            assertEquals(ApiError.Unauthorized(), (result as ApiResult.Failure).error)
        }
    }
}
