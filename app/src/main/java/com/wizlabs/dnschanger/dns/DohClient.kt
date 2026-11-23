package com.wizlabs.dnschanger.dns

import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.ConnectionPool
import okhttp3.Dns
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.InetAddress
import java.net.NoRouteToHostException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import javax.net.SocketFactory
import javax.net.ssl.SSLException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Why an encrypted lookup failed. Mapped to plain-language messages in the UI. */
enum class DnsError {
    PERMISSION_DENIED, PROVIDER_UNAVAILABLE, TLS_FAILED, TIMEOUT, NO_INTERNET,
    INVALID_RESPONSE, INTERRUPTED, REVOKED, UNSUPPORTED,
}

class DohException(val kind: DnsError, cause: Throwable? = null) : IOException(kind.name, cause)

/**
 * RFC 8484 DNS-over-HTTPS client for one provider. Always HTTPS with the platform's certificate
 * validation and hostname verification: there is no plaintext fallback anywhere in the app.
 *
 * [socketFactory] lets the VPN service hand in protected sockets so upstream traffic never loops
 * back into the tunnel. [resolve] resolves the provider hostname on the real (non-VPN) network;
 * if that fails, the provider's bootstrap IPs are tried. TLS still checks the certificate.
 */
class DohClient(
    val provider: DnsProvider,
    socketFactory: SocketFactory? = null,
    private val resolve: ((String) -> List<InetAddress>)? = null,
) {
    private val dns = object : Dns {
        override fun lookup(hostname: String): List<InetAddress> {
            val viaNetwork = runCatching { resolve?.invoke(hostname) ?: Dns.SYSTEM.lookup(hostname) }.getOrNull().orEmpty()
            return if (viaNetwork.isNotEmpty()) viaNetwork
            else if (hostname.equals(provider.dohHost, ignoreCase = true)) provider.bootstrap.map { InetAddress.getByName(it) }
            else throw UnknownHostException(hostname)
        }
    }

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectionPool(ConnectionPool(2, 4, TimeUnit.MINUTES))
        // A page load fires dozens of lookups at once; HTTP/2 multiplexes them on one connection.
        .dispatcher(okhttp3.Dispatcher().apply { maxRequests = 64; maxRequestsPerHost = 48 })
        .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .writeTimeout(5, TimeUnit.SECONDS)
        .callTimeout(6, TimeUnit.SECONDS)
        .followRedirects(false)
        .dns(dns)
        .apply { if (socketFactory != null) socketFactory(socketFactory) }
        .build()

    /**
     * Sends [query] (wire format) and returns the provider's answer with the caller's ID restored.
     * Throws [DohException] for every failure; never returns an unvalidated response.
     */
    suspend fun query(query: ByteArray): ByteArray {
        val originalId = DnsWire.id(query)
        // RFC 8484 4.1: use ID 0 on the wire so answers are cache-friendly.
        val body = DnsWire.withId(query, 0).toRequestBody(DNS_MESSAGE)
        val request = Request.Builder().url(provider.dohUrl)
            .header("Accept", "application/dns-message")
            .post(body).build()
        val bytes = execute(request)
        if (bytes.size < 12 || !DnsWire.isValidResponseFor(query, bytes)) throw DohException(DnsError.INVALID_RESPONSE)
        return DnsWire.withId(bytes, originalId)
    }

    private suspend fun execute(request: Request): ByteArray = suspendCancellableCoroutine { cont ->
        val call = client.newCall(request)
        cont.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (cont.isActive) cont.resumeWithException(classify(e))
            }

            override fun onResponse(call: Call, response: Response) {
                response.use {
                    val result = runCatching {
                        if (it.code != 200) throw DohException(DnsError.PROVIDER_UNAVAILABLE)
                        val type = it.header("Content-Type").orEmpty()
                        if (!type.startsWith("application/dns-message")) throw DohException(DnsError.INVALID_RESPONSE)
                        val body = it.body ?: throw DohException(DnsError.INVALID_RESPONSE)
                        if (body.contentLength() > MAX_MESSAGE) throw DohException(DnsError.INVALID_RESPONSE)
                        // Bounded read: a hostile (e.g. custom) server can't stream an endless body into memory.
                        val source = body.source()
                        if (source.request(MAX_MESSAGE + 1L)) throw DohException(DnsError.INVALID_RESPONSE)
                        source.buffer.readByteArray()
                    }
                    if (cont.isActive) result.fold({ b -> cont.resume(b) }, { e -> cont.resumeWithException(if (e is IOException) classify(e) else DohException(DnsError.INVALID_RESPONSE, e)) })
                }
            }
        })
    }

    /** Drops pooled connections, e.g. after Wi-Fi to mobile data, so the next query opens a fresh one. */
    // Closing TLS sockets writes close_notify, so pool eviction never runs on the caller (often main) thread.
    fun resetConnections() = offMain { client.connectionPool.evictAll() }

    fun close() {
        client.dispatcher.cancelAll()
        offMain {
            client.connectionPool.evictAll()
            client.dispatcher.executorService.shutdown()
        }
    }

    private fun offMain(block: () -> Unit) = Thread({ runCatching(block) }, "wiz-doh-close").apply { isDaemon = true }.start()

    companion object {
        private val DNS_MESSAGE = "application/dns-message".toMediaType()
        private const val MAX_MESSAGE = 65535L

        fun classify(e: Throwable): DohException = when (e) {
            is DohException -> e
            is SSLException -> DohException(DnsError.TLS_FAILED, e)
            is UnknownHostException -> DohException(DnsError.PROVIDER_UNAVAILABLE, e)
            is ConnectException, is NoRouteToHostException -> DohException(DnsError.PROVIDER_UNAVAILABLE, e)
            is InterruptedIOException -> DohException(DnsError.TIMEOUT, e)
            else -> DohException(DnsError.PROVIDER_UNAVAILABLE, e)
        }
    }
}
