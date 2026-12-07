# GemVoice — Aplikasi Invoice Kios Batu Akik

Aplikasi Android native (100% Java + SQLite bawaan Android) untuk mencatat transaksi jasa di kios batu akik, membuat nomor invoice otomatis, mengirimkan invoice ke WhatsApp pelanggan lewat tautan `wa.me` tanpa API berbayar, serta merekap data pelanggan dan pendapatan harian maupun bulanan.

Proyek ini dibuat untuk pemakaian harian pemilik kios sekaligus sebagai projek UAS mata kuliah **Pemrograman Berorientasi Obyek (Java)** di D4 Teknik Informatika PENS.

---

## Fitur Utama (MVP F1–F6)

| Kode | Fitur | Ringkasan |
| --- | --- | --- |
| **F1** | Input Transaksi | Pilih pelanggan lama dari saran nama atau ketik pelanggan baru, No. WA opsional, tambah 1 atau lebih jasa (harga dasar terisi otomatis dan bisa diubah per pesanan, catatan opsional), total & tanggal otomatis, hapus item dengan Snackbar **Urungkan** |
| **F2** | Buat Invoice Otomatis | Nomor invoice dibuat otomatis dengan format `INV-YYYYMMDD-XXX` dalam satu database transaction bersama seluruh rincian jasa |
| **F3** | Kirim Invoice ke Pelanggan | Satu tombol utama yang selalu aktif. Bila ada nomor WA: **Kirim ke WA** membuka `https://wa.me/628xxx?text=...` dengan pesan invoice rapi. Bila tidak ada: **Tunjukkan ke Pelanggan** menampilkan invoice layar penuh dengan huruf besar |
| **F4** | Data Pelanggan | Daftar pelanggan, pencarian berdasarkan nama atau no. WA (`08xxx` / `628xxx`), ubah data pelanggan, dan riwayat transaksi per pelanggan untuk kirim ulang invoice |
| **F5** | Rekap Pendapatan | Ringkasan pendapatan **Hari Ini** dan **Bulan Ini**, navigasi tanggal/bulan (termasuk pemilih tanggal dan pemilih bulan/tahun), serta daftar transaksi pada periode terpilih |
| **F6** | Kelola Jasa | Tambah, ubah, **Sembunyikan** (`aktif = 0`, tidak menghapus riwayat invoice lama) dengan tombol **Urungkan**, dan **Tampilkan** kembali jenis jasa serta harga dasarnya. Menambah jasa dengan nama jasa yang disembunyikan otomatis menampilkannya lagi dengan harga baru, tanpa error duplikat |
| **Opsional** | Status Pesanan & Uang Muka (DP) | Lacak status **Dikerjakan / Selesai / Diambil** (termasuk daftar *Pesanan belum diambil* di Beranda), catat **Uang Muka (DP)** dengan hitung **Sisa Pembayaran** otomatis, tombol **Tandai Lunas**, serta rincian DP/Sisa otomatis di pesan WhatsApp |
| **Opsional** | Grafik Pendapatan Bulanan | Grafik batang *"Pendapatan per bulan, 6 bulan terakhir"* di layar Pendapatan (digambar langsung di `Canvas`, mendukung `DayNight`, tanpa library tambahan) |
| **Opsional** | Ekspor Rekap CSV & PDF | Ekspor rekap pendapatan bulanan ke **CSV** (UTF-8 BOM, rapi di Excel) dan **PDF A4** (via `android.graphics.pdf.PdfDocument`) lewat Storage Access Framework |
| **Opsional** | Backup & Restore Database | Simpan cadangan file `invoice_akik.db` dan pulihkan kembali dengan validasi header SQLite, integrity check (`PRAGMA quick_check`), dan pengecekan 4 tabel utama |

### Layar Aplikasi

Navigasi bawah (`BottomNavigationView` dengan label selalu tampil) terdiri dari 3 menu utama:

