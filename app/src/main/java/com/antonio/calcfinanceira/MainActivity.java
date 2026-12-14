package com.antonio.calcfinanceira;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.hardware.biometrics.BiometricManager;
import android.hardware.biometrics.BiometricPrompt;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.util.Base64;
import android.view.View;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executor;

public class MainActivity extends Activity {
    private WebView webView;
    private static final int REQ_PHOTO = 1001;
    private static final int REQ_SAVE = 1002;
    private static final int REQ_OPEN = 1003;
    private String pendingSaveContent;
    private CancellationSignal bioCancel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(Color.parseColor("#0A1216"));
        getWindow().setNavigationBarColor(Color.parseColor("#0A1216"));
        webView = new WebView(this);
        webView.setBackgroundColor(Color.parseColor("#0A1216"));
        setContentView(webView);
        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(true);
        s.setBuiltInZoomControls(false);
        s.setSupportZoom(false);
        s.setTextZoom(100);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);
        webView.setOverScrollMode(View.OVER_SCROLL_NEVER);
        webView.setWebViewClient(new WebViewClient());
        webView.setWebChromeClient(new WebChromeClient());
        webView.addJavascriptInterface(new Bridge(), "Android");
        ReminderReceiver.ensureScheduled(this);
        if (savedInstanceState != null) {
            webView.restoreState(savedInstanceState);
        } else {
            webView.loadUrl("file:///android_asset/calc-financeira.html");
        }
    }

    private void js(String code) {
        runOnUiThread(() -> {
            if (webView != null) webView.evaluateJavascript(code, null);
        });
    }

    private static String escJs(String s) {
        return s.replace("\\", "\\\\").replace("'", "\\'").replace("\n", " ");
    }

    public class Bridge {
        @JavascriptInterface
        public String appVersion() {
            return "1.2";
        }

        @JavascriptInterface
        public void pickPhoto() {
            runOnUiThread(() -> {
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("image/*");
                try {
                    startActivityForResult(i, REQ_PHOTO);
                } catch (Exception e) {
                    js("window.__onPhoto&&__onPhoto(null)");
                }
            });
        }

        @JavascriptInterface
        public void saveFile(String name, String mime, String content) {
            pendingSaveContent = content;
            runOnUiThread(() -> {
                Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType(mime);
                i.putExtra(Intent.EXTRA_TITLE, name);
                try {
                    startActivityForResult(i, REQ_SAVE);
                } catch (Exception e) {
                    js("window.__onFileSaved&&__onFileSaved(false)");
                }
            });
        }

        @JavascriptInterface
        public void openFile() {
            runOnUiThread(() -> {
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("*/*");
                try {
                    startActivityForResult(i, REQ_OPEN);
                } catch (Exception e) {
                    js("window.__onFileText&&__onFileText(null)");
                }
            });
        }

        @JavascriptInterface
        public void shareText(String text) {
            runOnUiThread(() -> {
                Intent i = new Intent(Intent.ACTION_SEND);
                i.setType("text/plain");
                i.putExtra(Intent.EXTRA_TEXT, text);
                try {
                    startActivity(Intent.createChooser(i, "Compartilhar CALC FINANCEIRA"));
                } catch (Exception ignored) {
                }
            });
        }

        @JavascriptInterface
        public boolean biometricAvailable() {
            if (Build.VERSION.SDK_INT >= 29) {
                BiometricManager bm = getSystemService(BiometricManager.class);
                return bm != null
                        && bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK)
                                == BiometricManager.BIOMETRIC_SUCCESS;
            }
            if (Build.VERSION.SDK_INT >= 28) {
                return getPackageManager().hasSystemFeature("android.hardware.fingerprint");
            }
            return false;
        }

        @JavascriptInterface
        public void biometricAuth() {
            if (Build.VERSION.SDK_INT < 28) {
                js("window.__onBiometric&&__onBiometric(false,'Biometria não disponível neste aparelho')");
                return;
            }
            runOnUiThread(() -> {
                Executor exec = getMainExecutor();
                BiometricPrompt prompt = new BiometricPrompt.Builder(MainActivity.this)
                        .setTitle("CALC FINANCEIRA")
                        .setSubtitle("Use sua impressão digital para entrar")
                        .setNegativeButton("Usar PIN", exec, (d, w) ->
                                js("window.__onBiometric&&__onBiometric(false,'')"))
                        .build();
                bioCancel = new CancellationSignal();
                prompt.authenticate(bioCancel, exec, new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) {
                        js("window.__onBiometric&&__onBiometric(true,'')");
                    }

                    @Override
                    public void onAuthenticationError(int errorCode, CharSequence errString) {
                        js("window.__onBiometric&&__onBiometric(false,'"
                                + escJs(String.valueOf(errString)) + "')");
                    }

                    @Override
                    public void onAuthenticationFailed() {
                        js("window.__onBiometric&&__onBiometric(false,'Impressão digital não reconhecida')");
                    }
                });
            });
        }

        @JavascriptInterface
        public void keepScreenOn(boolean on) {
            runOnUiThread(() -> {
                if (on) {
                    getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                } else {
                    getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                }
            });
        }

        @JavascriptInterface
        public void setBars(boolean light) {
            runOnUiThread(() -> {
                int c = Color.parseColor(light ? "#F2F7F8" : "#0A1216");
                getWindow().setStatusBarColor(c);
                getWindow().setNavigationBarColor(c);
                View decor = getWindow().getDecorView();
                int flags = decor.getSystemUiVisibility();
                if (light) {
                    flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                } else {
                    flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                }
                decor.setSystemUiVisibility(flags);
                if (webView != null) webView.setBackgroundColor(c);
            });
        }

        @JavascriptInterface
        public void setReminder(boolean on, int hour, int minute) {
            runOnUiThread(() -> {
                if (on && Build.VERSION.SDK_INT >= 33
                        && checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 2001);
                }
                ReminderReceiver.setReminder(MainActivity.this, on, hour, minute);
            });
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent intent) {
        super.onActivityResult(requestCode, resultCode, intent);
        Uri uri = (resultCode == RESULT_OK && intent != null) ? intent.getData() : null;
        if (requestCode == REQ_PHOTO) {
            if (uri == null) {
                js("window.__onPhoto&&__onPhoto(null)");
                return;
            }
            new Thread(() -> {
                try (InputStream in = getContentResolver().openInputStream(uri)) {
                    Bitmap bmp = BitmapFactory.decodeStream(in);
                    if (bmp == null) throw new Exception("decode");
                    int max = 384;
                    int w = bmp.getWidth(), h = bmp.getHeight();
                    float scale = Math.min(1f, (float) max / Math.max(w, h));
                    if (scale < 1f) {
                        bmp = Bitmap.createScaledBitmap(bmp,
                                Math.round(w * scale), Math.round(h * scale), true);
                    }
                    ByteArrayOutputStream bos = new ByteArrayOutputStream();
                    bmp.compress(Bitmap.CompressFormat.JPEG, 82, bos);
                    String b64 = Base64.encodeToString(bos.toByteArray(), Base64.NO_WRAP);
                    js("window.__onPhoto&&__onPhoto('data:image/jpeg;base64," + b64 + "')");
                } catch (Exception e) {
                    js("window.__onPhoto&&__onPhoto(null)");
                }
            }).start();
        } else if (requestCode == REQ_SAVE) {
            if (uri == null || pendingSaveContent == null) {
                js("window.__onFileSaved&&__onFileSaved(false)");
                pendingSaveContent = null;
                return;
            }
            final String content = pendingSaveContent;
            pendingSaveContent = null;
            new Thread(() -> {
                boolean ok = false;
                try (OutputStream out = getContentResolver().openOutputStream(uri, "wt")) {
                    if (out != null) {
                        out.write(content.getBytes(StandardCharsets.UTF_8));
                        out.flush();
                        ok = true;
                    }
                } catch (Exception ignored) {
                }
                js("window.__onFileSaved&&__onFileSaved(" + ok + ")");
            }).start();
        } else if (requestCode == REQ_OPEN) {
            if (uri == null) {
                js("window.__onFileText&&__onFileText(null)");
                return;
            }
            new Thread(() -> {
                try (InputStream in = getContentResolver().openInputStream(uri)) {
                    ByteArrayOutputStream bos = new ByteArrayOutputStream();
                    byte[] buf = new byte[8192];
                    int n;
                    while (in != null && (n = in.read(buf)) > 0) bos.write(buf, 0, n);
                    String b64 = Base64.encodeToString(bos.toByteArray(), Base64.NO_WRAP);
                    js("window.__onFileText&&__onFileText('" + b64 + "')");
                } catch (Exception e) {
                    js("window.__onFileText&&__onFileText(null)");
                }
            }).start();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (webView != null) webView.saveState(outState);
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        if (bioCancel != null) bioCancel.cancel();
        if (webView != null) webView.destroy();
        super.onDestroy();
    }
}
