package com.fishy.noupdate;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * 把版本 JSON 改成"已是最新"。
 * 策略：递归遍历整棵 JSON 树，凡是 key 命中规则就改值；顺手重排常见结构。
 */
public final class Patcher {

    /** 布尔型：这些 key 一律 false */
    private static final String[] BOOL_FALSE = {
            "hasUpdate", "has_update", "forceUpdate", "force_update",
            "needUpdate", "need_update", "mustUpdate", "must_update",
            "isUpdate", "is_update", "upgradable", "hasNewVersion", "has_new_version",
    };

    /** 整型：这些 key 一律 0（hasUpdate=0 的写法） */
    private static final String[] INT_ZERO = {
            "update", "needupdate", "forceupdate", "hasupdate",
            "updateflag", "update_flag", "updatestatus", "update_status",
    };

    /** 整型：这些 key 一律 1（isLatest=1 的写法） */
    private static final String[] INT_ONE = {
            "islatest", "is_latest", "isnewest", "is_newest",
    };

    /** 版本号类：一律写成 Cfg.LATEST_VERSION */
    private static final String[] VER_STR = {
            "latestversion", "latest_version", "newversion", "new_version",
            "serverversion", "server_version", "appversion", "app_version",
            "resversion", "res_version", "resourceversion", "resource_version",
            "versionname", "version_name", "latestver", "resver", "appver",
            "hotfixversion", "patchversion", "clientversion", "forceversion",
    };

    /** 版本号整型 */
    private static final String[] VER_INT = {
            "versioncode", "version_code", "latestcode", "latest_code",
            "rescode", "res_code", "buildcode", "build_code",
    };

    /** 需要清空的下载地址类（防止游戏看到 url 就去下包） */
    private static final String[] URL_CLEAR = {
            "updateurl", "update_url", "downloadurl", "download_url",
            "patchurl", "patch_url", "hotfixurl", "hotfix_url",
            "apkurl", "apk_url", "upgradeurl", "upgrade_url",
            "packageurl", "package_url", "cdnurl", "cdn_url",
    };

    /**
     * @return 改写后的 JSON 文本；解析失败返回 null（调用方自行决定是否走字符串替换）
     */
    public static String fix(String json) {
        if (json == null) return null;
        String t = json.trim();
        if (t.isEmpty()) return null;
        Object root;
        try {
            if (t.startsWith("{")) root = new JSONObject(t);
            else if (t.startsWith("[")) root = new JSONArray(t);
            else return null;
        } catch (Throwable e) {
            return null;
        }
        try {
            walk(root);
        } catch (Throwable e) {
            return null;
        }
        String out = root.toString();
        Log.i("patched body: " + cut(out));
        return out;
    }

    /** 解析失败时的兜底：直接字符串替换 */
    public static String fixRaw(String raw) {
        if (raw == null) return null;
        String s = raw;
        String[] verKeys = {
                "latestVersion", "newVersion", "serverVersion", "appVersion",
                "resVersion", "resourceVersion", "versionName", "latestVer",
        };
        for (String k : verKeys) {
            s = s.replaceAll("(\"" + k + "\"\\s*:\\s*)\"[^\"]*\"", "$1\"" + Cfg.LATEST_VERSION + "\"");
        }
        s = s.replaceAll("(\"(?:hasUpdate|has_update|forceUpdate|force_update|needUpdate|need_update|mustUpdate|must_update)\"\\s*:\\s*)(true|1)", "$1false");
        s = s.replaceAll("(\"(?:versionCode|version_code|latestCode|latest_code)\"\\s*:\\s*)\\d+", "$1" + Cfg.LATEST_CODE);
        return s.equals(raw) ? null : s;
    }

    private static void walk(Object node) throws Throwable {
        if (node instanceof JSONObject) {
            JSONObject o = (JSONObject) node;
            List<String> keys = new ArrayList<>();
            Iterator<String> it = o.keys();
            while (it.hasNext()) keys.add(it.next());

            for (String k : keys) {
                String lk = k.toLowerCase();
                Object v = o.opt(k);

                if (in(BOOL_FALSE, lk) && (v instanceof Boolean || v instanceof Number)) {
                    o.put(k, false);
                    continue;
                }
                if (in(INT_ZERO, lk) && v instanceof Number) {
                    o.put(k, 0);
                    continue;
                }
                if (in(INT_ONE, lk) && v instanceof Number) {
                    o.put(k, 1);
                    continue;
                }
                if (Cfg.PATCH_VERSION && in(VER_STR, lk) && v instanceof String) {
                    o.put(k, Cfg.LATEST_VERSION);
                    continue;
                }
                if (Cfg.PATCH_VERSION && in(VER_INT, lk) && v instanceof Number) {
                    o.put(k, Cfg.LATEST_CODE);
                    continue;
                }
                if (in(URL_CLEAR, lk) && v instanceof String) {
                    o.put(k, "");
                    continue;
                }
                walk(v);
            }

            // 顶层（或任意一层）如果出现 code/msg 结构，保持，但确保 code 不是错误码
            if (o.has("code") && o.opt("code") instanceof Number) {
                int c = o.optInt("code", 0);
                if (c != 0 && c != 200) o.put("code", 0);
            }
        } else if (node instanceof JSONArray) {
            JSONArray a = (JSONArray) node;
            for (int i = 0; i < a.length(); i++) walk(a.opt(i));
        }
    }

    private static boolean in(String[] arr, String lk) {
        for (String s : arr) if (s.equals(lk)) return true;
        return false;
    }

    private static String cut(String s) {
        return s.length() > 400 ? s.substring(0, 400) + "..." : s;
    }
}
