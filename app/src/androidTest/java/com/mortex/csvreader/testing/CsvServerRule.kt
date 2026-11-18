package com.mortex.csvreader.testing

import androidx.test.espresso.IdlingRegistry
import org.junit.rules.ExternalResource

class CsvServerRule : ExternalResource() {

    private val idlingResource = OkHttpIdlingResource(TestCsvServer.client.dispatcher)

    val requestCount: Int
        get() = TestCsvServer.server.requestCount

    fun takeRequestPath(): String = TestCsvServer.server.takeRequest().url.encodedPath

    fun enqueueCsv(body: String) = TestCsvServer.enqueueCsv(body)

    fun enqueueError(statusCode: Int) = TestCsvServer.enqueueError(statusCode)

    override fun before() {
        TestCsvServer.start()
        IdlingRegistry.getInstance().register(idlingResource)
    }

    override fun after() {
        IdlingRegistry.getInstance().unregister(idlingResource)
        TestCsvServer.shutdown()
    }
}
