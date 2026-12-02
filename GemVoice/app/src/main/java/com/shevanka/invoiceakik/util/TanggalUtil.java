package com.shevanka.invoiceakik.util;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Semua tanggal di database disimpan sebagai teks yyyy-MM-dd HH:mm:ss
 * (waktu lokal HP), supaya fungsi date() dan strftime() SQLite bisa dipakai.
 */
public final class TanggalUtil {

    public static final String FORMAT_DB = "yyyy-MM-dd HH:mm:ss";
    private static final Locale INDONESIA = Locale.forLanguageTag("id-ID");

    private TanggalUtil() {
    }

    public static String keDb(Date tanggal) {
        return new SimpleDateFormat(FORMAT_DB, Locale.US).format(tanggal);
    }

    public static String sekarang() {
        return keDb(new Date());
    }

    /** "2026-11-30 14:25:00" menjadi "20261130", untuk nomor invoice. */
    public static String kodeTanggal(String tanggalDb) {
        return tanggalDb.substring(0, 10).replace("-", "");
    }

    /** "2026-11-30 14:25:00" menjadi "2026-11-30", untuk filter per hari. */
    public static String hari(String tanggalDb) {
        return tanggalDb.substring(0, 10);
    }

    /** "2026-11-30 14:25:00" menjadi "2026-11", untuk filter per bulan. */
    public static String bulan(String tanggalDb) {
        return tanggalDb.substring(0, 7);
    }

    /** "2026-11-30 14:25:00" menjadi "30 November 2026, 14:25". */
    public static String tampil(String tanggalDb) {
        return ubahFormat(tanggalDb, "d MMMM yyyy, HH:mm");
    }

    /** "2026-11-30 14:25:00" menjadi "30 November 2026". */
    public static String tampilTanggal(String tanggalDb) {
        return ubahFormat(tanggalDb, "d MMMM yyyy");
    }

    private static String ubahFormat(String tanggalDb, String pola) {
        try {
            Date tanggal = new SimpleDateFormat(FORMAT_DB, Locale.US).parse(tanggalDb);
            return new SimpleDateFormat(pola, INDONESIA).format(tanggal);
        } catch (ParseException e) {
            throw new IllegalArgumentException("Format tanggal salah: " + tanggalDb, e);
        }
    }
}
