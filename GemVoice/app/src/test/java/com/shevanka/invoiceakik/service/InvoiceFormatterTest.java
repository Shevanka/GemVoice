package com.shevanka.invoiceakik.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.shevanka.invoiceakik.model.DetailTransaksi;
import com.shevanka.invoiceakik.model.Invoice;
import com.shevanka.invoiceakik.model.Jasa;
import com.shevanka.invoiceakik.model.Pelanggan;
import com.shevanka.invoiceakik.model.ProfilKios;
import com.shevanka.invoiceakik.model.Transaksi;

import org.junit.Test;

public class InvoiceFormatterTest {

    private DetailTransaksi item(long id, String nama, long harga, String catatan) {
        Jasa j = new Jasa(nama, harga);
        j.setId(id);
        DetailTransaksi d = new DetailTransaksi(j);
        d.setCatatan(catatan);
        return d;
    }

    @Test
    public void pesan_sesuai_contoh_prd() {
        Transaksi t = new Transaksi();
        t.setNoInvoice("INV-20261130-001");
        t.setTanggal("2026-11-30 14:25:00");
        t.tambahItem(item(1, "Buat cincin", 250_000, "bahan perak, selesai 2 hari"));
        t.tambahItem(item(3, "Cuci", 20_000, null));
        DetailTransaksi patri = item(2, "Patri", 20_000, "ditunggu, selesai hari ini");
        patri.setHarga(25_000);
        t.tambahItem(patri);

        Invoice invoice = new Invoice(t, new Pelanggan("Budi Santoso", "081234567890"));
        String pesan = new InvoiceFormatter("Kios Batu Akik", "").buatPesan(invoice);

        String harapan = "*INVOICE - Kios Batu Akik*\n"
                + "No: INV-20261130-001\n"
                + "Tanggal: 30 November 2026, 14:25\n"
                + "Nama: Budi Santoso\n\n"
                + "Rincian jasa:\n"
                + "1. Buat cincin — Rp250.000\n"
                + "   (bahan perak, selesai 2 hari)\n"
                + "2. Cuci — Rp20.000\n"
                + "3. Patri — Rp25.000\n"
                + "   (ditunggu, selesai hari ini)\n\n"
                + "*TOTAL: Rp295.000*\n\n"
                + "Terima kasih sudah mempercayakan batu akik Anda kepada kami.";
        assertEquals(harapan, pesan);
    }

    @Test
    public void alamat_ditambahkan_jika_diisi() {
        Transaksi t = new Transaksi();
        t.setNoInvoice("INV-20261130-002");
        t.setTanggal("2026-11-30 09:00:00");
        t.tambahItem(item(3, "Cuci", 20_000, null));
        Invoice invoice = new Invoice(t, new Pelanggan("Ani", null));

        String pesan = new InvoiceFormatter("Kios Batu Akik", "Jl. Contoh No. 1").buatPesan(invoice);
        assertTrue(pesan.endsWith("kepada kami.\nJl. Contoh No. 1"));
    }

    @Test
    public void dp_dan_sisa_ditampilkan_di_pesan_wa() {
        Transaksi t = new Transaksi();
        t.setNoInvoice("INV-20261206-001");
        t.setTanggal("2026-12-06 10:00:00");
        t.tambahItem(item(1, "Buat cincin", 250_000, "bahan perak"));
        t.setUangMuka(100_000);

        Invoice invoice = new Invoice(t, new Pelanggan("Budi", "081234567890"));
        String pesan = new InvoiceFormatter("Kios Batu Akik", "").buatPesan(invoice);

        assertTrue(pesan.contains("*TOTAL: Rp250.000*\nUang Muka (DP): Rp100.000\n*Sisa Pembayaran: Rp150.000*"));
    }

    @Test
    public void dp_yang_sudah_lunas_menampilkan_status_lunas() {
        Transaksi t = new Transaksi();
        t.setNoInvoice("INV-20261206-002");
        t.setTanggal("2026-12-06 10:00:00");
        t.tambahItem(item(1, "Buat cincin", 250_000, null));
        t.setUangMuka(100_000);
        t.lunasi();

        Invoice invoice = new Invoice(t, new Pelanggan("Budi", "081234567890"));
        String pesan = new InvoiceFormatter("Kios Batu Akik", "").buatPesan(invoice);

        assertTrue(pesan.contains("*TOTAL: Rp250.000*\nPembayaran: Lunas\n"));
    }

    @Test
    public void profil_kios_merapikan_spasi_dan_dipakai_formatter() {
        ProfilKios tanpaAlamat = new ProfilKios("  Kios Akik Jaya  ", "   ");
        assertEquals("Kios Akik Jaya", tanpaAlamat.getNamaKios());
        assertEquals("", tanpaAlamat.getAlamatKios());
        assertFalse(tanpaAlamat.punyaAlamat());

        ProfilKios lengkap = new ProfilKios("Kios Akik Jaya", "  Pasar Akik Blok B  ");
        assertTrue(lengkap.punyaAlamat());
        assertEquals("Pasar Akik Blok B", lengkap.getAlamatKios());

        Transaksi t = new Transaksi();
        t.setNoInvoice("INV-20261206-003");
        t.setTanggal("2026-12-06 11:00:00");
        t.tambahItem(item(3, "Cuci", 20_000, null));
        String pesan = new InvoiceFormatter(lengkap)
                .buatPesan(new Invoice(t, new Pelanggan("Dedi", null)));
        assertTrue(pesan.startsWith("*INVOICE - Kios Akik Jaya*\n"));
        assertTrue(pesan.endsWith("kepada kami.\nPasar Akik Blok B"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void profil_kios_nama_kosong_ditolak() {
        new ProfilKios("   ", "Jl. Merdeka");
    }
}
