# Maden Office Android

Prototipe aplikasi **office lokal untuk Android** yang ditulis dengan Kotlin, Jetpack Compose, MVVM sederhana, dan Room. Aplikasi ini menyimpan dokumen di perangkat, tidak memerlukan akun, dan tidak menyinkronkan data ke cloud.

> **Status jujur:** ini adalah aplikasi Android buatan sendiri yang terinspirasi kategori office, **bukan port** dari `ONLYOFFICE/DesktopEditors`, **bukan** Microsoft Office, dan belum memakai engine rendering dokumen profesional. Kode sumber ONLYOFFICE DesktopEditors berbasis desktop dan tidak menyediakan kode Gradle/Android untuk di-build menjadi APK.

![Android CI](https://github.com/maden77/maden-office-android/actions/workflows/android.yml/badge.svg)

## Ringkasan singkat

- Bahasa: Kotlin 1.9.25, JVM target Java 17
- UI: Jetpack Compose + Material 3, BOM Compose 2024.12.01
- Arsitektur: satu modul `:app`, `ViewModel` + `StateFlow`, repository, Room
- Database: Room 2.6.1, database lokal `maden-office.db`
- Min SDK 26, compile/target SDK 35, AGP 8.7.3, Gradle 8.9 di CI
- Versi saat ini `versionName 1.0.0`, `versionCode 1`; build rilis belum memakai minify/obfuscation
- CI: GitHub Actions menjalankan unit test, `assembleDebug`, dan `bundleRelease`

## Yang benar-benar sudah berjalan

### Manajemen dokumen

- Daftar dokumen lokal dengan pencarian judul/isi pada daftar utama.
- Filter chip berdasarkan jenis internal: `DOCX`, `XLSX`, `PPTX`, `PDF`, `SHEET`, `SLIDE`, `TXT`.
- Navigasi bawah: Terbaru, Folder, Favorit, Sampah, Pengaturan.
- Folder lokal, tandai favorit, pindahkan dokumen ke folder, rename, duplikat.
- Sampah berupa soft delete: dokumen dapat dipulihkan atau dihapus permanen.
- Mode gelap diubah dari layar Pengaturan; saat ini hanya berlaku selama sesi aplikasi.
- Data dokumen utama disimpan otomatis ke Room saat diubah.

### Editor teks

- Editor ini terbuka untuk dokumen teks serta label `DOCX`/`XLSX`/`PPTX` yang baru dibuat.
- Toolbar ringan untuk tombol `B`, `I`, `U`, `H1`, dan `H2`; masing-masing menyisipkan penanda markdown.
- Mode pratinjau markdown sederhana untuk `#`, `##`, `**tebal**`, `*miring*`, dan `__garis bawah__`.
- Ekspor isi teks sebagai file `.txt` lewat Storage Access Framework.
- Bagikan isi dokumen sebagai teks melalui Android share sheet.

### Sheet lokal

- Editor grid sederhana berukuran 8 baris × 6 kolom.
- Data sheet disimpan sebagai teks CSV di dalam Room, bukan file `.xlsx` asli.
- Impor file CSV dan ekspor CSV.
- Statistik lokal: jumlah sel angka, total/SUM, dan rata-rata.
- Belum ada formula `=A1+B1`, format sel, warna, grafik, freeze pane, atau banyak sheet.

### Slide lokal

- Presentasi berbasis halaman geser (`HorizontalPager`).
- Tambah slide, hapus slide (minimum satu slide), edit judul dan isi.
- Data slide disimpan dengan codec teks sendiri di Room.
- Ekspor hasil slide menjadi HTML sederhana.
- Belum ada animasi, transisi, gambar, catatan pembicara, master slide, atau ekspor `.pptx`.

### PDF

- Mengimpor PDF lewat SAF dan menyalinnya ke folder privat aplikasi.
- Melihat PDF memakai `PdfRenderer` Android; render dibatasi 18 halaman pertama dengan bitmap hemat memori agar tidak mudah OOM.
- Log crash terakhir disimpan lokal dan dapat dibagikan dari tab Pengaturan.
- Belum bisa membuat, mengedit, memberi anotasi, atau mengisi formulir PDF.

### Impor dokumen Office ringan

- `.docx`: mengekstrak teks dari `word/document.xml`.
- `.xlsx`: mengekstrak teks bersama dari `xl/sharedStrings.xml`; angka, rumus, dan string inline tidak diproses.
- `.txt`, `.md`, `.csv`: dibaca sebagai teks/CSV sesuai fitur di atas.

Ekstraksi ini hanya mengambil teks. Gambar, tabel, gaya, warna, rumus, grafik, tata letak halaman, dan properti dokumen tidak dipulihkan.

## Batasan yang penting dibaca

| Area | Yang belum dilakukan |
| --- | --- |
| Format Office asli | Tidak membuat atau menulis `.docx`, `.xlsx`, atau `.pptx` yang valid secara penuh. |
| Render layout | Tidak mereproduksi tata letak profesional seperti ONLYOFFICE/Microsoft Office. |
| Spreadsheet | Tidak mendukung formula spreadsheet, format sel, format angka, banyak sheet, atau grafik. |
| Presentasi | Tidak membuat `.pptx`; ekspor yang tersedia baru HTML sederhana. |
| PDF | Hanya membaca/melihat; tidak mengedit atau membuat PDF. |
| Kolaborasi | Tidak ada akun, login cloud, sinkronisasi real-time, komentar, track changes, atau co-editing. |
| Engine server | Tidak memakai ONLYOFFICE Document Server, DocsAPI, konektor cloud, atau lisensi engine eksternal. |
| Keandalan data | Room masih memakai `fallbackToDestructiveMigration()`; perubahan schema pada versi awal dapat menghapus data lokal saat upgrade. |
| Memori PDF | File besar hanya menampilkan halaman awal; render semua halaman resolusi tinggi belum didukung. |
| Keamanan rilis | Belum ada konfigurasi keystore produksi; AAB default ditandatangani debug key jika secret tidak diisi. |

Arti label jenis pada dialog “Baru”:

- `SHEET` dan `SLIDE` memiliki editor khusus di aplikasi.
- `DOCX`, `XLSX`, dan `PPTX` baru dibuka sebagai editor teks; label ini belum berarti file Office asli.
- `PDF` baru yang kosong belum menjadi PDF; tampilan PDF hanya berfungsi setelah file PDF diimpor.
- Impor `.docx`/`.xlsx` menyimpan teks ekstraksi, bukan salinan format aslinya.

## Struktur proyek

```text
app/src/main/java/com/maden/office/
├─ MainActivity.kt
├─ data/
│  ├─ AppDatabase.kt          # Room database, version 3
│  ├─ Document.kt             # DocumentEntity, FolderEntity
│  ├─ DocumentDao.kt
│  ├─ FolderDao.kt
│  ├─ DocumentRepository.kt
│  ├─ Injection.kt
│  ├─ MarkdownText.kt          # render markdown ringan
│  ├─ OfficeCodecs.kt         # CSV sheet dan codec slide
│  └─ OfficeTextReader.kt      # ekstrak teks DOCX/XLSX
└─ ui/
   ├─ SplashScreen.kt
   ├─ theme/
   └─ documents/
      ├─ DocumentsViewModel.kt
      ├─ DocumentsScreen.kt
      ├─ DocumentDetailScreen.kt
      ├─ SheetEditorScreen.kt
      ├─ SlidesScreen.kt
      └─ PdfViewerScreen.kt
```

Pengujian unit ada di `app/src/test/java/com/maden/office/` dan mencakup alur ViewModel dasar serta codec sheet/slide. CI belum menjalankan instrumentation test atau emulator.

## Build dan artifacts

Persyaratan lokal:

- JDK 17
- Android SDK dengan platform `android-35` dan `build-tools;35.0.0`
- Gradle 8.9 atau membuat wrapper lokal

```bash
gradle wrapper --gradle-version 8.9
./gradlew testDebugUnitTest
./gradlew assembleDebug
./gradlew bundleRelease
```

Output:

- Debug APK: `app/build/outputs/apk/debug/app-debug.apk`
- Release AAB: `app/build/outputs/bundle/release/app-release.aab`

Debug APK memakai suffix `.debug` dan cocok untuk instalasi langsung ke HP. AAB adalah format untuk Google Play Console dan tidak diinstal langsung seperti APK.

## Konfigurasi tanda tangan rilis

Tanpa secret GitHub, `bundleRelease` memakai tanda tangan debug supaya pipeline tetap hijau. AAB itu **belum siap untuk upload produksi Play Console**.

Untuk rilis produksi, buat keystore terlebih dahulu:

```bash
keytool -genkeypair -alias maden -keyalg RSA -keysize 2048 \
  -validity 10000 -keystore release-signing.jks
```

Kemudian simpan secret berikut di repository:

| Secret | Isi |
| --- | --- |
| `KEYSTORE_BASE64` | Hasil `base64 -w0 release-signing.jks` |
| `KEYSTORE_PASSWORD` | Password keystore |
| `KEY_ALIAS` | `maden` |
| `KEY_PASSWORD` | Password key |

Workflow `Prepare release keystore (optional)` akan mendekode keystore tersebut sebelum menjalankan `bundleRelease`.

## GitHub Actions

Workflow `.github/workflows/android.yml` berjalan pada push ke `main`, pull request, atau manual dispatch. Langkah utama:

1. Checkout source.
2. Setup Temurin JDK 17 dan Gradle 8.9.
3. Pasang/accept Android SDK platform 35.
4. `gradle testDebugUnitTest`.
5. `gradle assembleDebug` → artifact `debug-apk`.
6. `gradle bundleRelease` → artifact `release-aab`.
7. Upload laporan unit test sebagai artifact `test-report`.

## Arah pengembangan yang realistis

Berdasarkan keterbatasan saat ini, peningkatan paling masuk akal adalah:

1. Migrasi Room yang aman dan opsi ekspor/backup data lokal.
2. Formula spreadsheet dasar, format sel, dan dukungan banyak sheet.
3. Editor teks yang lebih kaya: undo/redo, daftar, alignment, dan warna teks.
4. Ekspor PDF sederhana dari dokumen teks dan navigasi halaman PDF yang lebih baik.
5. Integrasi library atau engine dokumen yang lebih berat bila ukuran APK dan keandalan sudah dipertimbangkan.
6. Keystore produksi, penomoran versi yang konsisten, migrasi Room yang aman, serta instrumentation test untuk UI penting.
