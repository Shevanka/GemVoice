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
}
