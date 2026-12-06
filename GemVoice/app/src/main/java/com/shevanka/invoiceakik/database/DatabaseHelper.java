package com.shevanka.invoiceakik.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/** Skema database sesuai PRD bagian 7. Satu instance untuk seluruh aplikasi. */
public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String NAMA_DB = "invoice_akik.db";
    private static final int VERSI_DB = 2;

    public static final String TABEL_PELANGGAN = "pelanggan";
    public static final String TABEL_JASA = "jasa";
    public static final String TABEL_TRANSAKSI = "transaksi";
    public static final String TABEL_DETAIL = "detail_transaksi";

    private static DatabaseHelper instance;

    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new DatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    private DatabaseHelper(Context context) {
        super(context, NAMA_DB, null, VERSI_DB);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        // Foreign key SQLite mati secara default.
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABEL_PELANGGAN + " ("
                + "id_pelanggan INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "nama TEXT NOT NULL, "
                + "no_wa TEXT, "
                + "created_at TEXT)");

        db.execSQL("CREATE TABLE " + TABEL_JASA + " ("
                + "id_jasa INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "nama_jasa TEXT NOT NULL UNIQUE COLLATE NOCASE, "
                + "harga_dasar INTEGER NOT NULL, "
                + "aktif INTEGER DEFAULT 1)");

        db.execSQL("CREATE TABLE " + TABEL_TRANSAKSI + " ("
                + "id_transaksi INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "no_invoice TEXT NOT NULL UNIQUE, "
                + "id_pelanggan INTEGER NOT NULL REFERENCES " + TABEL_PELANGGAN + "(id_pelanggan), "
                + "total INTEGER NOT NULL, "
                + "tanggal TEXT NOT NULL, "
                + "status_kirim_wa INTEGER DEFAULT 0, "
                + "status_pesanan TEXT NOT NULL DEFAULT 'DIKERJAKAN', "
                + "uang_muka INTEGER NOT NULL DEFAULT 0)");

        db.execSQL("CREATE TABLE " + TABEL_DETAIL + " ("
                + "id_detail INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "id_transaksi INTEGER NOT NULL REFERENCES " + TABEL_TRANSAKSI
                + "(id_transaksi) ON DELETE CASCADE, "
                + "id_jasa INTEGER NOT NULL REFERENCES " + TABEL_JASA + "(id_jasa), "
                + "harga INTEGER NOT NULL, "
                + "catatan TEXT)");

        db.execSQL("CREATE INDEX idx_transaksi_tanggal ON " + TABEL_TRANSAKSI + "(tanggal)");
        db.execSQL("CREATE INDEX idx_transaksi_pelanggan ON " + TABEL_TRANSAKSI + "(id_pelanggan)");
        db.execSQL("CREATE INDEX idx_detail_transaksi ON " + TABEL_DETAIL + "(id_transaksi)");

        isiJasaAwal(db);
    }

    private void isiJasaAwal(SQLiteDatabase db) {
        tambahJasa(db, "Buat cincin", 250_000);
        tambahJasa(db, "Patri", 20_000);
        tambahJasa(db, "Cuci", 20_000);
        tambahJasa(db, "Patri + cuci", 30_000);
    }

    private void tambahJasa(SQLiteDatabase db, String nama, long harga) {
        ContentValues values = new ContentValues();
        values.put("nama_jasa", nama);
        values.put("harga_dasar", harga);
        values.put("aktif", 1);
        db.insertOrThrow(TABEL_JASA, null, values);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int versiLama, int versiBaru) {
        // Perubahan skema ditulis sebagai ALTER TABLE, jangan DROP TABLE,
        // supaya data di HP ayah tidak hilang.
        if (versiLama < 2) {
            db.execSQL("ALTER TABLE " + TABEL_TRANSAKSI
                    + " ADD COLUMN status_pesanan TEXT NOT NULL DEFAULT 'DIAMBIL'");
            db.execSQL("ALTER TABLE " + TABEL_TRANSAKSI
                    + " ADD COLUMN uang_muka INTEGER NOT NULL DEFAULT 0");
        }
    }
}
