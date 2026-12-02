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
}
