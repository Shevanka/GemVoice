package com.shevanka.invoiceakik.service;

import com.shevanka.invoiceakik.model.DetailTransaksi;
import com.shevanka.invoiceakik.model.Invoice;
import com.shevanka.invoiceakik.model.ProfilKios;
import com.shevanka.invoiceakik.model.Transaksi;
import com.shevanka.invoiceakik.util.FormatRupiah;
import com.shevanka.invoiceakik.util.TanggalUtil;

import java.util.List;

/**
 * Menyusun teks invoice untuk chat WhatsApp (format di PRD bagian 9).
 * Tidak memakai spasi perataan karena huruf WhatsApp proporsional.
 */
public class InvoiceFormatter {

    private final String namaKios;
    private final String alamatKios;

    public InvoiceFormatter(ProfilKios profil) {
        this(profil.getNamaKios(), profil.getAlamatKios());
    }

    public InvoiceFormatter(String namaKios, String alamatKios) {
        this.namaKios = namaKios;
        this.alamatKios = alamatKios;
    }

    public String buatPesan(Invoice invoice) {
        Transaksi transaksi = invoice.getTransaksi();
        StringBuilder sb = new StringBuilder();

        sb.append("*INVOICE - ").append(namaKios).append("*\n");
        sb.append("No: ").append(transaksi.getNoInvoice()).append('\n');
        sb.append("Tanggal: ").append(TanggalUtil.tampil(transaksi.getTanggal())).append('\n');
        sb.append("Nama: ").append(invoice.getPelanggan().getNama()).append("\n\n");

        sb.append("Rincian jasa:\n");
        List<DetailTransaksi> items = transaksi.getItems();
        for (int i = 0; i < items.size(); i++) {
            DetailTransaksi item = items.get(i);
            sb.append(i + 1).append(". ").append(item.getNamaJasa())
                    .append(" — ").append(FormatRupiah.rupiah(item.getHarga())).append('\n');
            if (item.getCatatan() != null) {
                sb.append("   (").append(item.getCatatan()).append(")\n");
            }
        }

        sb.append("\n*TOTAL: ").append(FormatRupiah.rupiah(transaksi.getTotal())).append("*\n");
        if (transaksi.punyaUangMuka()) {
            if (transaksi.isLunas()) {
                sb.append("Pembayaran: Lunas\n");
            } else {
                sb.append("Uang Muka (DP): ")
                        .append(FormatRupiah.rupiah(transaksi.getUangMuka())).append('\n');
                sb.append("*Sisa Pembayaran: ")
                        .append(FormatRupiah.rupiah(transaksi.getSisaPembayaran())).append("*\n");
            }
        }
        sb.append('\n');
        sb.append("Terima kasih sudah mempercayakan batu akik Anda kepada kami.");
        if (alamatKios != null && !alamatKios.trim().isEmpty()) {
            sb.append('\n').append(alamatKios.trim());
        }
        return sb.toString();
    }
}
