package com.azat.evenvanteri;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;

import android.view.View;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.PermissionRequest;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/* Ev Envanteri kabuğu. Sayfa APK'ya gömülüdür (bkz. ver()); Firebase eşitlemesi ağdan gelir.
   Kamera: QR etiket okuma (getUserMedia) ve eşya/fiş fotoğrafı (kamera uygulaması). */
public class Ana extends Activity {
    private static final String EV = "azataslan065-png.github.io", YOL = BuildConfig.YOL;
    private static final String ZEMIN = "#101418";
    private static final int DOSYA = 41, KAMERA_IZNI = 42;
    private WebView w;
    private ValueCallback<Uri[]> dosyaGeri;
    private Uri cekilen;
    private PermissionRequest bekleyenIzin;


    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Build.VERSION.SDK_INT >= 28) getWindow().getAttributes().layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        
        w = new WebView(this);
        w.setBackgroundColor(Color.parseColor(ZEMIN));
        setContentView(w);
        WebSettings s = w.getSettings();
        Yakinlastirma.kur(w);   // iki parmakla yakınlaştırma kapalı
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(false);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setTextZoom(100);
        s.setUserAgentString(s.getUserAgentString() + " EnvanterApp/" + BuildConfig.VERSION_CODE);
        w.setOverScrollMode(View.OVER_SCROLL_NEVER);
        Indirme.kur(w, this);   // yedek / liste indirme (blob)

        w.setWebViewClient(new WebViewClient() {
            @Override public void onPageCommitVisible(WebView v, String u) { super.onPageCommitVisible(v, u); Yakinlastirma.engelle(v); }
            @Override public void onPageFinished(WebView v, String u) { super.onPageFinished(v, u); Yakinlastirma.engelle(v); }
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                if (!r.isForMainFrame()) return false;
                Uri u = r.getUrl(); String p = u.getPath();
                if (EV.equals(u.getHost()) && p != null && p.startsWith(YOL)) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception ignored) { }
                return true;
            }
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) { return ver(r); }
        });
        w.setWebChromeClient(new WebChromeClient() {
            // sayfanın kamera isteği (getUserMedia): Android kamera izni alınır, sonra yalnızca görüntü verilir
            @Override public void onPermissionRequest(PermissionRequest r) {
                runOnUiThread(() -> {
                    boolean video = false; for (String k : r.getResources()) if (PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(k)) video = true;
                    if (!video) { r.deny(); return; }
                    if (checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) r.grant(new String[]{ PermissionRequest.RESOURCE_VIDEO_CAPTURE });
                    else { bekleyenIzin = r; requestPermissions(new String[]{ Manifest.permission.CAMERA }, KAMERA_IZNI); }
                });
            }
            @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> g, FileChooserParams p) {
                if (dosyaGeri != null) dosyaGeri.onReceiveValue(null);
                dosyaGeri = g; cekilen = null;
                boolean resim = false;
                for (String t : p.getAcceptTypes()) if (t != null && t.startsWith("image")) resim = true;
                Intent sec = new Intent(Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE).setType(resim ? "image/*" : "*/*");
                Intent secici = Intent.createChooser(sec, resim ? "Fotoğraf" : "Dosya seç");
                if (resim) {   // fotoğraf çek seçeneği: kamera uygulaması tam boy fotoğrafı Galeri'ye kaydeder, sayfa küçültür
                    try {
                        ContentValues cv = new ContentValues();
                        cv.put(MediaStore.Images.Media.DISPLAY_NAME, "ev-envanteri-" + System.currentTimeMillis() + ".jpg");
                        cv.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
                        if (Build.VERSION.SDK_INT >= 29) cv.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Ev Envanteri");
                        cekilen = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv);
                        if (cekilen != null) secici.putExtra(Intent.EXTRA_INITIAL_INTENTS, new Intent[]{ new Intent(MediaStore.ACTION_IMAGE_CAPTURE).putExtra(MediaStore.EXTRA_OUTPUT, cekilen) });
                    } catch (Exception ignored) { cekilen = null; }
                }
                try { startActivityForResult(secici, DOSYA); }
                catch (ActivityNotFoundException e) { dosyaGeri = null; return false; }
                return true;
            }
        });
        w.loadUrl("https://" + EV + YOL + BuildConfig.SAYFA);
        Magaza.denetle(this);   // güncelleme yalnızca Uygulama Merkezi'nden (bkz. Magaza)
    }

    @Override public void onRequestPermissionsResult(int kod, String[] izin, int[] sonuc) {
        super.onRequestPermissionsResult(kod, izin, sonuc);
        if (kod != KAMERA_IZNI || bekleyenIzin == null) return;
        if (sonuc.length > 0 && sonuc[0] == PackageManager.PERMISSION_GRANTED) bekleyenIzin.grant(new String[]{ PermissionRequest.RESOURCE_VIDEO_CAPTURE });
        else bekleyenIzin.deny();
        bekleyenIzin = null;
    }

    @Override protected void onActivityResult(int kod, int sonuc, Intent veri) {
        super.onActivityResult(kod, sonuc, veri);
        if (kod != DOSYA || dosyaGeri == null) return;
        Uri[] r = null;
        if (sonuc == RESULT_OK) {
            if (veri != null && veri.getData() != null) r = new Uri[]{ veri.getData() };
            else if (cekilen != null) r = new Uri[]{ cekilen };   // kameradan
        } else if (cekilen != null) { try { getContentResolver().delete(cekilen, null, null); } catch (Exception ignored) { } }
        dosyaGeri.onReceiveValue(r);
        dosyaGeri = null; cekilen = null;
    }

    /* Sayfa ve simgeler APK içinden verilir. */
    private WebResourceResponse ver(WebResourceRequest r) {
        try {
            Uri u = r.getUrl();
            if (!"GET".equalsIgnoreCase(r.getMethod()) || !EV.equals(u.getHost())) return null;
            String p = u.getPath();
            if (p == null || !p.startsWith(YOL)) return null;
            String ad = p.substring(YOL.length());
            if (ad.isEmpty()) ad = BuildConfig.SAYFA;
            if (ad.contains("..") || ad.startsWith("/")) return null;
            if (ad.equals("sw.js")) return new WebResourceResponse("text/javascript", "utf-8", 404, "Yok", new HashMap<String, String>(), new java.io.ByteArrayInputStream(new byte[0]));
            String tur = ad.endsWith(".html") ? "text/html" : ad.endsWith(".js") ? "text/javascript" : ad.endsWith(".png") ? "image/png"
                       : ad.endsWith(".svg") ? "image/svg+xml" : ad.endsWith(".webmanifest") ? "application/manifest+json" : null;
            if (tur == null) return null;
            InputStream in = getAssets().open(ad);
            Map<String, String> hd = new HashMap<>(); hd.put("Cache-Control", "no-store");
            return new WebResourceResponse(tur, tur.startsWith("image/png") ? null : "utf-8", 200, "OK", hd, in);
        } catch (Exception e) { return null; }
    }

    @Override public void onBackPressed() { if (w.canGoBack()) w.goBack(); else finish(); }
    @Override protected void onPause() { super.onPause(); w.onPause(); }
    @Override protected void onResume() { super.onResume(); w.onResume(); Magaza.denetle(this); }
    @Override protected void onDestroy() { if (w != null) w.destroy(); super.onDestroy(); }
}
