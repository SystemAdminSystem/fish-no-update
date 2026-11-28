package com.fishy.noupdate;

import android.content.Context;

import java.io.File;
import java.io.FileWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class Log {

    public static final String TAG = "FishNoUpdate";

    private static File FILE;
    private static final SimpleDateFormat FMT =
            new SimpleDateFormat("HH:mm:ss.SSS", Locale.US);

    public static synchronized void init(Context ctx) {
        if (ctx == null || FILE != null) return;
        try {
            File dir = ctx.getExternalFilesDir(null);
            if (dir == null) dir = ctx.getFilesDir();
            FILE = new File(dir, "fish.log");
            try (FileWriter w = new FileWriter(FILE, false)) {
                w.write("=== FishNoUpdate start " + new Date() + " ===\n");
            }
        } catch (Throwable ignore) {
        }
    }

    public static void i(String msg) {
        de.robv.android.xposed.XposedBridge.log(TAG + ": " + msg);
        write("I", msg);
    }

    public static void e(String msg) {
        de.robv.android.xposed.XposedBridge.log(TAG + " E: " + msg);
        write("E", msg);
    }

    public static void e(String msg, Throwable t) {
        e(msg + " -> " + t);
    }

    private static void write(String level, String msg) {
        if (FILE == null) return;
        try (FileWriter w = new FileWriter(FILE, true)) {
            w.write(FMT.format(new Date()) + " " + level + " " + msg + "\n");
        } catch (Throwable ignore) {
        }
    }
}
