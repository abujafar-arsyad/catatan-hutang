package id.catatanhutang.app;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.AtomicFile;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;

import androidx.core.content.FileProvider;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/** Membuka assets/index.html di dalam WebView, tanpa izin internet. */
public class MainActivity extends Activity {
    /** Alamat semu: semua permintaan dijawab dari assets, tidak pernah keluar ke jaringan. */
    private static final String HOST = "appassets.androidplatform.net";
    private static final int PILIH_BERKAS = 1, BUAT_BERKAS = 2;

    private WebView web;
    private FrameLayout akar;
    private ValueCallback<Uri[]> tungguBerkas;
    private byte[] tungguSimpan;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        akar = new FrameLayout(this);
        akar.setBackgroundColor(getColor(R.color.latar));
        web = new WebView(this);
        web.setBackgroundColor(Color.TRANSPARENT);
        akar.addView(web);
        setContentView(akar);

        // Beri ruang untuk bilah status, tombol navigasi, dan papan ketik.
        ViewCompat.setOnApplyWindowInsetsListener(akar, (v, in) -> {
            Insets i = in.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            v.setPadding(i.left, i.top, i.right, i.bottom);
            return WindowInsetsCompat.CONSUMED;
        });

        if ((getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0)
            WebView.setWebContentsDebuggingEnabled(true);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        web.addJavascriptInterface(new Jembatan(), "AndroidApp");
        web.setWebViewClient(new Klien());
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView w, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (tungguBerkas != null) tungguBerkas.onReceiveValue(null);
                tungguBerkas = cb;
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT)
                        .addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
                if (mulai(i, PILIH_BERKAS)) return true;
                tungguBerkas = null;
                return false;
            }
        });
        web.loadUrl("https://" + HOST + "/index.html");
    }

    private boolean mulai(Intent i, int kode) {
        try {
            startActivityForResult(i, kode);
            return true;
        } catch (ActivityNotFoundException e) {
            return false;
        }
    }

    @Override
    protected void onActivityResult(int kode, int hasil, Intent data) {
        super.onActivityResult(kode, hasil, data);
        Uri u = hasil == RESULT_OK && data != null ? data.getData() : null;
        if (kode == PILIH_BERKAS && tungguBerkas != null) {
            tungguBerkas.onReceiveValue(u == null ? null : new Uri[]{u});
            tungguBerkas = null;
        } else if (kode == BUAT_BERKAS) {
            if (u != null && tungguSimpan != null) tulis(u, tungguSimpan);
            tungguSimpan = null;
        }
    }

    private boolean tulis(Uri u, byte[] isi) {
        try (OutputStream o = getContentResolver().openOutputStream(u)) {
            if (o == null) return false;
            o.write(isi);
            return true;
        } catch (IOException | SecurityException e) {
            return false;
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }

    @Override
    protected void onPause() {
        super.onPause();
        web.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        web.onResume();
    }

    @Override
    protected void onDestroy() {
        akar.removeAllViews();
        web.destroy();
        super.onDestroy();
    }

    private class Klien extends WebViewClient {
        @Override
        public WebResourceResponse shouldInterceptRequest(WebView w, WebResourceRequest r) {
            Uri u = r.getUrl();
            if (!"https".equals(u.getScheme()) && !"http".equals(u.getScheme())) return null; // blob:, data:
            try {
                if (HOST.equals(u.getHost()) && "/index.html".equals(u.getPath()))
                    return new WebResourceResponse("text/html", "utf-8", getAssets().open("index.html"));
            } catch (IOException ignored) {
            }
            return new WebResourceResponse("text/plain", "utf-8", 404, "Tidak ada", null,
                    new ByteArrayInputStream(new byte[0]));
        }

        @Override
        public boolean shouldOverrideUrlLoading(WebView w, WebResourceRequest r) {
            return !HOST.equals(r.getUrl().getHost());
        }
    }

    /** Dipanggil dari index.html sebagai window.AndroidApp. */
    private class Jembatan {
        private AtomicFile berkas(String kunci) {
            if (!kunci.matches("[a-z0-9-]{1,80}")) throw new IllegalArgumentException("kunci");
            return new AtomicFile(new File(getFilesDir(), kunci + ".json"));
        }

        @JavascriptInterface
        public synchronized String ambil(String kunci) throws IOException {
            try {
                return new String(berkas(kunci).readFully(), StandardCharsets.UTF_8);
            } catch (FileNotFoundException e) {
                return null;
            }
        }

        /** Tulis utuh atau tidak sama sekali, supaya data tidak rusak bila HP mati mendadak. */
        @JavascriptInterface
        public synchronized boolean taruh(String kunci, String isi) {
            AtomicFile f = berkas(kunci);
            FileOutputStream o = null;
            try {
                o = f.startWrite();
                o.write(isi.getBytes(StandardCharsets.UTF_8));
                f.finishWrite(o);
                return true;
            } catch (IOException e) {
                f.failWrite(o);
                return false;
            }
        }

        @JavascriptInterface
        public void tema(String warna, boolean gelap) {
            int c = Color.parseColor(warna);
            runOnUiThread(() -> {
                akar.setBackgroundColor(c);
                WindowInsetsControllerCompat k =
                        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
                k.setAppearanceLightStatusBars(!gelap);
                k.setAppearanceLightNavigationBars(!gelap);
                if (Build.VERSION.SDK_INT < 35) {
                    getWindow().setStatusBarColor(c);
                    getWindow().setNavigationBarColor(c);
                }
            });
        }

        @JavascriptInterface
        public String simpan(String nama, String mime, String b64) {
            byte[] isi = Base64.decode(b64, Base64.DEFAULT);
            if (Build.VERSION.SDK_INT < 29) {
                runOnUiThread(() -> {
                    tungguSimpan = isi;
                    mulai(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                            .setType(mime).putExtra(Intent.EXTRA_TITLE, nama), BUAT_BERKAS);
                });
                return "pilih";
            }
            boolean gambar = mime.startsWith("image/");
            ContentValues v = new ContentValues();
            v.put(MediaStore.MediaColumns.DISPLAY_NAME, nama);
            v.put(MediaStore.MediaColumns.MIME_TYPE, mime);
            v.put(MediaStore.MediaColumns.RELATIVE_PATH, gambar
                    ? Environment.DIRECTORY_PICTURES + "/Catatan Hutang" : Environment.DIRECTORY_DOWNLOADS);
            ContentResolver cr = getContentResolver();
            try {
                Uri u = cr.insert(gambar ? MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                        : MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
                if (u == null) return "";
                if (tulis(u, isi)) return gambar ? "galeri" : "unduhan";
                cr.delete(u, null, null);
            } catch (RuntimeException ignored) {
            }
            return "";
        }

        @JavascriptInterface
        public boolean bagikan(String nama, String b64) {
            File d = new File(getCacheDir(), "bagikan");
            File f = new File(d, new File(nama).getName());
            d.mkdirs();
            try (FileOutputStream o = new FileOutputStream(f)) {
                o.write(Base64.decode(b64, Base64.DEFAULT));
            } catch (IOException e) {
                return false;
            }
            Uri u = FileProvider.getUriForFile(MainActivity.this, getPackageName() + ".berkas", f);
            Intent i = new Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, u)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            i.setClipData(ClipData.newRawUri(nama, u));
            runOnUiThread(() -> startActivity(Intent.createChooser(i, "Bagikan gambar")));
            return true;
        }

        @JavascriptInterface
        public void whatsapp(String teks) {
            Intent wa = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, teks);
            runOnUiThread(() -> {
                for (String paket : new String[]{"com.whatsapp", "com.whatsapp.w4b"}) {
                    try {
                        startActivity(new Intent(wa).setPackage(paket));
                        return;
                    } catch (ActivityNotFoundException ignored) {
                    }
                }
                startActivity(Intent.createChooser(wa, "Kirim teks"));
            });
        }
    }
}
