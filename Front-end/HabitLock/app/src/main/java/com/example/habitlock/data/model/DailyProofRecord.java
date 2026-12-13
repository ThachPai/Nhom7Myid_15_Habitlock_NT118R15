package com.example.habitlock.data.model;

import java.io.Serializable;

/**
 * Stores daily completion details & uploaded proof image path/metadata
 * for displaying in the interactive Monthly Calendar Grid popover & double-tap detail view.
 */
public class DailyProofRecord implements Serializable {
    public String dateIso;
    public String completedTime; // e.g. "20:15"
    public String method;        // "manual", "qr", "photo", "rest_day"
    public String note;
    public String imagePath;     // Local file path inside app filesDir/proofs/

    public DailyProofRecord() {}

    public DailyProofRecord(String dateIso, String completedTime, String method, String note, String imagePath) {
        this.dateIso = dateIso;
        this.completedTime = completedTime;
        this.method = method;
        this.note = note;
        this.imagePath = imagePath;
    }

    public String getMethodLabelVi() {
        if ("qr".equals(method)) return "Quét mã QR";
        if ("photo".equals(method)) return "Upload ảnh bằng chứng";
        if ("rest_day".equals(method)) return "Ngày nghỉ có chủ đích";
        return "Tích thủ công";
    }
}
