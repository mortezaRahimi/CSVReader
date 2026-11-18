package com.mortex.csvreader.data

import com.mortex.csvreader.data.csv.CsvParseException
import com.mortex.csvreader.data.csv.CsvParser
import com.mortex.csvreader.di.CsvFileUrl
import com.mortex.csvreader.domain.CsvRepository
import com.mortex.csvreader.domain.CsvTypeConverter
import com.mortex.csvreader.domain.model.CsvLoadResult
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
    private val parser: CsvParser,
    private val converter: CsvTypeConverter
) : CsvRepository {

    override suspend fun loadTable(): CsvLoadResult = suspendCancellableCoroutine { continuation ->
        val call = client.newCall(Request.Builder().url(url).build())
        continuation.invokeOnCancellation { call.cancel() }
        call.enqueue(
            object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    continuation.resume(CsvLoadResult.NetworkError)
                }

                override fun onResponse(call: Call, response: Response) {
                    continuation.resumeWith(runCatching { response.use(::toLoadResult) })
                }
            }
        )
    }

    private fun toLoadResult(response: Response): CsvLoadResult {
        if (!response.isSuccessful) return CsvLoadResult.ServerError(response.code)
        return try {
            val document = response.body.charStream().use(parser::parse)
            CsvLoadResult.Success(converter.convert(document.header, document.rows))
        } catch (exception: CsvParseException) {
            CsvLoadResult.MalformedFile(exception.line)
        } catch (exception: IOException) {
            CsvLoadResult.NetworkError
        }
    }
}
