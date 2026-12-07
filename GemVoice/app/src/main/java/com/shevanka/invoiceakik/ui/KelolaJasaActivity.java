package com.shevanka.invoiceakik.ui;

import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.shevanka.invoiceakik.R;
import com.shevanka.invoiceakik.database.DatabaseHelper;
import com.shevanka.invoiceakik.database.JasaDao;
import com.shevanka.invoiceakik.database.ProfilKiosStore;
import com.shevanka.invoiceakik.model.Jasa;
import com.shevanka.invoiceakik.model.ProfilKios;
import com.shevanka.invoiceakik.service.DatabaseBackupService;
import com.shevanka.invoiceakik.util.FormatRupiah;
import com.shevanka.invoiceakik.util.TanggalUtil;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;

/**
 * Fitur F6 (PRD bagian 4 & 6): Kelola daftar jasa dan harga dasarnya,
 * pengaturan profil kios (nama & alamat), serta cadangan/pemulihan database SQLite.
 * Jasa tidak dihapus permanen melainkan disembunyikan (aktif = 0) agar
 * riwayat invoice lama tetap aman.
 */
public class KelolaJasaActivity extends AppCompatActivity {

    private JasaDao jasaDao;
    private ProfilKiosStore profilKiosStore;
    private DatabaseBackupService backupService;
    private View rootView;
    private TextView teksKosongJasa;
    private LinearLayout daftarJasa;
    private TextView teksNamaKiosProfil;
    private TextView teksAlamatKiosProfil;

    private final ActivityResultLauncher<String> launcherBackupDb =
            registerForActivityResult(
                    new ActivityResultContracts.CreateDocument("application/octet-stream"),
                    this::jalankanBackup);

