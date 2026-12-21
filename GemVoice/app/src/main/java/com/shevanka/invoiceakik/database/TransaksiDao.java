package com.shevanka.invoiceakik.database;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.shevanka.invoiceakik.model.DetailTransaksi;
import com.shevanka.invoiceakik.model.Pelanggan;
import com.shevanka.invoiceakik.model.StatusPesanan;
import com.shevanka.invoiceakik.model.Transaksi;
import com.shevanka.invoiceakik.util.NomorInvoiceUtil;
import com.shevanka.invoiceakik.util.TanggalUtil;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TransaksiDao extends BaseDao<Transaksi> {

    /**
     * Header transaksi + nama pelanggan + ringkasan jasa (nama jasa pertama dan jumlah item),
     * dipakai semua query daftar agar baris bisa menampilkan ikon jasa tanpa memuat semua item.
     */
    private static final String SELECT_DENGAN_NAMA =
            "SELECT t.*, p.nama AS nama_pelanggan, "
                    + "(SELECT j.nama_jasa FROM " + DatabaseHelper.TABEL_DETAIL + " d "
                    + "JOIN " + DatabaseHelper.TABEL_JASA + " j ON j.id_jasa = d.id_jasa "
                    + "WHERE d.id_transaksi = t.id_transaksi ORDER BY d.id_detail LIMIT 1) AS jasa_utama, "
                    + "(SELECT COUNT(*) FROM " + DatabaseHelper.TABEL_DETAIL + " d "
                    + "WHERE d.id_transaksi = t.id_transaksi) AS jumlah_jasa "
                    + "FROM " + DatabaseHelper.TABEL_TRANSAKSI + " t "
                    + "JOIN " + DatabaseHelper.TABEL_PELANGGAN + " p ON p.id_pelanggan = t.id_pelanggan ";

    private final PelangganDao pelangganDao;

    public TransaksiDao(DatabaseHelper helper) {
        super(helper);
        this.pelangganDao = new PelangganDao(helper);
    }

    @Override
    protected String getNamaTabel() {
        return DatabaseHelper.TABEL_TRANSAKSI;
    }

    @Override
    protected String getKolomId() {
        return "id_transaksi";
    }

    @Override
    protected String getUrutanDefault() {
        return "tanggal DESC, id_transaksi DESC";
    }

    @Override
    protected Transaksi dariCursor(Cursor cursor) {
        Transaksi t = new Transaksi();
        t.setId(angka(cursor, "id_transaksi"));
        t.setNoInvoice(teks(cursor, "no_invoice"));
        t.setIdPelanggan(angka(cursor, "id_pelanggan"));
        t.setTotal(angka(cursor, "total"));
        t.setTanggal(teks(cursor, "tanggal"));
        t.setStatusKirimWa(angka(cursor, "status_kirim_wa") == 1);
        t.setStatusPesanan(StatusPesanan.dariKode(teks(cursor, "status_pesanan")));
        t.setUangMuka(angka(cursor, "uang_muka"));
        int kolomNama = cursor.getColumnIndex("nama_pelanggan");
        if (kolomNama >= 0) {
            t.setNamaPelanggan(cursor.getString(kolomNama));
        }
        int kolomJasa = cursor.getColumnIndex("jasa_utama");
        if (kolomJasa >= 0) {
            t.setNamaJasaUtama(cursor.getString(kolomJasa));
        }
        int kolomJumlah = cursor.getColumnIndex("jumlah_jasa");
        if (kolomJumlah >= 0) {
            t.setJumlahJasa(cursor.getInt(kolomJumlah));
        }
        return t;
    }

    @Override
    protected ContentValues keContentValues(Transaksi t) {
        ContentValues values = new ContentValues();
        values.put("no_invoice", t.getNoInvoice());
        values.put("id_pelanggan", t.getIdPelanggan());
        values.put("total", t.hitungTotal());
        values.put("tanggal", t.getTanggal());
        values.put("status_kirim_wa", t.isStatusKirimWa() ? 1 : 0);
        values.put("status_pesanan", t.getStatusPesanan().getKode());
        values.put("uang_muka", t.getUangMuka());
        return values;
    }

    /**
     * Menyimpan pelanggan (jika baru), header transaksi, dan semua item
     * dalam satu database transaction: semuanya tersimpan, atau tidak sama sekali.
     * Nomor invoice dan tanggal diisi otomatis di sini.
     */
    public Transaksi simpanBaru(Transaksi transaksi, Pelanggan pelanggan) {
        if (!transaksi.isBaru()) {
            throw new IllegalStateException("Transaksi ini sudah tersimpan");
        }
        if (!pelanggan.isValid() || !transaksi.isValid()) {
            throw new IllegalArgumentException("Nama pelanggan dan minimal 1 jasa wajib diisi");
        }

        boolean pelangganBaru = pelanggan.isBaru();
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            if (pelanggan.isBaru()) {
                Pelanggan lama = pelangganDao.cariSama(pelanggan.getNama(), pelanggan.getNoWa());
                if (lama != null) {
                    pelanggan.setId(lama.getId());
                } else {
                    pelangganDao.simpan(pelanggan);
                }
            } else {
                // No WA pelanggan lama bisa baru dilengkapi di form ini.
                pelangganDao.simpan(pelanggan);
            }

            String sekarang = TanggalUtil.sekarang();
            transaksi.setTanggal(sekarang);
            transaksi.setIdPelanggan(pelanggan.getId());
            transaksi.setNamaPelanggan(pelanggan.getNama());
            transaksi.setNoInvoice(nomorInvoiceBerikutnya(db, TanggalUtil.kodeTanggal(sekarang)));
            transaksi.setId(db.insertOrThrow(getNamaTabel(), null, keContentValues(transaksi)));

            for (DetailTransaksi item : transaksi.getItems()) {
                item.setIdTransaksi(transaksi.getId());
                ContentValues values = new ContentValues();
                values.put("id_transaksi", item.getIdTransaksi());
                values.put("id_jasa", item.getIdJasa());
                values.put("harga", item.getHarga());
                values.put("catatan", item.getCatatan());
                item.setId(db.insertOrThrow(DatabaseHelper.TABEL_DETAIL, null, values));
            }

            db.setTransactionSuccessful();
            return transaksi;
        } catch (RuntimeException e) {
            // Rollback membatalkan semua insert, jadi id di objek juga dikembalikan
            // supaya tombol Simpan bisa dicoba lagi dengan aman.
            transaksi.setId(0);
            for (DetailTransaksi item : transaksi.getItems()) {
                item.setId(0);
            }
            if (pelangganBaru) {
                pelanggan.setId(0);
            }
            throw e;
        } finally {
            db.endTransaction();
        }
    }

    /** Invoice tidak diubah setelah tersimpan; pakai simpanBaru() atau tandaiTerkirimWa(). */
    @Override
    public long simpan(Transaksi transaksi) {
        throw new UnsupportedOperationException("Gunakan simpanBaru(transaksi, pelanggan)");
    }

    private String nomorInvoiceBerikutnya(SQLiteDatabase db, String kodeTanggal) {
        // Urut berdasarkan panjang dulu supaya -1000 dianggap lebih besar dari -999.
        try (Cursor cursor = db.rawQuery(
                "SELECT no_invoice FROM " + getNamaTabel() + " WHERE no_invoice LIKE ? "
                        + "ORDER BY length(no_invoice) DESC, no_invoice DESC LIMIT 1",
                new String[]{NomorInvoiceUtil.polaHari(kodeTanggal)})) {
            String terakhir = cursor.moveToFirst() ? cursor.getString(0) : null;
            return NomorInvoiceUtil.berikutnya(kodeTanggal, terakhir);
        }
    }

    /** Header + semua item, untuk layar Detail Invoice dan pesan WA. */
    public Transaksi cariLengkap(long idTransaksi) {
        List<Transaksi> hasil = queryDenganNama("WHERE t.id_transaksi = ?", idSebagaiArg(idTransaksi), "1");
        if (hasil.isEmpty()) {
            return null;
        }
        Transaksi transaksi = hasil.get(0);
        try (Cursor cursor = helper.getReadableDatabase().rawQuery(
                "SELECT d.*, j.nama_jasa FROM " + DatabaseHelper.TABEL_DETAIL + " d "
                        + "JOIN " + DatabaseHelper.TABEL_JASA + " j ON j.id_jasa = d.id_jasa "
                        + "WHERE d.id_transaksi = ? ORDER BY d.id_detail",
                idSebagaiArg(idTransaksi))) {
            while (cursor.moveToNext()) {
                DetailTransaksi item = new DetailTransaksi();
                item.setId(angka(cursor, "id_detail"));
                item.setIdTransaksi(angka(cursor, "id_transaksi"));
                item.setIdJasa(angka(cursor, "id_jasa"));
                item.setNamaJasa(teks(cursor, "nama_jasa"));
                item.setHarga(angka(cursor, "harga"));
                item.setCatatan(teks(cursor, "catatan"));
                transaksi.tambahItem(item);
            }
        }
        return transaksi;
    }

    public List<Transaksi> terakhir(int batas) {
        return queryDenganNama("", null, String.valueOf(batas));
    }

    /** hari dalam format yyyy-MM-dd. */
    public List<Transaksi> padaHari(String hari) {
        return queryDenganNama("WHERE date(t.tanggal) = ?", new String[]{hari}, null);
    }

    /** bulan dalam format yyyy-MM. */
    public List<Transaksi> padaBulan(String bulan) {
        return queryDenganNama("WHERE strftime('%Y-%m', t.tanggal) = ?", new String[]{bulan}, null);
    }

    public List<Transaksi> milikPelanggan(long idPelanggan) {
        return queryDenganNama("WHERE t.id_pelanggan = ?", idSebagaiArg(idPelanggan), null);
    }

    public long totalPadaHari(String hari) {
        return angkaPertama(helper.getReadableDatabase(),
                "SELECT COALESCE(SUM(total), 0) FROM " + getNamaTabel() + " WHERE date(tanggal) = ?",
                new String[]{hari});
    }

    public long jumlahPadaHari(String hari) {
        return angkaPertama(helper.getReadableDatabase(),
                "SELECT COUNT(*) FROM " + getNamaTabel() + " WHERE date(tanggal) = ?",
                new String[]{hari});
    }

    public long totalPadaBulan(String bulan) {
        return angkaPertama(helper.getReadableDatabase(),
                "SELECT COALESCE(SUM(total), 0) FROM " + getNamaTabel()
                        + " WHERE strftime('%Y-%m', tanggal) = ?",
                new String[]{bulan});
    }

    public void tandaiTerkirimWa(long idTransaksi) {
        ContentValues values = new ContentValues();
        values.put("status_kirim_wa", 1);
        helper.getWritableDatabase().update(getNamaTabel(), values,
                "id_transaksi = ?", idSebagaiArg(idTransaksi));
    }

    /** Pesanan yang masih Dikerjakan atau Selesai (belum Diambil pelanggan). */
    public List<Transaksi> belumDiambil() {
        return queryDenganNama("WHERE t.status_pesanan != ?",
                new String[]{StatusPesanan.DIAMBIL.getKode()}, null);
    }

    public void ubahStatusPesanan(long idTransaksi, StatusPesanan status) {
        if (status == null) {
            throw new IllegalArgumentException("Status pesanan wajib dipilih");
        }
        ContentValues values = new ContentValues();
        values.put("status_pesanan", status.getKode());
        helper.getWritableDatabase().update(getNamaTabel(), values,
                "id_transaksi = ?", idSebagaiArg(idTransaksi));
    }

    /** Total pendapatan per bulan (format yyyy-MM) dalam rentang inklusif. */
    public Map<String, Long> totalPerBulan(String bulanMulai, String bulanAkhir) {
        Map<String, Long> hasil = new HashMap<>();
        String sql = "SELECT strftime('%Y-%m', tanggal) AS bulan, COALESCE(SUM(total), 0) "
                + "FROM " + getNamaTabel()
                + " WHERE strftime('%Y-%m', tanggal) BETWEEN ? AND ? "
                + "GROUP BY bulan";
        try (Cursor cursor = helper.getReadableDatabase().rawQuery(
                sql, new String[]{bulanMulai, bulanAkhir})) {
            while (cursor.moveToNext()) {
                hasil.put(cursor.getString(0), cursor.getLong(1));
            }
        }
        return hasil;
    }

    /** Menandai sisa pembayaran DP sudah dilunasi (uang_muka = total). */
    public void lunasi(long idTransaksi) {
        helper.getWritableDatabase().execSQL(
                "UPDATE " + getNamaTabel() + " SET uang_muka = total WHERE id_transaksi = ?",
                new Object[]{idTransaksi});
    }

    private List<Transaksi> queryDenganNama(String where, String[] args, String limit) {
        String sql = SELECT_DENGAN_NAMA + where + " ORDER BY t.tanggal DESC, t.id_transaksi DESC"
                + (limit == null ? "" : " LIMIT " + Integer.parseInt(limit));
        try (Cursor cursor = helper.getReadableDatabase().rawQuery(sql, args)) {
            return semuaDariCursor(cursor);
        }
    }
}
