package com.shevanka.invoiceakik.model;

/** Gabungan transaksi dan pelanggannya, siap ditampilkan atau dikirim. */
public class Invoice {

    private final Transaksi transaksi;
    private final Pelanggan pelanggan;

    public Invoice(Transaksi transaksi, Pelanggan pelanggan) {
        if (transaksi == null || pelanggan == null) {
            throw new IllegalArgumentException("Transaksi dan pelanggan wajib ada");
        }
        this.transaksi = transaksi;
        this.pelanggan = pelanggan;
    }

    public Transaksi getTransaksi() {
        return transaksi;
    }

    public Pelanggan getPelanggan() {
        return pelanggan;
    }

    public boolean bisaDikirimKeWa() {
        return pelanggan.punyaNoWa();
    }
}
