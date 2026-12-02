package com.shevanka.invoiceakik.util;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;

public final class FormatRupiah {

    private FormatRupiah() {
    }

    /** 250000 menjadi "250.000". */
    public static String angka(long nilai) {
        DecimalFormatSymbols simbol = new DecimalFormatSymbols();
        simbol.setGroupingSeparator('.');
        DecimalFormat format = new DecimalFormat("#,##0", simbol);
        return format.format(nilai);
    }

    /** 250000 menjadi "Rp250.000". */
    public static String rupiah(long nilai) {
        return (nilai < 0 ? "-Rp" : "Rp") + angka(Math.abs(nilai));
    }

    /**
     * "Rp250.000", "250.000", atau "250000" menjadi 250000.
     * Mengembalikan 0 jika tidak ada angka sama sekali.
     */
    public static long parse(String teks) {
        if (teks == null) {
            return 0;
        }
        String angka = teks.replaceAll("[^0-9]", "");
        if (angka.isEmpty()) {
            return 0;
        }
        if (angka.length() > 15) {
            throw new IllegalArgumentException("Angka terlalu besar");
        }
        return Long.parseLong(angka);
    }

    /**
     * Memformat teks angka yang sedang diketik menjadi pemisah ribuan ("250.000").
     * Mengembalikan "" jika tidak ada angka. Panjang digit dibatasi 12 digit.
     */
    public static String formatInputRibuan(String teks) {
        if (teks == null) {
            return "";
        }
        String digit = teks.replaceAll("[^0-9]", "");
        if (digit.isEmpty()) {
            return "";
        }
        if (digit.length() > 12) {
            digit = digit.substring(0, 12);
        }
        return angka(Long.parseLong(digit));
    }
}
