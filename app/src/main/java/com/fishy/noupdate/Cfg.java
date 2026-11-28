package com.fishy.noupdate;

public final class Cfg {

    /**
     * null / "" = 不限定包名，LSPosed 作用域里勾了哪个就作用于哪个。
     * 想写死就填 "com.xxx.yyy"。
     */
    public static final String TARGET_PKG = null;

    /** 伪造的"服务端最新版本" */
    public static final String LATEST_VERSION = "99.99.99";
    public static final int LATEST_CODE = 99999999;

    /** 单个响应体最大改写长度，超过直接放行（防止读爆资源包） */
    public static final int MAX_BODY = 256 * 1024;

    /** true = 更新请求直接抛异常，走断网分支（比伪造 JSON 更硬） */
    public static boolean FORCE_OFFLINE = false;

    /** 是否改写 JSON 里的版本号 */
    public static boolean PATCH_VERSION = true;

    public static boolean verbose = true;
}
