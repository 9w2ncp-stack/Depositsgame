package my.smartkutu.app;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ContentUris;
import android.database.Cursor;
import android.provider.ContactsContract;
import org.json.JSONObject;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.print.PrintAttributes;
import android.print.PrintManager;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;
import java.io.OutputStream;

public class MainActivity extends Activity {
    private static final int REQUEST_FILE_CHOOSER = 4101;
    private static final int REQUEST_SAVE_FILE = 4102;
    private static final int REQUEST_POST_NOTIFICATIONS = 4103;
    private static final int REQUEST_PICK_CONTACT = 4104;
    private static final String NOTIFICATION_CHANNEL = "smart_kutu_reminders";
    private WebView webView;
    private ValueCallback<Uri[]> filePathCallback;
    private String pendingBase64;
    private String pendingMime;
    private String pendingFilename;

    private final class AppBridge {
        @JavascriptInterface
        public void saveFile(String filename, String mimeType, String base64) {
            if (base64 == null || base64.length() > 40000000) {
                runOnUiThread(() -> Toast.makeText(MainActivity.this, "Fail terlalu besar atau tidak sah.", Toast.LENGTH_LONG).show());
                return;
            }
            runOnUiThread(() -> {
                pendingFilename = filename == null ? "smart-kutu-backup.json" : filename.replaceAll("[^A-Za-z0-9._-]", "_");
                pendingMime = mimeType == null ? "application/octet-stream" : mimeType;
                pendingBase64 = base64;
                Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType(pendingMime);
                intent.putExtra(Intent.EXTRA_TITLE, pendingFilename);
                try {
                    startActivityForResult(intent, REQUEST_SAVE_FILE);
                } catch (ActivityNotFoundException ex) {
                    pendingBase64 = null;
                    Toast.makeText(MainActivity.this, "Tiada aplikasi pengurus fail tersedia.", Toast.LENGTH_LONG).show();
                }
            });
        }

        @JavascriptInterface
        public void printPage() {
            runOnUiThread(() -> printCurrentPage());
        }

        @JavascriptInterface
        public void pickContact() {
            runOnUiThread(() -> {
                try {
                    Intent picker = new Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI);
                    startActivityForResult(picker, REQUEST_PICK_CONTACT);
                } catch (ActivityNotFoundException ex) {
                    Toast.makeText(MainActivity.this, "Pemilih kenalan tidak tersedia pada telefon ini.", Toast.LENGTH_LONG).show();
                }
            });
        }

        @JavascriptInterface
        public void requestNotifications() {
            runOnUiThread(() -> requestNotificationPermission());
        }

        @JavascriptInterface
        public void showNotification(String title, String body) {
            runOnUiThread(() -> postReminderNotification(title, body));
        }

