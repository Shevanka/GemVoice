package com.shevanka.invoiceakik.model;

/**
 * Status pengerjaan pesanan jasa batu akik (fitur opsional PRD bagian 4).
 * Dipakai terutama untuk jasa yang butuh waktu pengerjaan seperti buat cincin.
 */
public enum StatusPesanan {
    DIKERJAKAN("DIKERJAKAN", "Dikerjakan"),
    SELESAI("SELESAI", "Selesai"),
    DIAMBIL("DIAMBIL", "Diambil");

    private final String kode;
    private final String label;

    StatusPesanan(String kode, String label) {
        this.kode = kode;
        this.label = label;
    }

    public String getKode() {
        return kode;
    }

    public String getLabel() {
        return label;
    }

    public static StatusPesanan dariKode(String kode) {
        if (kode != null) {
            for (StatusPesanan status : values()) {
                if (status.kode.equalsIgnoreCase(kode.trim())) {
                    return status;
                }
            }
        }
        return DIKERJAKAN;
    }
}
