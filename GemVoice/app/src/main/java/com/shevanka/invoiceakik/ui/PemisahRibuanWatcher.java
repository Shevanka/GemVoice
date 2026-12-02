package com.shevanka.invoiceakik.ui;

import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;

import com.shevanka.invoiceakik.util.FormatRupiah;

/**
 * Memformat kolom harga secara otomatis dengan pemisah ribuan ("250.000")
 * saat pengguna mengetik, sambil menjaga posisi kursor tetap wajar.
 */
public class PemisahRibuanWatcher implements TextWatcher {

    public interface OnHargaBerubahListener {
        void onHargaBerubah();
    }

    private final EditText editText;
    private final OnHargaBerubahListener listener;
    private boolean sedangMemformat;

    public PemisahRibuanWatcher(EditText editText, OnHargaBerubahListener listener) {
        this.editText = editText;
        this.listener = listener;
    }

    @Override
    public void beforeTextChanged(CharSequence s, int start, int count, int after) {
        // Tidak diperlukan.
    }

    @Override
    public void onTextChanged(CharSequence s, int start, int before, int count) {
        // Tidak diperlukan.
    }

    @Override
    public void afterTextChanged(Editable s) {
        if (sedangMemformat) {
            return;
        }
        sedangMemformat = true;
        try {
            String teksSaatIni = s.toString();
            int posisiKursor = editText.getSelectionStart();
            int digitDiKanan = hitungDigitDiKanan(teksSaatIni, posisiKursor);

            String hasil = FormatRupiah.formatInputRibuan(teksSaatIni);
            if (!hasil.equals(teksSaatIni)) {
                editText.setText(hasil);
                int kursorBaru = cariPosisiDariKanan(hasil, digitDiKanan);
                editText.setSelection(kursorBaru);
            }
        } finally {
            sedangMemformat = false;
        }

        if (listener != null) {
            listener.onHargaBerubah();
        }
    }

    private static int hitungDigitDiKanan(String teks, int posisiKursor) {
        if (posisiKursor < 0 || posisiKursor >= teks.length()) {
            return 0;
        }
        int jumlah = 0;
        for (int i = posisiKursor; i < teks.length(); i++) {
            if (Character.isDigit(teks.charAt(i))) {
                jumlah++;
            }
        }
        return jumlah;
    }

    private static int cariPosisiDariKanan(String teksTerformat, int digitDiKanan) {
        if (digitDiKanan <= 0) {
            return teksTerformat.length();
        }
        int ditemukan = 0;
        for (int i = teksTerformat.length() - 1; i >= 0; i--) {
            if (Character.isDigit(teksTerformat.charAt(i))) {
                ditemukan++;
                if (ditemukan == digitDiKanan) {
                    return i;
                }
            }
        }
        return 0;
    }
}
