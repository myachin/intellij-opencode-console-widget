package dev.local.opencode.usage.testutil

import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress

class TestHttpServer(
    private val status: Int = 200,
    private val body: String = """{"totalCostMicroCents":"119049775"}"""
) : AutoCloseable {
    private val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)

    var lastMethod: String? = null
    var lastPath: String? = null
    var lastAuth: String? = null

    val baseUrl: String get() = "http://127.0.0.1:${server.address.port}/console/api"

    init {
        server.createContext("/console/api") { exchange ->
            lastMethod = exchange.requestMethod
            lastPath = exchange.requestURI.toString()
            lastAuth = exchange.requestHeaders.getFirst("Authorization")
            val bytes = body.toByteArray()
            exchange.sendResponseHeaders(status, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.start()
    }

    override fun close() = server.stop(0)
}
