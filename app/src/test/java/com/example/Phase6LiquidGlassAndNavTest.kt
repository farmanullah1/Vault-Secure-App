package com.example

import com.example.security.PinSecurityManager
import com.example.ui.screens.vault.DashboardSectionKeys
import com.example.viewmodel.VaultTab
import com.example.viewmodel.VaultViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class Phase6LiquidGlassAndNavTest {

    @Test
    fun `unlocked vault defaults to Home and 5-tab navigation remembers last Gallery mode`() {
        val app = RuntimeEnvironment.getApplication()
        val vm = VaultViewModel(app)

        assertEquals(VaultTab.ALL, vm.selectedTab.value)

        // First Gallery tap opens Photos by default
        vm.openGalleryTab()
        assertEquals(VaultTab.PHOTOS, vm.selectedTab.value)

        // Switching to Videos inside Gallery and leaving to Files remembers Videos
        vm.selectTab(VaultTab.VIDEOS)
        assertEquals(VaultTab.VIDEOS, vm.selectedTab.value)

        vm.selectTab(VaultTab.FILES)
        assertEquals(VaultTab.FILES, vm.selectedTab.value)

        vm.selectTab(VaultTab.ALBUMS)
        assertEquals(VaultTab.ALBUMS, vm.selectedTab.value)

        vm.selectTab(VaultTab.SETTINGS)
        assertEquals(VaultTab.SETTINGS, vm.selectedTab.value)

        // Re-opening Gallery restores Videos mode
        vm.openGalleryTab()
        assertEquals(VaultTab.VIDEOS, vm.selectedTab.value)
    }

    @Test
    fun `reduce motion, reduce blur, and Home dashboard section customization persist`() {
        val app = RuntimeEnvironment.getApplication()
        val sec = PinSecurityManager(app)
        sec.isReduceMotionEnabled = false
        sec.isReduceBlurEnabled = false
        sec.dashboardHiddenSections = emptySet()

        val vm = VaultViewModel(app)
        assertFalse(vm.reduceMotionEnabled.value)
        assertFalse(vm.reduceBlurEnabled.value)
        assertTrue(vm.dashboardHiddenSections.value.isEmpty())

        vm.setReduceMotionEnabled(true)
        vm.setReduceBlurEnabled(true)
        assertTrue(vm.reduceMotionEnabled.value)
        assertTrue(vm.reduceBlurEnabled.value)
        assertTrue(sec.isReduceMotionEnabled)
        assertTrue(sec.isReduceBlurEnabled)

        vm.toggleDashboardSection(DashboardSectionKeys.FAR_GALLERY)
        assertTrue(DashboardSectionKeys.FAR_GALLERY in vm.dashboardHiddenSections.value)
        assertTrue(DashboardSectionKeys.FAR_GALLERY in sec.dashboardHiddenSections)

        vm.resetDashboardSections()
        assertTrue(vm.dashboardHiddenSections.value.isEmpty())
    }
}
