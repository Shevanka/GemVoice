package com.shevanka.invoiceakik.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.snackbar.Snackbar;
import com.shevanka.invoiceakik.R;
import com.shevanka.invoiceakik.database.DatabaseHelper;
import com.shevanka.invoiceakik.database.PelangganDao;
import com.shevanka.invoiceakik.database.TransaksiDao;
import com.shevanka.invoiceakik.model.DetailTransaksi;
import com.shevanka.invoiceakik.model.Invoice;
import com.shevanka.invoiceakik.model.Pelanggan;
import com.shevanka.invoiceakik.model.StatusPesanan;
import com.shevanka.invoiceakik.model.Transaksi;
import com.shevanka.invoiceakik.service.InvoiceFormatter;
import com.shevanka.invoiceakik.service.LayarSender;
import com.shevanka.invoiceakik.service.PengirimInvoice;
import com.shevanka.invoiceakik.service.WhatsAppSender;
import com.shevanka.invoiceakik.util.FormatRupiah;
import com.shevanka.invoiceakik.util.TanggalUtil;

import java.util.List;

/**
 * Layar 3 (PRD bagian 6): Menampilkan detail invoice yang sudah tersimpan,
 * memungkinkan pembaruan status pesanan (Dikerjakan / Selesai / Diambil) dan
 * pelunasan DP. Polymorphism (PRD bagian 8): pengiriman invoice memanggil
 * PengirimInvoice.kirim(invoice), dengan WhatsAppSender jika pelanggan punya
 * no WA atau LayarSender jika tidak.
 */
public class DetailInvoiceActivity extends AppCompatActivity {

    public static final String EXTRA_ID_TRANSAKSI = "id_transaksi";

    private TransaksiDao transaksiDao;
    private PelangganDao pelangganDao;
    private InvoiceFormatter formatter;
    private Invoice invoice;

    private View rootDetail;
    private TextView teksStatusWa;
    private View bagianDpDetail;
    private TextView teksUangMukaDetail;
    private TextView teksSisaDetail;
    private MaterialButtonToggleGroup grupStatusPesanan;
    private MaterialButton tombolTandaiLunas;
    private boolean sedangMenyetelStatus;

    public static void buka(Context context, long idTransaksi) {
        Intent intent = new Intent(context, DetailInvoiceActivity.class);
        intent.putExtra(EXTRA_ID_TRANSAKSI, idTransaksi);
        context.startActivity(intent);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detail_invoice);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        rootDetail = findViewById(R.id.rootDetailInvoice);
        bagianDpDetail = findViewById(R.id.bagianDpDetail);
        teksUangMukaDetail = findViewById(R.id.teksUangMukaDetail);
        teksSisaDetail = findViewById(R.id.teksSisaDetail);
        grupStatusPesanan = findViewById(R.id.grupStatusPesananDetail);
        tombolTandaiLunas = findViewById(R.id.tombolTandaiLunas);

        DatabaseHelper db = DatabaseHelper.getInstance(this);
        transaksiDao = new TransaksiDao(db);
        pelangganDao = new PelangganDao(db);
        formatter = new InvoiceFormatter(
                getString(R.string.nama_kios),
                getString(R.string.alamat_kios));

        long idTransaksi = getIntent().getLongExtra(EXTRA_ID_TRANSAKSI, -1);
        Transaksi transaksi = idTransaksi > 0 ? transaksiDao.cariLengkap(idTransaksi) : null;
        Pelanggan pelanggan = transaksi != null ? pelangganDao.cariById(transaksi.getIdPelanggan()) : null;

