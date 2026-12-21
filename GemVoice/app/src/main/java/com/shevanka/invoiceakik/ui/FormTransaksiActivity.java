package com.shevanka.invoiceakik.ui;

import android.content.Context;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Filter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.shevanka.invoiceakik.R;
import com.shevanka.invoiceakik.database.DatabaseHelper;
import com.shevanka.invoiceakik.database.JasaDao;
import com.shevanka.invoiceakik.database.PelangganDao;
import com.shevanka.invoiceakik.database.TransaksiDao;
import com.shevanka.invoiceakik.model.DetailTransaksi;
import com.shevanka.invoiceakik.model.Jasa;
import com.shevanka.invoiceakik.model.Pelanggan;
import com.shevanka.invoiceakik.model.StatusPesanan;
import com.shevanka.invoiceakik.model.Transaksi;
import com.shevanka.invoiceakik.util.FormatRupiah;
import com.shevanka.invoiceakik.util.NomorWaUtil;
import com.shevanka.invoiceakik.util.TanggalUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Layar 2 (PRD bagian 6): Form input transaksi baru.
 * Mendukung saran nama pelanggan lama, banyak item jasa dengan harga yang
 * bisa diubah, hapus item dengan Snackbar Urungkan, pilihan status pesanan,
 * uang muka (DP) opsional + hitung sisa otomatis, hitung total otomatis,
 * validasi input, dan pencegahan simpan ganda. Isian dipertahankan saat layar
 * dibuat ulang (rotasi, mode gelap, aplikasi ditutup sistem), dan Kembali meminta
 * konfirmasi jika ada isian yang belum disimpan.
 */
public class FormTransaksiActivity extends AppCompatActivity {

    private static final String STATE_ID_PELANGGAN = "id_pelanggan";
    private static final String STATE_ID_JASA = "id_jasa";
    private static final String STATE_HARGA = "harga";
    private static final String STATE_CATATAN = "catatan";

    private PelangganDao pelangganDao;
    private JasaDao jasaDao;
    private TransaksiDao transaksiDao;

    private View rootForm;
    private View panelBawahSimpan;
    private TextInputLayout layoutNamaPelanggan;
    private MaterialAutoCompleteTextView inputNamaPelanggan;
    private TextInputLayout layoutNoWa;
    private TextInputEditText inputNoWa;
    private LinearLayout daftarItemJasa;
    private MaterialButtonToggleGroup grupStatusPesanan;
    private TextInputLayout layoutUangMuka;
    private TextInputEditText inputUangMuka;
    private TextView teksPratinjauSisa;
    private TextView teksTotal;
    private MaterialButton tombolSimpan;

