package com.mortex.csvreader.data

import com.google.common.truth.Truth.assertThat
import com.mortex.csvreader.data.csv.CsvParser
import com.mortex.csvreader.domain.CsvTypeConverter
import com.mortex.csvreader.domain.model.CellValue
import com.mortex.csvreader.domain.model.ColumnType
import com.mortex.csvreader.domain.model.CsvLoadResult
import java.net.InetAddress
import java.time.LocalDateTime
import java.time.ZoneOffset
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
    fun `downloads and converts the assignment sample file`() = runTest {
        server.enqueue(MockResponse.Builder().body(readResource("issues.csv")).build())

        val result = repository().loadTable()

        assertThat(result).isInstanceOf(CsvLoadResult.Success::class.java)
        val table = (result as CsvLoadResult.Success).table
        assertThat(table.columns.map { it.type }).containsExactly(
            ColumnType.TEXT,
            ColumnType.TEXT,
            ColumnType.INTEGER,
            ColumnType.DATE,
            ColumnType.IMAGE_URL
        ).inOrder()
        assertThat(table.rows).hasSize(3)
        assertThat(table.rows.last()[3]).isEqualTo(CellValue.Date(LocalDateTime.of(2001, 4, 20, 0, 0)))
    }

    @Test
    fun `requests the configured url`() = runTest {
        server.enqueue(MockResponse.Builder().body("a\n1").build())

        repository().loadTable()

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

        val result = repository().loadTable() as CsvLoadResult.Success

        assertThat(result.table.rows.single())
            .containsExactly(CellValue.Text("Joël"), CellValue.Text("Zürich")).inOrder()
    }

    @Test
    fun `returns server error with status code for not found`() = runTest {
        server.enqueue(MockResponse.Builder().code(404).build())

        assertThat(repository().loadTable()).isEqualTo(CsvLoadResult.ServerError(404))
    }

    @Test
    fun `returns server error with status code for internal error`() = runTest {
        server.enqueue(MockResponse.Builder().code(500).body("a\n1").build())

        assertThat(repository().loadTable()).isEqualTo(CsvLoadResult.ServerError(500))
    }

    @Test
    fun `returns malformed file with line of the parse error`() = runTest {
        server.enqueue(MockResponse.Builder().body("a,b\n1,2\n3").build())

        assertThat(repository().loadTable()).isEqualTo(CsvLoadResult.MalformedFile(line = 3))
    }

    @Test
    fun `returns network error when connection drops before the response`() = runTest {
        server.enqueue(MockResponse.Builder().onResponseStart(SocketEffect.ShutdownConnection).build())

        assertThat(repository().loadTable()).isEqualTo(CsvLoadResult.NetworkError)
    }

    @Test
    fun `returns network error when connection drops during the body`() = runTest {
        server.enqueue(
            MockResponse.Builder()
                .body("a\n" + "1\n".repeat(100_000))
                .onResponseBody(SocketEffect.ShutdownConnection)
                .build()
        )

        assertThat(repository().loadTable()).isEqualTo(CsvLoadResult.NetworkError)
    }

    @Test
    fun `returns network error when server is unreachable`() = runTest {
        val repository = repository()
        server.close()

        assertThat(repository.loadTable()).isEqualTo(CsvLoadResult.NetworkError)
    }

    @Test
    fun `cancels the download when the caller is cancelled`() = runTest {
        server.enqueue(
            MockResponse.Builder()
                .body("a\n" + "1\n".repeat(1_000))
                .throttleBody(1, 1, TimeUnit.SECONDS)
                .build()
        )
        val load = async(Dispatchers.IO) { repository().loadTable() }
        assertThat(server.takeRequest(5, TimeUnit.SECONDS)).isNotNull()

        val duration = measureTime { load.cancelAndJoin() }

        assertThat(load.isCancelled).isTrue()
        assertThat(duration).isLessThan(1.seconds)
    }

    private fun repository(url: HttpUrl = server.url(CSV_PATH)) = NetworkCsvRepository(
        client = client,
        url = url,
        parser = CsvParser(),
        converter = CsvTypeConverter(zone = ZoneOffset.UTC)
    )

    private fun readResource(name: String): String =
        javaClass.classLoader!!.getResourceAsStream(name)!!.use { it.readBytes().decodeToString() }

    private companion object {
        const val CSV_PATH = "/issues.csv"
    }
}