    private final ActivityResultLauncher<String[]> launcherRestoreDb =
            registerForActivityResult(
                    new ActivityResultContracts.OpenDocument(),
                    this::konfirmasiRestore);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_kelola_jasa);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        jasaDao = new JasaDao(DatabaseHelper.getInstance(this));
        profilKiosStore = new ProfilKiosStore(this);
        backupService = new DatabaseBackupService(this);
        rootView = findViewById(R.id.rootKelolaJasa);
        teksKosongJasa = findViewById(R.id.teksKosongJasa);
        daftarJasa = findViewById(R.id.daftarJasa);
        teksNamaKiosProfil = findViewById(R.id.teksNamaKiosProfil);
        teksAlamatKiosProfil = findViewById(R.id.teksAlamatKiosProfil);

        MaterialButton tombolTambah = findViewById(R.id.tombolTambahJasaBaru);
        tombolTambah.setOnClickListener(v -> tampilkanDialogJasa(null));

        MaterialButton tombolUbahProfil = findViewById(R.id.tombolUbahProfilKios);
        tombolUbahProfil.setOnClickListener(v -> tampilkanDialogProfilKios());

        MaterialButton tombolCadangkan = findViewById(R.id.tombolCadangkanDb);
        tombolCadangkan.setOnClickListener(v -> {
            String kodeTanggal = TanggalUtil.kodeTanggal(TanggalUtil.sekarang());
            launcherBackupDb.launch("backup-invoice-akik-" + kodeTanggal + ".db");
        });

        MaterialButton tombolPulihkan = findViewById(R.id.tombolPulihkanDb);
        tombolPulihkan.setOnClickListener(v -> launcherRestoreDb.launch(new String[]{"*/*"}));
    }

    @Override
    protected void onResume() {
        super.onResume();
        muatDaftarJasa();
        tampilkanProfilKios();
    }

    private void tampilkanProfilKios() {
        ProfilKios profil = profilKiosStore.muat();
        teksNamaKiosProfil.setText(profil.getNamaKios());
        teksAlamatKiosProfil.setText(profil.punyaAlamat()
                ? profil.getAlamatKios()
                : getString(R.string.alamat_kios_kosong));
    }

    private void tampilkanDialogProfilKios() {
        ProfilKios profilSaatIni = profilKiosStore.muat();
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_profil_kios, null);
        TextInputLayout layoutNama = dialogView.findViewById(R.id.layoutNamaKiosDialog);
        TextInputEditText inputNama = dialogView.findViewById(R.id.inputNamaKiosDialog);
        TextInputEditText inputAlamat = dialogView.findViewById(R.id.inputAlamatKiosDialog);

        inputNama.setText(profilSaatIni.getNamaKios());
        if (profilSaatIni.punyaAlamat()) {
            inputAlamat.setText(profilSaatIni.getAlamatKios());
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.judul_dialog_profil_kios)
                .setView(dialogView)
                .setNegativeButton(R.string.tombol_batal, null)
                .setPositiveButton(R.string.tombol_simpan, null)
                .create();

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String nama = ambilTeks(inputNama);
                    String alamat = ambilTeks(inputAlamat);
                    if (nama.isEmpty()) {
                        layoutNama.setError(getString(R.string.error_nama_kios_wajib));
                        return;
                    }
                    layoutNama.setError(null);
                    profilKiosStore.simpan(new ProfilKios(nama, alamat));
                    dialog.dismiss();
                    tampilkanProfilKios();
                    Snackbar.make(rootView, R.string.snackbar_profil_kios_disimpan, Snackbar.LENGTH_SHORT)
                            .show();
                }));

        dialog.show();
    }

    private void jalankanBackup(@Nullable Uri uri) {
        if (uri == null) {
            return;
        }
        try (OutputStream out = getContentResolver().openOutputStream(uri)) {
            if (out == null) {
                throw new IOException("Tidak dapat membuka lokasi tujuan");
            }
            backupService.backup(out);
            Snackbar.make(rootView, R.string.snackbar_backup_berhasil, Snackbar.LENGTH_SHORT)
                    .show();
        } catch (IOException e) {
            Snackbar.make(rootView, R.string.snackbar_backup_gagal, Snackbar.LENGTH_LONG).show();
        }
    }

    private void konfirmasiRestore(@Nullable Uri uri) {
        if (uri == null) {
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.judul_konfirmasi_pulihkan)
                .setMessage(R.string.pesan_konfirmasi_pulihkan)
                .setNegativeButton(R.string.tombol_batal, null)
                .setPositiveButton(R.string.tombol_lanjut_pulihkan, (d, w) -> jalankanRestore(uri))
                .show();
    }

    private void jalankanRestore(Uri uri) {
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in == null) {
                throw new IOException("Tidak dapat membaca file cadangan");
            }
            backupService.restore(in);
            muatDaftarJasa();
            Snackbar.make(rootView, R.string.snackbar_restore_berhasil, Snackbar.LENGTH_LONG)
                    .show();
        } catch (IllegalArgumentException | IOException e) {
            String pesan = e.getMessage() == null ? "file tidak valid" : e.getMessage();
            Snackbar.make(rootView,
                    getString(R.string.snackbar_restore_gagal, pesan),
                    Snackbar.LENGTH_LONG).show();
        }
    }

    private void muatDaftarJasa() {
        List<Jasa> semua = jasaDao.semuaUrutAktif();
        daftarJasa.removeAllViews();

        if (semua.isEmpty()) {
            teksKosongJasa.setVisibility(View.VISIBLE);
            return;
        }

        teksKosongJasa.setVisibility(View.GONE);
        LayoutInflater inflater = getLayoutInflater();
        for (Jasa jasa : semua) {
            View itemView = inflater.inflate(R.layout.item_jasa_kelola, daftarJasa, false);
            MaterialCardView kartu = itemView.findViewById(R.id.kartuJasa);
            TextView teksNama = itemView.findViewById(R.id.teksNamaJasa);
            TextView teksHarga = itemView.findViewById(R.id.teksHargaJasa);
            TextView teksStatus = itemView.findViewById(R.id.teksStatusDisembunyikan);
            MaterialButton tombolUbah = itemView.findViewById(R.id.tombolUbahJasa);
            MaterialButton tombolToggleAktif = itemView.findViewById(R.id.tombolToggleAktifJasa);
            ImageView gambarJasa = itemView.findViewById(R.id.gambarJasaKelola);
            View bingkaiPutus = itemView.findViewById(R.id.bingkaiPutusJasa);

            teksNama.setText(jasa.getNamaJasa());
            gambarJasa.setImageResource(IkonJasa.untuk(jasa.getNamaJasa()));
            teksHarga.setText(FormatRupiah.rupiah(jasa.getHargaDasar()));

            if (jasa.isAktif()) {
                kartu.setAlpha(1f);
                bingkaiPutus.setVisibility(View.GONE);
                teksStatus.setVisibility(View.GONE);
                tombolToggleAktif.setText(R.string.tombol_sembunyikan);
                tombolToggleAktif.setOnClickListener(v -> sembunyikanJasa(jasa));
            } else {
                // Jasa tersembunyi: kartu transparan berbingkai putus-putus (desain Figma).
                kartu.setAlpha(0.75f);
                kartu.setCardBackgroundColor(Color.TRANSPARENT);
                kartu.setStrokeWidth(0);
                bingkaiPutus.setVisibility(View.VISIBLE);
                teksStatus.setVisibility(View.VISIBLE);
                tombolToggleAktif.setText(R.string.tombol_tampilkan);
                tombolToggleAktif.setOnClickListener(v -> tampilkanJasa(jasa));
            }

            tombolUbah.setOnClickListener(v -> tampilkanDialogJasa(jasa));
            daftarJasa.addView(itemView);
        }
    }

    private void sembunyikanJasa(Jasa jasa) {
        jasaDao.sembunyikan(jasa.getId());
        muatDaftarJasa();
        Snackbar.make(rootView,
                        getString(R.string.snackbar_jasa_disembunyikan, jasa.getNamaJasa()),
                        Snackbar.LENGTH_LONG)
                .setAction(R.string.tombol_urungkan, v -> {
                    jasaDao.tampilkanLagi(jasa.getId());
                    muatDaftarJasa();
                })
                .show();
    }

    private void tampilkanJasa(Jasa jasa) {
        jasaDao.tampilkanLagi(jasa.getId());
        muatDaftarJasa();
        Snackbar.make(rootView,
                        getString(R.string.snackbar_jasa_ditampilkan, jasa.getNamaJasa()),
                        Snackbar.LENGTH_SHORT)
                .show();
    }

    private void tampilkanDialogJasa(@Nullable Jasa jasaEdit) {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_jasa, null);
        TextInputLayout layoutNama = dialogView.findViewById(R.id.layoutNamaJasaDialog);
        TextInputEditText inputNama = dialogView.findViewById(R.id.inputNamaJasaDialog);
        TextInputLayout layoutHarga = dialogView.findViewById(R.id.layoutHargaJasaDialog);
        TextInputEditText inputHarga = dialogView.findViewById(R.id.inputHargaJasaDialog);

        inputHarga.addTextChangedListener(new PemisahRibuanWatcher(inputHarga,
                () -> layoutHarga.setError(null)));

        if (jasaEdit != null) {
            inputNama.setText(jasaEdit.getNamaJasa());
            inputHarga.setText(FormatRupiah.angka(jasaEdit.getHargaDasar()));
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(jasaEdit == null
                        ? R.string.judul_dialog_tambah_jasa
                        : R.string.judul_dialog_ubah_jasa)
                .setView(dialogView)
                .setNegativeButton(R.string.tombol_batal, null)
                .setPositiveButton(R.string.tombol_simpan, null)
                .create();

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String nama = ambilTeks(inputNama);
                    long harga = parseHargaAman(ambilTeks(inputHarga));
                    boolean valid = true;

                    // Jasa lain dengan nama sama (huruf besar/kecil diabaikan), termasuk yang disembunyikan.
                    Jasa namaSama = jasaDao.cariByNama(nama);
                    if (namaSama != null && jasaEdit != null && namaSama.getId() == jasaEdit.getId()) {
                        namaSama = null; // nama milik jasa yang sedang diubah sendiri
                    }
                    // PRD bagian 6: menambah jasa yang namanya sama dengan jasa tersembunyi
                    // berarti menampilkannya lagi, bukan membuat baris baru (hindari error UNIQUE).
                    boolean tampilkanLagi = jasaEdit == null && namaSama != null && !namaSama.isAktif();

                    if (nama.isEmpty()) {
                        layoutNama.setError(getString(R.string.error_nama_jasa_wajib));
                        valid = false;
                    } else if (namaSama != null && namaSama.isAktif()) {
                        layoutNama.setError(getString(R.string.error_nama_jasa_duplikat,
                                namaSama.getNamaJasa()));
                        valid = false;
                    } else if (namaSama != null && !tampilkanLagi) {
                        // Mengganti nama jasa menjadi nama jasa lain yang disembunyikan.
                        layoutNama.setError(getString(R.string.error_nama_jasa_tersembunyi));
                        valid = false;
                    } else {
                        layoutNama.setError(null);
                    }

                    if (harga <= 0) {
                        layoutHarga.setError(getString(R.string.error_harga_tidak_valid));
                        valid = false;
                    } else {
                        layoutHarga.setError(null);
                    }

                    if (!valid) {
                        return;
                    }

                    if (tampilkanLagi) {
                        // Pakai baris lama: nama tetap seperti tersimpan, harga dasar diperbarui.
                        namaSama.setHargaDasar(harga);
                        namaSama.setAktif(true);
                        jasaDao.simpan(namaSama);

                        dialog.dismiss();
                        muatDaftarJasa();
                        Snackbar.make(rootView,
                                        getString(R.string.snackbar_jasa_ditampilkan, namaSama.getNamaJasa()),
                                        Snackbar.LENGTH_LONG)
                                .show();
                        return;
                    }

                    Jasa target = jasaEdit == null ? new Jasa() : jasaEdit;
                    target.setNamaJasa(nama);
                    target.setHargaDasar(harga);
                    jasaDao.simpan(target);

                    dialog.dismiss();
                    muatDaftarJasa();
                    Snackbar.make(rootView, R.string.snackbar_jasa_disimpan, Snackbar.LENGTH_SHORT)
                            .show();
                }));

        dialog.show();
    }

    private static String ambilTeks(TextView view) {
        CharSequence teks = view.getText();
        return teks == null ? "" : teks.toString().trim();
    }

    private static long parseHargaAman(String teks) {
        try {
            return FormatRupiah.parse(teks);
        } catch (IllegalArgumentException e) {
            return 0;
        }
    }
}
