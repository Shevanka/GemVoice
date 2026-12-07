package com.shevanka.invoiceakik.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import com.shevanka.invoiceakik.R;
import com.shevanka.invoiceakik.util.FormatRupiah;

import java.util.ArrayList;
import java.util.List;

/**
 * Grafik batang sederhana untuk pendapatan bulanan (6 bulan terakhir),
 * digambar langsung di Canvas tanpa library pihak ketiga dan mendukung DayNight.
 */
public class GrafikPendapatanView extends View {

    public static final class Batang {
        final String labelBulan;
        final long total;
        final boolean terpilih;

        public Batang(String labelBulan, long total, boolean terpilih) {
            this.labelBulan = labelBulan;
            this.total = Math.max(0, total);
            this.terpilih = terpilih;
        }
    }

    private final List<Batang> data = new ArrayList<>();
    private final Paint paintBatangAktif = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintBatangBiasa = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintGarisDasar = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintNilai = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintLabel = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintLabelAktif = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rectBatang = new RectF();

    private float radiusSudut;
    private float jarakLabel;

    public GrafikPendapatanView(Context context) {
        super(context);
        inisialisasi(context);
    }

    public GrafikPendapatanView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        inisialisasi(context);
    }

    public GrafikPendapatanView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        inisialisasi(context);
    }

    private void inisialisasi(Context context) {
        paintBatangAktif.setColor(ContextCompat.getColor(context, R.color.giok));
        // Desain Figma: batang bulan lain coklat transparan, bulan terpilih hijau giok.
        paintBatangBiasa.setColor(ContextCompat.getColor(context, R.color.coklat));
        paintBatangBiasa.setAlpha(115);

        paintGarisDasar.setColor(ContextCompat.getColor(context, R.color.netral_garis));
        paintGarisDasar.setStrokeWidth(dpKePx(1));

        float teksKecil = spKePx(12);
        paintNilai.setColor(ContextCompat.getColor(context, R.color.netral_teks_redup));
        paintNilai.setTextSize(teksKecil);
        paintNilai.setTextAlign(Paint.Align.CENTER);

        paintLabel.setColor(ContextCompat.getColor(context, R.color.netral_teks_redup));
        paintLabel.setTextSize(teksKecil);
        paintLabel.setTextAlign(Paint.Align.CENTER);

        paintLabelAktif.setColor(ContextCompat.getColor(context, R.color.giok));
        paintLabelAktif.setTextSize(teksKecil);
        paintLabelAktif.setTextAlign(Paint.Align.CENTER);
        // Font Plus Jakarta Sans seperti teks lain; isEditMode() agar pratinjau layout Android Studio tetap jalan.
        Typeface fontBiasa = isInEditMode() ? null : ResourcesCompat.getFont(context, R.font.plus_jakarta_sans_semibold);
        Typeface fontTebal = isInEditMode() ? null : ResourcesCompat.getFont(context, R.font.plus_jakarta_sans_extrabold);
        paintNilai.setTypeface(fontBiasa);
        paintLabel.setTypeface(fontBiasa);
        paintLabelAktif.setTypeface(fontTebal != null
                ? fontTebal
                : Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

        radiusSudut = dpKePx(6);
        jarakLabel = dpKePx(6);
    }

    public void setData(List<Batang> baru) {
        data.clear();
        if (baru != null) {
            data.addAll(baru);
        }
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int tinggiMinimal = (int) (dpKePx(130) + paintNilai.getTextSize() + paintLabel.getTextSize() + jarakLabel * 4);
        int tinggi = resolveSize(tinggiMinimal, heightMeasureSpec);
        setMeasuredDimension(getDefaultSize(getSuggestedMinimumWidth(), widthMeasureSpec), tinggi);
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        if (data.isEmpty()) {
            return;
        }

        int lebar = getWidth() - getPaddingLeft() - getPaddingRight();
        int tinggi = getHeight() - getPaddingTop() - getPaddingBottom();
        if (lebar <= 0 || tinggi <= 0) {
            return;
        }

        float kiri = getPaddingLeft();
        float atas = getPaddingTop();
        float bawah = atas + tinggi;

        Paint.FontMetrics fmNilai = paintNilai.getFontMetrics();
        Paint.FontMetrics fmLabel = paintLabel.getFontMetrics();
        float tinggiTeksNilai = fmNilai.descent - fmNilai.ascent;
        float tinggiTeksLabel = fmLabel.descent - fmLabel.ascent;

        float garisDasarY = bawah - tinggiTeksLabel - jarakLabel;
        float puncakBatangY = atas + tinggiTeksNilai + jarakLabel;
        float tinggiAreaBatang = Math.max(dpKePx(24), garisDasarY - puncakBatangY);

        canvas.drawLine(kiri, garisDasarY, kiri + lebar, garisDasarY, paintGarisDasar);

        long maks = 0;
        for (Batang b : data) {
            if (b.total > maks) {
                maks = b.total;
            }
        }

        float lebarSlot = (float) lebar / data.size();
        float lebarBatang = Math.min(dpKePx(34), lebarSlot * 0.56f);
        float tinggiMinimalBatang = dpKePx(4);

        for (int i = 0; i < data.size(); i++) {
            Batang item = data.get(i);
            float tengahX = kiri + lebarSlot * (i + 0.5f);

            float tinggiBatang;
            if (maks <= 0 || item.total == 0) {
                tinggiBatang = tinggiMinimalBatang;
            } else {
                tinggiBatang = Math.max(tinggiMinimalBatang,
                        ((float) item.total / maks) * tinggiAreaBatang);
            }

            float topBatang = garisDasarY - tinggiBatang;
            rectBatang.set(
                    tengahX - lebarBatang / 2f,
                    topBatang,
                    tengahX + lebarBatang / 2f,
                    garisDasarY);

            Paint paintBatang = item.terpilih ? paintBatangAktif : paintBatangBiasa;
            canvas.drawRoundRect(rectBatang, radiusSudut, radiusSudut, paintBatang);

            String teksNilai = FormatRupiah.ringkas(item.total);
            float yNilai = topBatang - jarakLabel - fmNilai.descent;
            canvas.drawText(teksNilai, tengahX, yNilai, item.terpilih ? paintLabelAktif : paintNilai);

            float yLabel = garisDasarY + jarakLabel - fmLabel.ascent;
            canvas.drawText(item.labelBulan, tengahX, yLabel, item.terpilih ? paintLabelAktif : paintLabel);
        }
    }

    private float dpKePx(float dp) {
        return TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, getResources().getDisplayMetrics());
    }

    private float spKePx(float sp) {
        return TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP, sp, getResources().getDisplayMetrics());
    }
}
