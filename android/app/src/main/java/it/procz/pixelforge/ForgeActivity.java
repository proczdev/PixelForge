package it.procz.pixelforge;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.SoundPool;
import android.os.Bundle;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import java.io.OutputStream;
import org.json.JSONObject;

public final class ForgeActivity extends Activity {
    private static final String APP = "file:///android_asset/index.html";
    private static final int EXPORT = 10;
    private static final byte[] PNG_HEADER = {(byte)137,80,78,71,13,10,26,10};
    private WebView web;
    private byte[] pending;
    private SoundPool sounds;
    private int clickSound, pickSound, pixelSound;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        sounds = new SoundPool.Builder().setMaxStreams(4).setAudioAttributes(
                new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
        clickSound = sounds.load(this, R.raw.click, 1);
        pickSound = sounds.load(this, R.raw.pick, 1);
        pixelSound = sounds.load(this, R.raw.pixel, 1);
        getWindow().setStatusBarColor(Color.rgb(20,26,24));
        getWindow().setNavigationBarColor(Color.rgb(20,26,24));
        web = new WebView(this);
        web.setBackgroundColor(Color.rgb(20,26,24));
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setAllowFileAccess(false);
        web.getSettings().setAllowContentAccess(false);
        web.getSettings().setBlockNetworkLoads(true);
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return !APP.equals(request.getUrl().toString());
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, String url) { return !APP.equals(url); }
        });
        web.addJavascriptInterface(new ExportBridge(), "PixelForgeAndroid");
        setContentView(web);
        web.loadUrl(APP);
    }

    private final class ExportBridge {
        @JavascriptInterface public void playSound(final String kind, final double level) {
            if (!(level > 0 && level <= 1)) return;
            final int sound = "pixel".equals(kind) ? pixelSound :
                    "pick".equals(kind) ? pickSound : "click".equals(kind) ? clickSound : 0;
            if (sound == 0) return;
            runOnUiThread(() -> { if (sounds != null)
                sounds.play(sound, (float)level, (float)level, 1, 0, 1f); });
        }
        @JavascriptInterface public void savePng(String encoded, final int size) {
            if (encoded == null || encoded.length() > 2000000 || size < 16 || size > 512) return;
            final byte[] png;
            try { png = Base64.decode(encoded, Base64.NO_WRAP); }
            catch (IllegalArgumentException ex) { return; }
            if (png.length < 33) return;
            for (int i=0;i<PNG_HEADER.length;i++) if (png[i]!=PNG_HEADER[i]) return;
            runOnUiThread(() -> pickDestination(png, size));
        }
    }

    private void pickDestination(byte[] png, int size) {
        if (pending != null || isFinishing()) return;
        pending = png;
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/png");
        intent.putExtra(Intent.EXTRA_TITLE, "pixel-forge-" + size + "px.png");
        try { startActivityForResult(intent, EXPORT); }
        catch (RuntimeException ex) { pending = null; report("No file picker is available."); }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent result) {
        super.onActivityResult(requestCode, resultCode, result);
        if (requestCode != EXPORT) return;
        byte[] png = pending;
        pending = null;
        Uri uri = result == null ? null : result.getData();
        if (resultCode != RESULT_OK || uri == null) { report("Save canceled."); return; }
        if (png == null) { report("Please export the PNG again."); return; }
        try (OutputStream out = getContentResolver().openOutputStream(uri, "w")) {
            if (out == null) throw new IllegalStateException();
            out.write(png);
            report("PNG saved.");
        } catch (Exception ex) { report("Could not save the PNG."); }
    }

    @Override protected void onDestroy() {
        if (sounds != null) { sounds.release(); sounds = null; }
        super.onDestroy();
    }

    private void report(String message) {
        web.evaluateJavascript("window.pixelForgeExportStatus(" + JSONObject.quote(message) + ")", null);
    }
}
