package com.shevanka.invoiceakik.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class TransaksiTest {

    private Jasa jasa(long id, String nama, long harga) {
        Jasa j = new Jasa(nama, harga);
        j.setId(id);
        return j;
    }

    @Test
    public void total_dihitung_dari_semua_item() {
        Transaksi t = new Transaksi();
        t.tambahItem(new DetailTransaksi(jasa(1, "Buat cincin", 250_000)));
        DetailTransaksi patri = new DetailTransaksi(jasa(2, "Patri", 20_000));
        patri.setHarga(25_000);  // harga diubah dari harga dasar
        t.tambahItem(patri);
        assertEquals(275_000, t.getTotal());
    }

    @Test
    public void hapus_dan_urungkan_item_mengubah_total() {
        Transaksi t = new Transaksi();
        t.tambahItem(new DetailTransaksi(jasa(1, "Buat cincin", 250_000)));
        t.tambahItem(new DetailTransaksi(jasa(3, "Cuci", 20_000)));
        DetailTransaksi dihapus = t.hapusItem(0);
        assertEquals(20_000, t.getTotal());
        t.sisipkanItem(0, dihapus);
        assertEquals(270_000, t.getTotal());
        assertEquals("Buat cincin", t.getItems().get(0).getNamaJasa());
    }

    @Test
    public void transaksi_tanpa_item_tidak_valid() {
        assertFalse(new Transaksi().isValid());
    }

    @Test(expected = IllegalArgumentException.class)
    public void harga_nol_ditolak() {
        new DetailTransaksi(jasa(1, "Cuci", 20_000)).setHarga(0);
    }

    @Test(expected = UnsupportedOperationException.class)
    public void daftar_item_tidak_bisa_diubah_dari_luar() {
        Transaksi t = new Transaksi();
        t.getItems().add(new DetailTransaksi());
    }

    @Test
    public void pelanggan_tanpa_wa_tetap_valid() {
        Pelanggan p = new Pelanggan("Budi", "  ");
        assertTrue(p.isValid());
        assertNull(p.getNoWa());
        assertFalse(p.punyaNoWa());
    }

    @Test
    public void no_wa_pelanggan_dinormalisasi_lewat_setter() {
        Pelanggan p = new Pelanggan("Budi", "0812-3456-7890");
        assertEquals("6281234567890", p.getNoWa());
    }

    @Test
    public void polymorphism_isValid_lewat_tipe_induk() {
        Entitas[] semua = {
                new Pelanggan("Budi", null),
                new Jasa("Cuci", 20_000),
                new Transaksi()
        };
        assertTrue(semua[0].isValid());
        assertTrue(semua[1].isValid());
        assertFalse(semua[2].isValid());
    }

    @Test(expected = IllegalArgumentException.class)
    public void nama_pelanggan_kosong_ditolak() {
        new Pelanggan("   ", null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void nama_jasa_kosong_ditolak() {
        new Jasa("  ", 20_000);
    }

    @Test(expected = IllegalArgumentException.class)
    public void harga_dasar_jasa_nol_ditolak() {
        new Jasa("Cuci", 0);
    }

    @Test(expected = IllegalArgumentException.class)
    public void detail_dengan_jasa_baru_belum_punya_id_ditolak() {
        new DetailTransaksi(new Jasa("Cuci", 20_000));
    }

    @Test
    public void catatan_kosong_diubah_jadi_null_dan_jasa_toString_mengembalikan_nama() {
        Jasa j = jasa(4, "Patri + cuci", 30_000);
        assertEquals("Patri + cuci", j.toString());
        assertTrue(j.isAktif());
        j.setAktif(false);
        assertFalse(j.isAktif());

        DetailTransaksi d = new DetailTransaksi(j);
        d.setCatatan("   ");
        assertNull(d.getCatatan());
        d.setCatatan("  selesai besok  ");
        assertEquals("selesai besok", d.getCatatan());
    }

    @Test
    public void invoice_menentukan_bisa_kirim_wa_berdasarkan_pelanggan() {
        Transaksi t = new Transaksi();
        t.tambahItem(new DetailTransaksi(jasa(1, "Cuci", 20_000)));

        Invoice denganWa = new Invoice(t, new Pelanggan("Budi", "081234567890"));
        Invoice tanpaWa = new Invoice(t, new Pelanggan("Ani", null));

        assertTrue(denganWa.bisaDikirimKeWa());
        assertFalse(tanpaWa.bisaDikirimKeWa());
    }

    @Test
    public void status_pesanan_default_dan_parsing_kode() {
        Transaksi t = new Transaksi();
        assertEquals(StatusPesanan.DIKERJAKAN, t.getStatusPesanan());
        assertEquals(StatusPesanan.SELESAI, StatusPesanan.dariKode("selesai"));
        assertEquals(StatusPesanan.DIAMBIL, StatusPesanan.dariKode("DIAMBIL"));
        assertEquals(StatusPesanan.DIKERJAKAN, StatusPesanan.dariKode(null));
        assertEquals("Dikerjakan", StatusPesanan.DIKERJAKAN.getLabel());
    }

    @Test(expected = IllegalArgumentException.class)
    public void status_pesanan_null_ditolak() {
        new Transaksi().setStatusPesanan(null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void uang_muka_negatif_ditolak() {
        new Transaksi().setUangMuka(-10_000);
    }

    @Test
    public void uang_muka_menghitung_sisa_dan_bisa_dilunasi() {
        Transaksi t = new Transaksi();
        t.tambahItem(new DetailTransaksi(jasa(1, "Buat cincin", 250_000)));

        // Tanpa DP = langsung lunas
        assertFalse(t.punyaUangMuka());
        assertEquals(0, t.getSisaPembayaran());
        assertTrue(t.isLunas());
        assertTrue(t.isValid());

        // Dengan DP Rp100.000 -> sisa Rp150.000
        t.setUangMuka(100_000);
        assertTrue(t.punyaUangMuka());
        assertEquals(150_000, t.getSisaPembayaran());
        assertFalse(t.isLunas());
        assertTrue(t.isValid());

        // Dilunasi -> sisa Rp0
        t.lunasi();
        assertEquals(250_000, t.getUangMuka());
        assertEquals(0, t.getSisaPembayaran());
        assertTrue(t.isLunas());
        assertTrue(t.isValid());
    }

    @Test
    public void uang_muka_melebihi_total_membuat_transaksi_tidak_valid() {
        Transaksi t = new Transaksi();
        t.tambahItem(new DetailTransaksi(jasa(1, "Patri", 20_000)));
        t.setUangMuka(50_000);
        assertFalse(t.isValid());
    }

    @Test
    public void jumlah_jasa_dari_item_atau_dari_ringkasan_daftar() {
        Transaksi dariDaftar = new Transaksi();
        dariDaftar.setJumlahJasa(3);           // diisi DAO tanpa memuat item
        assertEquals(3, dariDaftar.getJumlahJasa());

        Transaksi lengkap = new Transaksi();
        lengkap.tambahItem(new DetailTransaksi(jasa(1, "Buat cincin", 250_000)));
        lengkap.setJumlahJasa(9);               // diabaikan karena item sudah dimuat
        assertEquals(1, lengkap.getJumlahJasa());
    }

    @Test
    public void pelanggan_tanpa_wa_yang_diberi_nomor_tetap_orang_yang_sama() {
        Pelanggan tanpaWa = new Pelanggan("Pak Budi", null);
        assertTrue(tanpaWa.cocokDenganIsian("pak budi ", null));
        assertTrue(tanpaWa.cocokDenganIsian("Pak Budi", "0812-3456-789"));
        assertFalse(tanpaWa.cocokDenganIsian("Pak Budiman", null));
    }

    @Test
    public void pelanggan_dengan_wa_lain_dianggap_berbeda() {
        Pelanggan punyaWa = new Pelanggan("Pak Budi", "08123456789");
        assertTrue(punyaWa.cocokDenganIsian("Pak Budi", "628123456789"));
        assertFalse(punyaWa.cocokDenganIsian("Pak Budi", "08999999999"));
        assertFalse(punyaWa.cocokDenganIsian("Pak Budi", null));
    }
}
