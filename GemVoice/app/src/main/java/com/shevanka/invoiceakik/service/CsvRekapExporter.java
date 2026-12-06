package com.shevanka.invoiceakik.service;

import com.shevanka.invoiceakik.model.RekapBulanan;
import com.shevanka.invoiceakik.model.Transaksi;
import com.shevanka.invoiceakik.util.TanggalUtil;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;

/** Mengekspor rekap pendapatan bulanan ke format CSV UTF-8 (dengan BOM agar rapi di Excel). */
public class CsvRekapExporter implements PenyeksporRekap {

    @Override
    public String getMimeType() {
        return "text/csv";
    }

    @Override
    public String getEkstensi() {
        return "csv";
    }

    @Override
    public void ekspor(OutputStream out, RekapBulanan rekap) throws IOException {
        BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(out, StandardCharsets.UTF_8));
        // UTF-8 BOM supaya Excel di Windows langsung membaca karakter UTF-8 dengan benar.
        writer.write('\uFEFF');
        writer.write("Rekap Pendapatan," + escapeCsv(rekap.getNamaKios()));
        writer.newLine();
        writer.write("Periode," + escapeCsv(rekap.getNamaPeriode()));
        writer.newLine();
        writer.newLine();

        writer.write("No Invoice,Tanggal,Pelanggan,Status Pesanan,Total,Uang Muka (DP),Sisa Pembayaran");
        writer.newLine();

        for (Transaksi t : rekap.getDaftarTransaksi()) {
            String tanggal = t.getTanggal() == null ? "" : TanggalUtil.tampil(t.getTanggal());
            writer.write(escapeCsv(t.getNoInvoice()));
            writer.write(',');
            writer.write(escapeCsv(tanggal));
            writer.write(',');
            writer.write(escapeCsv(t.getNamaPelanggan()));
            writer.write(',');
            writer.write(escapeCsv(t.getStatusPesanan().getLabel()));
            writer.write(',');
            writer.write(String.valueOf(t.getTotal()));
            writer.write(',');
            writer.write(String.valueOf(t.getUangMuka()));
            writer.write(',');
            writer.write(String.valueOf(t.getSisaPembayaran()));
            writer.newLine();
        }

        writer.newLine();
        writer.write("Total Pendapatan,,,," + rekap.getTotalPendapatan()
                + ",," + rekap.getTotalBelumLunas());
        writer.newLine();
        writer.flush();
    }

    static String escapeCsv(String nilai) {
        if (nilai == null) {
            return "";
        }
        boolean perluKutip = nilai.indexOf(',') >= 0
                || nilai.indexOf('"') >= 0
                || nilai.indexOf('\n') >= 0
                || nilai.indexOf('\r') >= 0;
        if (!perluKutip) {
            return nilai;
        }
        return "\"" + nilai.replace("\"", "\"\"") + "\"";
    }
}