1. **Beranda** — Ringkasan pendapatan hari ini, tombol teks **Atur Jasa** di pojok kanan atas, tombol utama **+ Transaksi Baru**, daftar **Pesanan belum diambil** (bila ada), dan 5 transaksi terakhir.
2. **Form Transaksi** — Input cepat 1 layar dengan pemisah ribuan otomatis (`250.000`), pilihan status pesanan, uang muka (DP) opsional dengan pratinjau sisa pembayaran, validasi lengkap, dan pencegahan simpan ganda.
3. **Detail Invoice** — Nomor invoice, tanggal, data pelanggan, rincian jasa + catatan, total + rincian DP/sisa, tombol ubah status (**Dikerjakan / Selesai / Diambil**), tombol **Tandai Lunas**, satu tombol utama yang selalu aktif (**Kirim ke WA** berwarna hijau WA `#15803D`, atau **Tunjukkan ke Pelanggan** bila tidak ada nomor WA), serta **Kembali ke Beranda**.
4. **Pelanggan** & **Riwayat Pelanggan** — Pencarian pelanggan, jumlah transaksi per pelanggan, edit data pelanggan, dan daftar riwayat transaksi.
5. **Pendapatan** — Rekap harian/bulanan dengan pemilih periode, grafik batang 6 bulan terakhir, tombol **Ekspor CSV** & **Ekspor PDF**, ringkasan sisa pembayaran belum lunas, dan daftar transaksi.
6. **Atur Jasa** — Manajemen daftar jasa awal (*Buat cincin*, *Patri*, *Cuci*, *Patri + cuci*), jasa tambahan, **Profil Kios** (ubah nama & alamat kios langsung di HP), serta **Cadangan Database** (*Backup & Restore* `.db`).

### Desain Tampilan

Desain UI/UX dibuat di Figma (*GemVoice UI/UX*) dengan nuansa krem hangat dan aksen coklat tanah, dipadukan dengan hijau giok dari PRD.

| Peran | Warna | Dipakai untuk |
| --- | --- | --- |
| Hijau giok | `#2F5D50` | Tombol utama, nilai pendapatan, item aktif di navigasi |
| Latar krem | `#FBF6EE` / `#F3E7D3` | Latar layar, header, chip status |
| Coklat tanah | `#B98668` / `#6B4A3A` | Tombol outline, status pesanan terpilih, judul bagian |
| Hijau WA | `#15803D` | Khusus tombol **Kirim ke WA** |

Logo aplikasi berupa **cincin batu akik hijau giok dengan struk invoice**, tersedia sebagai ikon adaptif (termasuk ikon bertema Android 13+) dan ikon PNG untuk Android 7.x. Tema `DayNight` tetap mengikuti pengaturan HP; mode gelap memakai versi hangat dari palet yang sama.

---

## Penerapan Konsep OOP

Keempat pilar OOP diterapkan langsung pada arsitektur inti aplikasi dalam hierarki **Model (`Entitas`)**, **Akses Database (`BaseDao`)**, **Pengirim Invoice (`PengirimInvoice`)**, dan **Penyekspor Rekap (`PenyeksporRekap`)**.

| Konsep OOP | Lokasi di Kode | Penjelasan |
| --- | --- | --- |
| **Encapsulation** | `model/Pelanggan.java`, `model/Jasa.java`, `model/DetailTransaksi.java`, `model/Transaksi.java`, `model/StatusPesanan.java`, `model/RekapBulanan.java` | Seluruh atribut `private` dan diakses melalui getter/setter dengan validasi domain (`setHarga()` menolak `<= 0`, `setNama()` menolak kosong, `setNoWa()` menormalisasi `08xxx` ke `628xxx`, `setUangMuka()` menolak negatif dan `isValid()` menolak `uangMuka > total`, `getItems()` mengembalikan `Collections.unmodifiableList(...)`). |
| **Inheritance** | `Pelanggan`, `Jasa`, `Transaksi`, `DetailTransaksi` `extends Entitas`; `PelangganDao`, `JasaDao`, `TransaksiDao` `extends BaseDao<T>` | Atribut `id`, method `isBaru()`, serta operasi CRUD umum (`simpan`, `cariById`, `semua`, `hapus`) ditulis sekali di kelas induk. |
| **Polymorphism** | `Entitas.isValid()`, `PengirimInvoice` (`getLabelTombol()`, `getWarnaLatarTombol()`, `getWarnaTeksTombol()`, `getKeteranganTombol()`, `kirim(Invoice)`) di `WhatsAppSender` dan `LayarSender`, serta `PenyeksporRekap.ekspor(OutputStream, RekapBulanan)` (`CsvRekapExporter`, `PdfRekapExporter`) | Method yang sama berperilaku berbeda sesuai kelas konkretnya. `DetailInvoiceActivity` memilih pengirim **sekali** saat layar dibuka; label, warna, keterangan, dan aksi tombol utama semuanya diambil dari objek itu, tanpa `if` lagi saat tombol ditekan. `PendapatanFragment` memanggil `penyekspor.ekspor(out, rekap)` tanpa bercabang pada formatnya. |
| **Abstraction** | Abstract class `Entitas`, abstract class `BaseDao<T>`, interface `PengirimInvoice`, interface `PenyeksporRekap` | Kontrak menetapkan *apa* yang wajib tersedia (`isValid()`, mapping `dariCursor()`/`keContentValues()`, `kirim()`, `ekspor()`), sementara implementasi *bagaimana* ditulis di kelas turunan. |
| **Composition** | `Transaksi` memiliki `List<DetailTransaksi>`; `Invoice` menggabungkan `Transaksi` + `Pelanggan`; `RekapBulanan` merangkum daftar `Transaksi` | Total transaksi dihitung dari seluruh item melalui `hitungTotal()` dan sisa pembayaran melalui `getSisaPembayaran()`, bukan diketik manual. |

