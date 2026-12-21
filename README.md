# GemVoice — Aplikasi Invoice Kios Batu Akik

Aplikasi Android native (100% Java + SQLite bawaan Android) untuk mencatat transaksi jasa di kios batu akik, membuat nomor invoice otomatis, mengirimkan invoice ke WhatsApp pelanggan lewat tautan `wa.me` tanpa API berbayar, serta merekap data pelanggan dan pendapatan harian maupun bulanan.

Proyek ini dibuat untuk pemakaian harian pemilik kios sekaligus sebagai projek UAS mata kuliah **Pemrograman Berorientasi Obyek (Java)** di D4 Teknik Informatika PENS.

**Daftar isi:** [Analisis Kebutuhan dan Alur Bisnis](#analisis-kebutuhan-dan-alur-bisnis) · [Fitur](#fitur-utama-mvp-f1f6) · [Konsep OOP](#penerapan-konsep-oop) · [Design Pattern](#design-pattern) · [Class Diagram](#class-diagram) · [Relationship](#relationship-antar-class) · [Database](#skema-database-sqlite) · [Pengujian](#pengujian) · [Kesesuaian dengan Ketentuan UAS](#kesesuaian-dengan-ketentuan-uas)

---

## Analisis Kebutuhan dan Alur Bisnis

### Latar Belakang Masalah

Kios jasa batu akik (pembuatan cincin, patri, dan cuci batu) sebelumnya mencatat transaksi secara manual atau hanya mengandalkan ingatan. Akibatnya:

1. Riwayat pelanggan mudah hilang, sehingga pelanggan lama harus ditanya ulang datanya.
2. Pelanggan tidak selalu mendapat bukti transaksi tertulis.
3. Total pendapatan harian dan bulanan sulit dihitung dengan cepat.
4. Harga jasa berbeda-beda per pesanan (bahan, tingkat kesulitan, kecepatan), sehingga harga perlu dicatat per transaksi, bukan hanya harga daftar.

### Pengguna dan Kebutuhan

| Pengguna | Kebutuhan | Solusi di aplikasi |
| --- | --- | --- |
| Pemilik kios | Mencatat transaksi cepat di sela melayani pelanggan | Satu layar input, harga terisi otomatis dari daftar jasa, total dan tanggal otomatis |
| Pemilik kios | Tidak terbiasa dengan istilah teknis | Bahasa Indonesia sehari-hari, tombol besar (min. 48–56dp), satu tombol utama per layar |
| Pemilik kios | Mengetahui pendapatan dan pesanan yang belum diambil | Rekap harian/bulanan, grafik 6 bulan, daftar *Pesanan belum diambil* |
| Pelanggan | Bukti transaksi yang jelas | Invoice bernomor dikirim ke WhatsApp, atau ditunjukkan layar penuh bila tidak punya WA |

**Kebutuhan non-fungsional:** berjalan tanpa internet dan tanpa biaya API (SQLite lokal + tautan `wa.me`), data tidak hilang saat aplikasi ditutup, nomor invoice tidak pernah dobel, dan tetap terbaca di ukuran font HP 130–200%.

### Alur Bisnis Utama

Aplikasi memiliki **4 alur bisnis utama** dan 1 kelompok alur pendukung.

#### A1. Mencatat transaksi dan membuat invoice

1. Di **Beranda**, pemilik kios menekan **+ Transaksi Baru**.
2. Mengetik nama pelanggan. Pelanggan lama (dimuat dengan `PelangganDao.semua()`) muncul sebagai saran yang tersaring saat mengetik, sehingga data tidak diketik ulang dan tidak dobel.
3. Mengisi No. WA (opsional). Nomor `08xxx` dinormalisasi menjadi `628xxx` (`NomorWaUtil.normalisasi()`).
4. Menambah satu atau lebih jasa dari daftar jasa aktif (`JasaDao.semuaAktif()`). Harga terisi dari harga dasar dan boleh diubah, catatan per item opsional.
5. Memilih status pesanan dan mengisi uang muka (DP) bila ada.
6. Menekan **Simpan & Buat Invoice**: objek `Transaksi` divalidasi (`isValid()`), total dihitung (`hitungTotal()`), lalu `TransaksiDao.simpanBaru()` menyimpan pelanggan baru (bila perlu), header transaksi, dan semua item dalam **satu database transaction**, sekaligus membuat nomor `INV-YYYYMMDD-XXX` (`NomorInvoiceUtil.berikutnya()`).
7. Aplikasi membuka **Detail Invoice**.

**Class yang terlibat:** `FormTransaksiActivity`, `Pelanggan`, `Jasa`, `Transaksi`, `DetailTransaksi`, `StatusPesanan`, `PelangganDao`, `JasaDao`, `TransaksiDao`, `NomorWaUtil`, `NomorInvoiceUtil`, `TanggalUtil`, `FormatRupiah`, `PemisahRibuanWatcher`, `IkonJasa`.

#### A2. Mengirim invoice ke pelanggan

1. **Detail Invoice** memuat transaksi lengkap (`TransaksiDao.cariLengkap()`) dan pelanggannya, lalu membungkusnya menjadi objek `Invoice`.
2. Aplikasi memilih **satu** strategi pengirim saat layar dibuka:
   - pelanggan punya no. WA → `WhatsAppSender`: pesan disusun `InvoiceFormatter.buatPesan()`, tautan dibuat `NomorWaUtil.buatLinkWa()`, WhatsApp dibuka lewat `Intent`, lalu `status_kirim_wa` ditandai (`TransaksiDao.tandaiTerkirimWa()`);
   - tidak punya no. WA → `LayarSender`: invoice ditampilkan layar penuh dengan huruf besar untuk ditunjukkan langsung.
3. Invoice lama bisa dikirim ulang dari **Riwayat Pelanggan**.

**Class yang terlibat:** `DetailInvoiceActivity`, `Invoice`, `PengirimInvoice`, `WhatsAppSender`, `LayarSender`, `InvoiceFormatter`, `ProfilKios`, `ProfilKiosStore`, `TransaksiDao`, `PelangganDao`, `RiwayatPelangganActivity`.

#### A3. Mengelola pesanan dan pelunasan

1. Jasa yang butuh waktu (misalnya buat cincin) disimpan dengan status **Dikerjakan**.
2. **Beranda** menampilkan *Pesanan belum diambil* (`TransaksiDao.belumDiambil()`).
3. Di **Detail Invoice**, status diubah menjadi **Selesai** lalu **Diambil** (`TransaksiDao.ubahStatusPesanan()`).
4. Bila ada DP, sisa pembayaran dihitung otomatis (`Transaksi.getSisaPembayaran()`) dan bisa dilunasi dengan **Tandai Lunas** (`Transaksi.lunasi()`, `TransaksiDao.lunasi()`).

**Class yang terlibat:** `BerandaFragment`, `DetailInvoiceActivity`, `Transaksi`, `StatusPesanan`, `TransaksiDao`, `BarisTransaksiBinder`, `IkonJasa`.

#### A4. Merekap dan mengekspor pendapatan

1. Di **Pendapatan**, pemilik kios memilih **Hari Ini** atau **Bulan Ini** dan periodenya (`TanggalUtil.geserHari()` / `geserBulan()`).
2. Daftar dan total transaksi diambil `TransaksiDao.padaHari()` / `padaBulan()`; grafik 6 bulan memakai `TransaksiDao.totalPerBulan()` dan digambar `GrafikPendapatanView`.
3. Rekap bulanan dibungkus menjadi `RekapBulanan` lalu diekspor lewat kontrak `PenyeksporRekap` ke **CSV** (`CsvRekapExporter`) atau **PDF** (`PdfRekapExporter`).

**Class yang terlibat:** `PendapatanFragment`, `TransaksiDao`, `RekapBulanan`, `PenyeksporRekap`, `CsvRekapExporter`, `PdfRekapExporter`, `GrafikPendapatanView`, `ProfilKiosStore`, `TanggalUtil`, `FormatRupiah`.

#### Alur pendukung

- **Kelola jasa:** tambah, ubah, sembunyikan (`JasaDao.sembunyikan()`), dan tampilkan lagi (`JasaDao.tampilkanLagi()`) di `KelolaJasaActivity`. Jasa tidak pernah dihapus agar invoice lama tetap utuh.
- **Kelola pelanggan:** cari, ubah data, dan lihat riwayat di `PelangganFragment` dan `RiwayatPelangganActivity`.
- **Profil kios:** nama dan alamat kios disimpan `ProfilKiosStore` dan dipakai di pesan WA serta ekspor.
- **Cadangan database:** `DatabaseBackupService.backup()` dan `restore()` dengan validasi file SQLite dan versi skema. Data lama dikembalikan jika file cadangan gagal dibuka.

#### Diagram alur A1 dan A2

```mermaid
flowchart TD
    A["Beranda: + Transaksi Baru"] --> B["Isi nama pelanggan<br/>(pilih saran pelanggan lama atau ketik baru)"]
    B --> C["Tambah jasa: harga dasar terisi,<br/>boleh diubah, catatan opsional"]
    C --> D{"Data valid?<br/>nama terisi, min. 1 jasa, harga > 0"}
    D -- Tidak --> B
    D -- Ya --> E["Simpan: nomor INV otomatis,<br/>transaksi + item dalam 1 database transaction"]
    E --> F["Detail Invoice"]
    F --> G{"Pelanggan punya no. WA?"}
    G -- Ya --> H["Kirim ke WA<br/>(WhatsAppSender)"]
    G -- Tidak --> I["Tunjukkan ke Pelanggan<br/>(LayarSender, layar penuh)"]
    H --> J["Transaksi masuk rekap pendapatan"]
    I --> J
```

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

Elemen desain Figma yang diterapkan di aplikasi:

| Elemen | Penerapan |
| --- | --- |
| Huruf | **Plus Jakarta Sans** (lisensi SIL OFL, lihat `docs/licenses/`) untuk seluruh teks lewat `textAppearance` tema |
| Splash screen | Logo di atas latar krem saat aplikasi dibuka (`Theme.InvoiceAkik.Splash`, memakai API SplashScreen di Android 12+) |
| Ikon jasa | Cincin, patri, cuci, dan patri+cuci (vector) dipilih otomatis dari nama jasa oleh `IkonJasa`; jasa lain memakai logo |
| Beranda | Header krem dengan ilustrasi kios, kartu "Pendapatan hari ini" yang menumpuk di bawah header |
| Daftar | Baris berbentuk kartu: lingkaran ikon jasa atau inisial pelanggan, tanggal singkat, total, dan chip status |
| Pendapatan | Tombol segmen Hari Ini / Bulan Ini, navigasi periode bulat, kartu total hijau giok, grafik 6 bulan (bulan terpilih hijau) |
| Form & Detail | Kolom isian putih bersudut, tanggal otomatis bergembok, kop invoice berlogo dengan garis putus-putus |
| Atur Jasa | Kartu Profil Kios krem di atas; jasa tersembunyi tampil dengan bingkai putus-putus |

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

---

## Design Pattern

| Pattern | Lokasi | Masalah yang diselesaikan |
| --- | --- | --- |
| **Singleton** | `DatabaseHelper.getInstance()` | Seluruh layar dan service memakai **satu** koneksi SQLite yang sama, sehingga tidak terjadi koneksi ganda atau *database locked*. |
| **Strategy** | `PengirimInvoice` → `WhatsAppSender`, `LayarSender`; `PenyeksporRekap` → `CsvRekapExporter`, `PdfRekapExporter` | Cara mengirim invoice dan format ekspor bisa diganti saat program berjalan tanpa mengubah kode pemanggil. |
| **DAO (Data Access Object)** | `BaseDao<T>`, `PelangganDao`, `JasaDao`, `TransaksiDao` | Semua query SQL terkumpul di lapisan `database/`; class UI dan model tidak menulis SQL sendiri. |
| **Template Method** | `BaseDao.simpan()`, `cariById()`, `semua()`, `hapus()` | Urutan operasi CRUD ditulis sekali di kelas induk; tiap DAO hanya mengisi langkah yang berbeda (`getNamaTabel()`, `dariCursor()`, `keContentValues()`). |

### Singleton — `DatabaseHelper`

```java
private static DatabaseHelper instance;

public static synchronized DatabaseHelper getInstance(Context context) {
    if (instance == null) {
        instance = new DatabaseHelper(context.getApplicationContext());
    }
    return instance;
}

private DatabaseHelper(Context context) {   // constructor private: tidak bisa di-new dari luar
    super(context, NAMA_DB, null, VERSI_DB);
}
```

`synchronized` mencegah dua thread membuat dua objek sekaligus, dan `getApplicationContext()` mencegah *memory leak* karena helper tidak menyimpan referensi ke Activity.

### Strategy — `PengirimInvoice` dan `PenyeksporRekap`

Strategi dipilih **satu kali**, lalu pemanggil hanya bergantung pada interface:

```java
// DetailInvoiceActivity: strategi pengiriman dipilih dari data pelanggan
PengirimInvoice pengirim = invoice.bisaDikirimKeWa()
        ? new WhatsAppSender(this, formatter, onTerkirim)
        : new LayarSender(this, formatter);
tombolUtama.setOnClickListener(v -> pengirim.kirim(invoice));

// PendapatanFragment: strategi ekspor dipilih dari tombol yang ditekan
penyekspor.ekspor(out, buatRekapBulanan());   // CsvRekapExporter atau PdfRekapExporter
```

Kode di atas diringkas dari `buatPengirimInvoice()` dan `jalankanEkspor()`. Menambah format baru (misalnya ekspor Excel) cukup dengan membuat class baru yang meng-implement `PenyeksporRekap`.

### DAO + Template Method — `BaseDao<T>`

```java
public abstract class BaseDao<T extends Entitas> {
    protected abstract String getNamaTabel();
    protected abstract String getKolomId();
    protected abstract T dariCursor(Cursor cursor);
    protected abstract ContentValues keContentValues(T entitas);

    // Template method: urutan langkah tetap, detailnya diisi kelas turunan
    public long simpan(T entitas) {
        if (!entitas.isValid()) {                                  // polymorphism (Entitas)
            throw new IllegalArgumentException("Data belum lengkap");
        }
        SQLiteDatabase db = helper.getWritableDatabase();
        ContentValues values = keContentValues(entitas);           // diisi PelangganDao / JasaDao / TransaksiDao
        if (entitas.isBaru()) {
            entitas.setId(db.insertOrThrow(getNamaTabel(), null, values));
        } else {
            db.update(getNamaTabel(), values, getKolomId() + " = ?", idSebagaiArg(entitas.getId()));
        }
        return entitas.getId();
    }
}
```

---

## Class Diagram

Class diagram dibagi dua agar tetap terbaca. Keduanya bersama-sama memuat **seluruh 40 tipe Java** (class, abstract class, interface, dan enum) di `app/src/main/java`.

**Notasi:** `<|--` inheritance · `<|..` realisasi interface · `*--` composition · `o--` aggregation · `-->` association · `..>` dependency.

### Diagram 1 — Model, Database, Service, dan Util

```mermaid
classDiagram
    direction TB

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
        +setNoWa(String) void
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
        +DetailTransaksi(Jasa)
        +setHarga(long) void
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
        +getItems() List~DetailTransaksi~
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
    class RekapBulanan {
        -String namaKios
        -String bulanDb
        -List~Transaksi~ daftarTransaksi
        +getTotalPendapatan() long
        +getTotalBelumLunas() long
        +buatNamaFile(String) String
    }
    class ProfilKios {
        -String namaKios
        -String alamatKios
        +punyaAlamat() boolean
    }

    Entitas <|-- Pelanggan
    Entitas <|-- Jasa
    Entitas <|-- DetailTransaksi
    Entitas <|-- Transaksi
    Transaksi "1" *-- "1..*" DetailTransaksi : items
    Transaksi --> "1" StatusPesanan : statusPesanan
    Transaksi "0..*" --> "1" Pelanggan : idPelanggan
    DetailTransaksi "0..*" --> "1" Jasa : idJasa
    Invoice o-- "1" Transaksi
    Invoice o-- "1" Pelanggan
    RekapBulanan o-- "0..*" Transaksi : daftarTransaksi

    class SQLiteOpenHelper {
        <<Android SDK>>
    }
    class DatabaseHelper {
        <<Singleton>>
        -DatabaseHelper instance$
        -DatabaseHelper(Context)
        +getInstance(Context)$ DatabaseHelper
        +onConfigure(SQLiteDatabase) void
        +onCreate(SQLiteDatabase) void
        +onUpgrade(SQLiteDatabase, int, int) void
    }
    class BaseDao~T~ {
        <<abstract>>
        #DatabaseHelper helper
        #getNamaTabel()* String
        #getKolomId()* String
        #dariCursor(Cursor)* T
        #keContentValues(T)* ContentValues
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
        +terakhir(int) List~Transaksi~
        +belumDiambil() List~Transaksi~
        +padaHari(String) List~Transaksi~
        +padaBulan(String) List~Transaksi~
        +milikPelanggan(long) List~Transaksi~
        +totalPerBulan(String, String) Map~String, Long~
        +ubahStatusPesanan(long, StatusPesanan) void
        +lunasi(long) void
        +tandaiTerkirimWa(long) void
    }
    class ProfilKiosStore {
        -SharedPreferences prefs
        +muat() ProfilKios
        +simpan(ProfilKios) void
    }

    SQLiteOpenHelper <|-- DatabaseHelper
    BaseDao <|-- PelangganDao
    BaseDao <|-- JasaDao
    BaseDao <|-- TransaksiDao
    BaseDao o-- DatabaseHelper : helper
    BaseDao ..> Entitas : T extends Entitas
    PelangganDao ..> Pelanggan
    JasaDao ..> Jasa
    TransaksiDao ..> Transaksi
    TransaksiDao ..> DetailTransaksi
    ProfilKiosStore ..> ProfilKios

    class PengirimInvoice {
        <<interface>>
        +getLabelTombol() String
        +getWarnaLatarTombol() int
        +getWarnaTeksTombol() int
        +getKeteranganTombol() String
        +kirim(Invoice) void
    }
    class WhatsAppSender {
        -Activity activity
        -InvoiceFormatter formatter
        -Runnable onBerhasilDibuka
        +kirim(Invoice) void
    }
    class LayarSender {
        -Activity activity
        -InvoiceFormatter formatter
        +kirim(Invoice) void
    }
    class InvoiceFormatter {
        -String namaKios
        -String alamatKios
        +InvoiceFormatter(ProfilKios)
        +buatPesan(Invoice) String
    }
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
    class DatabaseBackupService {
        -DatabaseHelper helper
        +backup(OutputStream) void
        +restore(InputStream) void
        +isHeaderSqliteValid(byte[])$ boolean
    }

    PengirimInvoice <|.. WhatsAppSender
    PengirimInvoice <|.. LayarSender
    PengirimInvoice ..> Invoice
    WhatsAppSender --> InvoiceFormatter : formatter
    LayarSender --> InvoiceFormatter : formatter
    InvoiceFormatter ..> Invoice
    InvoiceFormatter ..> ProfilKios
    PenyeksporRekap <|.. CsvRekapExporter
    PenyeksporRekap <|.. PdfRekapExporter
    PenyeksporRekap ..> RekapBulanan
    DatabaseBackupService --> DatabaseHelper : helper

    class FormatRupiah {
        <<utility>>
        +rupiah(long)$ String
        +parse(String)$ long
        +formatInputRibuan(String)$ String
        +ringkas(long)$ String
    }
    class NomorInvoiceUtil {
        <<utility>>
        +buat(String, int)$ String
        +berikutnya(String, String)$ String
    }
    class NomorWaUtil {
        <<utility>>
        +normalisasi(String)$ String
        +isValid(String)$ boolean
        +buatLinkWa(String, String)$ String
    }
    class TanggalUtil {
        <<utility>>
        +sekarang()$ String
        +tampil(String)$ String
        +geserHari(String, int)$ String
        +geserBulan(String, int)$ String
        +daftarBulanMundur(String, int)$ List~String~
    }

    Pelanggan ..> NomorWaUtil
    PelangganDao ..> NomorWaUtil
    TransaksiDao ..> NomorInvoiceUtil
    TransaksiDao ..> TanggalUtil
    WhatsAppSender ..> NomorWaUtil
    InvoiceFormatter ..> FormatRupiah
    InvoiceFormatter ..> TanggalUtil
```

### Diagram 2 — Lapisan UI dan Ketergantungannya

Class dari Diagram 1 ditampilkan tanpa anggota (hanya nama) agar diagram tidak terlalu padat.

```mermaid
classDiagram
    direction LR

    class MainActivity {
        -BottomNavigationView navigasiBawah
        -tampilkanTab(int) void
    }
    class BerandaFragment {
        -TransaksiDao transaksiDao
        -tampilkanData() void
    }
    class PelangganFragment {
        -PelangganDao pelangganDao
        -PelangganAdapter adapter
    }
    class PendapatanFragment {
        -TransaksiDao transaksiDao
        -jalankanEkspor(Uri, PenyeksporRekap) void
        -buatRekapBulanan() RekapBulanan
    }
    class FormTransaksiActivity {
        -siapkanSaranPelanggan() void
        -perbaruiTotal() void
        -simpanTransaksi() void
    }
    class DetailInvoiceActivity {
        -Invoice invoice
        -buatPengirimInvoice() PengirimInvoice
        +buka(Context, long)$ void
    }
    class RiwayatPelangganActivity {
        +buka(Context, long)$ void
    }
    class KelolaJasaActivity {
        -JasaDao jasaDao
    }
    class PelangganAdapter {
        <<RecyclerView.Adapter>>
    }
    class BarisTransaksiBinder {
        <<utility>>
    }
    class IkonJasa {
        <<utility>>
        +untuk(String)$ int
    }
    class GrafikPendapatanView {
        <<custom View>>
        +setData(List~Batang~) void
    }
    class PemisahRibuanWatcher {
        <<TextWatcher>>
    }

    MainActivity *-- BerandaFragment
    MainActivity *-- PelangganFragment
    MainActivity *-- PendapatanFragment
    PelangganFragment *-- PelangganAdapter

    BerandaFragment ..> TransaksiDao
    BerandaFragment ..> BarisTransaksiBinder
    BerandaFragment ..> FormTransaksiActivity : buka
    BerandaFragment ..> KelolaJasaActivity : buka
    BerandaFragment ..> DetailInvoiceActivity : buka

    PelangganFragment ..> PelangganDao
    PelangganFragment ..> RiwayatPelangganActivity : buka
    PelangganAdapter ..> Pelanggan

    PendapatanFragment ..> TransaksiDao
    PendapatanFragment ..> ProfilKiosStore
    PendapatanFragment --> GrafikPendapatanView
    PendapatanFragment ..> PenyeksporRekap
    PendapatanFragment ..> CsvRekapExporter
    PendapatanFragment ..> PdfRekapExporter
    PendapatanFragment ..> RekapBulanan
    PendapatanFragment ..> DetailInvoiceActivity : buka

    FormTransaksiActivity ..> PelangganDao
    FormTransaksiActivity ..> JasaDao
    FormTransaksiActivity ..> TransaksiDao
    FormTransaksiActivity ..> PemisahRibuanWatcher
    FormTransaksiActivity ..> DetailInvoiceActivity : buka

    DetailInvoiceActivity ..> TransaksiDao
    DetailInvoiceActivity ..> PelangganDao
    DetailInvoiceActivity ..> ProfilKiosStore
    DetailInvoiceActivity ..> InvoiceFormatter
    DetailInvoiceActivity ..> PengirimInvoice
    DetailInvoiceActivity ..> WhatsAppSender
    DetailInvoiceActivity ..> LayarSender

    RiwayatPelangganActivity ..> PelangganDao
    RiwayatPelangganActivity ..> TransaksiDao
    RiwayatPelangganActivity ..> DetailInvoiceActivity : buka

    KelolaJasaActivity ..> JasaDao
    KelolaJasaActivity ..> ProfilKiosStore
    KelolaJasaActivity ..> DatabaseBackupService
    KelolaJasaActivity ..> PemisahRibuanWatcher

    BarisTransaksiBinder ..> Transaksi
    BarisTransaksiBinder ..> IkonJasa
    FormTransaksiActivity ..> IkonJasa
    DetailInvoiceActivity ..> IkonJasa
    KelolaJasaActivity ..> IkonJasa
    GrafikPendapatanView ..> FormatRupiah
    PemisahRibuanWatcher ..> FormatRupiah
```

---

## Relationship antar Class

| Jenis | Contoh | Bukti di kode |
| --- | --- | --- |
| **Inheritance** | `Pelanggan`, `Jasa`, `Transaksi`, `DetailTransaksi` → `Entitas`; `PelangganDao`, `JasaDao`, `TransaksiDao` → `BaseDao<T>`; `DatabaseHelper` → `SQLiteOpenHelper` | `extends` |
| **Realisasi interface** | `WhatsAppSender`, `LayarSender` → `PengirimInvoice`; `CsvRekapExporter`, `PdfRekapExporter` → `PenyeksporRekap` | `implements` |
| **Composition** | `Transaksi` *memiliki* `DetailTransaksi` | Item dibuat dan dihapus lewat `Transaksi.tambahItem()` / `hapusItem()`, hanya bisa dibaca dari luar lewat `Collections.unmodifiableList(...)`, dan ikut terhapus dari database (`ON DELETE CASCADE`). Item tidak punya arti tanpa transaksinya. |
| **Aggregation** | `Invoice` → `Transaksi` + `Pelanggan`; `RekapBulanan` → daftar `Transaksi`; `BaseDao` → `DatabaseHelper` | Objek yang dirangkum sudah ada lebih dulu dan tetap hidup walaupun objek perangkumnya dibuang. |
| **Association** | `Transaksi` → `Pelanggan` (`idPelanggan`), `DetailTransaksi` → `Jasa` (`idJasa`), `Transaksi` → `StatusPesanan`, `WhatsAppSender`/`LayarSender` → `InvoiceFormatter` | Disimpan sebagai atribut (referensi atau foreign key), dipakai sepanjang umur objek. |
| **Dependency** | `DetailInvoiceActivity` → `TransaksiDao`, `PengirimInvoice`; `InvoiceFormatter` → `FormatRupiah`, `TanggalUtil`; `TransaksiDao` → `NomorInvoiceUtil` | Dipakai sebagai parameter, variabel lokal, atau pemanggilan method statis, tanpa disimpan sebagai bagian dari objek. |
| **Collection** | `List<DetailTransaksi>`, `List<Transaksi>`, `List<Pelanggan>`, `List<Jasa>`, `Map<String, Long>` (total per bulan), `Map<Long, Long>` (jumlah transaksi per pelanggan) | Dikelola oleh model (`Transaksi`, `RekapBulanan`) dan dikembalikan oleh DAO. |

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
    │   │               # GrafikPendapatanView, PemisahRibuanWatcher, IkonJasa
    │   └── util/       # FormatRupiah, NomorInvoiceUtil, NomorWaUtil, TanggalUtil
    └── test/java/com/shevanka/invoiceakik/
        ├── model/      # TransaksiTest
        ├── service/    # InvoiceFormatterTest, RekapDanBackupTest
        ├── ui/         # TampilanBarisTest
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

## Pengujian

Pengujian dilakukan dalam dua lapis: **unit test otomatis** untuk logika bisnis yang tidak bergantung pada Android, dan **uji fungsional manual** di emulator/HP untuk setiap alur bisnis.

### 1. Unit Test (JUnit 4)

Total **52 unit test** di `GemVoice/app/src/test/java/`. Jalankan dari folder `GemVoice/`:

```bat
gradlew.bat testDebugUnitTest
```

Laporan HTML tersedia di `GemVoice/app/build/reports/tests/testDebugUnitTest/index.html`.

| Class test | Jumlah | Yang diuji |
| --- | --- | --- |
| `model/TransaksiTest` | 22 | Total dihitung dari semua item; hapus dan urungkan item; transaksi tanpa item tidak valid; harga `0` ditolak; daftar item tidak bisa diubah dari luar (encapsulation); `isValid()` dipanggil lewat tipe induk `Entitas` (polymorphism); validasi nama pelanggan dan jasa; normalisasi no. WA lewat setter; `Invoice.bisaDikirimKeWa()`; status pesanan default dan parsing kode; uang muka negatif ditolak, sisa pembayaran, pelunasan, dan DP melebihi total; jumlah jasa untuk baris daftar; pelanggan lama tanpa no. WA yang diberi nomor tetap dianggap orang yang sama |
| `service/InvoiceFormatterTest` | 6 | Pesan WA sama persis dengan contoh di PRD; alamat kios ditambahkan bila diisi; rincian DP dan sisa; status lunas; `ProfilKios` merapikan spasi dan menolak nama kosong |
| `service/RekapDanBackupTest` | 5 | Ekspor CSV lewat `PenyeksporRekap` (BOM, header, *escape* koma, ringkasan); validasi header file SQLite dan versi skema saat restore; data lama kembali jika restore gagal |
| `ui/TampilanBarisTest` | 4 | Ikon jasa dipilih dari nama jasa (termasuk patri+cuci); jasa tak dikenal memakai logo; inisial pelanggan dari dua kata pertama, satu kata, dan nama kosong |
| `util/FormatDanNomorInvoiceTest` | 11 | Format rupiah dan input ribuan; nomor invoice pertama dan berikutnya (`INV-YYYYMMDD-XXX`); tanggal berbahasa Indonesia; geser periode hari/bulan; tanggal tidak valid ditolak; format ringkas grafik (`250rb`, `1,5jt`); daftar 6 bulan lintas tahun; tanggal singkat `7 Des, 14:25` untuk baris transaksi |
| `util/NomorWaUtilTest` | 4 | `08xxx` menjadi `628xxx`; spasi, strip, dan `+` dibuang; nomor salah ditolak; tautan `wa.me` memakai `%20` untuk spasi |

Contoh pengujian polymorphism lewat tipe induk:

```java
@Test
public void polymorphism_isValid_lewat_tipe_induk() {
    Entitas[] semua = {                 // tipe deklarasi: Entitas
            new Pelanggan("Budi", null),
            new Jasa("Cuci", 20_000),
            new Transaksi()
    };
    assertTrue(semua[0].isValid());     // dynamic dispatch ke Pelanggan.isValid()
    assertTrue(semua[1].isValid());     // dynamic dispatch ke Jasa.isValid()
    assertFalse(semua[2].isValid());    // Transaksi.isValid(): tanpa item → tidak valid
}
```

### 2. Uji Fungsional (Black-box)

Dijalankan manual pada 7 Desember 2026 di HP **iQOO Z7 5G** (mode gelap) dengan **data contoh**: pelanggan *Budi Santoso* (`081234567890`) dan *Siti Aminah* (tanpa no. WA).

**Ringkasan:** 9 lulus, 3 lulus sebagian (perlu dicek ulang), 1 gagal lalu diperbaiki.

| No | Alur | Skenario | Langkah | Hasil yang diharapkan | Hasil |
| --- | --- | --- | --- | --- | --- |
| 1 | A1 | Transaksi 3 jasa, pelanggan baru | Isi nama, no. WA `081234567890`, tambah Buat cincin, Cuci, Patri, ubah harga Patri jadi `25.000`, simpan | Total `Rp295.000`, tanggal otomatis, nomor `INV-YYYYMMDD-001`, pelanggan baru muncul di menu Pelanggan | Lulus. Total `Rp295.000`, tanggal terisi otomatis `7 Desember 2026, 17:14`, nomor `INV-20261207-001`, Budi Santoso muncul di menu Pelanggan |
| 2 | A1 | Validasi form | Simpan dengan nama kosong; lalu simpan tanpa jasa; lalu harga `0` | Muncul pesan kesalahan di kolom terkait, data tidak tersimpan | Lulus. Muncul *Nama pelanggan wajib diisi*, *Pilih jenis jasa terlebih dahulu*, dan *Harga harus lebih dari 0*; tidak ada data tersimpan |
| 3 | A1 | Pelanggan lama | Ketik huruf awal nama pelanggan yang sudah ada, pilih saran | Nama dan no. WA terisi, tidak ada pelanggan dobel | Lulus. Ketik `bu` → saran *Budi Santoso (6281234567890)*; nama dan no. WA terisi; menu Pelanggan tetap 2 orang (Budi: 2 transaksi) |
| 4 | A1 | Simpan ganda | Tekan **Simpan & Buat Invoice** dua kali dengan cepat | Hanya satu invoice tersimpan; tombol Back dari Detail Invoice tidak kembali ke form | Lulus. Ketuk dua kali cepat → hanya `INV-20261207-001` yang tersimpan; Back dari Detail Invoice kembali ke Beranda |
| 5 | A2 | Kirim ke WA | Buka invoice pelanggan yang punya no. WA, tekan **Kirim ke WA** | WhatsApp terbuka di chat `6281234567890` dengan pesan invoice lengkap; `status_kirim_wa` tersimpan sebagai terkirim | Lulus sebagian. WhatsApp terbuka ke `+62 812-3456-7890` dan label *Sudah dikirim ke WhatsApp* tersimpan, tetapi nomor contoh tidak terdaftar di WhatsApp sehingga isi pesan belum terlihat. Perlu diulang dengan nomor WA aktif |
| 6 | A2 | Tanpa no. WA | Buat transaksi tanpa no. WA, buka Detail Invoice | Tombol utama **Tunjukkan ke Pelanggan**; ditekan → invoice layar penuh huruf besar, ketuk untuk menutup | Lulus. Tombol utama *Tunjukkan ke Pelanggan*; invoice tampil layar penuh berhuruf besar dan tertutup saat diketuk |
| 7 | A3 | Status dan DP | Transaksi `Rp295.000` dengan DP `Rp100.000`, status Dikerjakan; ubah ke Selesai, lalu **Tandai Lunas**, lalu Diambil | Sisa `Rp195.000` → lunas; transaksi hilang dari *Pesanan belum diambil* setelah Diambil | Lulus (memakai 1 item seharga `Rp295.000`). Sisa `Rp195.000` → *Lunas* setelah **Tandai Lunas**; setelah Diambil transaksi hilang dari *Pesanan belum diambil* |
| 8 | A4 | Rekap harian/bulanan | Buat 3 transaksi hari ini, buka Pendapatan | Total **Hari Ini** dan **Bulan Ini** sama dengan hitungan manual | Lulus. **Hari Ini** dan **Bulan Ini** sama-sama `Rp620.000` dari 3 transaksi (295.000 + 295.000 + 30.000) |
| 9 | A4 | Ekspor | Tekan **Ekspor CSV** dan **Ekspor PDF** | File tersimpan, CSV terbuka rapi di Excel, PDF berisi rekap bulan terpilih | Lulus sebagian. `rekap-2026-12.csv` (401 B) dan `rekap-2026-12.pdf` (50 KB) tersimpan di folder Downloads; isi CSV di Excel dan isi PDF belum dibuka |
| 10 | Pendukung | Sembunyikan jasa | Sembunyikan "Cuci", lalu tambah jasa bernama "cuci" | "Cuci" hilang dari pilihan form tapi tetap tampil di invoice lama; ditambah lagi → tampil kembali tanpa error | Lulus sebagian. Cuci tampil berbingkai putus-putus dengan label *Disembunyikan*; menambah jasa `cuci` menampilkan kembali jasa Cuci yang lama tanpa duplikat dan tanpa error. Pilihan di form saat Cuci tersembunyi dan invoice lama belum dicek |
| 11 | Pendukung | Persistensi | Tutup paksa aplikasi lalu buka lagi | Semua data masih ada | Lulus. Aplikasi ditutup dari Recents lalu dibuka lagi; ringkasan `Rp620.000` dan 3 transaksi masih ada |
| 12 | Pendukung | Backup dan restore | **Cadangkan**, tambah 1 transaksi, lalu **Pulihkan** file cadangan | Data kembali ke kondisi saat dicadangkan; file bukan database ditolak | Lulus. Setelah dipulihkan, transaksi ke-4 hilang dan data kembali ke 3 transaksi; memilih file CSV ditolak dengan pesan *File yang dipilih bukan database SQLite* |
| 13 | Non-fungsional | Aksesibilitas | Ubah ukuran font HP ke 130% dan 200% | Tidak ada teks terpotong; semua tombol tetap bisa ditekan | Gagal, sudah diperbaiki. Di ukuran font **Largest**, teks lain membungkus dengan rapi, tetapi tombol status *Dikerjakan* terpotong jadi *Dikerja...*. Tombol status kini mengecilkan teks otomatis; perlu dicek ulang |

**Uji tambahan** pada 18 Desember 2026 di emulator Android (Medium Phone, API 37):

| No | Alur | Skenario | Langkah | Hasil yang diharapkan | Hasil |
| --- | --- | --- | --- | --- | --- |
| 14 | A1 | Layar dibuat ulang | Isi 2 jasa, status Selesai, dan DP `15.000`; putar layar; lalu matikan proses aplikasi di latar belakang dan buka lagi | Semua isian tetap ada | Gagal, sudah diperbaiki. Sebelumnya 2 jasa (`Rp40.000`) menjadi 1 jasa (`Rp20.000`) setelah layar diputar. Kini semua isian tetap ada dan invoice tersimpan dengan total `Rp40.000` |
| 15 | A1 | Kembali dari form | Tekan Kembali saat form terisi, lalu saat form kosong | Form terisi meminta konfirmasi; form kosong langsung tertutup | Lulus. Muncul dialog *Buang transaksi ini?*; **Lanjut mengisi** mempertahankan isian |
| 16 | Pendukung | Restore file bermasalah | Pulihkan cadangan dengan versi skema 99, versi 0, dan file yang gagal di-upgrade | Ditolak dengan pesan, data lama tetap ada | Gagal, sudah diperbaiki. Sebelumnya cadangan versi 99 membuat aplikasi terus berhenti dan data lama tertimpa. Kini ketiganya ditolak dan data lama utuh; cadangan yang sah tetap bisa dipulihkan |

---

## Screenshot (Data Contoh)

Diambil dari HP iQOO Z7 5G (mode gelap) saat uji fungsional, memakai **data contoh**, bukan data pelanggan asli.

| Beranda | Form Transaksi | Detail Invoice |
| :---: | :---: | :---: |
| <img src="docs/screenshots/beranda.png" width="230" alt="Beranda"> | <img src="docs/screenshots/form_transaksi.png" width="230" alt="Form Transaksi"> | <img src="docs/screenshots/detail_invoice.png" width="230" alt="Detail Invoice"> |
| Ringkasan hari ini dan pesanan belum diambil | Tiga item jasa, harga Patri diubah, total otomatis | Kop berlogo, rincian berikon, tombol Kirim ke WA |

| Pelanggan | Pendapatan | Atur Jasa |
| :---: | :---: | :---: |
| <img src="docs/screenshots/pelanggan.png" width="230" alt="Pelanggan"> | <img src="docs/screenshots/pendapatan.png" width="230" alt="Pendapatan"> | <img src="docs/screenshots/kelola_jasa.png" width="230" alt="Atur Jasa"> |
| Inisial dan jumlah transaksi per pelanggan | Rekap bulanan, grafik 6 bulan, ekspor CSV/PDF | Jasa tersembunyi berbingkai putus-putus |

---

## Kesesuaian dengan Ketentuan UAS

| No | Persyaratan | Pemenuhan di GemVoice | Lihat |
| --- | --- | --- | --- |
| 1 | Domain aplikasi | Kebutuhan nyata: pencatatan transaksi dan invoice kios jasa batu akik | [Analisis Kebutuhan](#analisis-kebutuhan-dan-alur-bisnis) |
| 2 | Minimal 10 class | **40 tipe Java** (37 class termasuk 2 abstract class, 2 interface, 1 enum) di 5 package: `model` 9, `database` 6, `service` 8, `ui` 13, `util` 4. Setiap tipe terlibat dalam minimal satu alur bisnis | [Class Diagram](#class-diagram) |
| 3 | Minimal 3 alur bisnis | 4 alur utama: A1 transaksi & invoice, A2 kirim invoice, A3 status pesanan & pelunasan, A4 rekap & ekspor | [Alur Bisnis](#alur-bisnis-utama) |
| 4 | Encapsulation | Semua atribut model `private`; setter memvalidasi (`setHarga`, `setNoWa`, `setUangMuka`); daftar item hanya bisa dibaca (`unmodifiableList`) | [Konsep OOP](#penerapan-konsep-oop) |
| 5 | Minimal 1 hierarki inheritance | 3 hierarki: `Entitas` → 4 model, `BaseDao<T>` → 3 DAO, `SQLiteOpenHelper` → `DatabaseHelper` | [Relationship](#relationship-antar-class) |
| 6 | Minimal 1 abstract class | `Entitas`, `BaseDao<T>` | [Design Pattern](#design-pattern) |
| 7 | Minimal 2 interface | `PengirimInvoice`, `PenyeksporRekap` | [Design Pattern](#design-pattern) |
| 8 | Polymorphism (dynamic dispatch) | `pengirim.kirim(invoice)`, `penyekspor.ekspor(out, rekap)`, `entitas.isValid()` dipanggil lewat tipe induk; diuji di `TransaksiTest` | [Contoh Polymorphism](#contoh-polymorphism-di-detailinvoiceactivity) |
| 9 | Relationship | Dependency, association, aggregation, dan composition, lengkap dengan contoh | [Relationship](#relationship-antar-class) |
| 10 | Array / Collection | `List<DetailTransaksi>`, `List<Transaksi>`, `Map<String, Long>`, `Map<Long, Long>` | [Relationship](#relationship-antar-class) |
| 11 | Design Pattern | Singleton, Strategy, DAO, Template Method | [Design Pattern](#design-pattern) |
| 12 | UML Class Diagram lengkap | 2 diagram yang bersama-sama memuat seluruh 40 tipe Java beserta atribut, method, dan relasinya | [Class Diagram](#class-diagram) |
| 13 | Dapat dikompilasi dan dijalankan | `gradlew.bat testDebugUnitTest assembleDebug` → `BUILD SUCCESSFUL`; APK dapat di-install dan dijalankan di emulator maupun HP Android | [Build](#2-build-apk--jalankan-unit-test) |
| 14 | Dokumentasi | Deskripsi sistem, analisis, desain (UML, ERD, pattern), implementasi, dan pengujian ada di README ini | [Pengujian](#pengujian) |

---

## Checklist Demo UAS

- [ ] Input transaksi berisi 2–3 jasa selesai dalam kurang dari 1 menit; total dan tanggal terisi otomatis.
- [ ] Nomor invoice terbentuk otomatis (`INV-YYYYMMDD-XXX`) dan tidak pernah dobel.
- [ ] Tombol **Kirim ke WA** membuka WhatsApp di chat pelanggan dengan pesan invoice lengkap.
- [x] Transaksi tanpa no. WA tetap tersimpan; tombol utama berubah menjadi **Tunjukkan ke Pelanggan** dan menampilkan invoice layar penuh (huruf minimal 24sp).
- [ ] Jasa yang disembunyikan hilang dari pilihan form tapi tetap muncul di invoice lama; menambah jasa dengan nama yang sama menampilkannya lagi tanpa error.
- [x] Pelanggan lama muncul sebagai saran saat mengetik nama; riwayat transaksinya bisa dilihat di layar **Pelanggan**.
- [x] Rekap pendapatan **Hari Ini** dan **Bulan Ini** cocok dengan hitungan manual dari data uji.
- [x] Data tetap ada setelah aplikasi ditutup dan dibuka ulang (tersimpan lokal di SQLite).
- [ ] Menjelaskan letak *encapsulation*, *inheritance*, *polymorphism*, dan *abstraction* langsung pada kode.
- [ ] APK ter-install dan berjalan lancar di HP Android (termasuk uji ukuran font 130% dan 200%).
- [x] Menambahkan screenshot (*data contoh*) ke `docs/screenshots/`.
