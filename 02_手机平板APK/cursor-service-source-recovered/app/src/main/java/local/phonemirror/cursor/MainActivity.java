package local.phonemirror.cursor;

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
import android.widget.TextView;

/* JADX INFO: loaded from: classes.dex */
public final class MainActivity extends Activity {
    private static final int PERMISSIONS = 20;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable refresh = new Runnable() { // from class: local.phonemirror.cursor.MainActivity.1
        @Override // java.lang.Runnable
        public void run() {
            MainActivity.this.updateStatus();
            MainActivity.this.main.postDelayed(this, 250L);
        }
    };
    private TextView status;

    @Override // android.app.Activity
    public void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        int iRound = Math.round(getResources().getDisplayMetrics().density * 24.0f);
        linearLayout.setPadding(iRound, iRound * 2, iRound, iRound);
        setContentView(linearLayout);
        TextView textView = new TextView(this);
        textView.setText(getApplicationInfo().loadLabel(getPackageManager()));
        textView.setTextSize(28.0f);
        linearLayout.addView(textView);
        TextView textView2 = new TextView(this);
        textView2.setText("启动服务后按键盘 Esc 显示光标，再按一次恢复普通映射。红色圆点为光标，鼠标左键可点击和拖动。\n\n首次使用需要允许悬浮窗和附近设备权限。");
        int i = iRound / 2;
        textView2.setPadding(0, i, 0, iRound);
        linearLayout.addView(textView2);
        Button button = new Button(this);
        button.setText("设置悬浮窗权限");
        button.setAllCaps(false);
        button.setOnClickListener(new View.OnClickListener() { // from class: local.phonemirror.cursor.MainActivity$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$onCreate$0(view);
            }
        });
        linearLayout.addView(button);
        Button button2 = new Button(this);
        button2.setText("启动光标服务");
        button2.setAllCaps(false);
        button2.setOnClickListener(new View.OnClickListener() { // from class: local.phonemirror.cursor.MainActivity$$ExternalSyntheticLambda1
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$onCreate$1(view);
            }
        });
        linearLayout.addView(button2);
        Button button3 = new Button(this);
        button3.setText("停止光标服务");
        button3.setAllCaps(false);
        button3.setOnClickListener(new View.OnClickListener() { // from class: local.phonemirror.cursor.MainActivity$$ExternalSyntheticLambda2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$onCreate$2(view);
            }
        });
        linearLayout.addView(button3);
        this.status = new TextView(this);
        this.status.setGravity(8388611);
        this.status.setPadding(0, i, 0, 0);
        linearLayout.addView(this.status);
        updateStatus();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0(View view) {
        openOverlaySettings();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$1(View view) {
        startCursor();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$2(View view) {
        stopService(new Intent(this, (Class<?>) CursorService.class));
    }

    private void openOverlaySettings() {
        startActivity(new Intent("android.settings.action.MANAGE_OVERLAY_PERMISSION", Uri.parse("package:" + getPackageName())));
    }

    private void startCursor() {
        if (!Settings.canDrawOverlays(this)) {
            this.status.setText("请先允许悬浮窗权限。");
            openOverlaySettings();
        } else if (checkSelfPermission("android.permission.BLUETOOTH_SCAN") != 0 || checkSelfPermission("android.permission.BLUETOOTH_CONNECT") != 0) {
            requestPermissions(new String[]{"android.permission.BLUETOOTH_SCAN", "android.permission.BLUETOOTH_CONNECT"}, PERMISSIONS);
        } else {
            startForegroundService(new Intent(this, (Class<?>) CursorService.class));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateStatus() {
        if (this.status != null) {
            this.status.setText(CursorService.status);
        }
    }

    @Override // android.app.Activity
    protected void onResume() {
        super.onResume();
        this.main.post(this.refresh);
    }

    @Override // android.app.Activity
    protected void onPause() {
        this.main.removeCallbacks(this.refresh);
        super.onPause();
    }

    @Override // android.app.Activity
    public void onRequestPermissionsResult(int i, String[] strArr, int[] iArr) {
        super.onRequestPermissionsResult(i, strArr, iArr);
        if (i != PERMISSIONS) {
            return;
        }
        if (checkSelfPermission("android.permission.BLUETOOTH_SCAN") == 0 && checkSelfPermission("android.permission.BLUETOOTH_CONNECT") == 0) {
            startCursor();
        } else {
            CursorService.status = "请允许附近设备权限，再启动光标服务。";
        }
    }
}
