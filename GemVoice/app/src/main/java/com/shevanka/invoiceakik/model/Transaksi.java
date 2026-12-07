package com.shevanka.invoiceakik.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Satu transaksi = satu invoice. Daftar jasanya disimpan sebagai
 * List&lt;DetailTransaksi&gt; (composition), dan total dihitung dari item,
 * bukan diketik manual.
 */
public class Transaksi extends Entitas {

    private String noInvoice;
    private long idPelanggan;
    private String namaPelanggan;  // hasil JOIN ke tabel pelanggan, untuk daftar
    private String namaJasaUtama;  // jasa pertama, untuk ikon di daftar (tanpa memuat semua item)
    private int jumlahJasa;        // jumlah item jasa, untuk daftar
    private String tanggal;  // yyyy-MM-dd HH:mm:ss
    private boolean statusKirimWa;
    private StatusPesanan statusPesanan = StatusPesanan.DIKERJAKAN;
    private long uangMuka;  // 0 berarti tanpa DP (bayar penuh / lunas)
    private long total;
    private final List<DetailTransaksi> items = new ArrayList<>();

    public String getNoInvoice() {
        return noInvoice;
    }

    public void setNoInvoice(String noInvoice) {
        this.noInvoice = noInvoice;
    }

    public long getIdPelanggan() {
        return idPelanggan;
    }

    public void setIdPelanggan(long idPelanggan) {
        this.idPelanggan = idPelanggan;
    }

    public String getNamaPelanggan() {
        return namaPelanggan;
    }

    public void setNamaPelanggan(String namaPelanggan) {
        this.namaPelanggan = namaPelanggan;
    }

    public String getNamaJasaUtama() {
        return namaJasaUtama;
    }

    public void setNamaJasaUtama(String namaJasaUtama) {
        this.namaJasaUtama = namaJasaUtama;
    }

    /** Jumlah item jasa: dari daftar item bila sudah dimuat, jika tidak dari hasil query daftar. */
    public int getJumlahJasa() {
        return items.isEmpty() ? jumlahJasa : items.size();
    }

    public void setJumlahJasa(int jumlahJasa) {
        this.jumlahJasa = jumlahJasa;
    }

    public String getTanggal() {
        return tanggal;
    }

    public void setTanggal(String tanggal) {
        this.tanggal = tanggal;
    }

    public boolean isStatusKirimWa() {
        return statusKirimWa;
    }

    public void setStatusKirimWa(boolean statusKirimWa) {
        this.statusKirimWa = statusKirimWa;
    }

    public StatusPesanan getStatusPesanan() {
        return statusPesanan;
    }

    public void setStatusPesanan(StatusPesanan statusPesanan) {
        if (statusPesanan == null) {
            throw new IllegalArgumentException("Status pesanan wajib dipilih");
        }
        this.statusPesanan = statusPesanan;
    }

    public long getUangMuka() {
        return uangMuka;
    }

    /** 0 berarti tanpa DP (langsung lunas). Nilai negatif ditolak. */
    public void setUangMuka(long uangMuka) {
        if (uangMuka < 0) {
            throw new IllegalArgumentException("Uang muka tidak boleh negatif");
        }
        this.uangMuka = uangMuka;
    }

    public boolean punyaUangMuka() {
        return uangMuka > 0;
    }

    /** Sisa yang masih harus dibayar pelanggan jika memakai uang muka (DP). */
    public long getSisaPembayaran() {
        if (uangMuka <= 0) {
            return 0;
        }
        return Math.max(0, getTotal() - uangMuka);
    }

    public boolean isLunas() {
        return getSisaPembayaran() == 0;
    }

    /** Menandai pesanan ber-DP sudah dibayar lunas (uangMuka = total). */
    public void lunasi() {
        if (uangMuka > 0) {
            uangMuka = getTotal();
        }
    }

    /** Daftar item hanya bisa diubah lewat tambahItem() dan hapusItem(). */
    public List<DetailTransaksi> getItems() {
        return Collections.unmodifiableList(items);
    }

    public void tambahItem(DetailTransaksi item) {
        if (item == null) {
            throw new IllegalArgumentException("Item tidak boleh kosong");
        }
        items.add(item);
        hitungTotal();
    }

    public DetailTransaksi hapusItem(int posisi) {
        DetailTransaksi dihapus = items.remove(posisi);
        hitungTotal();
        return dihapus;
    }

    /** Untuk fitur Urungkan setelah item dihapus. */
    public void sisipkanItem(int posisi, DetailTransaksi item) {
        items.add(posisi, item);
        hitungTotal();
    }

    public long hitungTotal() {
        long jumlah = 0;
        for (DetailTransaksi item : items) {
            jumlah += item.getHarga();
        }
        total = jumlah;
        return total;
    }

    /**
     * Total dari item jika item sudah dimuat; jika hanya header yang dimuat
     * dari database (misalnya untuk daftar rekap), total dari kolom tabel.
     */
    public long getTotal() {
        return items.isEmpty() ? total : hitungTotal();
    }

    /** Hanya dipakai DAO saat memuat header tanpa item. */
    public void setTotal(long total) {
        this.total = total;
    }

    @Override
    public boolean isValid() {
        if (items.isEmpty() || statusPesanan == null) {
            return false;
        }
        for (DetailTransaksi item : items) {
            if (!item.isValid()) {
                return false;
            }
        }
        return uangMuka >= 0 && uangMuka <= getTotal();
    }
}