    private List<Jasa> daftarJasaAktif = new ArrayList<>();
    private final List<BarisJasa> daftarBaris = new ArrayList<>();
    private Pelanggan pelangganTerpilih;
    private boolean sedangMengisiSaran;
    private boolean sedangMenyimpan;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_form_transaksi);

        DatabaseHelper db = DatabaseHelper.getInstance(this);
        pelangganDao = new PelangganDao(db);
        jasaDao = new JasaDao(db);
        transaksiDao = new TransaksiDao(db);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (adaIsian()) {
                    konfirmasiBuang();
                } else {
                    finish();
                }
            }
        });

        rootForm = findViewById(R.id.rootFormTransaksi);
        panelBawahSimpan = findViewById(R.id.panelBawahSimpan);
        layoutNamaPelanggan = findViewById(R.id.layoutNamaPelanggan);
        inputNamaPelanggan = findViewById(R.id.inputNamaPelanggan);
        layoutNoWa = findViewById(R.id.layoutNoWa);
        inputNoWa = findViewById(R.id.inputNoWa);
        daftarItemJasa = findViewById(R.id.daftarItemJasa);
        // Semua baris jasa memakai id view yang sama, jadi penyimpanan otomatis Android akan
        // saling menimpa. Isinya disimpan sendiri di onSaveInstanceState().
        daftarItemJasa.setSaveFromParentEnabled(false);
        grupStatusPesanan = findViewById(R.id.grupStatusPesananForm);
        layoutUangMuka = findViewById(R.id.layoutUangMuka);
        inputUangMuka = findViewById(R.id.inputUangMuka);
        teksPratinjauSisa = findViewById(R.id.teksPratinjauSisa);
        teksTotal = findViewById(R.id.teksTotal);
        tombolSimpan = findViewById(R.id.tombolSimpan);

        TextView teksTanggal = findViewById(R.id.teksTanggalOtomatis);
        teksTanggal.setText(TanggalUtil.tampil(TanggalUtil.sekarang()));

        siapkanSaranPelanggan();

        inputUangMuka.addTextChangedListener(new PemisahRibuanWatcher(inputUangMuka, () -> {
            layoutUangMuka.setError(null);
            perbaruiTotal();
        }));

        daftarJasaAktif = jasaDao.semuaAktif();

        MaterialButton tombolTambahJasa = findViewById(R.id.tombolTambahJasa);
        tombolTambahJasa.setOnClickListener(v -> tambahBarisJasaBaru());
        tombolSimpan.setOnClickListener(v -> simpanTransaksi());

        if (savedInstanceState != null) {
            pulihkanIsian(savedInstanceState);
        } else if (daftarJasaAktif.isEmpty()) {
            tampilkanPesan(getString(R.string.error_tidak_ada_jasa_aktif));
        } else {
            tambahBarisJasaBaru();
        }
        perbaruiTotal();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        int jumlah = daftarBaris.size();
        long[] idJasa = new long[jumlah];
        String[] harga = new String[jumlah];
        String[] catatan = new String[jumlah];
        for (int i = 0; i < jumlah; i++) {
            BarisJasa baris = daftarBaris.get(i);
            idJasa[i] = baris.jasaTerpilih == null ? 0 : baris.jasaTerpilih.getId();
            harga[i] = ambilTeks(baris.inputHarga);
            catatan[i] = ambilTeks(baris.inputCatatan);
        }
        outState.putLongArray(STATE_ID_JASA, idJasa);
        outState.putStringArray(STATE_HARGA, harga);
        outState.putStringArray(STATE_CATATAN, catatan);
        outState.putLong(STATE_ID_PELANGGAN, pelangganTerpilih == null ? 0 : pelangganTerpilih.getId());
    }

    /** Kolom di luar baris jasa (nama, no WA, status, DP) dipulihkan otomatis oleh Android. */
    private void pulihkanIsian(Bundle state) {
        long idPelanggan = state.getLong(STATE_ID_PELANGGAN);
        pelangganTerpilih = idPelanggan > 0 ? pelangganDao.cariById(idPelanggan) : null;

        long[] idJasa = state.getLongArray(STATE_ID_JASA);
        String[] harga = state.getStringArray(STATE_HARGA);
        String[] catatan = state.getStringArray(STATE_CATATAN);
        if (idJasa == null || harga == null || catatan == null) {
            return;
        }
        for (int i = 0; i < idJasa.length; i++) {
            Jasa jasa = idJasa[i] > 0 ? jasaDao.cariById(idJasa[i]) : null;
            sisipkanBarisJasa(i, new DataBaris(jasa, harga[i], catatan[i]));
        }
    }

    private boolean adaIsian() {
        if (!ambilTeks(inputNamaPelanggan).isEmpty()
                || !ambilTeks(inputNoWa).isEmpty()
                || !ambilTeks(inputUangMuka).isEmpty()) {
            return true;
        }
        for (BarisJasa baris : daftarBaris) {
            if (baris.jasaTerpilih != null
                    || !ambilTeks(baris.inputHarga).isEmpty()
                    || !ambilTeks(baris.inputCatatan).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private void konfirmasiBuang() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.judul_buang_transaksi)
                .setMessage(R.string.pesan_buang_transaksi)
                .setNegativeButton(R.string.tombol_lanjut_mengisi, null)
                .setPositiveButton(R.string.tombol_buang, (d, w) -> finish())
                .show();
    }

    private void siapkanSaranPelanggan() {
        List<Pelanggan> semuaPelanggan = pelangganDao.semua();
        PelangganSaranAdapter adapter = new PelangganSaranAdapter(this, semuaPelanggan);
        inputNamaPelanggan.setAdapter(adapter);

        inputNamaPelanggan.setOnItemClickListener((parent, view, position, id) -> {
            Pelanggan dipilih = adapter.getItem(position);
            if (dipilih == null) {
                return;
            }
            sedangMengisiSaran = true;
            try {
                pelangganTerpilih = dipilih;
                inputNamaPelanggan.setText(dipilih.getNama(), false);
                inputNamaPelanggan.setSelection(dipilih.getNama().length());
                inputNoWa.setText(dipilih.punyaNoWa() ? dipilih.getNoWa() : "");
                layoutNamaPelanggan.setError(null);
                layoutNoWa.setError(null);
            } finally {
                sedangMengisiSaran = false;
            }
        });

        inputNamaPelanggan.addTextChangedListener(new TextWatcherSederhana() {
            @Override
            public void afterTextChanged(Editable s) {
                layoutNamaPelanggan.setError(null);
                if (!sedangMengisiSaran && pelangganTerpilih != null) {
                    String namaSekarang = s.toString().trim();
                    if (!namaSekarang.equalsIgnoreCase(pelangganTerpilih.getNama())) {
                        pelangganTerpilih = null;
                    }
                }
            }
        });

        inputNoWa.addTextChangedListener(new TextWatcherSederhana() {
            @Override
            public void afterTextChanged(Editable s) {
                layoutNoWa.setError(null);
            }
        });
    }

    private void tambahBarisJasaBaru() {
        if (daftarJasaAktif.isEmpty()) {
            tampilkanPesan(getString(R.string.error_tidak_ada_jasa_aktif));
            return;
        }
        sisipkanBarisJasa(daftarBaris.size(), null);
    }

    private void sisipkanBarisJasa(int posisi, @Nullable DataBaris dataPulihan) {
        View view = LayoutInflater.from(this).inflate(R.layout.item_form_jasa, daftarItemJasa, false);
        BarisJasa baris = new BarisJasa(view);

        ArrayAdapter<Jasa> adapterJasa = new ArrayAdapter<>(
                this, android.R.layout.simple_dropdown_item_1line, daftarJasaAktif);
        baris.inputJasa.setAdapter(adapterJasa);

        baris.inputJasa.setOnItemClickListener((parent, itemView, pos, id) -> {
            Jasa jasa = adapterJasa.getItem(pos);
            if (jasa == null) {
                return;
            }
            baris.jasaTerpilih = jasa;
            baris.gambarJasa.setImageResource(IkonJasa.untuk(jasa.getNamaJasa()));
            baris.layoutJasa.setError(null);
            baris.layoutHarga.setError(null);
            baris.inputHarga.setText(FormatRupiah.angka(jasa.getHargaDasar()));
            perbaruiTotal();
        });

        baris.inputHarga.addTextChangedListener(new PemisahRibuanWatcher(baris.inputHarga, () -> {
            baris.layoutHarga.setError(null);
            perbaruiTotal();
        }));

        baris.tombolHapus.setOnClickListener(v -> hapusBarisJasa(baris));

        if (dataPulihan != null) {
            baris.jasaTerpilih = dataPulihan.jasa;
            if (dataPulihan.jasa != null) {
                baris.inputJasa.setText(dataPulihan.jasa.getNamaJasa(), false);
                baris.gambarJasa.setImageResource(IkonJasa.untuk(dataPulihan.jasa.getNamaJasa()));
            }
            if (!dataPulihan.hargaTeks.isEmpty()) {
                baris.inputHarga.setText(dataPulihan.hargaTeks);
            }
            if (!dataPulihan.catatanTeks.isEmpty()) {
                baris.inputCatatan.setText(dataPulihan.catatanTeks);
            }
        }

        int posisiAman = Math.max(0, Math.min(posisi, daftarBaris.size()));
        daftarBaris.add(posisiAman, baris);
        daftarItemJasa.addView(view, posisiAman);
        perbaruiNomorBaris();
        perbaruiTotal();
    }

    private void hapusBarisJasa(BarisJasa baris) {
        int posisi = daftarBaris.indexOf(baris);
        if (posisi < 0) {
            return;
        }
        DataBaris cadangan = new DataBaris(
                baris.jasaTerpilih,
                ambilTeks(baris.inputHarga),
                ambilTeks(baris.inputCatatan));

        daftarBaris.remove(posisi);
        daftarItemJasa.removeView(baris.rootView);
        perbaruiNomorBaris();
        perbaruiTotal();

        Snackbar.make(rootForm, R.string.snackbar_item_dihapus, Snackbar.LENGTH_LONG)
                .setAnchorView(panelBawahSimpan)
                .setAction(R.string.tombol_urungkan, v -> sisipkanBarisJasa(posisi, cadangan))
                .show();
    }

    private void perbaruiNomorBaris() {
        for (int i = 0; i < daftarBaris.size(); i++) {
            daftarBaris.get(i).teksNomor.setText(getString(R.string.label_jasa_nomor, i + 1));
        }
    }

    private void perbaruiTotal() {
        long total = 0;
        for (BarisJasa baris : daftarBaris) {
            total += parseHargaAman(ambilTeks(baris.inputHarga));
        }
        teksTotal.setText(FormatRupiah.rupiah(total));
        perbaruiPratinjauSisa(total);
    }

    private void perbaruiPratinjauSisa(long total) {
        String teksDp = ambilTeks(inputUangMuka);
        if (teksDp.isEmpty()) {
            layoutUangMuka.setError(null);
            teksPratinjauSisa.setVisibility(View.GONE);
            return;
        }
        long dp = parseHargaAman(teksDp);
        if (dp <= 0) {
            layoutUangMuka.setError(null);
            teksPratinjauSisa.setVisibility(View.GONE);
            return;
        }
        if (total > 0 && dp > total) {
            layoutUangMuka.setError(getString(R.string.error_uang_muka_melebihi_total));
            teksPratinjauSisa.setVisibility(View.GONE);
            return;
        }
        layoutUangMuka.setError(null);
        long sisa = Math.max(0, total - dp);
        if (sisa == 0 && total > 0) {
            teksPratinjauSisa.setText(R.string.pratinjau_lunas);
        } else {
            teksPratinjauSisa.setText(getString(
                    R.string.pratinjau_sisa_pembayaran, FormatRupiah.rupiah(sisa)));
        }
        teksPratinjauSisa.setVisibility(View.VISIBLE);
    }

    private StatusPesanan statusPesananTerpilih() {
        int checkedId = grupStatusPesanan.getCheckedButtonId();
        if (checkedId == R.id.tombolFormStatusSelesai) {
            return StatusPesanan.SELESAI;
        }
        if (checkedId == R.id.tombolFormStatusDiambil) {
            return StatusPesanan.DIAMBIL;
        }
        return StatusPesanan.DIKERJAKAN;
    }

    private void simpanTransaksi() {
        if (sedangMenyimpan) {
            return;
        }

        View fokusErrorPertama = null;

        String nama = ambilTeks(inputNamaPelanggan);
        if (nama.isEmpty()) {
            layoutNamaPelanggan.setError(getString(R.string.error_nama_wajib));
            fokusErrorPertama = inputNamaPelanggan;
        } else {
            layoutNamaPelanggan.setError(null);
        }

        String noWaInput = ambilTeks(inputNoWa);
        String noWaNormal = null;
        if (!noWaInput.isEmpty()) {
            try {
                noWaNormal = NomorWaUtil.normalisasi(noWaInput);
                layoutNoWa.setError(null);
            } catch (IllegalArgumentException e) {
                layoutNoWa.setError(e.getMessage());
                if (fokusErrorPertama == null) {
                    fokusErrorPertama = inputNoWa;
                }
            }
        } else {
            layoutNoWa.setError(null);
        }

        if (daftarBaris.isEmpty()) {
            tampilkanPesan(getString(R.string.error_minimal_satu_jasa));
            if (fokusErrorPertama != null) {
                fokusErrorPertama.requestFocus();
            }
            return;
        }

        Transaksi transaksi = new Transaksi();
        boolean semuaItemValid = true;
        for (BarisJasa baris : daftarBaris) {
            if (baris.jasaTerpilih == null) {
                baris.layoutJasa.setError(getString(R.string.error_jasa_belum_dipilih));
                semuaItemValid = false;
                if (fokusErrorPertama == null) {
                    fokusErrorPertama = baris.inputJasa;
                }
            } else {
                baris.layoutJasa.setError(null);
            }

            long harga = parseHargaAman(ambilTeks(baris.inputHarga));
            if (harga <= 0) {
                baris.layoutHarga.setError(getString(R.string.error_harga_tidak_valid));
                semuaItemValid = false;
                if (fokusErrorPertama == null) {
                    fokusErrorPertama = baris.inputHarga;
                }
            } else {
                baris.layoutHarga.setError(null);
            }

            if (baris.jasaTerpilih != null && harga > 0) {
                DetailTransaksi detail = new DetailTransaksi(baris.jasaTerpilih);
                detail.setHarga(harga);
                detail.setCatatan(ambilTeks(baris.inputCatatan));
                transaksi.tambahItem(detail);
            }
        }

        long totalTransaksi = transaksi.getTotal();
        long uangMuka = parseHargaAman(ambilTeks(inputUangMuka));
        if (uangMuka > 0 && totalTransaksi > 0 && uangMuka > totalTransaksi) {
            layoutUangMuka.setError(getString(R.string.error_uang_muka_melebihi_total));
            semuaItemValid = false;
            if (fokusErrorPertama == null) {
                fokusErrorPertama = inputUangMuka;
            }
        } else {
            layoutUangMuka.setError(null);
        }

        transaksi.setStatusPesanan(statusPesananTerpilih());
        transaksi.setUangMuka(uangMuka);

        if (fokusErrorPertama != null || !semuaItemValid || !transaksi.isValid()) {
            if (fokusErrorPertama != null) {
                fokusErrorPertama.requestFocus();
            }
            return;
        }

        Pelanggan pelanggan = siapkanPelanggan(nama, noWaNormal);

        // Nonaktifkan tombol selama proses simpan agar tidak tersimpan dua kali (PRD bagian 6).
        sedangMenyimpan = true;
        tombolSimpan.setEnabled(false);
        tombolSimpan.setText(R.string.tombol_menyimpan);

        try {
            Transaksi tersimpan = transaksiDao.simpanBaru(transaksi, pelanggan);
            DetailInvoiceActivity.buka(this, tersimpan.getId());
            finish();
        } catch (RuntimeException e) {
            sedangMenyimpan = false;
            tombolSimpan.setEnabled(true);
            tombolSimpan.setText(R.string.tombol_simpan_invoice);
            tampilkanPesan(getString(R.string.error_simpan_transaksi));
        }
    }

    private Pelanggan siapkanPelanggan(String nama, @Nullable String noWaNormal) {
        if (pelangganTerpilih != null && pelangganTerpilih.cocokDenganIsian(nama, noWaNormal)) {
            if (pelangganTerpilih.punyaNoWa() || noWaNormal == null) {
                return pelangganTerpilih;
            }
            // Salinan, supaya pilihan di form tidak berubah jika simpan gagal.
            Pelanggan dilengkapi = new Pelanggan(pelangganTerpilih.getNama(), noWaNormal);
            dilengkapi.setId(pelangganTerpilih.getId());
            dilengkapi.setCreatedAt(pelangganTerpilih.getCreatedAt());
            return dilengkapi;
        }
        return new Pelanggan(nama, noWaNormal);
    }

    private void tampilkanPesan(String pesan) {
        Snackbar.make(rootForm, pesan, Snackbar.LENGTH_LONG)
                .setAnchorView(panelBawahSimpan)
                .show();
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

    private static final class BarisJasa {
        final View rootView;
        final TextView teksNomor;
        final ImageView gambarJasa;
        final MaterialButton tombolHapus;
        final TextInputLayout layoutJasa;
        final MaterialAutoCompleteTextView inputJasa;
        final TextInputLayout layoutHarga;
        final TextInputEditText inputHarga;
        final TextInputEditText inputCatatan;
        @Nullable
        Jasa jasaTerpilih;

        BarisJasa(View rootView) {
            this.rootView = rootView;
            this.teksNomor = rootView.findViewById(R.id.teksNomorJasa);
            this.gambarJasa = rootView.findViewById(R.id.gambarJasaItem);
            this.tombolHapus = rootView.findViewById(R.id.tombolHapusItem);
            this.layoutJasa = rootView.findViewById(R.id.layoutPilihJasa);
            this.inputJasa = rootView.findViewById(R.id.inputPilihJasa);
            this.layoutHarga = rootView.findViewById(R.id.layoutHarga);
            this.inputHarga = rootView.findViewById(R.id.inputHarga);
            this.inputCatatan = rootView.findViewById(R.id.inputCatatan);
        }
    }

    private static final class DataBaris {
        @Nullable
        final Jasa jasa;
        final String hargaTeks;
        final String catatanTeks;

        DataBaris(@Nullable Jasa jasa, String hargaTeks, String catatanTeks) {
            this.jasa = jasa;
            this.hargaTeks = hargaTeks;
            this.catatanTeks = catatanTeks;
        }
    }

    private abstract static class TextWatcherSederhana implements TextWatcher {
        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            // Tidak diperlukan.
        }

        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {
            // Tidak diperlukan.
        }
    }

    /**
     * Adapter saran nama pelanggan lama. Menampilkan nama (dan no WA jika ada)
     * di daftar saran, sementara saat dipilih mengisi nama saja ke kolom input.
     */
    private static final class PelangganSaranAdapter extends ArrayAdapter<Pelanggan> {

        private static final int BATAS_SARAN = 5;
        private final List<Pelanggan> semua;
        private final List<Pelanggan> tersaring = new ArrayList<>();

        PelangganSaranAdapter(Context context, List<Pelanggan> semua) {
            super(context, android.R.layout.simple_dropdown_item_1line);
            this.semua = new ArrayList<>(semua);
        }

        @Override
        public int getCount() {
            return tersaring.size();
        }

        @Nullable
        @Override
        public Pelanggan getItem(int position) {
            return tersaring.get(position);
        }

        @NonNull
        @Override
        public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
            View view = super.getView(position, convertView, parent);
            Pelanggan p = getItem(position);
            if (p != null && view instanceof TextView) {
                String label = p.punyaNoWa()
                        ? getContext().getString(R.string.saran_pelanggan_wa, p.getNama(), p.getNoWa())
                        : p.getNama();
                ((TextView) view).setText(label);
            }
            return view;
        }

        @NonNull
        @Override
        public Filter getFilter() {
            return new Filter() {
                @Override
                protected FilterResults performFiltering(CharSequence constraint) {
                    FilterResults hasil = new FilterResults();
                    List<Pelanggan> cocok = new ArrayList<>();
                    if (constraint != null) {
                        String kunci = constraint.toString().trim().toLowerCase(Locale.ROOT);
                        if (!kunci.isEmpty()) {
                            for (Pelanggan p : semua) {
                                if (p.getNama().toLowerCase(Locale.ROOT).contains(kunci)) {
                                    cocok.add(p);
                                    if (cocok.size() >= BATAS_SARAN) {
                                        break;
                                    }
                                }
                            }
                        }
                    }
                    hasil.values = cocok;
                    hasil.count = cocok.size();
                    return hasil;
                }

                @Override
                @SuppressWarnings("unchecked")
                protected void publishResults(CharSequence constraint, FilterResults results) {
                    tersaring.clear();
                    if (results.values instanceof List) {
                        tersaring.addAll((List<Pelanggan>) results.values);
                    }
                    if (results.count > 0) {
                        notifyDataSetChanged();
                    } else {
                        notifyDataSetInvalidated();
                    }
                }

                @Override
                public CharSequence convertResultToString(Object resultValue) {
                    if (resultValue instanceof Pelanggan) {
                        return ((Pelanggan) resultValue).getNama();
                    }
                    return super.convertResultToString(resultValue);
                }
            };
        }
    }
}
