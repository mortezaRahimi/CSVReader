package com.mortex.csvreader.data

import com.mortex.csvreader.data.csv.CsvDocument
import com.mortex.csvreader.data.csv.CsvParseException
import com.mortex.csvreader.data.csv.CsvParser
import com.mortex.csvreader.domain.CsvRepository
import com.mortex.csvreader.domain.model.CsvLoadError
import com.mortex.csvreader.domain.model.LoadResult
import com.mortex.csvreader.domain.model.RawCsv
import java.io.IOException
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response

class NetworkCsvRepository @Inject constructor(
    private val client: OkHttpClient,
    @param:CsvFileUrl private val url: HttpUrl,
    private val parser: CsvParser
) : CsvRepository {

    override suspend fun loadCsv(): LoadResult<RawCsv> = suspendCancellableCoroutine { continuation ->
        val call = client.newCall(Request.Builder().url(url).build())
        continuation.invokeOnCancellation { call.cancel() }
        call.enqueue(
            object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    continuation.resume(LoadResult.Failure(CsvLoadError.Network))
                }

                override fun onResponse(call: Call, response: Response) {
                    continuation.resumeWith(runCatching { response.use(::toLoadResult) })
                }
            }
        )
    }

    private fun toLoadResult(response: Response): LoadResult<RawCsv> {
        if (!response.isSuccessful) return LoadResult.Failure(CsvLoadError.Server(response.code))
        return try {
            LoadResult.Success(response.body.charStream().use(parser::parse).toRawCsv())
        } catch (exception: CsvParseException) {
            LoadResult.Failure(CsvLoadError.MalformedFile(exception.line))
        } catch (exception: IOException) {
            LoadResult.Failure(CsvLoadError.Network)
        }
    }

    private fun CsvDocument.toRawCsv() = RawCsv(header = header, rows = rows)
}
