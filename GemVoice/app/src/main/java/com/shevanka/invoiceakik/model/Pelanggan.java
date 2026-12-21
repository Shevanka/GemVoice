package com.shevanka.invoiceakik.model;

import com.shevanka.invoiceakik.util.NomorWaUtil;

public class Pelanggan extends Entitas {

    private String nama;
    private String noWa;       // selalu format 628xxx, atau null jika tidak ada
    private String createdAt;  // yyyy-MM-dd HH:mm:ss

    public Pelanggan() {
    }

    public Pelanggan(String nama, String noWa) {
        setNama(nama);
        setNoWa(noWa);
    }

    public String getNama() {
        return nama;
    }

    public void setNama(String nama) {
        if (nama == null || nama.trim().isEmpty()) {
            throw new IllegalArgumentException("Nama pelanggan wajib diisi");
        }
        this.nama = nama.trim();
    }

    public String getNoWa() {
        return noWa;
    }

    /** Boleh kosong. Jika diisi, 08xxx otomatis diubah menjadi 628xxx. */
    public void setNoWa(String noWa) {
        if (noWa == null || noWa.trim().isEmpty()) {
            this.noWa = null;
        } else {
            this.noWa = NomorWaUtil.normalisasi(noWa);
        }
    }

    public boolean punyaNoWa() {
        return noWa != null;
    }

    /**
     * Apakah isian form (nama dan no WA) masih pelanggan ini. Pelanggan yang
     * belum punya no WA lalu diberi nomor tetap dianggap orang yang sama, supaya
     * nomornya dilengkapi dan data pelanggan tidak dobel.
     */
    public boolean cocokDenganIsian(String namaIsian, String noWaIsian) {
        if (namaIsian == null || !namaIsian.trim().equalsIgnoreCase(nama)) {
            return false;
        }
        String waIsian = noWaIsian == null || noWaIsian.trim().isEmpty()
                ? null : NomorWaUtil.normalisasi(noWaIsian);
        return noWa == null || noWa.equals(waIsian);
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public boolean isValid() {
        return nama != null && !nama.isEmpty();
    }
}
