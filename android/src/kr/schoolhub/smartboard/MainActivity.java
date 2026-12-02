package kr.schoolhub.smartboard;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.WallpaperManager;
import android.content.ComponentName;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private WebView webView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        applyFullscreenFlags();

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.parseColor("#0b132b"));

        webView = new WebView(this);
        WebSettings ws = webView.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setCacheMode(WebSettings.LOAD_NO_CACHE);
        ws.setUseWideViewPort(true);
        ws.setLoadWithOverviewMode(true);
        webView.setWebViewClient(new WebViewClient());
        root.addView(webView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
        ));

        Button settingsBtn = new Button(this);
        settingsBtn.setText("⚙ 칠판 설정");
        settingsBtn.setTextSize(12f);
        settingsBtn.setTextColor(Color.WHITE);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.argb(175, 15, 23, 42));
        bg.setCornerRadius(24f);
        bg.setStroke(2, Color.argb(90, 255, 255, 255));
        settingsBtn.setBackground(bg);
        settingsBtn.setPadding(24, 10, 24, 10);

        FrameLayout.LayoutParams btnParams = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.END
        );
        btnParams.setMargins(0, 24, 24, 0);
        settingsBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openSettingsDialog();
            }
        });
        root.addView(settingsBtn, btnParams);

        setContentView(root);
        loadCurrentBoard();
    }

    @Override
    protected void onResume() {
        super.onResume();
        applyFullscreenFlags();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            applyFullscreenFlags();
        }
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            openSettingsDialog();
        }
    }

    private void applyFullscreenFlags() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
        );
    }

    private void loadCurrentBoard() {
        if (webView != null) {
            webView.loadUrl(BoardPrefs.getBoardUrl(this));
        }
    }

    private void openSettingsDialog() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(44, 28, 44, 16);

        TextView urlLabel = new TextView(this);
        urlLabel.setText("스마트게시판 웹페이지 주소 (URL):");
        box.addView(urlLabel);

        final EditText urlInput = new EditText(this);
        urlInput.setSingleLine(true);
        urlInput.setText(BoardPrefs.getBoardUrl(this));
        box.addView(urlInput);

        final CheckBox bootCheck = new CheckBox(this);
        bootCheck.setText("전자칠판 전원 켤 때 자동 실행");
        bootCheck.setChecked(BoardPrefs.isLaunchOnBoot(this));
        box.addView(bootCheck);

        Button wallpaperBtn = new Button(this);
        wallpaperBtn.setText("🖼️ 라이브 바탕화면으로 지정하기");
        wallpaperBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                BoardPrefs.setBoardUrl(MainActivity.this, urlInput.getText().toString());
                openLiveWallpaperPicker();
            }
        });
        box.addView(wallpaperBtn);

        Button dreamBtn = new Button(this);
        dreamBtn.setText("⏳ 안드로이드 화면보호기(유휴 복귀) 설정");
        dreamBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    startActivity(new Intent(Settings.ACTION_DREAM_SETTINGS));
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this, "기기 설정 > 디스플레이 > 화면보호기에서 선택하세요.", Toast.LENGTH_LONG).show();
                }
            }
        });
        box.addView(dreamBtn);

        new AlertDialog.Builder(this)
                .setTitle("학급 스마트게시판 설정")
                .setView(box)
                .setPositiveButton("저장 후 새로고침", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        BoardPrefs.setBoardUrl(MainActivity.this, urlInput.getText().toString());
                        BoardPrefs.setLaunchOnBoot(MainActivity.this, bootCheck.isChecked());
                        loadCurrentBoard();
                    }
                })
                .setNegativeButton("닫기", null)
                .show();
    }

    private void openLiveWallpaperPicker() {
        try {
            Intent intent = new Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER);
            intent.putExtra(
                    WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                    new ComponentName(this, SmartBoardWallpaperService.class)
            );
            startActivity(intent);
        } catch (Exception e) {
            try {
                startActivity(new Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER));
            } catch (Exception ex) {
                Toast.makeText(this, "홈 화면을 길게 눌러 배경화면 > 라이브 배경화면에서 선택해 주세요.", Toast.LENGTH_LONG).show();
            }
        }
    }
}
