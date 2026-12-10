package local.phonemirror.viewer;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothGatt;
import android.bluetooth.BluetoothGattCallback;
import android.bluetooth.BluetoothGattCharacteristic;
import android.bluetooth.BluetoothGattDescriptor;
import android.bluetooth.BluetoothGattService;
import android.bluetooth.BluetoothManager;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanFilter;
import android.bluetooth.le.ScanResult;
import android.bluetooth.le.ScanSettings;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PointF;
import android.graphics.Rect;
import android.graphics.drawable.Icon;
import android.hardware.display.DisplayManager;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.ParcelUuid;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.View;
import android.view.WindowManager;
import java.util.List;
import java.util.UUID;

/* JADX INFO: loaded from: classes.dex */
public final class CursorService extends Service {
    private static final int LIMIT = 32767;
    private BluetoothGattCharacteristic cursorScreen;
    private CursorView cursorView;
    private BluetoothGatt gatt;
    private long lastCursor;
    private boolean receivedCursor;
    private BluetoothLeScanner scanner;
    private boolean stopping;
    private boolean subscribed;
    private int reconnectAttempts;
    private WindowManager window;
    static volatile String status = "等待启动";
    private static final UUID CURSOR_SERVICE = UUID.fromString("3a1d0090-a002-4e58-b127-41811ba67308");
    private static final UUID CURSOR_DATA = UUID.fromString("3a1d0091-a002-4e58-b127-41811ba67308");
    private static final UUID CURSOR_SCREEN = UUID.fromString("3a1d0092-a002-4e58-b127-41811ba67308");
    private static final UUID CLIENT_CONFIG = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb");
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable timeout = new Runnable() { // from class: local.phonemirror.cursor.CursorService$$ExternalSyntheticLambda0
        @Override // java.lang.Runnable
        public final void run() {
            CursorService.this.awaitNextCursor();
        }
    };
    private final Runnable retryScan = new Runnable() { // from class: local.phonemirror.cursor.CursorService$$ExternalSyntheticLambda1
        @Override // java.lang.Runnable
        public final void run() {
            CursorService.this.startScan();
        }
    };
    private final Runnable heartbeat = new Runnable() { // from class: local.phonemirror.cursor.CursorService.1
        @Override // java.lang.Runnable
        public void run() {
            if (!CursorService.this.subscribed || CursorService.this.gatt == null) {
                return;
            }
            if (!Settings.canDrawOverlays(CursorService.this)) {
                CursorService.this.finish("悬浮窗权限已关闭，请重新授权。");
                return;
            }
            if (CursorService.this.receivedCursor && SystemClock.elapsedRealtime() - CursorService.this.lastCursor >= 2000) {
                CursorService.this.awaitNextCursor();
                return;
            }
            Rect bounds = CursorService.this.window.getMaximumWindowMetrics().getBounds();
            int iWidth = bounds.width();
            int iHeight = bounds.height();
            int iRotation = CursorService.this.rotation();
            byte[] bArr = {1, (byte) iRotation, (byte) iWidth, (byte) (iWidth >> 8), (byte) iHeight, (byte) (iHeight >> 8)};
            if (CursorService.this.cursorView != null && CursorService.this.cursorView.rotation != iRotation) {
                CursorService.this.cursorView.setVisibility(4);
            }
            try {
                CursorService.this.gatt.writeCharacteristic(CursorService.this.cursorScreen, bArr, 1);
                CursorService.this.main.postDelayed(this, 150L);
            } catch (IllegalStateException | SecurityException e) {
                CursorService.this.finish("无法向板 2 发送屏幕信息。请检查蓝牙权限后重试。");
            }
        }
    };
    private final ScanCallback scan = new AnonymousClass2();
    private final BluetoothGattCallback callback = new AnonymousClass3();
    static volatile boolean active;

    @Override // android.app.Service
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override // android.app.Service
    public int onStartCommand(Intent intent, int i, int i2) {
        if (intent != null && "stop".equals(intent.getAction())) {
            active = false;
            stopSelf();
            return 2;
        }
        if (this.gatt != null || this.scanner != null || this.cursorView != null) {
            return 2;
        }
        active = true;
        createNotification();
        if (!Settings.canDrawOverlays(this)) {
            finish("请先允许悬浮窗权限。");
            return 2;
        }
        this.stopping = false;
        if (!addOverlay()) {
            return 2;
        }
        startScan();
        return 2;
    }

