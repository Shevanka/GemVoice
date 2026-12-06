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

    /**
     * Format ringkas untuk label grafik batang agar tidak tumpang tindih:
     * 0 -> "0", 250000 -> "250rb", 1500000 -> "1,5jt", 2000000 -> "2jt".
     */
    public static String ringkas(long nilai) {
        if (nilai == 0) {
            return "0";
        }
        String tanda = nilai < 0 ? "-" : "";
        long abs = Math.abs(nilai);
        if (abs >= 1_000_000) {
            long persepuluh = Math.round(abs / 100_000.0);
            if (persepuluh % 10 == 0) {
                return tanda + (persepuluh / 10) + "jt";
            }
            return tanda + (persepuluh / 10) + "," + (persepuluh % 10) + "jt";
        }
        if (abs >= 1_000) {
            long ribu = Math.round(abs / 1_000.0);
            if (ribu >= 1_000) {
                return tanda + "1jt";
            }
            return tanda + ribu + "rb";
        }
        return tanda + abs;
    }
}