### Contoh Polymorphism di `DetailInvoiceActivity`

```java
// Satu-satunya tempat keputusan WA atau layar dibuat
private PengirimInvoice buatPengirimInvoice() {
    if (invoice.bisaDikirimKeWa()) {
        return new WhatsAppSender(this, formatter, () -> {
            transaksiDao.tandaiTerkirimWa(invoice.getTransaksi().getId());
            invoice.getTransaksi().setStatusKirimWa(true);
        });
    }
    return new LayarSender(this, formatter);
}

// Tombol utama diatur sepenuhnya dari objek pengirim
PengirimInvoice pengirim = buatPengirimInvoice();
tombolUtama.setText(pengirim.getLabelTombol());
tombolUtama.setBackgroundTintList(
        ContextCompat.getColorStateList(this, pengirim.getWarnaLatarTombol()));
tombolUtama.setTextColor(
        ContextCompat.getColorStateList(this, pengirim.getWarnaTeksTombol()));
tombolUtama.setOnClickListener(v -> pengirim.kirim(invoice));   // tanpa if lagi
```

Menambah cara kirim lain di masa depan (misalnya `PdfSender`) cukup dengan membuat class baru yang meng-implement `PengirimInvoice`, tanpa mengubah `DetailInvoiceActivity` selain di `buatPengirimInvoice()`.

### Class Diagram

```mermaid
classDiagram
    class Entitas {
        <<abstract>>
        -long id
        +getId() long
        +setId(long) void
        +isBaru() boolean
        +isValid()* boolean
    }

    class StatusPesanan {
        <<enumeration>>
        DIKERJAKAN
        SELESAI
        DIAMBIL
        +getKode() String
        +getLabel() String
    }

    class Pelanggan {
        -String nama
        -String noWa
        -String createdAt
        +punyaNoWa() boolean
        +isValid() boolean
    }

    class Jasa {
        -String namaJasa
        -long hargaDasar
        -boolean aktif
        +isValid() boolean
    }

    class DetailTransaksi {
        -long idTransaksi
        -long idJasa
        -String namaJasa
        -long harga
        -String catatan
        +isValid() boolean
    }

    class Transaksi {
        -String noInvoice
        -long idPelanggan
        -String tanggal
        -boolean statusKirimWa
        -StatusPesanan statusPesanan
        -long uangMuka
        -long total
        -List~DetailTransaksi~ items
        +tambahItem(DetailTransaksi) void
        +hapusItem(int) DetailTransaksi
        +hitungTotal() long
        +getSisaPembayaran() long
        +isLunas() boolean
        +lunasi() void
        +isValid() boolean
    }

    class Invoice {
        -Transaksi transaksi
        -Pelanggan pelanggan
        +bisaDikirimKeWa() boolean
    }

    Entitas <|-- Pelanggan
    Entitas <|-- Jasa
    Entitas <|-- DetailTransaksi
    Entitas <|-- Transaksi
    Transaksi --> StatusPesanan
    Transaksi "1" *-- "1..*" DetailTransaksi
    Invoice --> Transaksi
    Invoice --> Pelanggan

    class BaseDao~T~ {
        <<abstract>>
        #DatabaseHelper helper
        +simpan(T) long
        +cariById(long) T
        +semua() List~T~
        +hapus(long) boolean
    }

    class PelangganDao {
        +cari(String) List~Pelanggan~
        +cariSama(String, String) Pelanggan
        +semuaJumlahTransaksi() Map~Long, Long~
    }

    class JasaDao {
        +semuaAktif() List~Jasa~
        +semuaUrutAktif() List~Jasa~
        +cariByNama(String) Jasa
        +sembunyikan(long) void
        +tampilkanLagi(long) void
    }

    class TransaksiDao {
        +simpanBaru(Transaksi, Pelanggan) Transaksi
        +cariLengkap(long) Transaksi
        +belumDiambil() List~Transaksi~
        +padaHari(String) List~Transaksi~
        +padaBulan(String) List~Transaksi~
        +totalPerBulan(String, String) Map~String, Long~
        +ubahStatusPesanan(long, StatusPesanan) void
        +lunasi(long) void
        +tandaiTerkirimWa(long) void
    }

    BaseDao <|-- PelangganDao
    BaseDao <|-- JasaDao
    BaseDao <|-- TransaksiDao

    class PengirimInvoice {
        <<interface>>
        +getLabelTombol() String
        +getWarnaLatarTombol() int
        +getWarnaTeksTombol() int
        +getKeteranganTombol() String
        +kirim(Invoice) void
    }

    class WhatsAppSender {
        +getLabelTombol() String
        +getWarnaLatarTombol() int
        +getWarnaTeksTombol() int
        +getKeteranganTombol() String
        +kirim(Invoice) void
    }

    class LayarSender {
        +getLabelTombol() String
        +getWarnaLatarTombol() int
        +getWarnaTeksTombol() int
        +getKeteranganTombol() String
        +kirim(Invoice) void
    }

    PengirimInvoice <|.. WhatsAppSender
    PengirimInvoice <|.. LayarSender

    class PenyeksporRekap {
        <<interface>>
        +getMimeType() String
        +getEkstensi() String
        +ekspor(OutputStream, RekapBulanan) void
    }

    class CsvRekapExporter {
        +ekspor(OutputStream, RekapBulanan) void
    }

    class PdfRekapExporter {
        +ekspor(OutputStream, RekapBulanan) void
    }

    PenyeksporRekap <|.. CsvRekapExporter
    PenyeksporRekap <|.. PdfRekapExporter
```