    private void createNotification() {
        NotificationManager notificationManager = (NotificationManager) getSystemService(NotificationManager.class);
        CharSequence charSequenceLoadLabel = getApplicationInfo().loadLabel(getPackageManager());
        notificationManager.createNotificationChannel(new NotificationChannel("cursor", charSequenceLoadLabel, 2));
        startForeground(7, new Notification.Builder(this, "cursor").setSmallIcon(android.R.drawable.ic_menu_compass).setContentTitle(charSequenceLoadLabel).setContentText("按 Esc 显示光标").setOngoing(true).addAction(new Notification.Action.Builder((Icon) null, "停止", PendingIntent.getService(this, 7, new Intent(this, (Class<?>) CursorService.class).setAction("stop"), 67108864)).build()).build(), 16);
    }

    private boolean addOverlay() {
        this.window = (WindowManager) getSystemService(WindowManager.class);
        this.cursorView = new CursorView();
        WindowManager.LayoutParams layoutParams = new WindowManager.LayoutParams(-1, -1, 2038, 280, -3);
        layoutParams.gravity = 51;
        layoutParams.setFitInsetsTypes(0);
        layoutParams.layoutInDisplayCutoutMode = 3;
        layoutParams.alpha = 0.78f;
        this.cursorView.setVisibility(4);
        try {
            this.window.addView(this.cursorView, layoutParams);
            return true;
        } catch (WindowManager.BadTokenException | SecurityException e) {
            finish("悬浮窗权限未生效，请重新开启后重试。");
            return false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void startScan() {
        if (this.stopping || this.gatt != null || this.scanner != null) return;
        BluetoothManager bluetoothManager = (BluetoothManager) getSystemService(BluetoothManager.class);
        BluetoothLeScanner bluetoothLeScanner = null;
        BluetoothAdapter adapter = bluetoothManager == null ? null : bluetoothManager.getAdapter();
        if (adapter != null && adapter.isEnabled()) {
            bluetoothLeScanner = adapter.getBluetoothLeScanner();
        }
        this.scanner = bluetoothLeScanner;
        if (this.scanner == null) {
            finish("请先打开蓝牙。");
            return;
        }
        status = "等待按 Esc 开启板 2 的光标模式…";
        try {
            this.scanner.startScan(List.of(new ScanFilter.Builder().setServiceUuid(new ParcelUuid(CURSOR_SERVICE)).build()), new ScanSettings.Builder().setScanMode(2).build(), this.scan);
        } catch (IllegalStateException | SecurityException e) {
            finish("无法启动蓝牙扫描，请重试。");
        }
    }

    /* JADX INFO: renamed from: local.phonemirror.cursor.CursorService$2, reason: invalid class name */
    class AnonymousClass2 extends ScanCallback {
        AnonymousClass2() {
        }

        @Override // android.bluetooth.le.ScanCallback
        public void onScanResult(int i, final ScanResult scanResult) {
            CursorService.this.main.post(new Runnable() { // from class: local.phonemirror.cursor.CursorService$2$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    CursorService.AnonymousClass2.this.lambda$onScanResult$0(scanResult);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onScanResult$0(ScanResult scanResult) {
            if (CursorService.this.scanner == null || CursorService.this.stopping) {
                return;
            }
            CursorService.this.stopScan();
            CursorService.this.main.removeCallbacks(CursorService.this.timeout);
            CursorService.status = "已找到第 2 块板，正在连接…";
            CursorService.this.main.postDelayed(CursorService.this.timeout, 12000L);
            try {
                CursorService.this.gatt = scanResult.getDevice().connectGatt(CursorService.this, false, CursorService.this.callback, 2);
                if (CursorService.this.gatt == null) {
                    CursorService.this.awaitNextCursor();
                }
            } catch (SecurityException e) {
                CursorService.this.finish("请允许附近设备权限后重试。");
            }
        }

        @Override // android.bluetooth.le.ScanCallback
        public void onScanFailed(int i) {
            CursorService.this.main.post(new Runnable() { // from class: local.phonemirror.cursor.CursorService$2$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    CursorService.AnonymousClass2.this.lambda$onScanFailed$1();
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onScanFailed$1() {
            if (CursorService.this.scanner == null || CursorService.this.stopping) {
                return;
            }
            CursorService.this.awaitNextCursor();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int rotation() {
        return ((DisplayManager) getSystemService(DisplayManager.class)).getDisplay(0).getRotation();
    }

    /* JADX INFO: renamed from: local.phonemirror.cursor.CursorService$3, reason: invalid class name */
    class AnonymousClass3 extends BluetoothGattCallback {
        AnonymousClass3() {
        }

        @Override // android.bluetooth.BluetoothGattCallback
        public void onConnectionStateChange(final BluetoothGatt bluetoothGatt, final int i, final int i2) {
            CursorService.this.main.post(new Runnable() { // from class: local.phonemirror.cursor.CursorService$3$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    CursorService.AnonymousClass3.this.lambda$onConnectionStateChange$0(bluetoothGatt, i, i2);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onConnectionStateChange$0(BluetoothGatt bluetoothGatt, int i, int i2) {
            if (bluetoothGatt != CursorService.this.gatt) {
                return;
            }
            if (i != 0 || i2 == 0) {
                CursorService.this.awaitNextCursor();
            } else if (i2 == 2 && !bluetoothGatt.discoverServices()) {
                CursorService.this.awaitNextCursor();
            }
        }

        @Override // android.bluetooth.BluetoothGattCallback
        public void onServicesDiscovered(final BluetoothGatt bluetoothGatt, final int i) {
            CursorService.this.main.post(new Runnable() { // from class: local.phonemirror.cursor.CursorService$3$$ExternalSyntheticLambda3
                @Override // java.lang.Runnable
                public final void run() {
                    CursorService.AnonymousClass3.this.lambda$onServicesDiscovered$1(bluetoothGatt, i);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onServicesDiscovered$1(BluetoothGatt bluetoothGatt, int i) {
            if (bluetoothGatt != CursorService.this.gatt) {
                return;
            }
            if (i != 0) {
                CursorService.this.awaitNextCursor();
                return;
            }
            BluetoothGattService service = bluetoothGatt.getService(CursorService.CURSOR_SERVICE);
            BluetoothGattCharacteristic characteristic = service == null ? null : service.getCharacteristic(CursorService.CURSOR_DATA);
            CursorService.this.cursorScreen = service != null ? service.getCharacteristic(CursorService.CURSOR_SCREEN) : null;
            if (characteristic == null || CursorService.this.cursorScreen == null) {
                CursorService.this.finish("没有找到完整的光标服务，请确认板 2 已更新。");
                return;
            }
            if (!bluetoothGatt.setCharacteristicNotification(characteristic, true)) {
                CursorService.this.awaitNextCursor();
                return;
            }
            BluetoothGattDescriptor descriptor = characteristic.getDescriptor(CursorService.CLIENT_CONFIG);
            if (descriptor == null) {
                CursorService.this.finish("光标服务缺少通知描述符。");
            } else if (bluetoothGatt.writeDescriptor(descriptor, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE) != 0) {
                CursorService.this.awaitNextCursor();
            }
        }

        @Override // android.bluetooth.BluetoothGattCallback
        public void onDescriptorWrite(final BluetoothGatt bluetoothGatt, final BluetoothGattDescriptor bluetoothGattDescriptor, final int i) {
            CursorService.this.main.post(new Runnable() { // from class: local.phonemirror.cursor.CursorService$3$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    CursorService.AnonymousClass3.this.lambda$onDescriptorWrite$2(bluetoothGatt, bluetoothGattDescriptor, i);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onDescriptorWrite$2(BluetoothGatt bluetoothGatt, BluetoothGattDescriptor bluetoothGattDescriptor, int i) {
            if (bluetoothGatt != CursorService.this.gatt || !CursorService.CLIENT_CONFIG.equals(bluetoothGattDescriptor.getUuid())) {
                return;
            }
            if (i == 0) {
                CursorService.this.subscribed = true;
                CursorService.status = "已连接板 2，正在等待光标数据…";
                bluetoothGatt.requestConnectionPriority(1);
                CursorService.this.main.post(CursorService.this.heartbeat);
                return;
            }
            CursorService.this.awaitNextCursor();
        }

        @Override // android.bluetooth.BluetoothGattCallback
        public void onCharacteristicChanged(final BluetoothGatt bluetoothGatt, BluetoothGattCharacteristic bluetoothGattCharacteristic, final byte[] bArr) {
            if (CursorService.CURSOR_DATA.equals(bluetoothGattCharacteristic.getUuid())) {
                CursorService.this.main.post(new Runnable() { // from class: local.phonemirror.cursor.CursorService$3$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() {
                        CursorService.AnonymousClass3.this.lambda$onCharacteristicChanged$3(bluetoothGatt, bArr);
                    }
                });
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onCharacteristicChanged$3(BluetoothGatt bluetoothGatt, byte[] bArr) {
            if (bluetoothGatt != CursorService.this.gatt || !CursorService.this.subscribed) {
                return;
            }
            CursorService.this.consume(bArr);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void consume(byte[] bArr) {
        if (bArr == null || bArr.length < 9 || bArr[0] != 1 || this.cursorView == null) {
            return;
        }
        int i = (bArr[2] & 255) | ((bArr[3] & 255) << 8);
        int i2 = (bArr[4] & 255) | ((bArr[5] & 255) << 8);
        if (i > LIMIT || i2 > LIMIT) {
            return;
        }
        if (bArr[7] != 0 && bArr[7] != 1) {
            return;
        }
        this.lastCursor = SystemClock.elapsedRealtime();
        this.receivedCursor = true;
        this.reconnectAttempts = 0;
        this.main.removeCallbacks(this.timeout);
        if (bArr[7] == 0) {
            this.cursorView.setVisibility(4);
            status = "普通映射已启用。按 Esc 显示光标。";
        } else {
            if (bArr[8] != rotation()) {
                return;
            }
            this.cursorView.rotation = bArr[8];
            this.cursorView.setPosition(i / 32767.0f, i2 / 32767.0f);
            this.cursorView.setVisibility(0);
            status = "光标模式已启用。再按 Esc 恢复映射。";
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void stopScan() {
        if (this.scanner != null) {
            try {
                this.scanner.stopScan(this.scan);
            } catch (IllegalStateException | SecurityException e) {
            }
            this.scanner = null;
        }
    }

    private void closeLink() {
        this.main.removeCallbacks(this.timeout);
        this.main.removeCallbacks(this.heartbeat);
        this.receivedCursor = false;
        this.subscribed = false;
        this.cursorScreen = null;
        if (this.cursorView != null) {
            this.cursorView.setVisibility(4);
        }
        if (this.gatt != null) {
            BluetoothGatt bluetoothGatt = this.gatt;
            this.gatt = null;
            try {
                bluetoothGatt.disconnect();
            } catch (Exception e) {
            }
            try {
                bluetoothGatt.close();
            } catch (Exception e2) {
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void awaitNextCursor() {
        stopScan();
        closeLink();
        if (this.stopping) {
            return;
        }
        status = "蓝牙已断开，正在准备重新寻找板 2…";
        this.main.removeCallbacks(this.retryScan);
        // Android limits repeated BLE scan starts. Space retries even when
        // a board repeatedly connects and drops before notifications arrive.
        long delay = Math.min(30000L, 6500L * (1L << Math.min(this.reconnectAttempts++, 2)));
        this.main.postDelayed(this.retryScan, delay);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void finish(String str) {
        this.stopping = true;
        active = false;
        status = str;
        stopSelf();
    }

    @Override // android.app.Service
    public void onDestroy() {
        active = false;
        this.main.removeCallbacksAndMessages(null);
        stopScan();
        closeLink();
        if (this.cursorView != null && this.window != null) {
            try {
                this.window.removeView(this.cursorView);
            } catch (IllegalArgumentException e) {
            }
            this.cursorView = null;
        }
        if (!this.stopping) {
            status = "光标服务已停止。";
        }
        this.stopping = true;
        super.onDestroy();
    }

    private final class CursorView extends View {
        private final Paint outline;
        private final Paint highlight;
        private final Paint pointer;
        private final PointF position;
        private int rotation;

        CursorView() {
            super(CursorService.this);
            this.outline = new Paint(1);
            this.highlight = new Paint(1);
            this.pointer = new Paint(1);
            this.position = new PointF(0.5f, 0.5f);
            this.rotation = -1;
            setLayerType(1, null);
            this.outline.setColor(0xFF000000);
            this.outline.setStyle(Paint.Style.STROKE);
            this.outline.setStrokeWidth(getResources().getDisplayMetrics().density * 3.0f);
            this.highlight.setColor(0xFFFFFFFF);
            this.highlight.setStyle(Paint.Style.STROKE);
            this.highlight.setStrokeWidth(getResources().getDisplayMetrics().density * 2.0f);
            this.pointer.setColor(0xFFFF3030);
            this.pointer.setStyle(Paint.Style.FILL);
        }

        void setPosition(float f, float f2) {
            this.position.set(f, f2);
            invalidate();
        }

        @Override // android.view.View
        protected void onDraw(Canvas canvas) {
            float width = this.position.x * (getWidth() - 1);
            float height = this.position.y * (getHeight() - 1);
            float density = getResources().getDisplayMetrics().density;
            canvas.drawCircle(width, height, density * 9.0f, this.outline);
            canvas.drawCircle(width, height, density * 7.0f, this.highlight);
            canvas.drawCircle(width, height, density * 5.0f, this.pointer);
        }
    }
}

