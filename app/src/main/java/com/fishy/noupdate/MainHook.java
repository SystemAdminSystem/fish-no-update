package com.fishy.noupdate;

import android.app.Application;
import android.content.Context;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class MainHook implements IXposedHookLoadPackage {

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lp) {
        if (lp.packageName.startsWith("com.fishy.noupdate")) return;
        if (Cfg.TARGET_PKG != null && !Cfg.TARGET_PKG.isEmpty()
                && !Cfg.TARGET_PKG.equals(lp.packageName)) return;

        Log.i("=== loaded into " + lp.packageName + " (pid " + android.os.Process.myPid() + ")");

        ClassLoader cl = lp.classLoader;

        // 抓 Context，早点建立日志文件
        try {
            XposedHelpers.findAndHookMethod(Application.class, "attach", Context.class,
                    new XC_MethodHook() {
                        @Override protected void afterHookedMethod(MethodHookParam p) {
                            Context ctx = (Context) p.args[0];
                            Log.init(ctx);
                            Log.i("app attached: " + ctx.getPackageName());
                        }
                    });
        } catch (Throwable t) { Log.e("attach hook", t); }

        HookOkHttp.install(cl);
        HookUrlConn.install(cl);
        HookInet.install(cl);

        Log.i("all hooks installed");
    }
}