---

## Skema Database (SQLite)

Dikelola melalui `DatabaseHelper` (`SQLiteOpenHelper`, versi skema 2 dengan migrasi aman `ALTER TABLE`) dengan `db.setForeignKeyConstraintsEnabled(true)` di `onConfigure()` dan penyimpanan atomik (`beginTransaction` / `setTransactionSuccessful` / `endTransaction`) di `TransaksiDao.simpanBaru()`.

```mermaid
erDiagram
    PELANGGAN ||--o{ TRANSAKSI : memiliki
    TRANSAKSI ||--|{ DETAIL_TRANSAKSI : berisi
    JASA ||--o{ DETAIL_TRANSAKSI : digunakan_pada

    PELANGGAN {
        INTEGER id_pelanggan PK
        TEXT nama
        TEXT no_wa
        TEXT created_at
    }
    JASA {
        INTEGER id_jasa PK
        TEXT nama_jasa UK
        INTEGER harga_dasar
        INTEGER aktif
    }
    TRANSAKSI {
        INTEGER id_transaksi PK
        TEXT no_invoice UK
        INTEGER id_pelanggan FK
        INTEGER total
        TEXT tanggal
        INTEGER status_kirim_wa
        TEXT status_pesanan
        INTEGER uang_muka
    }
    DETAIL_TRANSAKSI {
        INTEGER id_detail PK
        INTEGER id_transaksi FK
        INTEGER id_jasa FK
        INTEGER harga
        TEXT catatan
    }
```

---

## Struktur Proyek

```text
GemVoice/
└── app/src/
    ├── main/java/com/shevanka/invoiceakik/
    │   ├── model/      # Entitas, Pelanggan, Jasa, Transaksi, DetailTransaksi, Invoice,
    │   │               # StatusPesanan, RekapBulanan, ProfilKios
    │   ├── database/   # DatabaseHelper, BaseDao, PelangganDao, JasaDao, TransaksiDao,
    │   │               # ProfilKiosStore
    │   ├── service/    # PengirimInvoice, WhatsAppSender, LayarSender, InvoiceFormatter,
    │   │               # PenyeksporRekap, CsvRekapExporter, PdfRekapExporter, DatabaseBackupService
    │   ├── ui/         # MainActivity, BerandaFragment, PelangganFragment, PendapatanFragment,
    │   │               # FormTransaksiActivity, DetailInvoiceActivity, RiwayatPelangganActivity,
    │   │               # KelolaJasaActivity, PelangganAdapter, BarisTransaksiBinder,
    │   │               # GrafikPendapatanView, PemisahRibuanWatcher
    │   └── util/       # FormatRupiah, NomorInvoiceUtil, NomorWaUtil, TanggalUtil
    └── test/java/com/shevanka/invoiceakik/
        ├── model/      # TransaksiTest
        ├── service/    # InvoiceFormatterTest, RekapDanBackupTest
        └── util/       # FormatDanNomorInvoiceTest, NomorWaUtilTest
```

