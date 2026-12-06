package com.shevanka.invoiceakik.model;

/**
 * Identitas kios yang ditampilkan pada pesan invoice WhatsApp dan rekap ekspor.
 * Encapsulation: memastikan nama kios tidak pernah kosong dan merapikan spasi.
 */
public class ProfilKios {

    private final String namaKios;
    private final String alamatKios;

    public ProfilKios(String namaKios, String alamatKios) {
        if (namaKios == null || namaKios.trim().isEmpty()) {
            throw new IllegalArgumentException("Nama kios wajib diisi");
        }
        this.namaKios = namaKios.trim();
        this.alamatKios = alamatKios == null ? "" : alamatKios.trim();
    }

    public String getNamaKios() {
        return namaKios;
    }

    public String getAlamatKios() {
        return alamatKios;
    }

    public boolean punyaAlamat() {
        return !alamatKios.isEmpty();
    }
}
