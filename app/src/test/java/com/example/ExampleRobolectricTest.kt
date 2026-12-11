package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.BundledQuranRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `app name and bundled offline quran data load accurately`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("ترتيل القرآن - سعد الغامدي", appName)

    val repo = BundledQuranRepository(context)
    val surahs = repo.getSurahs()
    assertEquals(114, surahs.size)
    assertEquals(6236, surahs.sumOf { it.versesCount })

    val timings = repo.getBundledTimings()
    assertEquals(114, timings.size)
    val fatihaTiming = timings[1]!!
    assertEquals(7, fatihaTiming.startsMs.size)
    assertEquals(1, fatihaTiming.findAyahAt(fatihaTiming.startsMs[0]))
    assertEquals(2, fatihaTiming.findAyahAt(fatihaTiming.startsMs[1] + 10))
    assertTrue(context.assets.list("audio")?.size == 114)
  }
}
