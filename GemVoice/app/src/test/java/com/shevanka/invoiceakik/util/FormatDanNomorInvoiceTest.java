package com.shevanka.invoiceakik.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class FormatDanNomorInvoiceTest {

    @Test
    public void rupiah_memakai_titik_ribuan() {
        assertEquals("Rp250.000", FormatRupiah.rupiah(250_000));
        assertEquals("Rp0", FormatRupiah.rupiah(0));
        assertEquals("Rp1.250.000", FormatRupiah.rupiah(1_250_000));
    }

    @Test
    public void parse_rupiah_mengabaikan_titik_dan_rp() {
        assertEquals(250_000, FormatRupiah.parse("Rp250.000"));
        assertEquals(25_000, FormatRupiah.parse("25000"));
        assertEquals(0, FormatRupiah.parse(""));
    }

    @Test
    public void format_input_ribuan_memasang_titik_dan_membatasi_digit() {
        assertEquals("", FormatRupiah.formatInputRibuan(null));
        assertEquals("", FormatRupiah.formatInputRibuan(""));
        assertEquals("0", FormatRupiah.formatInputRibuan("0"));
        assertEquals("250.000", FormatRupiah.formatInputRibuan("250000"));
        assertEquals("1.250.000", FormatRupiah.formatInputRibuan("1.250.000"));
        assertEquals("25.000", FormatRupiah.formatInputRibuan("025000"));
        assertEquals("999.999.999.999", FormatRupiah.formatInputRibuan("999999999999123"));
    }

    @Test
    public void nomor_invoice_pertama_dan_berikutnya() {
        assertEquals("INV-20261130-001", NomorInvoiceUtil.berikutnya("20261130", null));
        assertEquals("INV-20261130-002", NomorInvoiceUtil.berikutnya("20261130", "INV-20261130-001"));
        assertEquals("INV-20261130-1000", NomorInvoiceUtil.berikutnya("20261130", "INV-20261130-999"));
        assertEquals("INV-20261130-%", NomorInvoiceUtil.polaHari("20261130"));
    }

    @Test
    public void tanggal_tampil_dalam_bahasa_indonesia() {
        assertEquals("30 November 2026, 14:25", TanggalUtil.tampil("2026-11-30 14:25:00"));
        assertEquals("1 Desember 2026", TanggalUtil.tampilTanggal("2026-12-01 08:00:00"));
        assertEquals("20261130", TanggalUtil.kodeTanggal("2026-11-30 14:25:00"));
        assertEquals("2026-11", TanggalUtil.bulan("2026-11-30 14:25:00"));
    }

    @Test
    public void periode_hari_dan_bulan_bisa_digeser_dan_diformat() {
        assertEquals("30 November 2026", TanggalUtil.tampilHari("2026-11-30"));
        assertEquals("November 2026", TanggalUtil.tampilBulan("2026-11"));
        assertEquals("2026-12-01", TanggalUtil.geserHari("2026-11-30", 1));
        assertEquals("2026-11-29", TanggalUtil.geserHari("2026-11-30", -1));
        assertEquals("2027-01", TanggalUtil.geserBulan("2026-12", 1));
        assertEquals("2025-12", TanggalUtil.geserBulan("2026-01", -1));
        assertEquals("2026-02-05", TanggalUtil.formatHari(2026, 2, 5));
        assertEquals("2026-02", TanggalUtil.formatBulan(2026, 2));
        assertEquals(2026, TanggalUtil.tahunDari("2026-11-30"));
        assertEquals(11, TanggalUtil.bulanKeDari("2026-11-30"));
        assertEquals(30, TanggalUtil.hariKeDari("2026-11-30"));

        String[] namaBulan = TanggalUtil.daftarNamaBulan();
        assertEquals(12, namaBulan.length);
        assertEquals("Januari", namaBulan[0]);
        assertEquals("Desember", namaBulan[11]);
    }

    @Test(expected = IllegalArgumentException.class)
    public void tanggal_tidak_valid_ditolak() {
        TanggalUtil.tampilHari("2026-02-30");
    }

    @Test
    public void format_ringkas_rupiah_untuk_grafik() {
        assertEquals("0", FormatRupiah.ringkas(0));
        assertEquals("500", FormatRupiah.ringkas(500));
        assertEquals("25rb", FormatRupiah.ringkas(25_000));
        assertEquals("250rb", FormatRupiah.ringkas(250_000));
        assertEquals("1jt", FormatRupiah.ringkas(999_900));
        assertEquals("1jt", FormatRupiah.ringkas(1_000_000));
        assertEquals("1,5jt", FormatRupiah.ringkas(1_500_000));
        assertEquals("2jt", FormatRupiah.ringkas(2_000_000));
    }

    @Test
    public void daftar_enam_bulan_mundur_lintas_tahun_dan_singkatan() {
        java.util.List<String> enam = TanggalUtil.daftarBulanMundur("2026-02", 6);
        assertEquals(6, enam.size());
        assertEquals("2025-09", enam.get(0));
        assertEquals("2025-12", enam.get(3));
        assertEquals("2026-01", enam.get(4));
        assertEquals("2026-02", enam.get(5));
        assertEquals("Sep", TanggalUtil.tampilBulanSingkat("2025-09"));
        assertEquals("Feb", TanggalUtil.tampilBulanSingkat("2026-02"));
    }

    @Test
    public void tanggal_singkat_untuk_baris_transaksi() {
        assertEquals("7 Des, 14:25", TanggalUtil.tampilSingkat("2026-12-07 14:25:00"));
        assertEquals("30 Nov, 09:05", TanggalUtil.tampilSingkat("2026-11-30 09:05:59"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void tanggal_singkat_menolak_teks_pendek() {
        TanggalUtil.tampilSingkat("2026-12-07");
    }
}
