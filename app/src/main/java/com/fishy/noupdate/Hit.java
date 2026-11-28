package com.fishy.noupdate;

/**
 * 判定"这个请求/这段文本是不是更新检测"。
 * 不依赖任何外部配置，纯关键字。
 */
public final class Hit {

    /** URL 里出现这些词 -> 认为是版本/更新/资源清单请求 */
    private static final String[] URL_KW = {
            "version", "update", "upgrade", "hotfix", "hot_fix",
            "patch", "manifest", "checkver", "check_ver",
            "appver", "app_ver", "resver", "res_ver", "resversion",
            "latest", "updater", "client/version", "api/version",
            "announce", "notice/list", "app/config", "startup",
    };

    /** 判断 URL */
    public static boolean url(String u) {
        if (u == null || u.isEmpty()) return false;
        String s = u.toLowerCase();
        for (String k : URL_KW) if (s.contains(k)) return true;
        return false;
    }

    /** JSON 里出现这些 key -> 认为响应体是版本信息 */
    private static final String[] BODY_KW = {
            "hasUpdate", "forceUpdate", "needUpdate", "mustUpdate",
            "latestVersion", "newVersion", "serverVersion", "appVersion",
            "resVersion", "resourceVersion", "versionCode", "upgradeUrl",
            "updateUrl", "patchUrl", "hotfixUrl", "isLatest", "latestVer",
    };

    /** 判断响应体是否是版本 JSON */
    public static boolean body(String t) {
        if (t == null) return false;
        int len = t.length();
        if (len == 0 || len > Cfg.MAX_BODY) return false;
        char c = t.charAt(0);
        if (c != '{' && c != '[') return false;
        for (String k : BODY_KW) if (t.contains(k)) return true;
        return false;
    }

    /** 命中并且需要改写 */
    public static boolean any(String url, String body) {
        return url(url) || body(body);
    }
}
