package com.shevanka.invoiceakik.ui;

import android.content.Context;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.shevanka.invoiceakik.R;
import com.shevanka.invoiceakik.model.StatusPesanan;
import com.shevanka.invoiceakik.model.Transaksi;
import com.shevanka.invoiceakik.util.FormatRupiah;
import com.shevanka.invoiceakik.util.TanggalUtil;

/**
 * Mengisi satu baris item_transaksi.xml (kartu transaksi di Beranda, Pendapatan,
 * dan Riwayat Pelanggan): ikon jasa, judul, keterangan, total, dan chip status.
 */
final class BarisTransaksiBinder {

    private BarisTransaksiBinder() {
    }

    /**
     * @param judul teks baris utama, misalnya nama pelanggan atau nomor invoice
     */
    static void ikat(View baris, Transaksi transaksi, String judul) {
        Context context = baris.getContext();
        ((ImageView) baris.findViewById(R.id.gambarJasa))
                .setImageResource(IkonJasa.untuk(transaksi.getNamaJasaUtama()));
        ((TextView) baris.findViewById(R.id.teksNama)).setText(judul);
        ((TextView) baris.findViewById(R.id.teksKeterangan)).setText(context.getString(
                R.string.keterangan_baris_jasa,
                TanggalUtil.tampilSingkat(transaksi.getTanggal()),
                transaksi.getJumlahJasa()));
        ((TextView) baris.findViewById(R.id.teksTotal))
                .setText(FormatRupiah.rupiah(transaksi.getTotal()));
        ikatStatus(baris.findViewById(R.id.teksStatusBaris), transaksi);
    }

    /** Chip status: krem + coklat tua; hijau bila masih ada sisa DP; redup bila sudah diambil. */
    static void ikatStatus(TextView teksStatus, Transaksi transaksi) {
        Context context = teksStatus.getContext();
        String labelStatus = transaksi.getStatusPesanan().getLabel();
        if (!transaksi.isLunas()) {
            teksStatus.setText(context.getString(
                    R.string.status_baris_dengan_sisa,
                    labelStatus,
                    FormatRupiah.rupiah(transaksi.getSisaPembayaran())));
            teksStatus.setTextColor(ContextCompat.getColor(context, R.color.giok));
            return;
        }
        teksStatus.setText(labelStatus);
        int warna = transaksi.getStatusPesanan() == StatusPesanan.DIAMBIL
                ? R.color.netral_teks_redup
                : R.color.coklat_tua;
        teksStatus.setTextColor(ContextCompat.getColor(context, warna));
    }
}
