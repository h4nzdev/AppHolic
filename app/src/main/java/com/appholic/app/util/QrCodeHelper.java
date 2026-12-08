package com.appholic.app.util;

import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;

import com.appholic.app.model.Patient;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.EnumMap;
import java.util.Map;

public final class QrCodeHelper {

    public static final String PAYLOAD_TYPE = "appholic_patient";

    private QrCodeHelper() {
    }

    public static String buildPatientPayload(Patient patient) {
        JSONObject obj = new JSONObject();
        try {
            obj.put("type", PAYLOAD_TYPE);
            obj.put("id", patient.getId());
            obj.put("name", patient.getFullName());
            obj.put("email", patient.getEmail());
            obj.put("phone", patient.getPhone());
        } catch (JSONException ignored) {
        }
        return obj.toString();
    }

    public static Patient parsePatientPayload(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        try {
            JSONObject obj = new JSONObject(raw.trim());
            if (!PAYLOAD_TYPE.equals(obj.optString("type"))) {
                return null;
            }
            String id = obj.optString("id", "").trim();
            String name = obj.optString("name", "").trim();
            String email = obj.optString("email", "").trim();
            String phone = obj.optString("phone", "").trim();
            if (id.isEmpty() || name.isEmpty()) {
                return null;
            }
            return new Patient(id, name, email, phone, "");
        } catch (JSONException e) {
            return null;
        }
    }

    public static Bitmap generateQrBitmap(String content, int sizePx) {
        return encodeQr(content, sizePx, Color.parseColor("#0F766E"), Color.WHITE);
    }

    /** Crisp white QR modules on transparent background for the matte-black obsidian card. */
    public static Bitmap generateCardQrBitmap(String content, int sizePx) {
        return encodeQr(content, sizePx, Color.WHITE, Color.TRANSPARENT);
    }

    private static Bitmap encodeQr(String content, int sizePx, int fg, int bg) {
        try {
            Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
            hints.put(EncodeHintType.MARGIN, 1);
            BitMatrix matrix = new QRCodeWriter().encode(
                    content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints);
            int width = matrix.getWidth();
            int height = matrix.getHeight();
            int[] pixels = new int[width * height];
            for (int y = 0; y < height; y++) {
                int offset = y * width;
                for (int x = 0; x < width; x++) {
                    pixels[offset + x] = matrix.get(x, y) ? fg : bg;
                }
            }
            Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            bitmap.setPixels(pixels, 0, width, 0, 0, width, height);
            return bitmap;
        } catch (WriterException e) {
            return null;
        }
    }

