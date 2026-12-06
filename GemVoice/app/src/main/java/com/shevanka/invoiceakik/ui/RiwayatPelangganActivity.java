package com.shevanka.invoiceakik.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.shevanka.invoiceakik.R;
import com.shevanka.invoiceakik.database.DatabaseHelper;
import com.shevanka.invoiceakik.database.PelangganDao;
import com.shevanka.invoiceakik.database.TransaksiDao;
import com.shevanka.invoiceakik.model.Pelanggan;
import com.shevanka.invoiceakik.model.Transaksi;
import com.shevanka.invoiceakik.util.FormatRupiah;
import com.shevanka.invoiceakik.util.NomorWaUtil;
import com.shevanka.invoiceakik.util.TanggalUtil;

import java.util.List;

/**
 * Riwayat transaksi milik satu pelanggan.
 * Klik transaksi mana pun membuka DetailInvoiceActivity untuk melihat rincian
 * atau mengirim ulang invoice ke WhatsApp.
 */
public class RiwayatPelangganActivity extends AppCompatActivity {

    public static final String EXTRA_ID_PELANGGAN = "id_pelanggan";

    private PelangganDao pelangganDao;
    private TransaksiDao transaksiDao;
    private long idPelanggan;
    private Pelanggan pelanggan;

    private View rootView;
    private TextView teksNamaPelanggan;
    private TextView teksNoWaPelanggan;
    private TextView teksRingkasanPelanggan;
    private TextView teksKosongRiwayat;
    private LinearLayout daftarRiwayatTransaksi;

    public static void buka(Context context, long idPelanggan) {
        Intent intent = new Intent(context, RiwayatPelangganActivity.class);
        intent.putExtra(EXTRA_ID_PELANGGAN, idPelanggan);
        context.startActivity(intent);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_riwayat_pelanggan);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        DatabaseHelper db = DatabaseHelper.getInstance(this);
        pelangganDao = new PelangganDao(db);
        transaksiDao = new TransaksiDao(db);

        rootView = findViewById(R.id.rootRiwayatPelanggan);
        teksNamaPelanggan = findViewById(R.id.teksNamaPelanggan);
        teksNoWaPelanggan = findViewById(R.id.teksNoWaPelanggan);
        teksRingkasanPelanggan = findViewById(R.id.teksRingkasanPelanggan);
        teksKosongRiwayat = findViewById(R.id.teksKosongRiwayat);
        daftarRiwayatTransaksi = findViewById(R.id.daftarRiwayatTransaksi);

        idPelanggan = getIntent().getLongExtra(EXTRA_ID_PELANGGAN, -1);
        if (idPelanggan <= 0) {
            Toast.makeText(this, R.string.error_pelanggan_tidak_ditemukan, Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        MaterialButton tombolUbah = findViewById(R.id.tombolUbahPelanggan);
        tombolUbah.setOnClickListener(v -> tampilkanDialogUbahPelanggan());
    }

    @Override
    protected void onResume() {
        super.onResume();
        muatData();
    }

    private void muatData() {
        pelanggan = pelangganDao.cariById(idPelanggan);
        if (pelanggan == null) {
            Toast.makeText(this, R.string.error_pelanggan_tidak_ditemukan, Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        teksNamaPelanggan.setText(pelanggan.getNama());
        teksNoWaPelanggan.setText(pelanggan.punyaNoWa()
                ? pelanggan.getNoWa()
                : getString(R.string.belum_ada_wa));

        List<Transaksi> daftar = transaksiDao.milikPelanggan(idPelanggan);
        long totalBelanja = 0;
        for (Transaksi t : daftar) {
            totalBelanja += t.getTotal();
        }
        teksRingkasanPelanggan.setText(getString(
                R.string.label_total_transaksi_pelanggan,
                daftar.size(),
                FormatRupiah.rupiah(totalBelanja)));

        daftarRiwayatTransaksi.removeAllViews();
        if (daftar.isEmpty()) {
            teksKosongRiwayat.setVisibility(View.VISIBLE);
            return;
        }

        teksKosongRiwayat.setVisibility(View.GONE);
        LayoutInflater inflater = getLayoutInflater();
        for (Transaksi t : daftar) {
            View baris = inflater.inflate(R.layout.item_transaksi, daftarRiwayatTransaksi, false);
            ((TextView) baris.findViewById(R.id.teksNama)).setText(t.getNoInvoice());
            ((TextView) baris.findViewById(R.id.teksKeterangan)).setText(
                    TanggalUtil.tampil(t.getTanggal()));
            BarisTransaksiBinder.ikatStatus(baris.findViewById(R.id.teksStatusBaris), t);
            ((TextView) baris.findViewById(R.id.teksTotal)).setText(
                    FormatRupiah.rupiah(t.getTotal()));
            baris.setOnClickListener(v -> DetailInvoiceActivity.buka(this, t.getId()));
            daftarRiwayatTransaksi.addView(baris);
        }
    }

    private void tampilkanDialogUbahPelanggan() {
        if (pelanggan == null) {
            return;
        }
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_ubah_pelanggan, null);
        TextInputLayout layoutNama = dialogView.findViewById(R.id.layoutNamaDialog);
        TextInputEditText inputNama = dialogView.findViewById(R.id.inputNamaDialog);
        TextInputLayout layoutNoWa = dialogView.findViewById(R.id.layoutNoWaDialog);
        TextInputEditText inputNoWa = dialogView.findViewById(R.id.inputNoWaDialog);

        inputNama.setText(pelanggan.getNama());
        if (pelanggan.punyaNoWa()) {
            inputNoWa.setText(pelanggan.getNoWa());
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.judul_dialog_ubah_pelanggan)
                .setView(dialogView)
                .setNegativeButton(R.string.tombol_batal, null)
                .setPositiveButton(R.string.tombol_simpan, null)
                .create();

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String nama = ambilTeks(inputNama);
                    String noWa = ambilTeks(inputNoWa);
                    boolean valid = true;

                    if (nama.isEmpty()) {
                        layoutNama.setError(getString(R.string.error_nama_wajib));
                        valid = false;
                    } else {
                        layoutNama.setError(null);
                    }

                    if (!noWa.isEmpty()) {
                        try {
                            NomorWaUtil.normalisasi(noWa);
                            layoutNoWa.setError(null);
                        } catch (IllegalArgumentException e) {
                            layoutNoWa.setError(e.getMessage());
                            valid = false;
                        }
                    } else {
                        layoutNoWa.setError(null);
                    }

                    if (!valid) {
                        return;
                    }

                    pelanggan.setNama(nama);
                    pelanggan.setNoWa(noWa.isEmpty() ? null : noWa);
                    pelangganDao.simpan(pelanggan);
                    dialog.dismiss();
                    muatData();
                    Snackbar.make(rootView, R.string.pesan_pelanggan_diperbarui, Snackbar.LENGTH_SHORT)
                            .show();
                }));

        dialog.show();
    }

    private static String ambilTeks(TextView view) {
        CharSequence teks = view.getText();
        return teks == null ? "" : teks.toString().trim();
    }
}
