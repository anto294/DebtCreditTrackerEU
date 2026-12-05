package com.drsprojects.monitoraggiocreditidebiti.ui

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.drsprojects.monitoraggiocreditidebiti.R
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Locale

@RunWith(AndroidJUnit4::class)
class LocaleResourcesTest {

    @Test
    fun italianAndEnglishResolveTheirOwnLabels() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val italian = context.inLocale(Locale.ITALIAN)
        assertEquals("Le mie rate", italian.getString(R.string.app_name))
        assertEquals("Archivio", italian.getString(R.string.archive))

        val english = context.inLocale(Locale.ENGLISH)
        assertEquals("My Payments", english.getString(R.string.app_name))
        assertEquals("Archive", english.getString(R.string.archive))
    }

    private fun Context.inLocale(locale: Locale): Context =
        createConfigurationContext(Configuration(resources.configuration).apply { setLocale(locale) })
}
