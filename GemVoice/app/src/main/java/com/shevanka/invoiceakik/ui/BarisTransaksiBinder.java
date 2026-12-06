package com.shevanka.invoiceakik.ui;

import android.content.Context;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.shevanka.invoiceakik.R;
import com.shevanka.invoiceakik.model.StatusPesanan;
import com.shevanka.invoiceakik.model.Transaksi;
import com.shevanka.invoiceakik.util.FormatRupiah;

/** Mengisi label status pesanan dan sisa DP pada baris item_transaksi.xml. */
final class BarisTransaksiBinder {

    private BarisTransaksiBinder() {
    }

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
                : R.color.giok;
        teksStatus.setTextColor(ContextCompat.getColor(context, warna));
    }
}
