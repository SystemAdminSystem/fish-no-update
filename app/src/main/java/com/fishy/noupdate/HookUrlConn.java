package com.fishy.noupdate;

import java.io.ByteArrayInputStream;
import java.net.HttpURLConnection;
import java.net.URL;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;

/** HttpURLConnection / HttpsURLConnection（含 Android 内置 okhttp 实现） */
final class HookUrlConn {

    private static final String[] IMPLS = {
            "com.android.okhttp.internal.huc.HttpURLConnectionImpl",
            "com.android.okhttp.internal.huc.HttpsURLConnectionImpl",
    };

    static void install(ClassLoader cl) {
        for (final String cn : IMPLS) {
            Class<?> c = XposedHelpers.findClassIfExists(cn, cl);
            if (c == null) { Log.i("skip " + cn); continue; }

            try {
                XposedBridge.hookAllMethods(c, "getInputStream", new XC_MethodHook() {
                    @Override protected void afterHookedMethod(MethodHookParam p) {
                        try { handle(p, false); } catch (Throwable t) { Log.e("huc getInputStream", t); }
                    }
                });
                XposedBridge.hookAllMethods(c, "getResponseCode", new XC_MethodHook() {
                    @Override protected void afterHookedMethod(MethodHookParam p) {
                        try { handle(p, true); } catch (Throwable t) { }
                    }
                });
                Log.i("hooked " + cn);
            } catch (Throwable t) { Log.e("hook " + cn, t); }
        }
    }

    private static void handle(XC_MethodHook.MethodHookParam p, boolean codeOnly) throws Throwable {
        Object conn = p.thisObject;
        String url = "";
        try {
            URL u = (URL) XposedHelpers.callMethod(conn, "getURL");
            url = u == null ? "" : u.toString();
        } catch (Throwable ignore) { }

        boolean hit = Hit.url(url);
        if (Cfg.verbose) Log.i("HUC " + url + (hit ? "   <<< HIT" : ""));
        if (!hit) return;

        if (Cfg.FORCE_OFFLINE) {
            Log.i("FORCE_OFFLINE HUC -> throw");
            throw new java.io.IOException("fish-offline");
        }

        if (codeOnly) { p.setResult(200); return; }

        // 读取原始响应体
        String text = null;
        try {
            Object r = p.getResult();
            if (r instanceof java.io.InputStream) {
                byte[] data = readAll((java.io.InputStream) r, Cfg.MAX_BODY);
                try { ((java.io.InputStream) r).close(); } catch (Throwable ignore) { }
                text = new String(data, "UTF-8");
            }
        } catch (Throwable t) { Log.e("read huc stream", t); }

        if (Cfg.verbose && text != null) Log.i("BODY " + HookOkHttp.cut(text));

        String fixed = text == null ? null : Patcher.fix(text);
        if (fixed == null && text != null) fixed = Patcher.fixRaw(text);
        if (fixed == null) return;

        Log.i("REPLACED HUC " + url);
        p.setResult(new ByteArrayInputStream(fixed.getBytes("UTF-8")));
    }

    private static byte[] readAll(java.io.InputStream is, int max) throws Throwable {
        java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n, total = 0;
        while ((n = is.read(buf)) > 0) {
            total += n;
            if (total > max) { bos.write(buf, 0, n); break; }
            bos.write(buf, 0, n);
        }
        return bos.toByteArray();
    }
}
