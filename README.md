# File Combine Studio

Utilitas desktop portabel berbasis **Java 21 LTS**, **Apache Maven 3.9+**, dan **Swing + FlatLaf** untuk memindai folder/file, memilih file menggunakan checkbox tri-state pada struktur pohon (*tree*), melihat pratinjau hasil gabungan bergaya IDE, menyalin ke clipboard, dan menyimpannya menjadi satu file teks/Markdown. Paket distribusi akhirnya dirakit menjadi **Fat/Uber JAR (`app.jar`)**, **custom minimal JRE (`jre/`) via `jlink`**, serta arsip portabel **`.zip`** lengkap dengan launcher Windows dan Linux/macOS.

---

## Fitur Utama

* **Antarmuka Modern Card-Based (FlatLaf):** Mendukung tema **Dark Mode** (`FlatDarkLaf`) dan **Light Mode** (`FlatLightLaf`) dengan dukungan HiDPI, toolbar terkelompok, tombol aksi utama **Generate** beraksen biru, serta tombol **Copy** dengan umpan balik singkat.
* **File Explorer dengan Checkbox Tri-State:** Mendukung status `CHECKED`, `UNCHECKED`, dan `INDETERMINATE` dengan propagasi turun/naik otomatis, ikon vektor kustom berdasarkan ekstensi file/folder, *search/filter bar*, *expand/collapse* per folder atau menyeluruh, serta menu konteks klik kanan.
* **Dukungan `.gitignore` (`GitIgnoreMatcher`):** Membaca aturan `.gitignore` di folder proyek (komentar `#`, wildcard `*`, `**`, `?`, negasi `!`, serta pola folder `/`), mengabaikan `.git` secara bawaan saat aktif, dan menyediakan toggle **Respect .gitignore** yang memicu pemindaian ulang folder yang sudah dimuat.
* **Preview Output Gabungan Bergaya IDE (`CombinedPreviewPane`):** Menggunakan `JTextPane` + `StyledDocument` dengan nomor baris (*line number gutter*), pewarnaan header `#path`, separator `---`, penanda `[SKIPPED: ...]` / `[ERROR: ...]`, *syntax highlighting* ringan, toggle **Wrap**, dan dropdown **Jump:** untuk melompat antar-file.
* **Penanganan Edge Cases & Statistik Real-Time:** Membaca file teks sebagai UTF-8, mendeteksi file biner via *sniffing* byte nol (`0x00`), menormalisasi pemisah path menjadi `/`, serta menampilkan jumlah file terpilih dan jumlah item yang diabaikan `.gitignore` di status bar.

---

## Tech Stack & Prasyarat

* **Java:** Java 21 LTS (Eclipse Temurin, dengan `javac.exe` dan `jlink.exe`).
* **Build Tool:** Apache Maven 3.9+.
* **UI Framework:** Java Swing + FlatLaf (`3.5.4`). Tidak menggunakan JavaFX, `SwingNode`, atau `JFXPanel`.
* **Packaging Plugins:** `maven-enforcer-plugin`, `maven-clean-plugin`, `maven-shade-plugin`, `exec-maven-plugin` (`jlink`), dan `maven-assembly-plugin`.

---

## Struktur Proyek

```text
file_combine/
├── pom.xml                       # Enforcer, clean jre, Shade Fat JAR, jlink, Assembly ZIP
├── build.bat                     # Build terisolasi JDK 21 + Maven 3.9+
├── run-dev.bat                   # Run cepat dari target/ (pakai java.exe agar log terlihat)
├── README.md                     # Dokumentasi proyek
├── scripts/
│   ├── run.bat                   # Launcher Windows portabel (CRLF, pakai javaw.exe)
│   ├── run.sh                    # Launcher Linux/macOS (LF, executable)
│   └── settings-public.xml       # (Opsional) konfigurasi Maven terisolasi
├── src/
│   ├── assembly/
│   │   └── dist.xml              # Descriptor perakitan ZIP portabel
│   └── main/
│       └── java/
│           └── com/
│               └── filecombine/
│                   ├── App.java
│                   ├── model/
│                   │   ├── CheckState.java
│                   │   ├── FileNodeData.java
│                   │   └── CheckBoxTreeNode.java
│                   ├── service/
│                   │   ├── CombineResult.java
│                   │   ├── FileCombinerService.java
│                   │   ├── FileScannerService.java
│                   │   └── GitIgnoreMatcher.java
│                   └── ui/
│                       ├── CheckBoxTreeCellRenderer.java
│                       ├── CombinedPreviewPane.java
│                       └── MainFrame.java
└── target/                       # [Generated]
    ├── app.jar                   # Fat/Uber JAR tunggal
    ├── jre/                      # Custom minimal JRE hasil jlink
    └── file-combine-1.0.0-portable.zip
```

