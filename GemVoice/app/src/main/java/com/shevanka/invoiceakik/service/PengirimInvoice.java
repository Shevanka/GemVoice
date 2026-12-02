package com.shevanka.invoiceakik.service;

import com.shevanka.invoiceakik.model.Invoice;

/**
 * Abstraction + polymorphism: Activity cukup memanggil kirim(invoice)
 * tanpa peduli apakah invoice dibuka di WhatsApp atau ditampilkan di layar.
 */
public interface PengirimInvoice {

    void kirim(Invoice invoice);
}