        if (transaksi == null || pelanggan == null) {
            Toast.makeText(this, R.string.error_invoice_tidak_ditemukan, Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        invoice = new Invoice(transaksi, pelanggan);
        tampilkanInvoice();
        siapkanStatusDanPembayaran();
        siapkanTombolAksi();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (invoice != null && teksStatusWa != null) {
            teksStatusWa.setVisibility(
                    invoice.getTransaksi().isStatusKirimWa() ? View.VISIBLE : View.GONE);
        }
    }

    private void tampilkanInvoice() {
        Transaksi transaksi = invoice.getTransaksi();
        Pelanggan pelanggan = invoice.getPelanggan();

        TextView teksNoInvoice = findViewById(R.id.teksNoInvoice);
        teksStatusWa = findViewById(R.id.teksStatusWa);
        TextView teksTanggal = findViewById(R.id.teksTanggal);
        TextView teksNamaPelanggan = findViewById(R.id.teksNamaPelanggan);
        TextView teksNoWa = findViewById(R.id.teksNoWa);
        LinearLayout daftarRincianJasa = findViewById(R.id.daftarRincianJasa);
        TextView teksTotal = findViewById(R.id.teksTotal);

        teksNoInvoice.setText(transaksi.getNoInvoice());
        teksStatusWa.setVisibility(transaksi.isStatusKirimWa() ? View.VISIBLE : View.GONE);
        teksTanggal.setText(TanggalUtil.tampil(transaksi.getTanggal()));
        teksNamaPelanggan.setText(pelanggan.getNama());
        teksNoWa.setText(pelanggan.punyaNoWa()
                ? pelanggan.getNoWa()
                : getString(R.string.no_wa_kosong));
        teksTotal.setText(FormatRupiah.rupiah(transaksi.getTotal()));

        perbaruiTampilanPembayaran();

        daftarRincianJasa.removeAllViews();
        LayoutInflater inflater = getLayoutInflater();
        List<DetailTransaksi> items = transaksi.getItems();
        for (int i = 0; i < items.size(); i++) {
            DetailTransaksi item = items.get(i);
            View baris = inflater.inflate(R.layout.item_detail_invoice, daftarRincianJasa, false);
            TextView teksNamaJasa = baris.findViewById(R.id.teksNamaJasa);
            TextView teksHargaJasa = baris.findViewById(R.id.teksHargaJasa);
            TextView teksCatatanJasa = baris.findViewById(R.id.teksCatatanJasa);

            teksNamaJasa.setText(getString(R.string.item_rincian_jasa, i + 1, item.getNamaJasa()));
            teksHargaJasa.setText(FormatRupiah.rupiah(item.getHarga()));
            if (item.getCatatan() != null) {
                teksCatatanJasa.setText(item.getCatatan());
                teksCatatanJasa.setVisibility(View.VISIBLE);
            } else {
                teksCatatanJasa.setVisibility(View.GONE);
            }
            daftarRincianJasa.addView(baris);
        }
    }

    private void perbaruiTampilanPembayaran() {
        Transaksi transaksi = invoice.getTransaksi();
        if (transaksi.punyaUangMuka()) {
            bagianDpDetail.setVisibility(View.VISIBLE);
            teksUangMukaDetail.setText(FormatRupiah.rupiah(transaksi.getUangMuka()));
            if (transaksi.isLunas()) {
                teksSisaDetail.setText(R.string.status_lunas);
                tombolTandaiLunas.setVisibility(View.GONE);
            } else {
                long sisa = transaksi.getSisaPembayaran();
                teksSisaDetail.setText(FormatRupiah.rupiah(sisa));
                tombolTandaiLunas.setText(getString(
                        R.string.tombol_tandai_lunas, FormatRupiah.rupiah(sisa)));
                tombolTandaiLunas.setVisibility(View.VISIBLE);
            }
        } else {
            bagianDpDetail.setVisibility(View.GONE);
            tombolTandaiLunas.setVisibility(View.GONE);
        }
    }

    private void siapkanStatusDanPembayaran() {
        Transaksi transaksi = invoice.getTransaksi();
        sedangMenyetelStatus = true;
        grupStatusPesanan.check(idTombolUntukStatus(transaksi.getStatusPesanan()));
        sedangMenyetelStatus = false;

        grupStatusPesanan.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked || sedangMenyetelStatus) {
                return;
            }
            StatusPesanan statusBaru = statusDariIdTombol(checkedId);
            if (statusBaru == transaksi.getStatusPesanan()) {
                return;
            }
            transaksiDao.ubahStatusPesanan(transaksi.getId(), statusBaru);
            transaksi.setStatusPesanan(statusBaru);
            Snackbar.make(rootDetail,
                    getString(R.string.snackbar_status_diubah, statusBaru.getLabel()),
                    Snackbar.LENGTH_SHORT).show();
        });

        tombolTandaiLunas.setOnClickListener(v -> {
            transaksiDao.lunasi(transaksi.getId());
            transaksi.lunasi();
            perbaruiTampilanPembayaran();
            Snackbar.make(rootDetail, R.string.snackbar_ditandai_lunas, Snackbar.LENGTH_SHORT).show();
        });
    }

    private void siapkanTombolAksi() {
        MaterialButton tombolKirimWa = findViewById(R.id.tombolKirimWa);
        TextView teksKeteranganWa = findViewById(R.id.teksKeteranganWa);
        MaterialButton tombolTampilkanLayar = findViewById(R.id.tombolTampilkanLayar);
        MaterialButton tombolKembaliBeranda = findViewById(R.id.tombolKembaliBeranda);

        if (invoice.bisaDikirimKeWa()) {
            tombolKirimWa.setEnabled(true);
            teksKeteranganWa.setVisibility(View.GONE);
            tombolTampilkanLayar.setVisibility(View.GONE);
            tombolKirimWa.setOnClickListener(v -> {
                PengirimInvoice pengirim = buatPengirimInvoice();
                pengirim.kirim(invoice);
            });
        } else {
            tombolKirimWa.setEnabled(false);
            teksKeteranganWa.setVisibility(View.VISIBLE);
            tombolTampilkanLayar.setVisibility(View.VISIBLE);
            tombolTampilkanLayar.setOnClickListener(v -> {
                PengirimInvoice pengirim = buatPengirimInvoice();
                pengirim.kirim(invoice);
            });
        }

        tombolKembaliBeranda.setOnClickListener(v -> kembaliKeBeranda());
    }

    /** Polymorphism (PRD bagian 8): memilih pengirim sesuai ketersediaan nomor WA. */
    private PengirimInvoice buatPengirimInvoice() {
        if (invoice.bisaDikirimKeWa()) {
            return new WhatsAppSender(this, formatter, () -> {
                transaksiDao.tandaiTerkirimWa(invoice.getTransaksi().getId());
                invoice.getTransaksi().setStatusKirimWa(true);
            });
        }
        return new LayarSender(this, formatter);
    }

    private static int idTombolUntukStatus(StatusPesanan status) {
        if (status == StatusPesanan.SELESAI) {
            return R.id.tombolDetailStatusSelesai;
        }
        if (status == StatusPesanan.DIAMBIL) {
            return R.id.tombolDetailStatusDiambil;
        }
        return R.id.tombolDetailStatusDikerjakan;
    }

    private static StatusPesanan statusDariIdTombol(int idTombol) {
        if (idTombol == R.id.tombolDetailStatusSelesai) {
            return StatusPesanan.SELESAI;
        }
        if (idTombol == R.id.tombolDetailStatusDiambil) {
            return StatusPesanan.DIAMBIL;
        }
        return StatusPesanan.DIKERJAKAN;
    }

    private void kembaliKeBeranda() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.putExtra(MainActivity.EXTRA_BUKA_BERANDA, true);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }
}
