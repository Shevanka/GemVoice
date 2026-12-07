package com.shevanka.invoiceakik.util;

import java.text.DateFormatSymbols;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Semua tanggal di database disimpan sebagai teks yyyy-MM-dd HH:mm:ss
 * (waktu lokal HP), supaya fungsi date() dan strftime() SQLite bisa dipakai.
 */
public final class TanggalUtil {

    public static final String FORMAT_DB = "yyyy-MM-dd HH:mm:ss";
    private static final String FORMAT_HARI = "yyyy-MM-dd";
    private static final String FORMAT_BULAN = "yyyy-MM";
    private static final Locale INDONESIA = Locale.forLanguageTag("id-ID");
    private static final String[] BULAN_SINGKAT = {
            "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
            "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
    };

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
        return ubahFormat(tanggalDb, FORMAT_DB, "d MMMM yyyy, HH:mm");
    }

    /** "2026-11-30 14:25:00" menjadi "30 November 2026". */
    public static String tampilTanggal(String tanggalDb) {
        return ubahFormat(tanggalDb, FORMAT_DB, "d MMMM yyyy");
    }

    /** "2026-11-30" menjadi "30 November 2026". */
    public static String tampilHari(String hariDb) {
        return ubahFormat(hariDb, FORMAT_HARI, "d MMMM yyyy");
    }

    /** "2026-11" menjadi "November 2026". */
    public static String tampilBulan(String bulanDb) {
        return ubahFormat(bulanDb, FORMAT_BULAN, "MMMM yyyy");
    }

    /** Menggeser hariDb ("yyyy-MM-dd") sejumlah selisihHari (positif/negatif). */
    public static String geserHari(String hariDb, int selisihHari) {
        Calendar cal = keKalender(hariDb, FORMAT_HARI);
        cal.add(Calendar.DAY_OF_MONTH, selisihHari);
        return new SimpleDateFormat(FORMAT_HARI, Locale.US).format(cal.getTime());
    }

    /** Menggeser bulanDb ("yyyy-MM") sejumlah selisihBulan (positif/negatif). */
    public static String geserBulan(String bulanDb, int selisihBulan) {
        Calendar cal = keKalender(bulanDb, FORMAT_BULAN);
        cal.add(Calendar.MONTH, selisihBulan);
        return new SimpleDateFormat(FORMAT_BULAN, Locale.US).format(cal.getTime());
    }

    /** Membentuk "yyyy-MM-dd" dari tahun, bulan (1..12), dan tanggal (1..31). */
    public static String formatHari(int tahun, int bulanSatuSampaiDuabelas, int tanggal) {
        return String.format(Locale.US, "%04d-%02d-%02d", tahun, bulanSatuSampaiDuabelas, tanggal);
    }

    /** Membentuk "yyyy-MM" dari tahun dan bulan (1..12). */
    public static String formatBulan(int tahun, int bulanSatuSampaiDuabelas) {
        return String.format(Locale.US, "%04d-%02d", tahun, bulanSatuSampaiDuabelas);
    }

    public static int tahunDari(String tanggalAtauBulan) {
        return Integer.parseInt(tanggalAtauBulan.substring(0, 4));
    }

    /** Mengembalikan bulan 1..12 dari "yyyy-MM" atau "yyyy-MM-dd". */
    public static int bulanKeDari(String tanggalAtauBulan) {
        return Integer.parseInt(tanggalAtauBulan.substring(5, 7));
    }

    /** Mengembalikan tanggal 1..31 dari "yyyy-MM-dd". */
    public static int hariKeDari(String hariDb) {
        return Integer.parseInt(hariDb.substring(8, 10));
    }

    /** Daftar 12 nama bulan dalam bahasa Indonesia (Januari..Desember). */
    public static String[] daftarNamaBulan() {
        String[] bulan = new DateFormatSymbols(INDONESIA).getMonths();
        String[] hasil = new String[12];
        System.arraycopy(bulan, 0, hasil, 0, 12);
        return hasil;
    }

    /** "2026-12-07 14:25:00" menjadi "7 Des, 14:25", untuk baris daftar transaksi yang ringkas. */
    public static String tampilSingkat(String tanggalDb) {
        if (tanggalDb == null || tanggalDb.length() < 16) {
            throw new IllegalArgumentException("Tanggal tidak valid: " + tanggalDb);
        }
        int hari = hariKeDari(tanggalDb.substring(0, 10));
        return hari + " " + tampilBulanSingkat(tanggalDb.substring(0, 7)) + ", " + tanggalDb.substring(11, 16);
    }

    /** "2026-11" menjadi "Nov", untuk label grafik batang. */
    public static String tampilBulanSingkat(String bulanDb) {
        int indeks = bulanKeDari(bulanDb) - 1;
        if (indeks < 0 || indeks >= BULAN_SINGKAT.length) {
            throw new IllegalArgumentException("Bulan tidak valid: " + bulanDb);
        }
        return BULAN_SINGKAT[indeks];
    }

    /**
     * Menghasilkan daftar sejumlah bulan secara kronologis berakhir pada bulanAkhir
     * (misalnya 6 bulan terakhir untuk grafik pendapatan bulanan).
     */
    public static List<String> daftarBulanMundur(String bulanAkhir, int jumlah) {
        List<String> hasil = new ArrayList<>();
        for (int i = jumlah - 1; i >= 0; i--) {
            hasil.add(geserBulan(bulanAkhir, -i));
        }
        return hasil;
    }

    private static Calendar keKalender(String teks, String polaAsal) {
        try {
            SimpleDateFormat parser = new SimpleDateFormat(polaAsal, Locale.US);
            parser.setLenient(false);
            Date tanggal = parser.parse(teks);
            Calendar cal = Calendar.getInstance();
            cal.setTime(tanggal);
            return cal;
        } catch (ParseException e) {
            throw new IllegalArgumentException("Format tanggal salah: " + teks, e);
        }
    }

    private static String ubahFormat(String teks, String polaAsal, String polaTujuan) {
        Calendar cal = keKalender(teks, polaAsal);
        return new SimpleDateFormat(polaTujuan, INDONESIA).format(cal.getTime());
    }
}