    /**
     * Exports a printable matte-black Front + Back Patient ID Card PDF to Downloads so patients
     * without a phone can carry a physical card with their scannable QR code.
     */
    public static String savePrintableCardPdf(Context context, Patient patient, Bitmap qrBitmap) {
        PdfDocument document = new PdfDocument();
        PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(595, 842, 1).create();
        PdfDocument.Page page = document.startPage(pageInfo);
        Canvas canvas = page.getCanvas();

        Paint heading = new Paint(Paint.ANTI_ALIAS_FLAG);
        heading.setColor(Color.parseColor("#1E293B"));
        heading.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        heading.setTextSize(18f);
        canvas.drawText("AppHolic Printable Patient ID Card", 48, 56, heading);

        Paint sub = new Paint(Paint.ANTI_ALIAS_FLAG);
        sub.setColor(Color.parseColor("#64748B"));
        sub.setTextSize(12f);
        canvas.drawText("Print and cut along the card borders. Present the QR side at any clinic desk.", 48, 76, sub);

        // Front Card (AppHolic Deep Medical Teal Gradient)
        RectF frontRect = new RectF(48, 108, 547, 408);
        Paint obsidianFront = new Paint(Paint.ANTI_ALIAS_FLAG);
        obsidianFront.setShader(new LinearGradient(
                frontRect.left, frontRect.bottom, frontRect.right, frontRect.top,
                new int[]{Color.parseColor("#064E49"), Color.parseColor("#0F766E"), Color.parseColor("#199B90")},
                null, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(frontRect, 22, 22, obsidianFront);

        // AppHolic Wordmark on Top-Left
        Paint brandPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        brandPaint.setColor(Color.WHITE);
        brandPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        brandPaint.setTextSize(18f);
        canvas.drawText("AppHolic · HEALTH ID CARD", 82, 148, brandPaint);

        // White ECG Pulse Line below Wordmark
        Paint ecgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        ecgPaint.setStyle(Paint.Style.STROKE);
        ecgPaint.setColor(Color.parseColor("#A3FAEF"));
        ecgPaint.setStrokeWidth(3f);
        ecgPaint.setStrokeCap(Paint.Cap.ROUND);
        ecgPaint.setStrokeJoin(Paint.Join.ROUND);
        Path ecg = new Path();
        ecg.moveTo(82, 200);
        ecg.lineTo(132, 200);
        ecg.lineTo(142, 190);
        ecg.lineTo(152, 200);
        ecg.lineTo(162, 200);
        ecg.lineTo(172, 162);
        ecg.lineTo(184, 224);
        ecg.lineTo(196, 190);
        ecg.lineTo(206, 200);
        ecg.lineTo(276, 200);
        canvas.drawPath(ecg, ecgPaint);

        // Contactless Waves on Top-Right
        drawContactlessWaves(canvas, 494, 154, Color.parseColor("#A3FAEF"));

        // Amber Profile Avatar Circle on Bottom-Left
        Paint amberAvatar = new Paint(Paint.ANTI_ALIAS_FLAG);
        amberAvatar.setColor(Color.parseColor("#F59E0B"));
        canvas.drawCircle(110, 344, 30, amberAvatar);

        Paint initialsPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        initialsPaint.setColor(Color.WHITE);
        initialsPaint.setTextAlign(Paint.Align.CENTER);
        initialsPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        initialsPaint.setTextSize(20f);
        canvas.drawText(patient.getInitials(), 110, 352, initialsPaint);

        // Name & Patient ID on Bottom-Right
        Paint whiteBold = new Paint(Paint.ANTI_ALIAS_FLAG);
        whiteBold.setColor(Color.WHITE);
        whiteBold.setTextAlign(Paint.Align.RIGHT);
        whiteBold.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        whiteBold.setTextSize(26f);
        canvas.drawText(patient.getFullName(), 512, 338, whiteBold);

        Paint silverSub = new Paint(Paint.ANTI_ALIAS_FLAG);
        silverSub.setColor(Color.parseColor("#A3FAEF"));
        silverSub.setTextAlign(Paint.Align.RIGHT);
        silverSub.setTextSize(15f);
        canvas.drawText("Patient · " + patient.getId(), 512, 366, silverSub);

        // Back Card (AppHolic Deep Medical Teal Gradient)
        RectF backRect = new RectF(48, 444, 547, 744);
        Paint obsidianBack = new Paint(Paint.ANTI_ALIAS_FLAG);
        obsidianBack.setShader(new LinearGradient(
                backRect.left, backRect.bottom, backRect.right, backRect.top,
                new int[]{Color.parseColor("#064E49"), Color.parseColor("#0F766E"), Color.parseColor("#199B90")},
                null, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(backRect, 22, 22, obsidianBack);

        // White QR Code on Left
        if (qrBitmap != null) {
            RectF qrDest = new RectF(94, 502, 278, 686);
            canvas.drawBitmap(qrBitmap, null, qrDest, null);
        }

        // Debossed Teal NFC Square Pad on Right
        RectF padRect = new RectF(330, 508, 498, 676);
        Paint padFill = new Paint(Paint.ANTI_ALIAS_FLAG);
        padFill.setColor(Color.parseColor("#08534D"));
        canvas.drawRoundRect(padRect, 18, 18, padFill);

        Paint padBorder = new Paint(Paint.ANTI_ALIAS_FLAG);
        padBorder.setStyle(Paint.Style.STROKE);
        padBorder.setColor(Color.parseColor("#2AB0A4"));
        padBorder.setStrokeWidth(2f);
        canvas.drawRoundRect(padRect, 18, 18, padBorder);

        drawContactlessWaves(canvas, 408, 592, Color.parseColor("#5EEAD4"));

        document.finishPage(page);

        String fileName = "AppHolic_Card_" + patient.getId() + ".pdf";
        boolean saved = saveToDownloads(context, document, fileName);
        document.close();
        return saved ? fileName : null;
    }

    private static void drawContactlessWaves(Canvas canvas, float cx, float cy, int color) {
        Paint wave = new Paint(Paint.ANTI_ALIAS_FLAG);
        wave.setStyle(Paint.Style.STROKE);
        wave.setColor(color);
        wave.setStrokeWidth(2.4f);
        wave.setStrokeCap(Paint.Cap.ROUND);
        canvas.drawArc(new RectF(cx - 10, cy - 10, cx + 10, cy + 10), -40, 80, false, wave);
        canvas.drawArc(new RectF(cx - 17, cy - 17, cx + 17, cy + 17), -42, 84, false, wave);
        canvas.drawArc(new RectF(cx - 24, cy - 24, cx + 24, cy + 24), -44, 88, false, wave);
    }

    private static boolean saveToDownloads(Context context, PdfDocument document, String fileName) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContentValues values = new ContentValues();
            values.put(MediaStore.MediaColumns.DISPLAY_NAME, fileName);
            values.put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf");
            values.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);

            Uri uri = context.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
            if (uri == null) {
                return false;
            }
            try (OutputStream out = context.getContentResolver().openOutputStream(uri)) {
                if (out == null) {
                    return false;
                }
                document.writeTo(out);
                return true;
            } catch (IOException e) {
                return false;
            }
        } else {
            File dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
            if (dir == null) {
                return false;
            }
            try (FileOutputStream out = new FileOutputStream(new File(dir, fileName))) {
                document.writeTo(out);
                return true;
            } catch (IOException e) {
                return false;
            }
        }
    }
}
