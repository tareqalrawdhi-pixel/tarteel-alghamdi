package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class Mp3QuranRecitersResponse(
  val reciters: List<Mp3QuranReciterDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class Mp3QuranReciterDto(
  val id: Int,
  val name: String,
  val moshaf: List<Mp3QuranMoshafDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class Mp3QuranMoshafDto(
  val id: Int,
  val name: String,
  val server: String,
  @Json(name = "surah_total") val surahTotal: Int = 0,
  @Json(name = "surah_list") val surahList: String = "",
)

@JsonClass(generateAdapter = true)
data class Mp3QuranTimingReadDto(
  val id: Int,
  val name: String? = null,
  val rewaya: String? = null,
  @Json(name = "folder_url") val folderUrl: String? = null,
)

@JsonClass(generateAdapter = true)
data class Mp3QuranAyahTimingDto(
  val ayah: Int,
  @Json(name = "start_time") val startTime: Long,
  @Json(name = "end_time") val endTime: Long,
)

@JsonClass(generateAdapter = true)
data class QuranComRecitersResponse(
  val reciters: List<QuranComReciterDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class QuranComReciterDto(
  val id: Int,
  val name: String,
  val style: QuranComNamedField? = null,
  val qirat: QuranComNamedField? = null,
  @Json(name = "translated_name") val translatedName: QuranComNamedField? = null,
)

@JsonClass(generateAdapter = true)
data class QuranComNamedField(
  val name: String? = null
)

@JsonClass(generateAdapter = true)
data class QuranComChapterRecitationResponse(
  @Json(name = "audio_file") val audioFile: QuranComAudioFileDto? = null
)

@JsonClass(generateAdapter = true)
data class QuranComAudioFileDto(
  @Json(name = "chapter_id") val chapterId: Int = 0,
  @Json(name = "file_size") val fileSize: Long = 0L,
  @Json(name = "audio_url") val audioUrl: String = "",
  val timestamps: List<QuranComTimestampDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class QuranComTimestampDto(
  @Json(name = "verse_key") val verseKey: String,
  @Json(name = "timestamp_from") val timestampFrom: Long,
  @Json(name = "timestamp_to") val timestampTo: Long,
)

interface Mp3QuranApi {
  @GET("api/v3/reciters")
  suspend fun getReciters(@Query("language") language: String = "ar"): Mp3QuranRecitersResponse

  @GET("api/v3/ayat_timing/reads")
  suspend fun getTimingReads(): List<Mp3QuranTimingReadDto>

  @GET("api/v3/ayat_timing")
  suspend fun getAyahTimings(
    @Query("surah") surah: Int,
    @Query("read") readId: Int,
  ): List<Mp3QuranAyahTimingDto>
}

interface QuranComApi {
  @GET("api/v4/resources/chapter_reciters")
  suspend fun getChapterReciters(@Query("language") language: String = "ar"): QuranComRecitersResponse

  @GET("api/v4/chapter_recitations/{reciterId}/{chapterNumber}")
  suspend fun getChapterRecitation(
    @Path("reciterId") reciterId: Int,
    @Path("chapterNumber") chapterNumber: Int,
    @Query("segments") segments: Boolean = true,
  ): QuranComChapterRecitationResponse
}

object NetworkModule {
  val okHttpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(20, TimeUnit.SECONDS)
      .readTimeout(60, TimeUnit.SECONDS)
      .writeTimeout(30, TimeUnit.SECONDS)
      .followRedirects(true)
      .build()
  }

  val moshi: Moshi by lazy { Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build() }

  val mp3QuranApi: Mp3QuranApi by lazy {
    Retrofit.Builder()
      .baseUrl("https://www.mp3quran.net/")
      .client(okHttpClient)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()
      .create(Mp3QuranApi::class.java)
  }

  val quranComApi: QuranComApi by lazy {
    Retrofit.Builder()
      .baseUrl("https://api.quran.com/")
      .client(okHttpClient)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()
      .create(QuranComApi::class.java)
  }
}
