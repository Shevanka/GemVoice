package com.shevanka.invoiceakik.service;

import android.app.Activity;
import android.util.TypedValue;
import android.widget.TextView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.shevanka.invoiceakik.model.Invoice;

/** Untuk pelanggan tanpa WA: invoice ditampilkan besar di layar untuk ditunjukkan langsung. */
public class LayarSender implements PengirimInvoice {

    private final Activity activity;
    private final InvoiceFormatter formatter;

    public LayarSender(Activity activity, InvoiceFormatter formatter) {
        this.activity = activity;
        this.formatter = formatter;
    }

    @Override
    public void kirim(Invoice invoice) {
        TextView teks = new TextView(activity);
        int padding = (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 24, activity.getResources().getDisplayMetrics());
        teks.setPadding(padding, padding, padding, 0);
        teks.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        teks.setTextIsSelectable(true);
        // Tanda * dipakai WhatsApp untuk huruf tebal; di layar tidak perlu.
        teks.setText(formatter.buatPesan(invoice).replace("*", ""));

        new MaterialAlertDialogBuilder(activity)
                .setView(teks)
                .setPositiveButton("Tutup", null)
                .show();
    }
}
