package com.shevanka.invoiceakik.service;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;

import com.shevanka.invoiceakik.model.RekapBulanan;
import com.shevanka.invoiceakik.model.Transaksi;
import com.shevanka.invoiceakik.util.FormatRupiah;
import com.shevanka.invoiceakik.util.TanggalUtil;

import java.io.IOException;
import java.io.OutputStream;
import java.util.List;

/**
 * Mengekspor rekap pendapatan bulanan ke dokumen PDF A4 menggunakan
 * android.graphics.pdf.PdfDocument bawaan Android (tanpa library tambahan).
 */
public class PdfRekapExporter implements PenyeksporRekap {

    private static final int LEBAR_A4 = 595;
    private static final int TINGGI_A4 = 842;
    private static final int MARGIN = 40;
    private static final int BATAS_BAWAH = TINGGI_A4 - 52;

    @Override
    public String getMimeType() {
        return "application/pdf";
    }

    @Override
    public String getEkstensi() {
        return "pdf";
    }

    @Override
    public void ekspor(OutputStream out, RekapBulanan rekap) throws IOException {
        PdfDocument dokumen = new PdfDocument();

        Paint paintJudul = buatPaint(16, true, Color.rgb(0x2F, 0x5D, 0x50));
        Paint paintSubjudul = buatPaint(11, false, Color.rgb(0x55, 0x60, 0x5B));
        Paint paintTebal = buatPaint(10, true, Color.rgb(0x1F, 0x24, 0x21));
        Paint paintNormal = buatPaint(10, false, Color.rgb(0x1F, 0x24, 0x21));
        Paint paintKanan = buatPaint(10, false, Color.rgb(0x1F, 0x24, 0x21));
        paintKanan.setTextAlign(Paint.Align.RIGHT);
        Paint paintKananTebal = buatPaint(10, true, Color.rgb(0x1F, 0x24, 0x21));
        paintKananTebal.setTextAlign(Paint.Align.RIGHT);
        Paint paintGaris = new Paint();
        paintGaris.setColor(Color.rgb(0xD9, 0xD4, 0xCB));
        paintGaris.setStrokeWidth(1f);

        int nomorHalaman = 1;
        PdfDocument.Page halaman = mulaiHalaman(dokumen, nomorHalaman);
        Canvas canvas = halaman.getCanvas();
        int y = MARGIN + 16;

        // Header laporan
        canvas.drawText("REKAP PENDAPATAN BULANAN", MARGIN, y, paintJudul);
        y += 18;
        canvas.drawText(rekap.getNamaKios() + " · " + rekap.getNamaPeriode(), MARGIN, y, paintSubjudul);
        y += 22;

        canvas.drawText("Total Pendapatan: " + FormatRupiah.rupiah(rekap.getTotalPendapatan()),
                MARGIN, y, paintTebal);
        canvas.drawText("Jumlah Transaksi: " + rekap.getDaftarTransaksi().size(),
                LEBAR_A4 - MARGIN, y, paintKananTebal);
        y += 16;
        if (rekap.getTotalBelumLunas() > 0) {
            canvas.drawText("Total Belum Lunas (Sisa DP): "
                    + FormatRupiah.rupiah(rekap.getTotalBelumLunas()), MARGIN, y, paintSubjudul);
            y += 16;
        }
        y += 8;

        y = gambarHeaderTabel(canvas, y, paintTebal, paintKananTebal, paintGaris);

        List<Transaksi> daftar = rekap.getDaftarTransaksi();
        if (daftar.isEmpty()) {
            y += 16;
            canvas.drawText("Tidak ada transaksi pada " + rekap.getNamaPeriode() + ".",
                    MARGIN, y, paintSubjudul);
        } else {
            for (Transaksi t : daftar) {
                if (y > BATAS_BAWAH) {
                    gambarFooter(canvas, nomorHalaman, paintSubjudul);
                    dokumen.finishPage(halaman);
                    nomorHalaman++;
                    halaman = mulaiHalaman(dokumen, nomorHalaman);
                    canvas = halaman.getCanvas();
                    y = MARGIN + 14;
                    y = gambarHeaderTabel(canvas, y, paintTebal, paintKananTebal, paintGaris);
                }

                String tanggal = t.getTanggal() == null ? "" : TanggalUtil.tampilTanggal(t.getTanggal());
                canvas.drawText(potong(t.getNoInvoice(), 18), MARGIN, y, paintNormal);
                canvas.drawText(potong(tanggal, 16), MARGIN + 115, y, paintNormal);
                canvas.drawText(potong(t.getNamaPelanggan(), 18), MARGIN + 225, y, paintNormal);
                canvas.drawText(t.getStatusPesanan().getLabel(), MARGIN + 350, y, paintNormal);
                canvas.drawText(FormatRupiah.rupiah(t.getTotal()), LEBAR_A4 - MARGIN, y, paintKanan);
                y += 15;

                if (!t.isLunas()) {
                    canvas.drawText("DP: " + FormatRupiah.rupiah(t.getUangMuka())
                                    + " · Sisa: " + FormatRupiah.rupiah(t.getSisaPembayaran()),
                            MARGIN + 115, y, paintSubjudul);
                    y += 14;
                }
                canvas.drawLine(MARGIN, y - 6, LEBAR_A4 - MARGIN, y - 6, paintGaris);
                y += 6;
            }
        }

        gambarFooter(canvas, nomorHalaman, paintSubjudul);
        dokumen.finishPage(halaman);

        try {
            dokumen.writeTo(out);
            out.flush();
        } finally {
            dokumen.close();
        }
    }

    private static PdfDocument.Page mulaiHalaman(PdfDocument dokumen, int nomor) {
        PdfDocument.PageInfo info = new PdfDocument.PageInfo.Builder(LEBAR_A4, TINGGI_A4, nomor).create();
        return dokumen.startPage(info);
    }

    private static int gambarHeaderTabel(Canvas canvas, int y, Paint paintTebal,
                                         Paint paintKananTebal, Paint paintGaris) {
        canvas.drawLine(MARGIN, y - 12, LEBAR_A4 - MARGIN, y - 12, paintGaris);
        canvas.drawText("No. Invoice", MARGIN, y, paintTebal);
        canvas.drawText("Tanggal", MARGIN + 115, y, paintTebal);
        canvas.drawText("Pelanggan", MARGIN + 225, y, paintTebal);
        canvas.drawText("Status", MARGIN + 350, y, paintTebal);
        canvas.drawText("Total", LEBAR_A4 - MARGIN, y, paintKananTebal);
        y += 8;
        canvas.drawLine(MARGIN, y, LEBAR_A4 - MARGIN, y, paintGaris);
        return y + 16;
    }

    private static void gambarFooter(Canvas canvas, int nomorHalaman, Paint paint) {
        canvas.drawText("Halaman " + nomorHalaman, MARGIN, TINGGI_A4 - 24, paint);
    }

    private static Paint buatPaint(float ukuran, boolean tebal, int warna) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setTextSize(ukuran);
        paint.setColor(warna);
        if (tebal) {
            paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        }
        return paint;
    }

    private static String potong(String teks, int batas) {
        if (teks == null) {
            return "";
        }
        if (teks.length() <= batas) {
            return teks;
        }
        return teks.substring(0, batas - 1) + "…";
    }
}
