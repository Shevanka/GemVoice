package com.shevanka.invoiceakik.database;

import android.content.ContentValues;
import android.database.Cursor;

import com.shevanka.invoiceakik.model.Jasa;

import java.util.List;

public class JasaDao extends BaseDao<Jasa> {

    public JasaDao(DatabaseHelper helper) {
        super(helper);
    }

    @Override
    protected String getNamaTabel() {
        return DatabaseHelper.TABEL_JASA;
    }

    @Override
    protected String getKolomId() {
        return "id_jasa";
    }

    @Override
    protected String getUrutanDefault() {
        return "id_jasa";
    }

    @Override
    protected Jasa dariCursor(Cursor cursor) {
        Jasa j = new Jasa();
        j.setId(angka(cursor, "id_jasa"));
        j.setNamaJasa(teks(cursor, "nama_jasa"));
        j.setHargaDasar(angka(cursor, "harga_dasar"));
        j.setAktif(angka(cursor, "aktif") == 1);
        return j;
    }

    @Override
    protected ContentValues keContentValues(Jasa j) {
        ContentValues values = new ContentValues();
        values.put("nama_jasa", j.getNamaJasa());
        values.put("harga_dasar", j.getHargaDasar());
        values.put("aktif", j.isAktif() ? 1 : 0);
        return values;
    }

    /** Pilihan jasa di dropdown form transaksi. */
    public List<Jasa> semuaAktif() {
        return query("aktif = 1", null, null, null);
    }

    /** Semua jasa untuk layar Atur Jasa: yang aktif di atas, disembunyikan di bawah. */
    public List<Jasa> semuaUrutAktif() {
        return query(null, null, "aktif DESC, id_jasa ASC", null);
    }

    /** Mengecek apakah nama jasa sudah dipakai jasa lain (case-insensitive). */
    public boolean namaSudahDipakai(String namaJasa, long kecualiId) {
        if (namaJasa == null || namaJasa.trim().isEmpty()) {
            return false;
        }
        long jumlah = angkaPertama(helper.getReadableDatabase(),
                "SELECT COUNT(*) FROM " + getNamaTabel()
                        + " WHERE nama_jasa = ? COLLATE NOCASE AND id_jasa != ?",
                new String[]{namaJasa.trim(), String.valueOf(kecualiId)});
        return jumlah > 0;
    }

    /**
     * Jasa tidak dihapus dari tabel, hanya disembunyikan,
     * supaya invoice lama yang memakai jasa ini tetap bisa dibuka.
     */
    public void sembunyikan(long idJasa) {
        ubahAktif(idJasa, false);
    }

    public void tampilkanLagi(long idJasa) {
        ubahAktif(idJasa, true);
    }

    private void ubahAktif(long idJasa, boolean aktif) {
        ContentValues values = new ContentValues();
        values.put("aktif", aktif ? 1 : 0);
        helper.getWritableDatabase().update(getNamaTabel(), values, "id_jasa = ?", idSebagaiArg(idJasa));
    }
}
