package com.shevanka.invoiceakik.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class NomorWaUtilTest {

    @Test
    public void nol_delapan_diubah_jadi_62() {
        assertEquals("6281234567890", NomorWaUtil.normalisasi("081234567890"));
    }

    @Test
    public void spasi_strip_dan_plus_dibuang() {
        assertEquals("6281234567890", NomorWaUtil.normalisasi("+62 812-3456-7890"));
        assertEquals("6281234567890", NomorWaUtil.normalisasi("0812 3456 7890"));
    }

    @Test
    public void nomor_yang_salah_ditolak() {
        assertFalse(NomorWaUtil.isValid("0812345"));          // kurang dari 10 digit
        assertFalse(NomorWaUtil.isValid("1234567890"));       // bukan 08 / 62
        assertFalse(NomorWaUtil.isValid("08123abc7890"));     // ada huruf
        assertFalse(NomorWaUtil.isValid("62812345678901234")); // terlalu panjang
        assertTrue(NomorWaUtil.isValid("6281234567890"));
    }

    @Test
    public void link_wa_memakai_persen20_untuk_spasi() {
        String link = NomorWaUtil.buatLinkWa("081234567890", "Halo Pak\nTotal: Rp20.000");
        assertEquals("https://wa.me/6281234567890?text=Halo%20Pak%0ATotal%3A%20Rp20.000", link);
    }
}
