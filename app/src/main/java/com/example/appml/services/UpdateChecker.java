package com.example.appml.services;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.widget.Toast;
import androidx.core.content.FileProvider;
import com.example.appml.core.AppRules;
import com.google.gson.JsonObject;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Locale;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public final class UpdateChecker {
    private final Activity activity;
    private File verified;
    private boolean awaitingPermission;
    public UpdateChecker(Activity activity) { this.activity = activity; }
    public void checkForUpdate() {
        RetrofitInstance.api(activity).getUpdate().enqueue(new Callback<JsonObject>() {
            public void onResponse(Call<JsonObject> call, Response<JsonObject> r) {
                if (activity.isFinishing() || !r.isSuccessful() || r.body() == null) return;
                try {
                    JsonObject data = r.body();
                    int code = data.get("versionCode").getAsInt();
                    String url = data.get("apkUrl").getAsString(), hash = data.get("sha256").getAsString();
                    if (code <= currentCode() || !AppRules.safeWebUrl(url, false) || !hash.matches("(?i)[0-9a-f]{64}")) return;
                    new AlertDialog.Builder(activity).setTitle("Atualização disponível")
                            .setMessage("Versão " + data.get("versionName").getAsString())
                            .setNegativeButton("Mais tarde", null)
                            .setPositiveButton("Baixar", (d,w) -> new Thread(() -> download(url, hash, code)).start()).show();
                } catch (RuntimeException ignored) {}
            }
            public void onFailure(Call<JsonObject> call, Throwable e) {}
        });
    }
    @SuppressWarnings("deprecation")
    private int currentCode() {
        try { return activity.getPackageManager().getPackageInfo(activity.getPackageName(), 0).versionCode; }
        catch (PackageManager.NameNotFoundException e) { return Integer.MAX_VALUE; }
    }
    private void download(String url, String expectedHash, int code) {
        File file = null;
        try {
            File dir = new File(activity.getCacheDir(), "updates");
            if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException();
            file = File.createTempFile("appml-", ".apk", dir);
            HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setInstanceFollowRedirects(false);
            conn.setConnectTimeout(15000); conn.setReadTimeout(30000);
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try {
                if (conn.getResponseCode() != 200) throw new IOException();
                try (InputStream in = conn.getInputStream(); OutputStream out = new FileOutputStream(file)) {
                    byte[] buf = new byte[16384]; int n; long total = 0;
                    while ((n = in.read(buf)) != -1) {
                        if ((total += n) > 200L * 1024 * 1024) throw new IOException();
                        digest.update(buf, 0, n); out.write(buf, 0, n);
                    }
                }
            } finally { conn.disconnect(); }
            StringBuilder hex = new StringBuilder();
            for (byte b : digest.digest()) hex.append(String.format(Locale.ROOT, "%02x", b & 255));
            if (!expectedHash.equalsIgnoreCase(hex.toString()) || !sameSignerAndVersion(file, code)) throw new SecurityException();
            File result = file;
            activity.runOnUiThread(() -> { verified = result; installVerified(); });
        } catch (Exception e) {
            if (file != null) file.delete();
            activity.runOnUiThread(() -> Toast.makeText(activity, "Atualização inválida ou download indisponível.", Toast.LENGTH_LONG).show());
        }
    }
    @SuppressWarnings("deprecation")
    private boolean sameSignerAndVersion(File apk, int expected) throws Exception {
        PackageManager pm = activity.getPackageManager();
        int flags = Build.VERSION.SDK_INT >= 28 ? PackageManager.GET_SIGNING_CERTIFICATES : PackageManager.GET_SIGNATURES;
        PackageInfo installed = pm.getPackageInfo(activity.getPackageName(), flags);
        PackageInfo archive = pm.getPackageArchiveInfo(apk.getAbsolutePath(), flags);
        if (archive == null || !activity.getPackageName().equals(archive.packageName) ||
                archive.versionCode != expected || archive.versionCode <= installed.versionCode) return false;
        if (Build.VERSION.SDK_INT >= 28) {
            if (installed.signingInfo == null || archive.signingInfo == null) return false;
            return sameSignatures(installed.signingInfo.getApkContentsSigners(), archive.signingInfo.getApkContentsSigners());
        }
        return sameSignatures(installed.signatures, archive.signatures);
    }
    private boolean sameSignatures(android.content.pm.Signature[] a, android.content.pm.Signature[] b) {
        if (a == null || b == null || a.length != b.length || a.length == 0) return false;
        return new java.util.HashSet<>(Arrays.asList(a)).equals(new java.util.HashSet<>(Arrays.asList(b)));
    }
    public void onResume() {
        if (awaitingPermission) {
            awaitingPermission = false;
            if (Build.VERSION.SDK_INT < 26 || activity.getPackageManager().canRequestPackageInstalls()) installVerified();
            else { if (verified != null) verified.delete(); verified = null; }
        }
    }
    public void installVerified() {
        if (verified == null || !verified.isFile() || activity.isFinishing()) return;
        if (Build.VERSION.SDK_INT >= 26 && !activity.getPackageManager().canRequestPackageInstalls()) {
            new AlertDialog.Builder(activity).setMessage("Autorize a instalação de aplicativos desta origem para continuar.")
                    .setNegativeButton("Cancelar", (d,w) -> { verified.delete(); verified = null; })
                    .setPositiveButton("Configurações", (d,w) -> { awaitingPermission = true; activity.startActivity(new Intent(
                            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + activity.getPackageName()))); }).show();
            return;
        }
        try {
            Uri uri = FileProvider.getUriForFile(activity, activity.getPackageName() + ".provider", verified);
            activity.startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
            verified = null;
        } catch (RuntimeException e) { Toast.makeText(activity, "Instalador indisponível.", Toast.LENGTH_SHORT).show(); }
    }
}
