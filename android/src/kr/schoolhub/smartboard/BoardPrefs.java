package kr.schoolhub.smartboard;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;

public final class BoardPrefs {
    public static final String PREFS_NAME = "smart_board_prefs";
    public static final String KEY_BOARD_URL = "board_url";
    public static final String KEY_LAUNCH_ON_BOOT = "launch_on_boot";
    public static final String DEFAULT_BOARD_URL = "https://BDKim71.github.io/smartboard/?code=2-4";

    private BoardPrefs() {}

    public static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static String getBoardUrl(Context context) {
        String url = prefs(context).getString(KEY_BOARD_URL, DEFAULT_BOARD_URL);
        if (url == null || url.trim().isEmpty()) {
            return DEFAULT_BOARD_URL;
        }
        return url.trim();
    }

    public static void setBoardUrl(Context context, String url) {
        String clean = (url == null || url.trim().isEmpty()) ? DEFAULT_BOARD_URL : url.trim();
        prefs(context).edit().putString(KEY_BOARD_URL, clean).apply();
    }

    public static boolean isLaunchOnBoot(Context context) {
        return prefs(context).getBoolean(KEY_LAUNCH_ON_BOOT, true);
    }

    public static void setLaunchOnBoot(Context context, boolean enabled) {
        prefs(context).edit().putBoolean(KEY_LAUNCH_ON_BOOT, enabled).apply();
    }

    public static String resolveBoardJsonUrl(String boardUrl) {
        try {
            Uri uri = Uri.parse(boardUrl);
            String code = uri.getQueryParameter("code");
            if (code == null || code.trim().isEmpty()) {
                code = "2-4";
            }
            String safeCode = code.trim().replaceAll("[^0-9A-Za-z가-힣_-]", "-");
            if (safeCode.isEmpty()) safeCode = "default";

            String scheme = uri.getScheme() != null ? uri.getScheme() : "https";
            String authority = uri.getAuthority() != null ? uri.getAuthority() : "";
            String path = uri.getPath() != null ? uri.getPath() : "/";
            if (path.endsWith("/index.html")) {
                path = path.substring(0, path.length() - "index.html".length());
            } else if (!path.endsWith("/")) {
                int lastSlash = path.lastIndexOf('/');
                path = lastSlash >= 0 ? path.substring(0, lastSlash + 1) : "/";
            }
            return scheme + "://" + authority + path + "boards/" + Uri.encode(safeCode) + ".json?t=" + System.currentTimeMillis();
        } catch (Exception e) {
            return "https://BDKim71.github.io/smartboard/?code=2-4";
        }
    }
}
