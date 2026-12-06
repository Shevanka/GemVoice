package com.shevanka.invoiceakik.service;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import com.shevanka.invoiceakik.R;
import com.shevanka.invoiceakik.model.Invoice;
import com.shevanka.invoiceakik.util.NomorWaUtil;

/** Membuka chat WhatsApp pelanggan lewat wa.me dengan pesan invoice sudah terisi. */
public class WhatsAppSender implements PengirimInvoice {

    private final Activity activity;
    private final InvoiceFormatter formatter;
    private final Runnable onBerhasilDibuka;

    public WhatsAppSender(Activity activity, InvoiceFormatter formatter) {
        this(activity, formatter, null);
    }

    public WhatsAppSender(Activity activity, InvoiceFormatter formatter, Runnable onBerhasilDibuka) {
        this.activity = activity;
        this.formatter = formatter;
        this.onBerhasilDibuka = onBerhasilDibuka;
    }

    @Override
    public String getLabelTombol() {
        return activity.getString(R.string.tombol_kirim_wa);
    }

    @Override
    public int getWarnaLatarTombol() {
        return R.color.tombol_wa_latar;
    }

    @Override
    public int getWarnaTeksTombol() {
        return R.color.tombol_wa_teks;
    }

    @Override
    public String getKeteranganTombol() {
        return "";
    }

    @Override
    public void kirim(Invoice invoice) {
        if (!invoice.bisaDikirimKeWa()) {
            throw new IllegalStateException("Pelanggan tidak punya nomor WA");
        }
        String link = NomorWaUtil.buatLinkWa(
                invoice.getPelanggan().getNoWa(), formatter.buatPesan(invoice));
        try {
            activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(link)));
            if (onBerhasilDibuka != null) {
                onBerhasilDibuka.run();
            }
        } catch (ActivityNotFoundException e) {
            Toast.makeText(activity,
                    "WhatsApp atau browser tidak ditemukan di HP ini",
                    Toast.LENGTH_LONG).show();
        }
    }
}
