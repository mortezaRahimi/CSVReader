package com.mortex.csvreader.testing

import java.net.InetAddress
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.tls.HandshakeCertificates
import okhttp3.tls.HeldCertificate

object TestCsvServer {

    private const val HOST = "localhost"
    private const val CSV_PATH = "/issues.csv"

    private val certificate = HeldCertificate.Builder().addSubjectAlternativeName(HOST).build()
    private val serverCertificates = HandshakeCertificates.Builder().heldCertificate(certificate).build()
    private val clientCertificates = HandshakeCertificates.Builder()
        .addTrustedCertificate(certificate.certificate)
        .build()

    val client: OkHttpClient = OkHttpClient.Builder()
        .sslSocketFactory(clientCertificates.sslSocketFactory(), clientCertificates.trustManager)
        .build()

    lateinit var server: MockWebServer
        private set

    lateinit var csvUrl: HttpUrl
        private set

    fun start() {
        server = MockWebServer().apply {
            useHttps(serverCertificates.sslSocketFactory())
            start(InetAddress.getByName(HOST), 0)
        }
        csvUrl = server.url(CSV_PATH)
    }

    fun shutdown() {
        server.close()
    }

    fun enqueueCsv(body: String) {
        server.enqueue(MockResponse.Builder().setHeader("Content-Type", "text/csv").body(body).build())
    }

    fun enqueueError(statusCode: Int) {
        server.enqueue(MockResponse.Builder().code(statusCode).build())
    }
}
