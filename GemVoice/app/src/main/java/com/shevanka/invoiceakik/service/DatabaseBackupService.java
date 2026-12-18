package com.shevanka.invoiceakik.service;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteException;

import com.shevanka.invoiceakik.database.DatabaseHelper;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Layanan cadangkan (backup) dan pulihkan (restore) file SQLite invoice_akik.db
 * melalui Storage Access Framework Android (tanpa izin penyimpanan tambahan).
 */
public class DatabaseBackupService {

    private static final byte[] HEADER_SQLITE =
            "SQLite format 3\0".getBytes(StandardCharsets.US_ASCII);
    private static final String[] TABEL_WAJIB = {
            DatabaseHelper.TABEL_PELANGGAN,
            DatabaseHelper.TABEL_JASA,
            DatabaseHelper.TABEL_TRANSAKSI,
            DatabaseHelper.TABEL_DETAIL
    };

    private final Context appContext;
    private final DatabaseHelper helper;

    public DatabaseBackupService(Context context) {
        this.appContext = context.getApplicationContext();
        this.helper = DatabaseHelper.getInstance(appContext);
    }

    /** Menyalin seluruh database ke OutputStream tujuan setelah checkpoint & flush. */
    public void backup(OutputStream out) throws IOException {
        synchronized (DatabaseHelper.class) {
            // Pastikan database terbentuk dan semua perubahan WAL tersimpan ke file utama.
            SQLiteDatabase db = helper.getWritableDatabase();
            try (Cursor c = db.rawQuery("PRAGMA wal_checkpoint(FULL)", null)) {
                c.moveToFirst();
            }
            helper.close();

            File fileDb = appContext.getDatabasePath(DatabaseHelper.NAMA_DB);
            if (!fileDb.exists()) {
                throw new IOException("File database tidak ditemukan");
            }
            salinFileKeStream(fileDb, out);
            out.flush();
        }
    }

    /**
     * Memvalidasi file cadangan di folder sementara (header SQLite, integrity check,
     * kelengkapan 4 tabel utama, dan versi skema) sebelum mengganti database aktif.
     * Jika penggantian gagal, data sebelumnya dikembalikan.
     */
    public void restore(InputStream in) throws IOException {
        File fileSementara = File.createTempFile("restore_invoice_akik_", ".db", appContext.getCacheDir());
        try {
            salinStreamKeFile(in, fileSementara);
            validasiFileBackup(fileSementara);

            synchronized (DatabaseHelper.class) {
                helper.close();

                File fileDb = appContext.getDatabasePath(DatabaseHelper.NAMA_DB);
                File induk = fileDb.getParentFile();
                if (induk != null && !induk.exists() && !induk.mkdirs()) {
                    throw new IOException("Gagal menyiapkan folder database");
                }

                // Buka ulang agar onUpgrade berjalan otomatis jika cadangan dari versi lama.
                gantiDatabase(fileSementara, fileDb, () -> {
                    try {
                        helper.getWritableDatabase();
                    } catch (RuntimeException e) {
                        helper.close();
                        throw e;
                    }
                });
            }
        } finally {
            //noinspection ResultOfMethodCallIgnored
            fileSementara.delete();
        }
    }

    /**
     * Mengganti isi fileDb dengan sumber. Data lama disalin dulu ke file pengaman dan
     * dikembalikan jika penyalinan atau bukaUlang gagal. Database harus sudah ditutup.
     */
    static void gantiDatabase(File sumber, File fileDb, Runnable bukaUlang) throws IOException {
        File pengaman = new File(fileDb.getPath() + ".sebelum");
        File baru = new File(fileDb.getPath() + ".baru");
        boolean adaDataLama = fileDb.exists();
        try {
            if (adaDataLama) {
                salinFile(fileDb, pengaman);
            }
            salinFile(sumber, baru);
            try {
                hapusFileSampingan(fileDb);
                pindahkan(baru, fileDb);
                bukaUlang.run();
            } catch (IOException | RuntimeException e) {
                hapusFileSampingan(fileDb);
                if (adaDataLama) {
                    pindahkan(pengaman, fileDb);
                } else {
                    //noinspection ResultOfMethodCallIgnored
                    fileDb.delete();
                }
                throw new IOException("File cadangan tidak dapat dibuka, data lama dikembalikan", e);
            }
        } finally {
            //noinspection ResultOfMethodCallIgnored
            baru.delete();
            // Tanpa fileDb, file pengaman adalah satu-satunya salinan data, jadi jangan dihapus.
            if (fileDb.exists()) {
                //noinspection ResultOfMethodCallIgnored
                pengaman.delete();
            }
        }
    }

