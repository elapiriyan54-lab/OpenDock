package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.StudyHubDatabase
import com.example.data.StudySiteRepository
import com.example.data.UserPreferences
import com.example.ui.StudyHubViewModel
import com.example.util.ImageBase64Util
import com.example.util.InputSanitizer
import com.example.util.UrlValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OpenDockQaTest {

    private lateinit var context: Context
    private lateinit var db: StudyHubDatabase
    private lateinit var repository: StudySiteRepository
    private lateinit var userPrefs: UserPreferences
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, StudyHubDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = StudySiteRepository(db.studySiteDao())
        userPrefs = UserPreferences(context)
        userPrefs.setUserName("")
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    // --- 1. Branding & About/Contact Strings ---
    @Test
    fun `branding and founder metadata strings are accurate`() {
        assertEquals("OpenDock", context.getString(R.string.app_name))
        assertEquals("by Qubits", context.getString(R.string.brand_micro_tag))
        assertEquals("Mariyaseelan Ezhappiriyan", context.getString(R.string.about_founder_name))
        assertEquals("Qubits (Software & Hardware Solutions)", context.getString(R.string.about_company_value))
        assertEquals("https://qubit.gt.tc", context.getString(R.string.about_website_url))
        assertEquals("qubit.gt.tc", context.getString(R.string.about_website_display))
        assertEquals("0788711637", context.getString(R.string.about_phone_value))
        assertEquals("qubit.lanka.it@gmail.com", context.getString(R.string.about_email_value))
        assertEquals("Barathipuram, Kilinochchi", context.getString(R.string.about_location_value))
        assertEquals("© 2026 Qubits. All rights reserved.", context.getString(R.string.about_copyright))
    }

    // --- 2. Security: URL Validation ---
    @Test
    fun `url validator accepts valid http and https urls`() {
        assertNull(UrlValidator.validate("https://qubit.gt.tc"))
        assertNull(UrlValidator.validate("http://example.com"))
        assertNull(UrlValidator.validate("https://library.leeds.ac.uk/referencing?v=2#top"))
        assertNull(UrlValidator.validate("http://localhost:8080/study"))
        assertTrue(UrlValidator.isSafeHttpUrl("https://www.khanacademy.org"))
    }

    @Test
    fun `url validator blocks dangerous schemes and malformed urls`() {
        assertEquals(UrlValidator.UrlError.EMPTY, UrlValidator.validate(""))
        assertEquals(UrlValidator.UrlError.EMPTY, UrlValidator.validate("   "))
        assertEquals(UrlValidator.UrlError.DANGEROUS_SCHEME, UrlValidator.validate("javascript:alert(1)"))
        assertEquals(UrlValidator.UrlError.DANGEROUS_SCHEME, UrlValidator.validate("JAVASCRIPT:void(0)"))
        assertEquals(UrlValidator.UrlError.DANGEROUS_SCHEME, UrlValidator.validate("data:text/html,<script>alert(1)</script>"))
        assertEquals(UrlValidator.UrlError.DANGEROUS_SCHEME, UrlValidator.validate("vbscript:msgbox(1)"))
        assertEquals(UrlValidator.UrlError.DANGEROUS_SCHEME, UrlValidator.validate("file:///etc/passwd"))
        assertEquals(UrlValidator.UrlError.DANGEROUS_SCHEME, UrlValidator.validate("content://media/external/images/1"))
        assertEquals(UrlValidator.UrlError.DANGEROUS_SCHEME, UrlValidator.validate("intent://scan/#Intent"))
        assertEquals(UrlValidator.UrlError.MISSING_PROTOCOL, UrlValidator.validate("google.com"))
        assertEquals(UrlValidator.UrlError.INVALID, UrlValidator.validate("https://user:pass@example.com"))
        assertEquals(UrlValidator.UrlError.INVALID, UrlValidator.validate("https://bad host.com"))
        assertEquals(UrlValidator.UrlError.INVALID, UrlValidator.validate("https://no-dot-host"))
        assertFalse(UrlValidator.isSafeHttpUrl("javascript:alert(1)"))
    }

    // --- 3. Security: XSS / Input Sanitization ---
    @Test
    fun `input sanitizer strips html script tags and control characters`() {
        assertEquals("Study Portal", InputSanitizer.sanitizeName("  <script>alert(1)</script>Study  Portal  "))
        assertEquals("Safe Name", InputSanitizer.sanitizeName("<b>Safe</b>\u202E\u0007 Name"))
        assertEquals("Brackets", InputSanitizer.sanitizeName("<NoAngle>Brackets"))
        assertEquals("Icon", InputSanitizer.sanitizeName("<img src=x onerror=alert(1)>Icon"))
        val veryLong = "A".repeat(250)
        assertEquals(100, InputSanitizer.sanitizeName(veryLong).length)
    }

    // --- 4. Security: Safe Base64 Image Upload Validation ---
    @Test
    fun `base64 image validator accepts raster images and rejects svg or html`() {
        assertTrue(ImageBase64Util.isSafeBase64Image("data:image/png;base64,iVBORw0KGgo="))
        assertTrue(ImageBase64Util.isSafeBase64Image("data:image/jpeg;base64,/9j/4AAQSkZJRg=="))
        assertTrue(ImageBase64Util.isSafeBase64Image("data:image/webp;base64,UklGRh4AAABXRUJQ"))
        assertFalse(ImageBase64Util.isSafeBase64Image("data:image/svg+xml;base64,PHN2Zz48c2NyaXB0Lz48L3N2Zz4="))
        assertFalse(ImageBase64Util.isSafeBase64Image("data:text/html;base64,PHNjcmlwdD5hbGVydCgxKTwvc2NyaXB0Pg=="))
        assertFalse(ImageBase64Util.isSafeBase64Image(""))
        assertFalse(ImageBase64Util.isSafeBase64Image("javascript:alert(1)"))
        assertFalse(ImageBase64Util.isSafeBase64Image("data:image/png;base64," + "A".repeat(600_000)))
    }

    // --- 5. Functional & Scalability: 150+ Items CRUD + Pinning + Persistence ---
    @Test
    fun `room database handles 150 websites with pin edit delete and restore`() = runTest {
        for (i in 1..150) {
            repository.addSite("Portal $i", "https://portal$i.example.com", null)
        }
        val allAfterInsert = repository.allSites.first()
        assertEquals(150, allAfterInsert.size)

        // Pin Portal 10 -> must appear first
        val target = allAfterInsert.first { it.name == "Portal 10" }
        repository.setPinned(target.id, true)
        val afterPin = repository.allSites.first()
        assertEquals("Portal 10", afterPin.first().name)
        assertTrue(afterPin.first().isPinned)

        // Edit without duplicating
        repository.updateSite(afterPin.first(), "Portal 10 Updated", "https://updated10.example.com", null)
        val afterEdit = repository.allSites.first()
        assertEquals(150, afterEdit.size)
        assertEquals("Portal 10 Updated", afterEdit.first { it.id == target.id }.name)

        // Delete exact item
        val deletedItem = afterEdit.first { it.id == target.id }
        repository.deleteSite(deletedItem)
        val afterDelete = repository.allSites.first()
        assertEquals(149, afterDelete.size)
        assertNull(afterDelete.find { it.id == target.id })

        // Undo / restore
        repository.restoreSite(deletedItem)
        val afterRestore = repository.allSites.first()
        assertEquals(150, afterRestore.size)
    }

    // --- 6. End-to-End ViewModel Flows ---
    @Test
    fun `viewmodel add edit delete search about and browser flows pass`() = runTest(testDispatcher) {
        val vm = StudyHubViewModel(repository, userPrefs, filterDispatcher = testDispatcher)
        val collector = backgroundScope.launch { vm.uiState.collect {} }
        advanceUntilIdle()

        // Initially empty
        assertEquals(0, vm.uiState.value.totalCount)

        // Add with dangerous URL -> blocked
        vm.openAddModal()
        vm.onModalNameChange("<b>Evil</b> Site")
        vm.onModalUrlChange("javascript:alert(1)")
        vm.saveModal()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.modalState.isVisible)
        assertEquals(UrlValidator.UrlError.DANGEROUS_SCHEME, vm.uiState.value.modalState.urlError)
        assertEquals(0, vm.uiState.value.totalCount)

        // Fix URL and save -> sanitized & persisted
        vm.onModalUrlChange("https://qubit.gt.tc")
        vm.saveModal()
        advanceUntilIdle()
        val afterAdd = vm.uiState.first { it.totalCount == 1 && !it.modalState.isVisible }
        assertFalse(afterAdd.modalState.isVisible)
        assertEquals(1, afterAdd.totalCount)
        assertEquals("Evil Site", afterAdd.sites.first().name)

        // Edit without duplicating
        val saved = afterAdd.sites.first()
        vm.openEditModal(saved)
        vm.onModalNameChange("Qubits Official")
        vm.saveModal()
        advanceUntilIdle()
        val afterEdit = vm.uiState.first { it.sites.firstOrNull()?.name == "Qubits Official" }
        assertEquals(1, afterEdit.totalCount)
        assertEquals("Qubits Official", afterEdit.sites.first().name)

        // Search filter
        vm.onSearchQueryChange("nonexistent")
        advanceUntilIdle()
        assertEquals(0, vm.uiState.first { it.searchQuery == "nonexistent" && it.sites.isEmpty() }.sites.size)
        vm.onSearchQueryChange("qubit")
        advanceUntilIdle()
        assertEquals(1, vm.uiState.first { it.searchQuery == "qubit" && it.sites.size == 1 }.sites.size)
        vm.onSearchQueryChange("")
        advanceUntilIdle()

        // About & Contact toggle
        vm.openAbout()
        advanceUntilIdle()
        assertTrue(vm.uiState.first { it.isAboutVisible }.isAboutVisible)
        vm.closeAbout()
        advanceUntilIdle()
        assertFalse(vm.uiState.first { !it.isAboutVisible }.isAboutVisible)

        // Open safe website in viewer
        vm.openWebsite(afterEdit.sites.first())
        advanceUntilIdle()
        assertNotNull(vm.uiState.first { it.activeBrowserSite != null }.activeBrowserSite)
        vm.closeWebsite()
        advanceUntilIdle()
        assertNull(vm.uiState.first { it.activeBrowserSite == null }.activeBrowserSite)

        // User display name sanitized & saved
        vm.saveUserName("  <script>alert(1)</script>Mariya  ")
        advanceUntilIdle()
        assertEquals("Mariya", vm.uiState.first { it.userName == "Mariya" }.userName)
        assertEquals("Mariya", UserPreferences(context).getUserName())

        collector.cancel()
    }
}