---

## Cara Kustomisasi, Build, dan Instalasi

### Prasyarat

- **JDK 17** atau **JDK 21** (`compileOptions` menargetkan Java 17)
- **Android SDK** (`compileSdk 35`, `minSdk 24` / Android 7.0+)
- **Android Studio** (opsional, direkomendasikan untuk emulator & Database Inspector)

### 1. Ubah Nama & Alamat Kios

Nama dan alamat kios bisa diubah **langsung di dalam aplikasi** lewat menu **Beranda → Atur Jasa → Profil Kios → Ubah Profil Kios** tanpa perlu rebuild APK. Nilai bawaannya juga dapat disesuaikan di `GemVoice/app/src/main/res/values/strings.xml`:

```xml
<string name="nama_kios">Kios Batu Akik</string>
<string name="alamat_kios">Jl. Contoh No. 1</string>
```

Nilai ini otomatis muncul pada pesan invoice WhatsApp dan laporan bulanan CSV/PDF.

### 2. Build APK & Jalankan Unit Test

Dari folder `GemVoice/`:

**Windows (PowerShell / CMD):**
```bat
gradlew.bat testDebugUnitTest assembleDebug
```

**Linux / macOS:**
```bash
sh ./gradlew testDebugUnitTest assembleDebug
```

Hasil build APK tersedia di:
```text
GemVoice/app/build/outputs/apk/debug/app-debug.apk
```

### 3. Instalasi di HP Android / Emulator

- **Lewat Android Studio**: buka folder `GemVoice/`, pilih Android Emulator atau HP Android (USB Debugging aktif), lalu klik **Run**.
- **Instalasi manual APK ke HP**: salin `app-debug.apk` ke HP Android, buka file tersebut, izinkan *Install from unknown sources* jika diminta, lalu tekan **Install**.

---

## Screenshot (Data Contoh)

Simpan tangkapan layar aplikasi dari Emulator / HP (menggunakan **data contoh**, bukan data pelanggan asli) di folder [`docs/screenshots/`](docs/screenshots/README.md), lalu tampilkan di bagian ini sebelum demo UAS:

- `beranda.png` — Layar Beranda dengan ringkasan hari ini dan transaksi terakhir (*data contoh*)
- `form_transaksi.png` — Form Transaksi dengan beberapa item jasa (*data contoh*)
- `detail_invoice.png` — Detail Invoice siap kirim ke WhatsApp (*data contoh*)
- `pelanggan.png` — Daftar Pelanggan & Riwayat Transaksi (*data contoh*)
- `pendapatan.png` — Rekap Pendapatan Harian / Bulanan (*data contoh*)
- `kelola_jasa.png` — Layar Atur Jasa (*data contoh*)

---

## Checklist Demo UAS

- [ ] Input transaksi berisi 2–3 jasa selesai dalam kurang dari 1 menit; total dan tanggal terisi otomatis.
- [ ] Nomor invoice terbentuk otomatis (`INV-YYYYMMDD-XXX`) dan tidak pernah dobel.
- [ ] Tombol **Kirim ke WA** membuka WhatsApp di chat pelanggan dengan pesan invoice lengkap.
- [ ] Transaksi tanpa no. WA tetap tersimpan; tombol utama berubah menjadi **Tunjukkan ke Pelanggan** dan menampilkan invoice layar penuh (huruf minimal 24sp).
- [ ] Jasa yang disembunyikan hilang dari pilihan form tapi tetap muncul di invoice lama; menambah jasa dengan nama yang sama menampilkannya lagi tanpa error.
- [ ] Pelanggan lama muncul sebagai saran saat mengetik nama; riwayat transaksinya bisa dilihat di layar **Pelanggan**.
- [ ] Rekap pendapatan **Hari Ini** dan **Bulan Ini** cocok dengan hitungan manual dari data uji.
- [ ] Data tetap ada setelah aplikasi ditutup dan dibuka ulang (tersimpan lokal di SQLite).
- [ ] Menjelaskan letak *encapsulation*, *inheritance*, *polymorphism*, dan *abstraction* langsung pada kode.
- [ ] APK ter-install dan berjalan lancar di HP Android (termasuk uji ukuran font 130% dan 200%).
- [ ] Menambahkan screenshot (*data contoh*) ke `docs/screenshots/`.
