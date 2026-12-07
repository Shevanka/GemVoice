package com.shevanka.invoiceakik.ui;

import androidx.annotation.DrawableRes;
import androidx.annotation.Nullable;

import com.shevanka.invoiceakik.R;

import java.util.Locale;

/**
 * Memilih ikon jasa (desain Figma "GemVoice UI/UX") berdasarkan nama jasa.
 * Jasa tambahan yang namanya tidak dikenali memakai logo GemVoice.
 */
final class IkonJasa {

    private IkonJasa() {
    }

    @DrawableRes
    static int untuk(@Nullable String namaJasa) {
        if (namaJasa == null) {
            return R.drawable.ic_logo_gemvoice;
        }
        String nama = namaJasa.toLowerCase(Locale.ROOT);
        boolean patri = nama.contains("patri");
        boolean cuci = nama.contains("cuci");
        if (patri && cuci) {
            return R.drawable.ic_jasa_patri_cuci;
        }
        if (patri) {
            return R.drawable.ic_jasa_patri;
        }
        if (cuci) {
            return R.drawable.ic_jasa_cuci;
        }
        if (nama.contains("cincin")) {
            return R.drawable.ic_jasa_cincin;
        }
        return R.drawable.ic_logo_gemvoice;
    }
}
