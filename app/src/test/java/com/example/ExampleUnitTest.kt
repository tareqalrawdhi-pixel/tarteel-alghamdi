package com.example

import com.example.model.SurahTiming
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun bundledQuranAssetsAndTimingsAreComplete() {
    val assetsDir =
      listOf(File("src/main/assets"), File("app/src/main/assets")).first { it.exists() }
    val moshi = Moshi.Builder().build()
    val mapType = Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
    val adapter = moshi.adapter<Map<String, Any>>(mapType)

    val quranRoot = adapter.fromJson(File(assetsDir, "quran_data.json").readText())!!
    @Suppress("UNCHECKED_CAST")
    val surahs = quranRoot["surahs"] as List<Map<String, Any>>
    assertEquals(114, surahs.size)

    @Suppress("UNCHECKED_CAST")
    val totalAyahs = surahs.sumOf { (it["ayahs"] as List<Any>).size }
    assertEquals(6236, totalAyahs)

    val timingsRoot = adapter.fromJson(File(assetsDir, "verified_ayah_timings.json").readText())!!
    @Suppress("UNCHECKED_CAST")
    val timingSurahs = timingsRoot["surahs"] as Map<String, Map<String, Any>>
    assertEquals(114, timingSurahs.size)

    val fatiha = timingSurahs["1"]!!
    @Suppress("UNCHECKED_CAST")
    val starts = (fatiha["starts_ms"] as List<Number>).map { it.toLong() }
    val dur = (fatiha["duration_ms"] as Number).toLong()
    val ends = starts.mapIndexed { idx, _ -> if (idx < starts.lastIndex) starts[idx + 1] else dur }
    val timing = SurahTiming(surahId = 1, durationMs = dur, startsMs = starts, endsMs = ends)

    assertEquals(1, timing.findAyahAt(starts[0]))
    assertEquals(4, timing.findAyahAt(starts[3] + 50))
    assertTrue(timing.durationMs > 0)
  }
}
