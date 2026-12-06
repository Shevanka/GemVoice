package com.shevanka.invoiceakik.database;

import android.content.ContentValues;
import android.database.Cursor;

import com.shevanka.invoiceakik.model.Pelanggan;
import com.shevanka.invoiceakik.util.NomorWaUtil;
import com.shevanka.invoiceakik.util.TanggalUtil;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PelangganDao extends BaseDao<Pelanggan> {

    public PelangganDao(DatabaseHelper helper) {
        super(helper);
    }

    @Override
    protected String getNamaTabel() {
        return DatabaseHelper.TABEL_PELANGGAN;
    }

    @Override
    protected String getKolomId() {
        return "id_pelanggan";
    }

    @Override
    protected String getUrutanDefault() {
        return "nama COLLATE NOCASE";
    }

    @Override
    protected Pelanggan dariCursor(Cursor cursor) {
        Pelanggan p = new Pelanggan();
        p.setId(angka(cursor, "id_pelanggan"));
        p.setNama(teks(cursor, "nama"));
        p.setNoWa(teks(cursor, "no_wa"));
        p.setCreatedAt(teks(cursor, "created_at"));
        return p;
    }

    @Override
    protected ContentValues keContentValues(Pelanggan p) {
        if (p.getCreatedAt() == null) {
            p.setCreatedAt(TanggalUtil.sekarang());
        }
        ContentValues values = new ContentValues();
        values.put("nama", p.getNama());
        values.put("no_wa", p.getNoWa());
        values.put("created_at", p.getCreatedAt());
        return values;
    }

    /** Untuk kolom cari di layar Pelanggan: cocok sebagian nama atau no WA. */
    public List<Pelanggan> cari(String kataKunci) {
        String kunci = kataKunci == null ? "" : kataKunci.trim();
        if (kunci.isEmpty()) {
            return semua();
        }
        // Pengguna biasa mengetik 0812..., padahal tersimpan 62812...
        String kunciWa = kunci.replaceAll("[^0-9]", "");
        if (kunciWa.startsWith("0")) {
            kunciWa = "62" + kunciWa.substring(1);
        }
        if (kunciWa.isEmpty()) {
            return query("nama LIKE ?", new String[]{"%" + kunci + "%"}, null, null);
        }
        return query("nama LIKE ? OR no_wa LIKE ?",
                new String[]{"%" + kunci + "%", "%" + kunciWa + "%"}, null, null);
    }

    /** Saran nama saat mengetik di form transaksi. */
    public List<Pelanggan> saranNama(String awalan, int batas) {
        return query("nama LIKE ?", new String[]{"%" + awalan.trim() + "%"},
                null, String.valueOf(batas));
    }

    /**
     * Pelanggan dengan nama dan no WA yang sama, supaya data tidak dobel
     * walaupun ayah mengetik ulang nama tanpa memilih saran.
     */
    public Pelanggan cariSama(String nama, String noWa) {
        List<Pelanggan> hasil;
        if (noWa == null || noWa.trim().isEmpty()) {
            hasil = query("nama = ? COLLATE NOCASE AND no_wa IS NULL",
                    new String[]{nama.trim()}, null, "1");
        } else {
            hasil = query("nama = ? COLLATE NOCASE AND no_wa = ?",
                    new String[]{nama.trim(), NomorWaUtil.normalisasi(noWa)}, null, "1");
        }
        return hasil.isEmpty() ? null : hasil.get(0);
    }

    public long jumlahTransaksi(long idPelanggan) {
        return angkaPertama(helper.getReadableDatabase(),
                "SELECT COUNT(*) FROM " + DatabaseHelper.TABEL_TRANSAKSI + " WHERE id_pelanggan = ?",
                idSebagaiArg(idPelanggan));
    }

    public long jumlahSemua() {
        return angkaPertama(helper.getReadableDatabase(),
                "SELECT COUNT(*) FROM " + getNamaTabel(), null);
    }

    /** Menghitung jumlah transaksi per id_pelanggan dalam satu query. */
    public Map<Long, Long> semuaJumlahTransaksi() {
        Map<Long, Long> hasil = new HashMap<>();
        String sql = "SELECT id_pelanggan, COUNT(*) FROM "
                + DatabaseHelper.TABEL_TRANSAKSI + " GROUP BY id_pelanggan";
        try (Cursor cursor = helper.getReadableDatabase().rawQuery(sql, null)) {
            while (cursor.moveToNext()) {
                hasil.put(cursor.getLong(0), cursor.getLong(1));
            }
        }
        return hasil;
    }
}
