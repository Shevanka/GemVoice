package com.shevanka.invoiceakik.util;

/** Format nomor invoice: INV-YYYYMMDD-XXX, urutan mulai dari 001 setiap hari. */
public final class NomorInvoiceUtil {

    private static final String AWALAN = "INV-";

    private NomorInvoiceUtil() {
    }

    public static String buat(String kodeTanggal, int urutan) {
        if (urutan < 1) {
            throw new IllegalArgumentException("Urutan mulai dari 1");
        }
        return String.format(java.util.Locale.US, "%s%s-%03d", AWALAN, kodeTanggal, urutan);
    }

    /** Pola LIKE untuk mencari semua invoice pada satu hari. */
    public static String polaHari(String kodeTanggal) {
        return AWALAN + kodeTanggal + "-%";
    }

    /**
     * Nomor berikutnya setelah nomor terakhir hari itu.
     * nomorTerakhir boleh null jika belum ada invoice hari itu.
     */
    public static String berikutnya(String kodeTanggal, String nomorTerakhir) {
        if (nomorTerakhir == null) {
            return buat(kodeTanggal, 1);
        }
        String urutan = nomorTerakhir.substring(nomorTerakhir.lastIndexOf('-') + 1);
        return buat(kodeTanggal, Integer.parseInt(urutan) + 1);
    }
}
