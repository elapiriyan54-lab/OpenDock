package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.CredentialCipher
import com.example.data.SecureCredentialStore
import com.example.data.StudyHubDatabase
import com.example.data.StudySiteRepository
import com.example.data.UserPreferences
import com.example.ui.StudyHubViewModel
import com.example.util.AutoFillHelper
import com.example.util.AutoFillStatus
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
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OpenDockQaTest {

    private lateinit var context: Context
    private lateinit var db: StudyHubDatabase
    private lateinit var repository: StudySiteRepository
    private lateinit var userPrefs: UserPreferences
    private lateinit var credentialVault: SecureCredentialStore
    private val testDispatcher = StandardTestDispatcher()

    /** Real AES-256-GCM cipher in JVM memory for testing SecureCredentialStore without hardware Keystore. */
    private class JvmAesGcmCipher : CredentialCipher {
        private val key: SecretKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        override fun encrypt(plaintext: ByteArray): ByteArray {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val enc = cipher.doFinal(plaintext)
            return ByteArray(1 + iv.size + enc.size).apply {
                this[0] = iv.size.toByte()
                System.arraycopy(iv, 0, this, 1, iv.size)
                System.arraycopy(enc, 0, this, 1 + iv.size, enc.size)
            }
        }

        override fun decrypt(ciphertext: ByteArray): ByteArray? {
            return runCatching {
                val ivLen = ciphertext[0].toInt() and 0xFF
                val iv = ciphertext.copyOfRange(1, 1 + ivLen)
                val body = ciphertext.copyOfRange(1 + ivLen, ciphertext.size)
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
                cipher.doFinal(body)
            }.getOrNull()
        }
    }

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
        context.getSharedPreferences(SecureCredentialStore.VAULT_PREFS_NAME, Context.MODE_PRIVATE)
            .edit().clear().commit()
        credentialVault = SecureCredentialStore(context, JvmAesGcmCipher())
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
        assertEquals("com.qubits.opendock", context.packageName)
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
        assertEquals(UrlValidator.UrlError.INVALID, UrlValidator.validate("https://.."))
        assertEquals(UrlValidator.UrlError.INVALID, UrlValidator.validate("https://.example.com"))
        assertEquals(UrlValidator.UrlError.INVALID, UrlValidator.validate("https://example.com."))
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
        assertFalse(ImageBase64Util.isSafeBase64Image("data:image/png;base64,"))
        assertFalse(ImageBase64Util.isSafeBase64Image("data:image/png;base64,<script>alert(1)</script>"))
        assertFalse(ImageBase64Util.isSafeBase64Image("data:image/png;base64," + "A".repeat(600_000)))
    }

    // --- 5. Security: Auto-Fill Origin Guard & Encrypted Vault ---
    @Test
    fun `autofill helper enforces exact origin match and blocks redirects`() {
        assertTrue(AutoFillHelper.isExactSameOrigin("https://portal.example.com/login", "https://portal.example.com/dashboard?x=1"))
        assertTrue(AutoFillHelper.isExactSameOrigin("https://portal.example.com:443/a", "https://portal.example.com/b"))
        assertFalse(AutoFillHelper.isExactSameOrigin("https://portal.example.com/login", "http://portal.example.com/login"))
        assertFalse(AutoFillHelper.isExactSameOrigin("https://portal.example.com/login", "https://evil.example.com/login"))
        assertFalse(AutoFillHelper.isExactSameOrigin("https://portal.example.com/login", "https://portal.example.com:8443/login"))
        assertFalse(AutoFillHelper.isExactSameOrigin("https://portal.example.com/login", "https://accounts.google.com/o/oauth2"))
        assertFalse(AutoFillHelper.isExactSameOrigin("https://portal.example.com/login", "javascript:alert(1)"))

        assertEquals(AutoFillStatus.FILLED_CAPTCHA_DETECTED, AutoFillHelper.parseResult("\"filled_captcha_detected\""))
        assertEquals(AutoFillStatus.FILLED_SUBMITTED, AutoFillHelper.parseResult("\"filled_submitted\""))
        assertEquals(AutoFillStatus.NO_PASSWORD_FIELD, AutoFillHelper.parseResult("\"no_password_field\""))

        val script = AutoFillHelper.buildAutoFillScript(
            expectedOrigin = "https://portal.example.com",
            username = "user\"'\\n\u2028",
            password = "p@ss\";</script>\u2029//",
            autoSubmit = false
        )
        assertTrue(script.contains("window.location.origin !== expectedOrigin"))
        assertTrue(script.contains("hasCaptchaOrOtp"))
        assertFalse(script.contains("p@ss\";alert(1)//"))
        assertFalse(script.contains("</script>"))
        assertFalse(script.contains("\u2028"))
        assertFalse(script.contains("\u2029"))
        assertTrue(script.contains("\\u003C\\/script\\u003E"))
    }

    @Test
    fun `secure credential vault encrypts secrets and enforces exact origin`() {
        val secretPassword = "SuperSecret!Password#2026"
        assertTrue(
            credentialVault.saveCredentials(
                siteId = 42L,
                savedUrl = "https://portal.example.com/login",
                username = "student@example.com",
                password = secretPassword
            )
        )
        assertTrue(credentialVault.hasCredentials(42L))

        // Verify raw SharedPreferences does NOT contain plaintext password or username.
        val rawPrefs = context.getSharedPreferences(SecureCredentialStore.VAULT_PREFS_NAME, Context.MODE_PRIVATE)
            .all.values.joinToString()
        assertFalse(rawPrefs.contains(secretPassword))
        assertFalse(rawPrefs.contains("student@example.com"))

        // Exact same origin decrypts cleanly
        val creds = credentialVault.getCredentialsForUrl(42L, "https://portal.example.com/home")
        assertNotNull(creds)
        assertEquals("student@example.com", creds?.username)
        assertEquals(secretPassword, creds?.password)

        // Third-party redirect or protocol downgrade returns null
        assertNull(credentialVault.getCredentialsForUrl(42L, "https://evil.example.com/home"))
        assertNull(credentialVault.getCredentialsForUrl(42L, "http://portal.example.com/home"))

        // Delete removes encrypted entry
        credentialVault.deleteCredentials(42L)
        assertFalse(credentialVault.hasCredentials(42L))
        assertNull(credentialVault.getCredentialsForUrl(42L, "https://portal.example.com/home"))
    }

    // --- 6. Functional & Scalability: 150+ Items CRUD + Pinning + Persistence ---
    @Test
    fun `room database handles 150 websites with pin edit delete and restore`() = runTest {
        for (i in 1..150) {
            repository.addSite("Portal $i", "https://portal$i.example.com", null)
        }
        val allAfterInsert = repository.allSites.first()
        assertEquals(150, allAfterInsert.size)

        val target = allAfterInsert.first { it.name == "Portal 10" }
        repository.setPinned(target.id, true)
        val afterPin = repository.allSites.first()
        assertEquals("Portal 10", afterPin.first().name)
        assertTrue(afterPin.first().isPinned)

        repository.updateSite(afterPin.first(), "Portal 10 Updated", "https://updated10.example.com", null)
        val afterEdit = repository.allSites.first()
        assertEquals(150, afterEdit.size)
        assertEquals("Portal 10 Updated", afterEdit.first { it.id == target.id }.name)

        val deletedItem = afterEdit.first { it.id == target.id }
        repository.deleteSite(deletedItem)
        val afterDelete = repository.allSites.first()
        assertEquals(149, afterDelete.size)
        assertNull(afterDelete.find { it.id == target.id })

        repository.restoreSite(deletedItem)
        val afterRestore = repository.allSites.first()
        assertEquals(150, afterRestore.size)
    }

    // --- 7. End-to-End ViewModel Flows (including Auto-Fill Vault lifecycle) ---
    @Test
    fun `viewmodel add edit delete search about browser and autofill flows pass`() = runTest(testDispatcher) {
        val vm = StudyHubViewModel(repository, userPrefs, credentialVault, filterDispatcher = testDispatcher)
        val collector = backgroundScope.launch { vm.uiState.collect {} }
        advanceUntilIdle()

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

        // Fix URL, enable Auto-Fill, save -> encrypted & password cleared from UI state
        vm.onModalUrlChange("https://qubit.gt.tc")
        vm.onAutoFillToggle(true)
        vm.onAutoFillUsernameChange("mariya@qubit.gt.tc")
        vm.onAutoFillPasswordChange("MySecretPass99!")
        vm.saveModal()
        advanceUntilIdle()
        val afterAdd = vm.uiState.first {
            it.totalCount == 1 && !it.modalState.isVisible && it.sites.first().autoFillEnabled
        }
        assertFalse(afterAdd.modalState.isVisible)
        assertEquals("", afterAdd.modalState.autoFillPassword)
        assertEquals(1, afterAdd.totalCount)
        assertEquals("Evil Site", afterAdd.sites.first().name)
        assertTrue(afterAdd.sites.first().autoFillEnabled)
        assertFalse(afterAdd.sites.first().autoFillAutoSubmit)

        // Vault serves credentials ONLY on exact saved origin
        val site = afterAdd.sites.first()
        assertNotNull(vm.getCredentialsForBrowser(site, "https://qubit.gt.tc/login"))
        assertNull(vm.getCredentialsForBrowser(site, "https://other.site/login"))

        // Edit without re-typing password keeps existing encrypted credentials
        vm.openEditModal(site)
        advanceUntilIdle()
        val editModal = vm.uiState.first { it.modalState.isVisible }.modalState
        assertTrue(editModal.hasExistingCredentials)
        assertEquals("", editModal.autoFillPassword)
        vm.onModalNameChange("Qubits Official")
        vm.saveModal()
        advanceUntilIdle()
        val afterEdit = vm.uiState.first { it.sites.firstOrNull()?.name == "Qubits Official" }
        assertEquals(1, afterEdit.totalCount)
        assertEquals("MySecretPass99!", vm.getCredentialsForBrowser(afterEdit.sites.first(), "https://qubit.gt.tc")?.password)

        // Cross-origin URL edit WITHOUT re-typing password wipes vault & disables Auto-Fill
        val siteBeforeCrossEdit = afterEdit.sites.first()
        vm.openEditModal(siteBeforeCrossEdit)
        vm.onModalUrlChange("https://other-origin.example.com/login")
        vm.saveModal()
        advanceUntilIdle()
        val afterCrossOriginEdit = vm.uiState.first {
            it.sites.firstOrNull()?.url == "https://other-origin.example.com/login" && !it.sites.first().autoFillEnabled
        }
        assertFalse(afterCrossOriginEdit.sites.first().autoFillEnabled)
        assertFalse(credentialVault.hasCredentials(afterCrossOriginEdit.sites.first().id))
        assertNull(vm.getCredentialsForBrowser(afterCrossOriginEdit.sites.first(), "https://other-origin.example.com/login"))

        val afterDisable = afterCrossOriginEdit

        // Delete removes ONLY the chosen site
        vm.openAddModal()
        vm.onModalNameChange("Keep Me Portal")
        vm.onModalUrlChange("https://keep.example.com")
        vm.saveModal()
        advanceUntilIdle()
        val twoSites = vm.uiState.first { it.totalCount == 2 }
        val toRemove = twoSites.sites.first { it.name == "Qubits Official" }
        vm.requestDelete(toRemove)
        vm.confirmDelete()
        advanceUntilIdle()
        val afterTargetedDelete = vm.uiState.first { it.totalCount == 1 }
        assertEquals("Keep Me Portal", afterTargetedDelete.sites.first().name)

        // Restore Qubits Official for remaining search/viewer assertions
        vm.undoDelete(toRemove)
        advanceUntilIdle()
        val restored = vm.uiState.first { it.totalCount == 2 }
        assertTrue(restored.sites.any { it.name == "Qubits Official" })

        // Search filter
        vm.onSearchQueryChange("nonexistent")
        advanceUntilIdle()
        assertEquals(0, vm.uiState.first { it.searchQuery == "nonexistent" && it.sites.isEmpty() }.sites.size)
        vm.onSearchQueryChange("qubit")
        advanceUntilIdle()
        assertEquals(1, vm.uiState.first { it.searchQuery == "qubit" && it.sites.size == 1 }.sites.size)
        vm.onSearchQueryChange("")
        advanceUntilIdle()
        assertEquals(2, vm.uiState.first { it.searchQuery.isEmpty() && it.sites.size == 2 }.sites.size)

        // About & Contact toggle
        vm.openAbout()
        advanceUntilIdle()
        assertTrue(vm.uiState.first { it.isAboutVisible }.isAboutVisible)
        vm.closeAbout()
        advanceUntilIdle()
        assertFalse(vm.uiState.first { !it.isAboutVisible }.isAboutVisible)

        // Open safe website in viewer
        vm.openWebsite(afterDisable.sites.first())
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
