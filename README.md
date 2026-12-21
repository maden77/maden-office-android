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

- UI modern: splash animasi, header gradient navy–teal dengan kartu statistik, search pill, filter format, tampilan list/grid, FAB oranye, mode gelap
- Buat dokumen baru (judul + jenis DOCX / XLSX / PPTX / PDF) lewat dialog
- Buka file `.txt` / `.md` lewat Storage Access Framework
- Isi dokumen, tersimpan otomatis ke Room; ekspor sebagai `.txt` dan bagikan (share sheet)
- Pencarian realtime pada judul & isi; kartu menampilkan jenis + waktu terakhir diubah
- Hapus dokumen; navigasi list ↔ detail lewat state ViewModel

## Menandatangani AAB untuk Play Store

Tanpa secret, `bundleRelease` memakai tanda tangan debug agar pipeline selalu hijau.
Untuk AAB produksi:

1. Buat keystore sekali:

```bash
keytool -genkeypair -alias maden -keyalg RSA -keysize 2048 \
  -validity 10000 -keystore release-signing.jks
```

2. Simpan Secrets di repo (Settings → Secrets and variables → Actions):

| Secret | Isi |
| --- | --- |
| `KEYSTORE_BASE64` | `base64 -w0 release-signing.jks` |
| `KEYSTORE_PASSWORD` | password keystore |
| `KEY_ALIAS` | `maden` |
| `KEY_PASSWORD` | password key |

Langkah workflow `Prepare release keystore` otomatis menandatangani `app-release.aab`.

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
3. `bundleRelease` → artifact `release-aab` (lihat bagian penandatanganan di atas)
