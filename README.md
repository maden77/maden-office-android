# Maden Office Android

Aplikasi Android contoh (Kotlin, MVVM, Room, Jetpack Compose Material 3) dengan
GitHub Actions yang otomatis mem-build **debug APK** dan **release AAB** setiap
push ke `main`.

## Stack

- Kotlin 1.9.25 · AGP 8.7.3 · compileSdk 35 / minSdk 26
- Jetpack Compose + Material 3
- MVVM: `ViewModel` + `StateFlow`, repository layer, Room database
- Unit test JVM (`testDebugUnitTest`)

## Fitur saat ini

- Buat dokumen baru (judul + jenis DOCX / XLSX / PPTX / PDF) lewat dialog
- Buka dokumen dari daftar, isi/ubah teks, tersimpan otomatis ke Room
- Hapus dokumen
- Navigasi list ↔ detail lewat state ViewModel (tanpa library navigasi tambahan)

## Struktur

```
app/src/main/java/com/maden/office/
├─ MainActivity.kt
├─ data/                 # Room entity, DAO, database, repository, injection
└─ ui/
   ├─ theme/             # Compose theme
   └─ documents/          # ViewModel + screen
```

## Build lokal

Tanpa wrapper yang di-commit, gunakan Gradle yang terpasang, lalu buat wrapper:

```bash
gradle wrapper --gradle-version 8.9
./gradlew testDebugUnitTest assembleDebug bundleRelease
```

- APK debug: `app/build/outputs/apk/debug/app-debug.apk`
- AAB release: `app/build/outputs/bundle/release/app-release.aab`

## GitHub Actions

Workflow `.github/workflows/android.yml` (job: *Test · Debug APK · Release AAB*):

1. `testDebugUnitTest`
2. `assembleDebug` → artifact `debug-apk`
3. `bundleRelease` → artifact `release-aab`

> Catatan: AAB yang dihasilkan belum ditandatangani untuk Play Store. Saat siap
> upload ke Google Play, tambahkan keystore sebagai Secrets
> (`KEYSTORE_FILE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`)
> dan konfigurasi signing di `app/build.gradle.kts`.
