package com.shevanka.invoiceakik.service;

import com.shevanka.invoiceakik.model.RekapBulanan;

import java.io.IOException;
import java.io.OutputStream;

/**
 * Abstraction + polymorphism untuk fitur opsional ekspor rekap bulanan:
 * pemanggil cukup memanggil ekspor(out, rekap) tanpa peduli format CSV atau PDF.
 */
public interface PenyeksporRekap {

    String getMimeType();

    String getEkstensi();

    void ekspor(OutputStream out, RekapBulanan rekap) throws IOException;
}
