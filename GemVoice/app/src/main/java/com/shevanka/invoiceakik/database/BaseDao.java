package com.shevanka.invoiceakik.database;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.shevanka.invoiceakik.model.Entitas;

import java.util.ArrayList;
import java.util.List;

/**
 * CRUD umum yang cukup ditulis sekali (inheritance).
 * Kelas turunan hanya menjelaskan nama tabel dan cara mengubah
 * baris tabel menjadi objek dan sebaliknya (abstraction).
 */
public abstract class BaseDao<T extends Entitas> {

    protected final DatabaseHelper helper;

    protected BaseDao(DatabaseHelper helper) {
        this.helper = helper;
    }

    protected abstract String getNamaTabel();

    protected abstract String getKolomId();

    protected abstract String getUrutanDefault();

    protected abstract T dariCursor(Cursor cursor);

    protected abstract ContentValues keContentValues(T entitas);

    /** Insert jika entitas baru, update jika sudah punya id. Mengembalikan id. */
    public long simpan(T entitas) {
        if (!entitas.isValid()) {
            throw new IllegalArgumentException("Data belum lengkap");
        }
        SQLiteDatabase db = helper.getWritableDatabase();
        ContentValues values = keContentValues(entitas);
        if (entitas.isBaru()) {
            entitas.setId(db.insertOrThrow(getNamaTabel(), null, values));
        } else {
            db.update(getNamaTabel(), values, getKolomId() + " = ?", idSebagaiArg(entitas.getId()));
        }
        return entitas.getId();
    }

    public T cariById(long id) {
        List<T> hasil = query(getKolomId() + " = ?", idSebagaiArg(id), null, "1");
        return hasil.isEmpty() ? null : hasil.get(0);
    }

    public List<T> semua() {
        return query(null, null, getUrutanDefault(), null);
    }

    public boolean hapus(long id) {
        return helper.getWritableDatabase()
                .delete(getNamaTabel(), getKolomId() + " = ?", idSebagaiArg(id)) > 0;
    }

    protected List<T> query(String where, String[] args, String orderBy, String limit) {
        try (Cursor cursor = helper.getReadableDatabase().query(
                getNamaTabel(), null, where, args, null, null,
                orderBy == null ? getUrutanDefault() : orderBy, limit)) {
            return semuaDariCursor(cursor);
        }
    }

    protected List<T> semuaDariCursor(Cursor cursor) {
        List<T> hasil = new ArrayList<>();
        while (cursor.moveToNext()) {
            hasil.add(dariCursor(cursor));
        }
        return hasil;
    }

    protected static String[] idSebagaiArg(long id) {
        return new String[]{String.valueOf(id)};
    }

    protected static long angkaPertama(SQLiteDatabase db, String sql, String[] args) {
        try (Cursor cursor = db.rawQuery(sql, args)) {
            return cursor.moveToFirst() ? cursor.getLong(0) : 0;
        }
    }

    protected static String teks(Cursor cursor, String kolom) {
        int i = cursor.getColumnIndexOrThrow(kolom);
        return cursor.isNull(i) ? null : cursor.getString(i);
    }

    protected static long angka(Cursor cursor, String kolom) {
        return cursor.getLong(cursor.getColumnIndexOrThrow(kolom));
    }
}
