package com.fishy.noupdate;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;

/** okhttp 3.x / 4.x 统一在 getResponseWithInterceptorChain 出口改写 */
final class HookOkHttp {

    static void install(ClassLoader cl) {
        // 4.x 与 3.14+ 用 internal.connection.RealCall；3.0~3.13 用 okhttp3.RealCall
        String[] calls = {
                "okhttp3.internal.connection.RealCall",
                "okhttp3.RealCall",
        };
        for (final String cn : calls) {
            try {
                Class<?> c = XposedHelpers.findClassIfExists(cn, cl);
                if (c == null) { Log.i("skip " + cn); continue; }
                XposedBridge.hookAllMethods(c, "getResponseWithInterceptorChain", new XC_MethodHook() {
                    @Override protected void afterHookedMethod(MethodHookParam p) {
                        try {
                            Object resp = p.getResult();
                            if (resp == null) return;
                            Object out = patch(resp);
                            if (out != null) p.setResult(out);
                        } catch (Throwable t) { Log.e("okhttp after", t); }
                    }
                });
                Log.i("hooked " + cn);
            } catch (Throwable t) { Log.e("hook " + cn, t); }
        }
    }

    private static Object patch(Object resp) {
        String url = "";
        String text = null;
        try {
            Object req = XposedHelpers.callMethod(resp, "request");
            url = String.valueOf(XposedHelpers.callMethod(XposedHelpers.callMethod(req, "url"), "toString"));
            Object body = XposedHelpers.callMethod(resp, "peekBody", (long) Cfg.MAX_BODY);
            if (body != null) text = (String) XposedHelpers.callMethod(body, "string");
        } catch (Throwable t) { Log.e("read resp", t); }

        boolean hit = Hit.any(url, text);
        if (Cfg.verbose) Log.i("OKHTTP " + url + (hit ? "   <<< HIT" : ""));
        if (!hit) return null;

        if (Cfg.verbose && text != null) Log.i("BODY " + cut(text));

        String fixed = text == null ? null : Patcher.fix(text);
        if (fixed == null && text != null) fixed = Patcher.fixRaw(text);
        if (fixed == null) {
            if (Cfg.FORCE_OFFLINE) {
                Log.i("FORCE_OFFLINE -> throw");
                throw new RuntimeException("fish-offline");
            }
            Log.i("hit but nothing patched");
            return null;
        }

        try {
            Object nb = newResponseBody(resp, fixed);
            if (nb == null) { Log.i("create body failed"); return null; }
            Object b1 = XposedHelpers.callMethod(resp, "newBuilder");
            XposedHelpers.callMethod(b1, "body", nb);
            Object out = XposedHelpers.callMethod(b1, "build");
            if (out != null) Log.i("REPLACED " + url);
            return out;
        } catch (Throwable t) { Log.e("rebuild resp", t); return null; }
    }

    private static Object newResponseBody(Object resp, String content) {
        ClassLoader cl = resp.getClass().getClassLoader();
        Object mt = null;
        try {
            Class<?> mtc = XposedHelpers.findClassIfExists("okhttp3.MediaType", cl);
            if (mtc != null) {
                try { mt = XposedHelpers.callStaticMethod(mtc, "parse", "application/json; charset=utf-8"); }
                catch (Throwable ignore) {
                    try { mt = XposedHelpers.callStaticMethod(mtc, "get", "application/json; charset=utf-8"); }
                    catch (Throwable ignore2) { }
                }
            }
        } catch (Throwable ignore) { }

        Class<?> rb = XposedHelpers.findClassIfExists("okhttp3.ResponseBody", cl);
        if (rb == null) return null;

        if (mt != null) {
            try { Object o = XposedHelpers.callStaticMethod(rb, "create", mt, content); if (o != null) return o; }
            catch (Throwable ignore) { }
        }
        try { Object o = XposedHelpers.callStaticMethod(rb, "create", content, mt); if (o != null) return o; }
        catch (Throwable ignore) { }
        try {
            Class<?> comp = XposedHelpers.findClassIfExists("okhttp3.ResponseBody$Companion", cl);
            if (comp != null) {
                Object inst = XposedHelpers.getStaticObjectField(comp, "INSTANCE");
                Object o = XposedHelpers.callMethod(inst, "create", content, mt);
                if (o != null) return o;
            }
        } catch (Throwable ignore) { }
        return null;
    }

    static String cut(String s) {
        if (s == null) return "null";
        return s.length() > 500 ? s.substring(0, 500) + "...(" + s.length() + ")" : s;
    }
}
