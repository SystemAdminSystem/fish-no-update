package com.fishy.noupdate;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/** xposed_init 指向这里，转发给 MainHook，避免类名混淆问题 */
public class Entry implements IXposedHookLoadPackage {
    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lp) {
        new MainHook().handleLoadPackage(lp);
    }
}
