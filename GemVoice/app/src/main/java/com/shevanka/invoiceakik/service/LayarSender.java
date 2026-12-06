package com.shevanka.invoiceakik.service;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.util.TypedValue;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.shevanka.invoiceakik.R;
import com.shevanka.invoiceakik.model.Invoice;

/**
 * Untuk pelanggan tanpa WA (PRD bagian 6 dan 9): invoice ditampilkan layar penuh
 * dengan huruf besar supaya bisa ditunjukkan langsung ke pelanggan.
 * Ketuk di mana saja atau tekan Back untuk menutup.
 */
public class LayarSender implements PengirimInvoice {

    /** PRD bagian 6: huruf minimal 24sp di tampilan layar penuh. */
    private static final float UKURAN_HURUF_SP = 24f;
    private static final int PADDING_DP = 24;

    private final Activity activity;
    private final InvoiceFormatter formatter;

    public LayarSender(Activity activity, InvoiceFormatter formatter) {
        this.activity = activity;
        this.formatter = formatter;
    }

    @Override
    public String getLabelTombol() {
        return activity.getString(R.string.tombol_tunjukkan_pelanggan);
    }

    @Override
    public int getWarnaLatarTombol() {
        return R.color.tombol_utama_latar;
    }

    @Override
    public int getWarnaTeksTombol() {
        return R.color.tombol_utama_teks;
    }

    @Override
    public String getKeteranganTombol() {
        return activity.getString(R.string.keterangan_tanpa_wa);
    }

    @Override
    public void kirim(Invoice invoice) {
        // Latar terang dipaksa (tidak ikut mode gelap) supaya mudah dibaca pelanggan.
        Dialog dialog = new Dialog(activity,
                android.R.style.Theme_DeviceDefault_Light_NoActionBar_Fullscreen);

        int padding = dpKePx(PADDING_DP);
        TextView teks = new TextView(activity);
        teks.setPadding(padding, padding, padding, padding);
        teks.setTextSize(TypedValue.COMPLEX_UNIT_SP, UKURAN_HURUF_SP);
        teks.setTextColor(Color.BLACK);
        teks.setLineSpacing(0f, 1.2f);
        // Tanda * dipakai WhatsApp untuk huruf tebal; di layar tidak perlu.
        teks.setText(formatter.buatPesan(invoice).replace("*", ""));

        LinearLayout isi = new LinearLayout(activity);
        isi.setOrientation(LinearLayout.VERTICAL);
        isi.setBackgroundColor(Color.WHITE);
        isi.addView(teks, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView petunjuk = new TextView(activity);
        petunjuk.setPadding(padding, 0, padding, padding);
        petunjuk.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
        petunjuk.setTextColor(Color.DKGRAY);
        petunjuk.setText(R.string.petunjuk_tutup_layar_penuh);
        isi.addView(petunjuk);

        // ScrollView: invoice panjang atau ukuran font HP 200% tetap terbaca utuh.
        ScrollView gulir = new ScrollView(activity);
        gulir.setBackgroundColor(Color.WHITE);
        gulir.setFillViewport(true);
        gulir.addView(isi);

        // Ketuk di mana saja untuk menutup.
        teks.setOnClickListener(v -> dialog.dismiss());
        isi.setOnClickListener(v -> dialog.dismiss());

        dialog.setContentView(gulir);
        dialog.show();
    }

    private int dpKePx(int dp) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, activity.getResources().getDisplayMetrics());
    }
}
