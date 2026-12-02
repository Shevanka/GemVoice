package com.shevanka.invoiceakik.model;

public class Jasa extends Entitas {

    private String namaJasa;
    private long hargaDasar;
    private boolean aktif = true;

    public Jasa() {
    }

    public Jasa(String namaJasa, long hargaDasar) {
        setNamaJasa(namaJasa);
        setHargaDasar(hargaDasar);
    }

    public String getNamaJasa() {
        return namaJasa;
    }

    public void setNamaJasa(String namaJasa) {
        if (namaJasa == null || namaJasa.trim().isEmpty()) {
            throw new IllegalArgumentException("Nama jasa wajib diisi");
        }
        this.namaJasa = namaJasa.trim();
    }

    public long getHargaDasar() {
        return hargaDasar;
    }

    public void setHargaDasar(long hargaDasar) {
        if (hargaDasar <= 0) {
            throw new IllegalArgumentException("Harga dasar harus lebih dari 0");
        }
        this.hargaDasar = hargaDasar;
    }

    public boolean isAktif() {
        return aktif;
    }

    public void setAktif(boolean aktif) {
        this.aktif = aktif;
    }

    @Override
    public boolean isValid() {
        return namaJasa != null && !namaJasa.isEmpty() && hargaDasar > 0;
    }

    /** Dipakai dropdown jasa di form transaksi. */
    @Override
    public String toString() {
        return namaJasa;
    }
}