        @JavascriptInterface
        public void closeApp() {
            runOnUiThread(() -> finish());
        }
    }

    private void printCurrentPage() {
        if (webView == null) {
            Toast.makeText(this, "Paparan untuk dicetak tidak tersedia.", Toast.LENGTH_LONG).show();
            return;
        }
        PrintManager printManager = (PrintManager) getSystemService(PRINT_SERVICE);
        if (printManager == null) {
            Toast.makeText(this, "Perkhidmatan cetakan Android tidak tersedia.", Toast.LENGTH_LONG).show();
            return;
        }
        try {
            String jobName = "SMART KUTU - Laporan";
            printManager.print(jobName, webView.createPrintDocumentAdapter(jobName),
                    new PrintAttributes.Builder()
                            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                            .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
                            .build());
        } catch (Exception ex) {
            Toast.makeText(this, "Tidak dapat membuka cetakan. Cuba eksport CSV atau PDF melalui Android.", Toast.LENGTH_LONG).show();
        }
    }

    private void ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    NOTIFICATION_CHANNEL, "Peringatan SMART KUTU", NotificationManager.IMPORTANCE_DEFAULT);
            channel.setDescription("Peringatan kutipan, tarikh akhir dan serahan SMART KUTU.");
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) manager.createNotificationChannel(channel);
        }
    }

    private void requestNotificationPermission() {
        ensureNotificationChannel();
        if (Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQUEST_POST_NOTIFICATIONS);
            return;
        }
        Toast.makeText(this, "Notifikasi SMART KUTU telah dibenarkan.", Toast.LENGTH_SHORT).show();
        postReminderNotification("SMART KUTU", "Notifikasi berjaya diaktifkan.");
    }

    private void postReminderNotification(String title, String body) {
        ensureNotificationChannel();
        if (Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Benarkan notifikasi SMART KUTU dalam tetapan Android dahulu.", Toast.LENGTH_LONG).show();
            return;
        }
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (manager == null) return;
        Intent openApp = new Intent(this, MainActivity.class);
        openApp.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pending = PendingIntent.getActivity(this, 0, openApp,
                PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));
        Notification.Builder builder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(this, NOTIFICATION_CHANNEL)
                : new Notification.Builder(this);
        builder.setSmallIcon(R.drawable.ic_stat_notification)
                .setContentTitle(title == null ? "SMART KUTU" : title)
                .setContentText(body == null ? "Ada perkara memerlukan perhatian." : body)
                .setStyle(new Notification.BigTextStyle().bigText(body == null ? "Ada perkara memerlukan perhatian." : body))
                .setContentIntent(pending)
                .setAutoCancel(true);
        manager.notify(4401, builder.build());
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_POST_NOTIFICATIONS) {
            boolean granted = grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED;
            Toast.makeText(this, granted ? "Kebenaran notifikasi diberikan." : "Kebenaran notifikasi tidak diberikan.", Toast.LENGTH_LONG).show();
            if (granted) postReminderNotification("SMART KUTU", "Notifikasi berjaya diaktifkan.");
        }
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ensureNotificationChannel();
        webView = new WebView(this);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(true);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        webView.addJavascriptInterface(new AppBridge(), "AndroidBridge");
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return openExternal(request.getUrl());
            }
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return openExternal(Uri.parse(url));
            }
            private boolean openExternal(Uri uri) {
                String scheme = uri.getScheme();
                if ("file".equalsIgnoreCase(scheme) || "about".equalsIgnoreCase(scheme)) return false;
                if ("https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme) ||
                    "tel".equalsIgnoreCase(scheme) || "mailto".equalsIgnoreCase(scheme)) {
                    try {
                        startActivity(new Intent(Intent.ACTION_VIEW, uri));
                    } catch (ActivityNotFoundException ex) {
                        Toast.makeText(MainActivity.this, "Tiada aplikasi sesuai untuk pautan ini.", Toast.LENGTH_SHORT).show();
                    }
                    return true;
                }
                return true;
            }
        });
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
                if (filePathCallback != null) filePathCallback.onReceiveValue(null);
                filePathCallback = callback;
                try {
                    startActivityForResult(params.createIntent(), REQUEST_FILE_CHOOSER);
                    return true;
                } catch (ActivityNotFoundException ex) {
                    filePathCallback = null;
                    Toast.makeText(MainActivity.this, "Pemilih fail tidak tersedia.", Toast.LENGTH_LONG).show();
                    return false;
                }
            }
        });
        setContentView(webView);
        if (savedInstanceState == null) webView.loadUrl("file:///android_asset/index.html");
        else webView.restoreState(savedInstanceState);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent intent) {
        super.onActivityResult(requestCode, resultCode, intent);
        if (requestCode == REQUEST_FILE_CHOOSER) {
            if (filePathCallback != null) {
                Uri[] result = resultCode == RESULT_OK && intent != null && intent.getData() != null
                        ? new Uri[]{intent.getData()} : null;
                filePathCallback.onReceiveValue(result);
                filePathCallback = null;
            }
            return;
        }
        if (requestCode == REQUEST_PICK_CONTACT) {
            if (resultCode == RESULT_OK && intent != null && intent.getData() != null) {
                String phone = null;
                String name = null;
                try (Cursor cursor = getContentResolver().query(
                        intent.getData(),
                        new String[]{ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                                ContactsContract.CommonDataKinds.Phone.NUMBER},
                        null, null, null)) {
                    if (cursor != null && cursor.moveToFirst()) {
                        name = cursor.getString(0);
                        phone = cursor.getString(1);
                    }
                } catch (Exception ex) {
                    Toast.makeText(this, "Maklumat kenalan tidak dapat dibaca.", Toast.LENGTH_LONG).show();
                }
                if (phone != null && !phone.trim().isEmpty() && webView != null) {
                    webView.evaluateJavascript("setSelectedContact(" + JSONObject.quote(name == null ? "" : name.trim())
                            + "," + JSONObject.quote(phone.trim()) + ")", null);
                } else if (phone == null || phone.trim().isEmpty()) {
                    Toast.makeText(this, "Kenalan ini tiada nombor telefon.", Toast.LENGTH_LONG).show();
                }
            }
            return;
        }
        if (requestCode == REQUEST_SAVE_FILE) {
            if (resultCode == RESULT_OK && intent != null && intent.getData() != null && pendingBase64 != null) {
                try (OutputStream out = getContentResolver().openOutputStream(intent.getData())) {
                    if (out == null) throw new java.io.IOException("Cannot open destination");
                    out.write(Base64.decode(pendingBase64, Base64.DEFAULT));
                    Toast.makeText(this, "Fail berjaya disimpan.", Toast.LENGTH_LONG).show();
                } catch (Exception ex) {
                    Toast.makeText(this, "Gagal menyimpan fail.", Toast.LENGTH_LONG).show();
                }
            }
            pendingBase64 = null;
            pendingMime = null;
            pendingFilename = null;
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (webView != null) webView.saveState(outState);
    }

    @Override
    public void onBackPressed() {
        if (webView != null) {
            webView.evaluateJavascript(
                    "(function(){if(typeof handleAppBack==='function'){handleAppBack();return true;}return false;})()",
                    value -> {
                        if ("false".equals(value) || value == null) finish();
                    });
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        if (filePathCallback != null) filePathCallback.onReceiveValue(null);
        if (webView != null) webView.destroy();
        super.onDestroy();
    }
}
