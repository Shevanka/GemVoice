package com.shevanka.invoiceakik.util;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;

public final class NomorWaUtil {

    private static final int MIN_DIGIT = 10;
    private static final int MAX_DIGIT = 15;

    private NomorWaUtil() {
    }

    /**
     * Mengubah nomor yang diketik menjadi format wa.me (628xxx).
     * Spasi, tanda hubung, tanda kurung, dan + dibuang.
     *
     * @throws IllegalArgumentException jika nomor tidak diawali 08 atau 62,
     *                                  atau panjangnya kurang dari 10 digit
     */
    public static String normalisasi(String input) {
        if (input == null) {
            throw new IllegalArgumentException("Nomor WA kosong");
        }
        String angka = input.replaceAll("[\\s\\-()+.]", "");
        if (!angka.matches("\\d+")) {
            throw new IllegalArgumentException("Nomor WA hanya boleh berisi angka");
        }
        if (angka.length() < MIN_DIGIT) {
            throw new IllegalArgumentException("Nomor WA minimal " + MIN_DIGIT + " digit");
        }
        if (angka.startsWith("08")) {
            angka = "62" + angka.substring(1);
        } else if (!angka.startsWith("62")) {
            throw new IllegalArgumentException("Nomor WA harus diawali 08 atau 62");
        }
        if (angka.length() > MAX_DIGIT) {
            throw new IllegalArgumentException("Nomor WA terlalu panjang");
        }
        return angka;
    }

    public static boolean isValid(String input) {
        try {
            normalisasi(input);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /** https://wa.me/628xxx?text=... dengan spasi di-encode sebagai %20. */
    public static String buatLinkWa(String noWa, String pesan) {
        try {
            String teks = URLEncoder.encode(pesan, "UTF-8").replace("+", "%20");
            return "https://wa.me/" + normalisasi(noWa) + "?text=" + teks;
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException("UTF-8 tidak tersedia", e);
        }
    }
}
