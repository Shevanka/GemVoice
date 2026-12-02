package com.shevanka.invoiceakik.model;

/** Satu baris jasa di dalam sebuah invoice. */
public class DetailTransaksi extends Entitas {

    private long idTransaksi;
    private long idJasa;
    private String namaJasa;  // hasil JOIN ke tabel jasa, untuk ditampilkan
    private long harga;
    private String catatan;

    public DetailTransaksi() {
    }

    /** Harga awal diambil dari harga dasar jasa, lalu boleh diubah lewat setHarga(). */
    public DetailTransaksi(Jasa jasa) {
        if (jasa == null || jasa.isBaru()) {
            throw new IllegalArgumentException("Jasa belum dipilih");
        }
        this.idJasa = jasa.getId();
        this.namaJasa = jasa.getNamaJasa();
        this.harga = jasa.getHargaDasar();
    }

    public long getIdTransaksi() {
        return idTransaksi;
    }

    public void setIdTransaksi(long idTransaksi) {
        this.idTransaksi = idTransaksi;
    }

    public long getIdJasa() {
        return idJasa;
    }

    public void setIdJasa(long idJasa) {
        this.idJasa = idJasa;
    }

    public String getNamaJasa() {
        return namaJasa;
    }

    public void setNamaJasa(String namaJasa) {
        this.namaJasa = namaJasa;
    }

    public long getHarga() {
        return harga;
    }

    public void setHarga(long harga) {
        if (harga <= 0) {
            throw new IllegalArgumentException("Harga harus lebih dari 0");
        }
        this.harga = harga;
    }

    public String getCatatan() {
        return catatan;
    }

    /** Catatan kosong disimpan sebagai null. */
    public void setCatatan(String catatan) {
        this.catatan = (catatan == null || catatan.trim().isEmpty()) ? null : catatan.trim();
    }

    @Override
    public boolean isValid() {
        return idJasa > 0 && harga > 0;
    }
}
