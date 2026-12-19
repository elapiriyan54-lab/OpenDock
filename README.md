# OpenDock by Qubits

> **Universal Multi-Website Launcher for Students & Professionals**

OpenDock is a fast, dark-mode Android launcher built with **Kotlin & Jetpack Compose** by **Qubits**, designed to keep all your study portals, course dashboards, documentation, and essential web tools organized in one distraction-free place.

> **Note:** This repository is a **native Android project** (Kotlin + Jetpack Compose + Room). GitHub Actions compiles the `.apk` directly with Gradle—no web wrapper required. A reference `capacitor.config.json` is also included below if you ever wrap a separate web build.

---

## Download APK

Get the latest ready-to-install Android APK directly from the **GitHub Releases** page:

**[Download Latest OpenDock APK](../../releases/latest)**

### 3-Step Android Installation
1. Open the **[Releases page](../../releases/latest)** on your Android phone and tap the `.apk` file to download it.
2. When the download finishes, tap the `.apk` file. If Android prompts you, enable **Allow from this source** under *Install unknown apps*.
3. Tap **Install**, then open **OpenDock** from your home screen.

---

## Features

- **Unlimited Saved Portals** — Add, edit, pin (champagne-gold highlight), and delete as many websites as you need with instant smooth scrolling.
- **Custom Logo Uploads** — Pick PNG, JPG, or WebP logos with the zero-permission Android Photo Picker; images are compressed locally as Base64 with live preview and cached rendering.
- **Instant Local Persistence** — All websites, logos, pin states, and display name settings persist offline on-device via Room SQLite.
- **Fast Search & Filtering** — Filter 100+ saved portals, units, or domains effortlessly off the main thread.
- **Built-in Web Viewer** — Tap **Go** to launch any site in a full-screen viewer with back navigation, live progress bar, reload, and an **Open in External Browser** fallback.
- **Security & Input Safety** — Strictly allows `http://` and `https://` URLs (blocking `javascript:`, `data:`, `file:`, `intent:`, and malformed links), sanitizes user-entered names, locks down WebView local file access, and restricts logo MIME types and file sizes.
- **Luxury Obsidian UI** — Matte obsidian `#0B0D12` surfaces, subtle cyan/indigo/champagne-gold accents, glowing gradient pill buttons, and a dedicated **About & Contact** view.

---

## Screenshots

| Main Launcher | Add / Edit Website | About & Contact |
| :---: | :---: | :---: |
| ![Main Launcher Placeholder](docs/screenshots/launcher.png) | ![Add Website Placeholder](docs/screenshots/add-website.png) | ![About & Contact Placeholder](docs/screenshots/about.png) |

*(Add captured screenshots under `docs/screenshots/` to display them here.)*

---

## Project Configuration & Automated Builds

- **App Name:** `OpenDock`
- **Package ID:** `com.qubits.opendock`
- **Min SDK:** Android 7.0 (API 24)
- **Target / Compile SDK:** API 37
- **CI/CD Workflow:** `.github/workflows/build-apk.yml`

Every push to `main`, `v*` tag, or manual **Run workflow** trigger automatically:
1. Runs the unit and Robolectric QA test suite (`./gradlew :app:testDebugUnitTest`).
2. Builds the Android APK (signed **release** APK when GitHub Secrets are configured, otherwise an installable **debug** APK).
3. Uploads the `.apk` as a downloadable **GitHub Actions Artifact**.
4. Publishes the `.apk` straight to **GitHub Releases** as the latest release.

### Optional: Enable Signed Release APKs in GitHub Actions
Add these three repository secrets under **Settings → Secrets and variables → Actions**:

| Secret Name | Value |
| :--- | :--- |
| `KEYSTORE_BASE64` | Base64-encoded contents of your release `.jks` keystore (`base64 -w 0 my-upload-key.jks`) |
| `STORE_PASSWORD` | Keystore password |
| `KEY_PASSWORD` | Key password (alias: `upload`) |

### Local Native Build Commands
```bash
# Run QA & security test suite
./gradlew :app:testDebugUnitTest

# Build debug APK
./gradlew :app:assembleDebug
```
Output APK path: `app/build/outputs/apk/debug/app-debug.apk`

---

## Optional: Capacitor Web Wrapper Reference

If you ever want to wrap a separate web version of OpenDock (`dist/`) using Capacitor, this repository includes a pre-configured `capacitor.config.json` (`com.qubits.opendock`):

```bash
npm install @capacitor/core @capacitor/cli @capacitor/android
npx cap add android
npm run build
npx cap sync android
cd android && ./gradlew assembleDebug
```

Ensure `android/app/src/main/AndroidManifest.xml` includes:
```xml
<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
```

---

## Brand & Credits

- **Founder & Lead Developer:** Mariyaseelan Ezhappiriyan
- **Company:** Qubits (Software & Hardware Solutions)
- **Website:** [https://qubit.gt.tc](https://qubit.gt.tc)
- **Support:** `0788711637` | [qubit.lanka.it@gmail.com](mailto:qubit.lanka.it@gmail.com)
- **Location:** Barathipuram, Kilinochchi

© 2026 Qubits. All rights reserved.
