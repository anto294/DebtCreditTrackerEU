package com.drsprojects.monitoraggiocreditidebiti.ui

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.drsprojects.monitoraggiocreditidebiti.security.AppLock
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** The lock session: when the app asks to be unlocked again. The clock is controlled by the test. */
@RunWith(AndroidJUnit4::class)
class SettingsViewModelTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val settings = AppSettings(context)
    private var now = 1_000L
    private lateinit var vm: SettingsViewModel

    @Before
    fun setUp() {
        settings.setLockEnabled(false)
        vm = SettingsViewModel(settings) { now }
    }

    @After
    fun tearDown() {
        settings.setLockEnabled(false)
    }

    @Test
    fun theAppLocksAfterTheGracePeriodAndOpensAgainOnUnlock() {
        vm.setLockEnabled(true)
        assertTrue(vm.unlocked.value)

        vm.onBackgrounded()
        now += AppLock.GRACE_MS + 1
        vm.onForegrounded()
        assertFalse(vm.unlocked.value)

        vm.unlock()
        assertTrue(vm.unlocked.value)
    }

    @Test
    fun aShortTripOutsideTheAppDoesNotLock() {
        vm.setLockEnabled(true)

        vm.onBackgrounded()
        now += AppLock.GRACE_MS - 1
        vm.onForegrounded()

        assertTrue(vm.unlocked.value)
    }

    @Test
    fun withoutTheLockTheAppNeverLocks() {
        vm.onBackgrounded()
        now += 10 * AppLock.GRACE_MS
        vm.onForegrounded()

        assertTrue(vm.unlocked.value)
    }

    @Test
    fun switchingTheLockOnKeepsTheAppOpenAndSwitchingItOffToo() {
        vm.setLockEnabled(true)
        assertTrue(vm.lockEnabled.value)
        vm.setLockEnabled(false)
        assertFalse(vm.lockEnabled.value)
        assertTrue(vm.unlocked.value)
    }
}
