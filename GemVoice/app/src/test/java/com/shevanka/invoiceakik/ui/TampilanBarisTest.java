package com.shevanka.invoiceakik.ui;

import static org.junit.Assert.assertEquals;

import com.shevanka.invoiceakik.R;

import org.junit.Test;

/** Pengujian aturan tampilan baris: ikon jasa dan inisial pelanggan. */
public class TampilanBarisTest {

    @Test
    public void ikon_jasa_dipilih_dari_nama_jasa() {
        assertEquals(R.drawable.ic_jasa_cincin, IkonJasa.untuk("Buat cincin"));
        assertEquals(R.drawable.ic_jasa_patri, IkonJasa.untuk("Patri"));
        assertEquals(R.drawable.ic_jasa_cuci, IkonJasa.untuk("CUCI batu"));
        assertEquals(R.drawable.ic_jasa_patri_cuci, IkonJasa.untuk("Patri + Cuci"));
    }

    @Test
    public void jasa_tidak_dikenal_memakai_logo() {
        assertEquals(R.drawable.ic_logo_gemvoice, IkonJasa.untuk("Ukir nama"));
        assertEquals(R.drawable.ic_logo_gemvoice, IkonJasa.untuk(null));
    }

    @Test
    public void inisial_dari_dua_kata_pertama() {
        assertEquals("BS", PelangganAdapter.inisial("Budi Santoso"));
        assertEquals("AR", PelangganAdapter.inisial("  ahmad   rizki  pratama "));
    }

    @Test
    public void inisial_satu_kata_dan_kosong() {
        assertEquals("HE", PelangganAdapter.inisial("Hendra"));
        assertEquals("A", PelangganAdapter.inisial("a"));
        assertEquals("?", PelangganAdapter.inisial("   "));
        assertEquals("?", PelangganAdapter.inisial(null));
    }
}
