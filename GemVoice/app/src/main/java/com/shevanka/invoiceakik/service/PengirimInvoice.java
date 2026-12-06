package com.shevanka.invoiceakik.service;

import androidx.annotation.ColorRes;

import com.shevanka.invoiceakik.model.Invoice;

/**
 * Abstraction + polymorphism (PRD bagian 8).
 *
 * DetailInvoiceActivity memilih satu pengirim saat layar dibuka, lalu tombol
 * utamanya diatur sepenuhnya dari objek ini: label, warna, keterangan, dan aksi.
 * Activity tidak perlu bercabang lagi saat tombol ditekan.
 */
public interface PengirimInvoice {

    /** Teks tombol utama di Detail Invoice, misalnya "Kirim ke WA". */
    String getLabelTombol();

    /** Warna latar tombol utama (resource warna). */
    @ColorRes
    int getWarnaLatarTombol();

    /** Warna teks tombol utama (resource warna). */
    @ColorRes
    int getWarnaTeksTombol();

    /** Keterangan kecil di bawah tombol, atau string kosong jika tidak perlu. */
    String getKeteranganTombol();

    /** Aksi saat tombol utama ditekan. */
    void kirim(Invoice invoice);
}
