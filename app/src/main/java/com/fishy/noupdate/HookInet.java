package com.fishy.noupdate;

import java.net.InetAddress;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;

/**
 * 兜底：native / 自研 HTTP 栈不走 Java 层时，靠 DNS 层拦。
 * 只在 FORCE_OFFLINE 打开时生效，否则会误伤所有网络。
 */
final class HookInet {

    static void install(ClassLoader cl) {
        if (!Cfg.FORCE_OFFLINE) return;
        try {
            XposedBridge.hookAllMethods(InetAddress.class, "getAllByName", new XC_MethodHook() {
                @Override protected void beforeHookedMethod(MethodHookParam p) {
                    String host = (String) p.args[0];
                    if (host == null) return;
                    if (Hit.url(host)) {
                        Log.i("DNS blocked " + host);
                        p.setThrowable(new java.net.UnknownHostException(host));
                    }
                }
            });
            Log.i("InetAddress hooked (offline mode)");
        } catch (Throwable t) { Log.e("hook InetAddress", t); }
    }
}
