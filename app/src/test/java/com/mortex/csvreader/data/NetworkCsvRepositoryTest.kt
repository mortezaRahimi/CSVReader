package com.mortex.csvreader.data

import com.google.common.truth.Truth.assertThat
import com.mortex.csvreader.data.csv.CsvParser
import com.mortex.csvreader.domain.model.CsvLoadError
import com.mortex.csvreader.domain.model.LoadResult
import com.mortex.csvreader.domain.model.RawCsv
import java.net.InetAddress
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.seconds
import kotlin.time.measureTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.SocketEffect
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Before
import org.junit.Test

class NetworkCsvRepositoryTest {

    private val server = MockWebServer()
    private val client = OkHttpClient.Builder()
        .connectTimeout(2, TimeUnit.SECONDS)
        .readTimeout(2, TimeUnit.SECONDS)
        .build()

    @Before
    fun setUp() {
        server.start(InetAddress.getLoopbackAddress(), 0)
    }

    @After
    fun tearDown() {
        server.close()
    }

    @Test
    fun `downloads and parses the assignment sample file`() = runTest {
        server.enqueue(MockResponse.Builder().body(readResource("issues.csv")).build())

        val result = repository().loadCsv()

        assertThat(result).isInstanceOf(LoadResult.Success::class.java)
        val raw = (result as LoadResult.Success).value
        assertThat(raw.header)
            .containsExactly("First name", "Sur name", "Issue count", "Date of birth", "avatar").inOrder()
        assertThat(raw.rows).hasSize(3)
        assertThat(raw.rows.last())
            .containsExactly(
                "Petra",
                "Boersma",
                "1",
                "2001-04-20T00:00:00",
                "https://api.multiavatar.com/2672c49d6099f87274.png"
            )
            .inOrder()
    }

    @Test
    fun `requests the configured url`() = runTest {
        server.enqueue(MockResponse.Builder().body("a\n1").build())

        repository().loadCsv()

        assertThat(server.takeRequest().url.encodedPath).isEqualTo(CSV_PATH)
    }

    @Test
    fun `decodes body using the charset from the response`() = runTest {
        server.enqueue(
            MockResponse.Builder()
                .setHeader("Content-Type", "text/csv; charset=ISO-8859-1")
                .body(okio.Buffer().writeString("naam;stad\nJoël;Zürich", Charsets.ISO_8859_1))
                .build()
        )

        val result = repository().loadCsv()

        assertThat(
            result
        ).isEqualTo(LoadResult.Success(RawCsv(listOf("naam", "stad"), listOf(listOf("Joël", "Zürich")))))
    }

    @Test
    fun `returns server error with status code for not found`() = runTest {
        server.enqueue(MockResponse.Builder().code(404).build())

        assertThat(repository().loadCsv()).isEqualTo(LoadResult.Failure(CsvLoadError.Server(404)))
    }

    @Test
    fun `returns server error with status code for internal error`() = runTest {
        server.enqueue(MockResponse.Builder().code(500).body("a\n1").build())

        assertThat(repository().loadCsv()).isEqualTo(LoadResult.Failure(CsvLoadError.Server(500)))
    }

    @Test
    fun `returns the valid rows with the lines of skipped rows`() = runTest {
        server.enqueue(MockResponse.Builder().body("a,b\n1,2\n3").build())

        assertThat(repository().loadCsv()).isEqualTo(
            LoadResult.Success(
                RawCsv(header = listOf("a", "b"), rows = listOf(listOf("1", "2")), skippedLines = listOf(3))
            )
        )
    }

    @Test
    fun `returns malformed file with the first line when no row matches the header`() = runTest {
        server.enqueue(MockResponse.Builder().body("a,b\n1,2,3\n4").build())

        assertThat(repository().loadCsv()).isEqualTo(LoadResult.Failure(CsvLoadError.MalformedFile(line = 2)))
    }

    @Test
    fun `returns network error when connection drops before the response`() = runTest {
        server.enqueue(MockResponse.Builder().onResponseStart(SocketEffect.ShutdownConnection).build())

        assertThat(repository().loadCsv()).isEqualTo(LoadResult.Failure(CsvLoadError.Network))
    }

    @Test
    fun `returns network error when connection drops during the body`() = runTest {
        server.enqueue(
            MockResponse.Builder()
                .body("a\n" + "1\n".repeat(100_000))
                .onResponseBody(SocketEffect.ShutdownConnection)
                .build()
        )

        assertThat(repository().loadCsv()).isEqualTo(LoadResult.Failure(CsvLoadError.Network))
    }

    @Test
    fun `returns network error when server is unreachable`() = runTest {
        val repository = repository()
        server.close()

        assertThat(repository.loadCsv()).isEqualTo(LoadResult.Failure(CsvLoadError.Network))
    }

    @Test
    fun `cancels the download when the caller is cancelled`() = runTest {
        server.enqueue(
            MockResponse.Builder()
                .body("a\n" + "1\n".repeat(1_000))
                .throttleBody(1, 1, TimeUnit.SECONDS)
                .build()
        )
        val load = async(Dispatchers.IO) { repository().loadCsv() }
        assertThat(server.takeRequest(5, TimeUnit.SECONDS)).isNotNull()

        val duration = measureTime { load.cancelAndJoin() }

        assertThat(load.isCancelled).isTrue()
        assertThat(duration).isLessThan(1.seconds)
    }

    private fun repository(url: HttpUrl = server.url(CSV_PATH)) = NetworkCsvRepository(
        client = client,
        url = url,
        parser = CsvParser()
    )

    private fun readResource(name: String): String =
        javaClass.classLoader!!.getResourceAsStream(name)!!.use { it.readBytes().decodeToString() }

    private companion object {
        const val CSV_PATH = "/issues.csv"
    }
}
