package com.shevanka.invoiceakik.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.shevanka.invoiceakik.database.DatabaseHelper;
import com.shevanka.invoiceakik.model.DetailTransaksi;
import com.shevanka.invoiceakik.model.Jasa;
import com.shevanka.invoiceakik.model.RekapBulanan;
import com.shevanka.invoiceakik.model.StatusPesanan;
import com.shevanka.invoiceakik.model.Transaksi;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;

public class RekapDanBackupTest {

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    private File file(String nama, String isi) throws IOException {
        File file = folder.newFile(nama);
        Files.write(file.toPath(), isi.getBytes(StandardCharsets.UTF_8));
        return file;
    }

    private static String isi(File file) throws IOException {
        return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
    }

    private Jasa jasa(long id, String nama, long harga) {
        Jasa j = new Jasa(nama, harga);
        j.setId(id);
        return j;
    }

    @Test
    public void ekspor_csv_menulis_bom_header_escape_koma_dan_ringkasan() throws Exception {
        Transaksi t1 = new Transaksi();
        t1.setNoInvoice("INV-20261201-001");
        t1.setTanggal("2026-12-01 10:15:00");
        t1.setNamaPelanggan("Budi, S.T.");
        t1.setStatusPesanan(StatusPesanan.DIKERJAKAN);
        t1.tambahItem(new DetailTransaksi(jasa(1, "Buat cincin", 250_000)));
        t1.setUangMuka(100_000);

        Transaksi t2 = new Transaksi();
        t2.setNoInvoice("INV-20261202-001");
        t2.setTanggal("2026-12-02 14:00:00");
        t2.setNamaPelanggan("Pak \"Haji\" Ahmad");
        t2.setStatusPesanan(StatusPesanan.DIAMBIL);
        t2.tambahItem(new DetailTransaksi(jasa(3, "Cuci", 20_000)));

        RekapBulanan rekap = new RekapBulanan(
                "Kios Batu Akik", "2026-12", "Desember 2026", 270_000, Arrays.asList(t1, t2));
        assertEquals(150_000, rekap.getTotalBelumLunas());
        assertEquals("rekap-2026-12.csv", rekap.buatNamaFile("csv"));
        assertEquals("rekap-2026-12.pdf", rekap.buatNamaFile("pdf"));

        PenyeksporRekap penyekspor = new CsvRekapExporter();
        assertEquals("text/csv", penyekspor.getMimeType());
        assertEquals("csv", penyekspor.getEkstensi());

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        penyekspor.ekspor(out, rekap);
        String csv = new String(out.toByteArray(), StandardCharsets.UTF_8);

        assertTrue(csv.startsWith("\uFEFFRekap Pendapatan,Kios Batu Akik"));
        assertTrue(csv.contains("Periode,Desember 2026"));
        assertTrue(csv.contains("\"Budi, S.T.\""));
        assertTrue(csv.contains("\"Pak \"\"Haji\"\" Ahmad\""));
        assertTrue(csv.contains("INV-20261201-001,\"1 Desember 2026, 10:15\",\"Budi, S.T.\",Dikerjakan,250000,100000,150000"));
        assertTrue(csv.contains("Total Pendapatan,,,,270000,,150000"));
    }

    @Test
    public void validasi_header_sqlite_menolak_file_bukan_database() {
        byte[] valid = "SQLite format 3\0extra".getBytes(StandardCharsets.US_ASCII);
        byte[] salah = "Bukan file sqlite!".getBytes(StandardCharsets.US_ASCII);
        byte[] pendek = "SQLite".getBytes(StandardCharsets.US_ASCII);

        assertTrue(DatabaseBackupService.isHeaderSqliteValid(valid));
        assertFalse(DatabaseBackupService.isHeaderSqliteValid(salah));
        assertFalse(DatabaseBackupService.isHeaderSqliteValid(pendek));
        assertFalse(DatabaseBackupService.isHeaderSqliteValid(null));
    }

    @Test
    public void restore_menolak_versi_skema_yang_tidak_didukung() {
        DatabaseBackupService.pastikanVersiDidukung(1);
        DatabaseBackupService.pastikanVersiDidukung(DatabaseHelper.VERSI_DB);

        assertThrows(IllegalArgumentException.class,
                () -> DatabaseBackupService.pastikanVersiDidukung(0));
        assertThrows(IllegalArgumentException.class,
                () -> DatabaseBackupService.pastikanVersiDidukung(DatabaseHelper.VERSI_DB + 1));
    }

    @Test
    public void restore_berhasil_mengganti_database_tanpa_sisa_file() throws Exception {
        File aktif = file("invoice.db", "data lama");
        File cadangan = file("cadangan.db", "data cadangan");

        DatabaseBackupService.gantiDatabase(cadangan, aktif, () -> { });

        assertEquals("data cadangan", isi(aktif));
        assertEquals(2, folder.getRoot().list().length);
    }

    @Test
    public void restore_gagal_dibuka_mengembalikan_data_lama() throws Exception {
        File aktif = file("invoice.db", "data lama");
        File cadangan = file("cadangan.db", "data cadangan");

        assertThrows(IOException.class, () -> DatabaseBackupService.gantiDatabase(
                cadangan, aktif, () -> {
                    throw new IllegalStateException("skema rusak");
                }));

        assertEquals("data lama", isi(aktif));
        assertEquals(2, folder.getRoot().list().length);
    }
}
