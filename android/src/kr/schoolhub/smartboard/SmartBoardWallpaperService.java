package kr.schoolhub.smartboard;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.Handler;
import android.os.Looper;
import android.service.wallpaper.WallpaperService;
import android.view.SurfaceHolder;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SmartBoardWallpaperService extends WallpaperService {
    @Override
    public Engine onCreateEngine() {
        return new BoardWallpaperEngine();
    }

    private class BoardWallpaperEngine extends Engine {
        private final Handler handler = new Handler(Looper.getMainLooper());
        private final ExecutorService executor = Executors.newSingleThreadExecutor();
        private volatile JSONObject cachedBoard;
        private volatile boolean visible;

        private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint cardPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint subPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint accentPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint clockPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint bodyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        private final Runnable drawTicker = new Runnable() {
            @Override
            public void run() {
                drawFrame();
                if (visible) {
                    handler.postDelayed(this, 1000L);
                }
            }
        };

        private final Runnable fetchTicker = new Runnable() {
            @Override
            public void run() {
                fetchBoardJson();
                if (visible) {
                    handler.postDelayed(this, 30000L);
                }
            }
        };

        @Override
        public void onVisibilityChanged(boolean isVisible) {
            this.visible = isVisible;
            handler.removeCallbacks(drawTicker);
            handler.removeCallbacks(fetchTicker);
            if (isVisible) {
                fetchBoardJson();
                handler.post(drawTicker);
                handler.postDelayed(fetchTicker, 30000L);
            }
        }

        @Override
        public void onSurfaceDestroyed(SurfaceHolder holder) {
            super.onSurfaceDestroyed(holder);
            visible = false;
            handler.removeCallbacks(drawTicker);
            handler.removeCallbacks(fetchTicker);
        }

        @Override
        public void onDestroy() {
            visible = false;
            handler.removeCallbacks(drawTicker);
            handler.removeCallbacks(fetchTicker);
            executor.shutdownNow();
            super.onDestroy();
        }

        private void fetchBoardJson() {
            final String jsonUrl = BoardPrefs.resolveBoardJsonUrl(BoardPrefs.getBoardUrl(SmartBoardWallpaperService.this));
            executor.execute(new Runnable() {
                @Override
                public void run() {
                    HttpURLConnection conn = null;
                    try {
                        URL url = new URL(jsonUrl);
                        conn = (HttpURLConnection) url.openConnection();
                        conn.setConnectTimeout(6000);
                        conn.setReadTimeout(6000);
                        conn.setUseCaches(false);
                        if (conn.getResponseCode() == 200) {
                            BufferedReader br = new BufferedReader(
                                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
                            StringBuilder sb = new StringBuilder();
                            String line;
                            while ((line = br.readLine()) != null) {
                                sb.append(line);
                            }
                            br.close();
                            JSONObject parsed = new JSONObject(sb.toString());
                            if (parsed.has("config")) {
                                cachedBoard = parsed;
                            }
                        }
                    } catch (Exception ignored) {
                    } finally {
                        if (conn != null) conn.disconnect();
                    }
                }
            });
        }

        private void drawFrame() {
            SurfaceHolder holder = getSurfaceHolder();
            Canvas c = null;
            try {
                c = holder.lockCanvas();
                if (c != null) {
                    renderCanvas(c, c.getWidth(), c.getHeight());
                }
            } finally {
                if (c != null) {
                    holder.unlockCanvasAndPost(c);
                }
            }
        }

        private void renderCanvas(Canvas c, int w, int h) {
            float unit = Math.min(w, h) / 720f;
            if (unit < 0.6f) unit = 0.6f;

            bgPaint.setShader(new LinearGradient(
                    0f, 0f, w, h,
                    Color.parseColor("#0b132b"),
                    Color.parseColor("#1c2541"),
                    Shader.TileMode.CLAMP
            ));
            c.drawRect(0, 0, w, h, bgPaint);

            cardPaint.setColor(Color.argb(24, 255, 255, 255));
            borderPaint.setStyle(Paint.Style.STROKE);
            borderPaint.setStrokeWidth(2f * unit);
            borderPaint.setColor(Color.argb(60, 148, 163, 184));

            titlePaint.setColor(Color.WHITE);
            titlePaint.setFakeBoldText(true);
            titlePaint.setTextSize(34f * unit);

            subPaint.setColor(Color.parseColor("#cbd5e1"));
            subPaint.setTextSize(19f * unit);

            accentPaint.setColor(Color.parseColor("#60a5fa"));
            accentPaint.setFakeBoldText(true);
            accentPaint.setTextSize(22f * unit);

            clockPaint.setColor(Color.WHITE);
            clockPaint.setFakeBoldText(true);
            clockPaint.setTextSize(54f * unit);

            bodyPaint.setColor(Color.parseColor("#f1f5f9"));
            bodyPaint.setTextSize(20f * unit);

            float pad = 42f * unit;
            JSONObject data = cachedBoard;
            JSONObject cfg = data != null ? data.optJSONObject("config") : null;

            String schoolName = data != null ? data.optString("schoolName", "교실 스마트게시판") : "교실 스마트게시판";
            String headerTitle = cfg != null ? cfg.optString("headerTitle", "학급 스마트 알림판") : "학급 스마트 알림판";
            String banner = cfg != null ? cfg.optString("customBannerText", "") : "";
            String ddayTitle = cfg != null ? cfg.optString("dDayTitle", "") : "";

            c.drawText("🏫 " + schoolName, pad, pad + 26f * unit, accentPaint);
            c.drawText(headerTitle, pad, pad + 72f * unit, titlePaint);

            String timeStr = new SimpleDateFormat("HH:mm:ss", Locale.KOREA).format(new Date());
            String dateStr = new SimpleDateFormat("yyyy년 M월 d일 (E)", Locale.KOREA).format(new Date());
            float timeW = clockPaint.measureText(timeStr);
            c.drawText(timeStr, w - pad - timeW, pad + 56f * unit, clockPaint);
            float dateW = subPaint.measureText(dateStr);
            c.drawText(dateStr, w - pad - dateW, pad + 86f * unit, subPaint);

            float y = pad + 112f * unit;
            if (!banner.isEmpty()) {
                RectF bRect = new RectF(pad, y, w - pad, y + 54f * unit);
                c.drawRoundRect(bRect, 16f * unit, 16f * unit, cardPaint);
                c.drawRoundRect(bRect, 16f * unit, 16f * unit, borderPaint);
                c.drawText("📢 " + truncate(banner, 52), pad + 18f * unit, y + 35f * unit, bodyPaint);
                y += 72f * unit;
            }

            float gap = 20f * unit;
            float colW = (w - pad * 2 - gap * 2) / 3f;
            float cardH = h - y - pad;

            drawCard(c, pad, y, colW, cardH, unit, "📅 오늘의 시간표");
            if (data != null) {
                JSONArray slots = data.optJSONArray("todaySlots");
                if (slots != null) {
                    float ry = y + 84f * unit;
                    for (int i = 0; i < Math.min(slots.length(), 7); i++) {
                        JSONObject s = slots.optJSONObject(i);
                        if (s == null) continue;
                        String line = s.optInt("period") + "교시  " + s.optString("subject");
                        if (s.optBoolean("isChanged", false)) line += " (변경)";
                        c.drawText(truncate(line, 22), pad + 22f * unit, ry, bodyPaint);
                        ry += 38f * unit;
                    }
                }
            }

            float col2X = pad + colW + gap;
            drawCard(c, col2X, y, colW, cardH, unit, "🔔 학급 알림 · 일정");
            float ry2 = y + 84f * unit;
            if (!ddayTitle.isEmpty()) {
                c.drawText("🎯 " + ddayTitle, col2X + 22f * unit, ry2, accentPaint);
                ry2 += 40f * unit;
            }
            if (data != null) {
                JSONArray notices = data.optJSONArray("notices");
                if (notices != null) {
                    for (int i = 0; i < Math.min(notices.length(), 5); i++) {
                        JSONObject n = notices.optJSONObject(i);
                        if (n == null) continue;
                        c.drawText("• " + truncate(n.optString("content"), 22), col2X + 22f * unit, ry2, bodyPaint);
                        ry2 += 38f * unit;
                    }
                }
            }

            float col3X = col2X + colW + gap;
            drawCard(c, col3X, y, colW, cardH, unit, "🍱 오늘의 급식");
            if (data != null) {
                JSONObject meal = data.optJSONObject("todayMeal");
                if (meal != null) {
                    JSONArray items = meal.optJSONArray("menuItems");
                    if (items != null) {
                        float ry3 = y + 84f * unit;
                        for (int i = 0; i < Math.min(items.length(), 7); i++) {
                            c.drawText("• " + truncate(items.optString(i), 20), col3X + 22f * unit, ry3, bodyPaint);
                            ry3 += 38f * unit;
                        }
                    }
                }
            }
        }

        private void drawCard(Canvas c, float x, float y, float w, float h, float unit, String title) {
            RectF rect = new RectF(x, y, x + w, y + h);
            c.drawRoundRect(rect, 20f * unit, 20f * unit, cardPaint);
            c.drawRoundRect(rect, 20f * unit, 20f * unit, borderPaint);
            c.drawText(title, x + 22f * unit, y + 40f * unit, accentPaint);
        }

        private String truncate(String s, int maxLen) {
            if (s == null) return "";
            return s.length() <= maxLen ? s : s.substring(0, maxLen) + "…";
        }
    }
}