---

## Konfigurasi Build & IDE

* **Root Package:** Pastikan IDE membuka folder `file_combine/` (yang memuat `pom.xml`) dan menandai `src/main/java` sebagai *Sources Root* agar tidak muncul galat *package mismatch* seperti `main.java.com.filecombine.model`.
* **Isolasi JDK & Maven (`build.bat`):** Mengosongkan `JAVA_TOOL_OPTIONS` dan `_JAVA_OPTIONS`, memverifikasi `javac.exe`, `jlink.exe`, dan `mvn.cmd`, membersihkan `target\jre` lama sebelum `jlink`, lalu menjalankan `mvn -Dtarget.jdk.home="%JAVA_HOME%" clean package`.
* **Catatan `pom.xml`:** Menggunakan `<target.jdk.home>${env.JAVA_HOME}</target.jdk.home>`, `maven-clean-plugin` pada fase `prepare-package`, `maven-shade-plugin` ke `target/app.jar`, `exec-maven-plugin` untuk `jlink`, dan `maven-assembly-plugin` untuk ZIP portabel.

---

## Cara Build & Menjalankan

### 1. Build di Windows
```bat
build.bat
```
Output yang dihasilkan di `target\`:
* `target\app.jar`
* `target\jre\`
* `target\file-combine-1.0.0-portable.zip`

### 2. Mode Development (Windows)
```bat
run-dev.bat
```
Menggunakan `java.exe` agar pesan konsol dan *stack trace* terlihat saat pengembangan.

### 3. Build di Linux / macOS
```sh
export JAVA_HOME=/path/to/jdk-21
mvn clean package -DskipTests
```

### 4. Menjalankan Paket Portabel `.zip`
Ekstrak arsip `.zip` ke direktori tujuan (tidak memerlukan instalasi JDK di mesin target):
* **Windows:** Jalankan `run.bat` (memakai `jre\bin\javaw.exe` dengan fallback ke `javaw.exe` di `PATH`).
* **Linux / macOS:**
  ```sh
  chmod +x run.sh jre/bin/java
  ./run.sh
  ```

---

## Panduan Penggunaan UI

1. **Tambah Sumber:** Klik **Add Folder** atau **Add File** pada toolbar atas untuk memuat satu atau beberapa target secara asinkron.
2. **Filter & `.gitignore`:** Gunakan kotak pencarian di panel *File Explorer* untuk navigasi cepat, dan atur **Respect .gitignore** untuk menyaring ulang folder yang dimuat.
3. **Pilih File:** Centang/hapus centang folder atau file pada *tree*; gunakan **Expand / Collapse** di panel *tree* atau **Expand All / Collapse All** di toolbar.
4. **Generate & Navigasi:** Klik **Generate** untuk menggabungkan file terpilih, lalu gunakan **Jump:**, **Wrap**, atau **Copy** pada panel *Preview Output Gabungan*.
5. **Simpan:** Klik **Save** untuk menyimpan hasil gabungan sebagai `.txt` atau `.md` dengan encoding UTF-8.
6. **Reset:** Klik **Reset** untuk mengosongkan daftar root, *tree*, dan pratinjau.

---

## Format Output Gabungan

Setiap file yang dicentang digabung berurutan dengan format berikut (tanpa separator `---` di akhir file terakhir):

```text
#<relative_or_full_path_dan_nama_file>
<isi file>
---
#<relative_or_full_path_dan_nama_file>
<isi file>
```

---

## Catatan & Keterbatasan

* **File Tambahan di Repositori:** Jika Anda memakai `MainFrame` versi terbaru yang memanggil `searchField`, `resolveMonoFont`, dan `copyPreviewToClipboard(btnCopy)`, pastikan seluruh *helper* tersebut sudah ada di `MainFrame.java`, serta sertakan `CombineResult.java` (record `content`, `processedCount`, `binaryOrSkippedCount`) di paket `com.filecombine.service`.
* **Aturan `.gitignore`:** `GitIgnoreMatcher` membaca `.gitignore` di akar folder yang dipindai dan mendukung pola umum (`#`, `!`, `/`, `*`, `**`, `?`); aturan `.gitignore` bersarang di sub-folder belum tercakup secara terpisah.
* **Syntax Highlighting:** Pewarnaan di `CombinedPreviewPane` bersifat ringan berbasis regex untuk sintaks umum (bukan parser bahasa penuh).
* **Lintas-OS JRE:** `jlink` menghasilkan runtime untuk arsitektur/OS host tempat build dijalankan, sehingga paket ZIP paling tepat didistribusikan per target OS.

*(Catatan: `file-combine-<ver>-<os>.zip` pada spesifikasi awal selaras dengan artefak ZIP portabel yang dihasilkan oleh konfigurasi `pom.xml` saat ini.)*