    /** Di Android renameTo langsung menimpa tujuan, jadi fileDb tidak pernah setengah tertulis. */
    private static void pindahkan(File asal, File tujuan) throws IOException {
        if (asal.renameTo(tujuan)) {
            return;
        }
        // Windows (unit test) menolak rename ke file yang sudah ada.
        if (!tujuan.delete() || !asal.renameTo(tujuan)) {
            throw new IOException("Gagal mengganti file database");
        }
    }

    /** Versi 0 berarti bukan buatan aplikasi; versi lebih baru tidak bisa dibuka aplikasi ini. */
    static void pastikanVersiDidukung(int versi) {
        if (versi < 1) {
            throw new IllegalArgumentException("File bukan cadangan aplikasi Invoice Kios Akik");
        }
        if (versi > DatabaseHelper.VERSI_DB) {
            throw new IllegalArgumentException(
                    "Cadangan dibuat oleh versi aplikasi yang lebih baru. Perbarui aplikasi dulu");
        }
    }

    private void validasiFileBackup(File file) throws IOException {
        if (file.length() < HEADER_SQLITE.length) {
            throw new IllegalArgumentException("File cadangan tidak valid atau kosong");
        }
        byte[] header = new byte[HEADER_SQLITE.length];
        try (InputStream fis = new FileInputStream(file)) {
            int terbaca = fis.read(header);
            if (terbaca < HEADER_SQLITE.length || !isHeaderSqliteValid(header)) {
                throw new IllegalArgumentException("File yang dipilih bukan database SQLite");
            }
        }

        SQLiteDatabase dbUji = null;
        try {
            dbUji = SQLiteDatabase.openDatabase(
                    file.getAbsolutePath(), null, SQLiteDatabase.OPEN_READONLY);

            try (Cursor cek = dbUji.rawQuery("PRAGMA quick_check", null)) {
                if (!cek.moveToFirst() || !"ok".equalsIgnoreCase(cek.getString(0))) {
                    throw new IllegalArgumentException("File database rusak");
                }
            }

            pastikanVersiDidukung(dbUji.getVersion());

            Set<String> tabelAda = new HashSet<>();
            try (Cursor cursor = dbUji.rawQuery(
                    "SELECT name FROM sqlite_master WHERE type = 'table'", null)) {
                while (cursor.moveToNext()) {
                    tabelAda.add(cursor.getString(0));
                }
            }
            for (String wajib : TABEL_WAJIB) {
                if (!tabelAda.contains(wajib)) {
                    throw new IllegalArgumentException("File bukan cadangan aplikasi Invoice Kios Akik");
                }
            }
        } catch (SQLiteException e) {
            throw new IllegalArgumentException("File database tidak dapat dibaca", e);
        } finally {
            if (dbUji != null) {
                dbUji.close();
            }
        }
    }

    /** Memeriksa 16 byte pertama header standar SQLite 3. */
    public static boolean isHeaderSqliteValid(byte[] header) {
        if (header == null || header.length < HEADER_SQLITE.length) {
            return false;
        }
        return Arrays.equals(Arrays.copyOf(header, HEADER_SQLITE.length), HEADER_SQLITE);
    }

    private static void hapusFileSampingan(File fileDb) {
        String path = fileDb.getAbsolutePath();
        //noinspection ResultOfMethodCallIgnored
        new File(path + "-wal").delete();
        //noinspection ResultOfMethodCallIgnored
        new File(path + "-shm").delete();
        //noinspection ResultOfMethodCallIgnored
        new File(path + "-journal").delete();
    }

    private static void salinFile(File sumber, File tujuan) throws IOException {
        try (InputStream in = new FileInputStream(sumber)) {
            salinStreamKeFile(in, tujuan);
        }
    }

    private static void salinFileKeStream(File sumber, OutputStream tujuan) throws IOException {
        byte[] buffer = new byte[8192];
        try (InputStream in = new FileInputStream(sumber)) {
            int n;
            while ((n = in.read(buffer)) > 0) {
                tujuan.write(buffer, 0, n);
            }
        }
    }

    private static void salinStreamKeFile(InputStream sumber, File tujuan) throws IOException {
        byte[] buffer = new byte[8192];
        try (OutputStream out = new FileOutputStream(tujuan)) {
            int n;
            while ((n = sumber.read(buffer)) > 0) {
                out.write(buffer, 0, n);
            }
        }
    }
}
