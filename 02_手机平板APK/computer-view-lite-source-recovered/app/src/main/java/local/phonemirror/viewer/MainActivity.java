package local.phonemirror.viewer;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/* JADX INFO: loaded from: classes.dex */
public final class MainActivity extends Activity {
    private Button cursorStart;
    private Button cursorStop;
    private TextView cursorMessage;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable refresh = new Runnable() { // from class: local.phonemirror.viewer.MainActivity.1
        @Override // java.lang.Runnable
        public void run() {
            MainActivity.this.cursorStart.setEnabled(!CursorService.active);
            MainActivity.this.cursorStop.setEnabled(CursorService.active);
            MainActivity.this.cursorMessage.setText(CursorService.status);
            MainActivity.this.main.postDelayed(this, 250L);
        }
    };

    @Override // android.app.Activity
    public void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        ScrollView scrollView = new ScrollView(this);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(LinearLayout.VERTICAL);
        int iRound = Math.round(getResources().getDisplayMetrics().density * 24.0f);
        linearLayout.setPadding(iRound, iRound * 2, iRound, iRound);
        scrollView.addView(linearLayout);
        setContentView(scrollView);
        TextView textView = new TextView(this);
        textView.setText("键鼠映射与光标");
        textView.setTextSize(28.0f);
        textView.setAccessibilityHeading(true);
        linearLayout.addView(textView);
        TextView textView2 = new TextView(this);
        textView2.setText("编辑键鼠映射并写入板 2，或启动光标服务。键鼠通过两块 ESP32 控制平板。");
        int i = iRound / 2;
        textView2.setPadding(0, i, 0, iRound);
        linearLayout.addView(textView2);
        Button button = new Button(this);
        button.setText("单机映射 · 编辑和写入");
        button.setOnClickListener(new View.OnClickListener() { // from class: local.phonemirror.viewer.MainActivity$$ExternalSyntheticLambda2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$onCreate$2(view);
            }
        });
        linearLayout.addView(button);
        TextView cursorHeading = new TextView(this);
        cursorHeading.setText("光标服务");
        cursorHeading.setTextSize(20.0f);
        cursorHeading.setPadding(0, iRound, 0, 0);
        linearLayout.addView(cursorHeading);
        TextView cursorHelp = new TextView(this);
        cursorHelp.setText("启动后按键盘 Esc 切换光标模式。红色圆点可点击和拖动。首次使用需授权悬浮窗和附近设备权限。");
        cursorHelp.setPadding(0, i, 0, i);
        linearLayout.addView(cursorHelp);
        Button overlayPermission = new Button(this);
        overlayPermission.setText("设置悬浮窗权限");
        overlayPermission.setAllCaps(false);
        overlayPermission.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                openOverlaySettings();
            }
        });
        linearLayout.addView(overlayPermission);
        this.cursorStart = new Button(this);
        this.cursorStart.setText("启动光标服务");
        this.cursorStart.setAllCaps(false);
        this.cursorStart.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                startCursor();
            }
        });
        linearLayout.addView(this.cursorStart);
        this.cursorStop = new Button(this);
        this.cursorStop.setText("停止光标服务");
        this.cursorStop.setAllCaps(false);
        this.cursorStop.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                stopService(new Intent(MainActivity.this, CursorService.class));
            }
        });
        linearLayout.addView(this.cursorStop);
        this.cursorMessage = new TextView(this);
        this.cursorMessage.setPadding(0, i, 0, iRound);
        linearLayout.addView(this.cursorMessage);
    }

    private void lambda$onCreate$2(View view) {
        startActivity(new Intent(this, LayoutActivity.class));
    }

    private void openOverlaySettings() {
        startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName())));
    }

    private void startCursor() {
        if (!Settings.canDrawOverlays(this)) {
            CursorService.status = "请先允许悬浮窗权限。";
            openOverlaySettings();
            return;
        }
        String[] permissions = {"android.permission.BLUETOOTH_SCAN", "android.permission.BLUETOOTH_CONNECT"};
        if (checkSelfPermission(permissions[0]) != 0 || checkSelfPermission(permissions[1]) != 0) {
            requestPermissions(permissions, 20);
            return;
        }
        CursorService.status = "正在启动光标服务…";
        startForegroundService(new Intent(this, CursorService.class));
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 20) {
            if (checkSelfPermission("android.permission.BLUETOOTH_SCAN") == 0
                    && checkSelfPermission("android.permission.BLUETOOTH_CONNECT") == 0) {
                startCursor();
            } else {
                CursorService.status = "请允许附近设备权限，再启动光标服务。";
            }
        }
    }

    @Override // android.app.Activity
    protected void onStart() {
        super.onStart();
        this.main.post(this.refresh);
    }

    @Override // android.app.Activity
    protected void onStop() {
        this.main.removeCallbacks(this.refresh);
        super.onStop();
    }
}
