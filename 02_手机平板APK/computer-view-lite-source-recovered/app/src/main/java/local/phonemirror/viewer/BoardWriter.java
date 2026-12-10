package local.phonemirror.viewer;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothGatt;
import android.bluetooth.BluetoothGattCallback;
import android.bluetooth.BluetoothGattCharacteristic;
import android.bluetooth.BluetoothGattService;
import android.bluetooth.BluetoothManager;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanFilter;
import android.bluetooth.le.ScanResult;
import android.bluetooth.le.ScanSettings;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelUuid;
import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;

/* JADX INFO: loaded from: classes.dex */
final class BoardWriter implements AutoCloseable {
    private boolean active;
    private byte[] bytes;
    private final Context context;
    private BluetoothGattCharacteristic data;
    private final BiConsumer<String, Boolean> feedback;
    private BluetoothGatt gatt;
    private int offset;
    private BluetoothLeScanner scanner;
    private boolean sent;
    private BluetoothGattCharacteristic status;
    private static final UUID SERVICE = uuid(0);
    private static final UUID DATA = uuid(1);
    private static final UUID STATUS = uuid(2);
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable timeout = new Runnable() { // from class: local.phonemirror.viewer.BoardWriter$$ExternalSyntheticLambda0
        @Override // java.lang.Runnable
        public final void run() {
            BoardWriter.this.lambda$new$0();
        }
    };
    private final ScanCallback scan = new AnonymousClass1();
    private final BluetoothGattCallback callback = new AnonymousClass2();

    private static UUID uuid(int i) {
        return UUID.fromString("3a1d008" + i + "-a002-4e58-b127-41811ba67308");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$0() {
        finish("写入未完成。请重新长按第 2 块板的 BOOT 后再试。");
    }

    BoardWriter(Context context, BiConsumer<String, Boolean> biConsumer) {
        this.context = context;
        this.feedback = biConsumer;
    }

    void start(byte[] bArr) {
        close();
        BluetoothManager bluetoothManager = (BluetoothManager) this.context.getSystemService(BluetoothManager.class);
        BluetoothAdapter adapter = bluetoothManager == null ? null : bluetoothManager.getAdapter();
        if (adapter == null || !adapter.isEnabled()) {
            finish("请先开启蓝牙，再重试。");
            return;
        }
        this.scanner = adapter.getBluetoothLeScanner();
        if (this.scanner == null) {
            finish("无法启动蓝牙扫描，请检查蓝牙设置。");
            return;
        }
        this.bytes = bArr;
        this.offset = 0;
        this.sent = false;
        this.active = true;
        try {
            this.scanner.startScan(List.of(new ScanFilter.Builder().setServiceUuid(new ParcelUuid(SERVICE)).build()), new ScanSettings.Builder().setScanMode(2).build(), this.scan);
            this.feedback.accept("正在寻找第 2 块板…若尚未开启，请长按板上的 BOOT 两秒。", true);
            this.main.postDelayed(this.timeout, 20000L);
        } catch (IllegalStateException | SecurityException e) {
            finish("无法扫描，请检查蓝牙及附近设备权限。");
        }
    }

    /* JADX INFO: renamed from: local.phonemirror.viewer.BoardWriter$1, reason: invalid class name */
    class AnonymousClass1 extends ScanCallback {
        AnonymousClass1() {
        }

        @Override // android.bluetooth.le.ScanCallback
        public void onScanResult(int i, final ScanResult scanResult) {
            BoardWriter.this.main.post(new Runnable() { // from class: local.phonemirror.viewer.BoardWriter$1$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    BoardWriter.AnonymousClass1.this.lambda$onScanResult$0(scanResult);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onScanResult$0(ScanResult scanResult) {
            if (!BoardWriter.this.active || BoardWriter.this.scanner == null) {
                return;
            }
            BoardWriter.this.stopScan();
            BoardWriter.this.main.removeCallbacks(BoardWriter.this.timeout);
            BoardWriter.this.main.postDelayed(BoardWriter.this.timeout, 65000L);
            BoardWriter.this.feedback.accept("已找到第 2 块板，正在连接…", true);
            try {
                BoardWriter.this.gatt = scanResult.getDevice().connectGatt(BoardWriter.this.context, false, BoardWriter.this.callback, 2);
            } catch (SecurityException e) {
                BoardWriter.this.finish("无法连接，请允许附近设备权限。");
            }
            if (BoardWriter.this.gatt != null || !BoardWriter.this.active) {
                return;
            }
            BoardWriter.this.finish("无法连接第 2 块板，请重试。");
        }

        @Override // android.bluetooth.le.ScanCallback
        public void onScanFailed(int i) {
            BoardWriter.this.main.post(new Runnable() { // from class: local.phonemirror.viewer.BoardWriter$1$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    BoardWriter.AnonymousClass1.this.lambda$onScanFailed$1();
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onScanFailed$1() {
            if (!BoardWriter.this.active || BoardWriter.this.scanner == null) {
                return;
            }
            BoardWriter.this.finish("蓝牙扫描失败，请重新打开蓝牙后再试。");
        }
    }

    /* JADX INFO: renamed from: local.phonemirror.viewer.BoardWriter$2, reason: invalid class name */
    class AnonymousClass2 extends BluetoothGattCallback {
        AnonymousClass2() {
        }

        @Override // android.bluetooth.BluetoothGattCallback
        public void onConnectionStateChange(final BluetoothGatt bluetoothGatt, final int i, final int i2) {
            BoardWriter.this.main.post(new Runnable() { // from class: local.phonemirror.viewer.BoardWriter$2$$ExternalSyntheticLambda4
                @Override // java.lang.Runnable
                public final void run() {
                    BoardWriter.AnonymousClass2.this.lambda$onConnectionStateChange$0(bluetoothGatt, i, i2);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onConnectionStateChange$0(BluetoothGatt bluetoothGatt, int i, int i2) {
            if (bluetoothGatt != BoardWriter.this.gatt) {
                return;
            }
            if (i != 0 || i2 == 0) {
                BoardWriter.this.finish("蓝牙连接已断开。若未收到保存确认，请重新写入。");
            } else if (i2 == 2 && !bluetoothGatt.discoverServices()) {
                BoardWriter.this.finish("无法读取板子的写入服务，请重试。");
            }
        }

        @Override // android.bluetooth.BluetoothGattCallback
        public void onServicesDiscovered(final BluetoothGatt bluetoothGatt, final int i) {
            BoardWriter.this.main.post(new Runnable() { // from class: local.phonemirror.viewer.BoardWriter$2$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    BoardWriter.AnonymousClass2.this.lambda$onServicesDiscovered$1(bluetoothGatt, i);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onServicesDiscovered$1(BluetoothGatt bluetoothGatt, int i) {
            if (bluetoothGatt != BoardWriter.this.gatt) {
                return;
            }
            BluetoothGattService service = bluetoothGatt.getService(BoardWriter.SERVICE);
            if (i == 0 && service != null) {
                BoardWriter boardWriter = BoardWriter.this;
                BluetoothGattCharacteristic characteristic = service.getCharacteristic(BoardWriter.DATA);
                boardWriter.data = characteristic;
                if (characteristic != null) {
                    BoardWriter boardWriter2 = BoardWriter.this;
                    BluetoothGattCharacteristic characteristic2 = service.getCharacteristic(BoardWriter.STATUS);
                    boardWriter2.status = characteristic2;
                    if (characteristic2 != null) {
                        BoardWriter.this.write(new byte[]{1, (byte) BoardWriter.this.bytes.length, (byte) (BoardWriter.this.bytes.length >> 8), BoardWriter.crc(BoardWriter.this.bytes)});
                        return;
                    }
                }
            }
            BoardWriter.this.finish("找不到写入服务，请确认第 2 块板已更新固件。");
        }

        @Override // android.bluetooth.BluetoothGattCallback
        public void onCharacteristicWrite(final BluetoothGatt bluetoothGatt, final BluetoothGattCharacteristic bluetoothGattCharacteristic, final int i) {
            BoardWriter.this.main.post(new Runnable() { // from class: local.phonemirror.viewer.BoardWriter$2$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    BoardWriter.AnonymousClass2.this.lambda$onCharacteristicWrite$2(bluetoothGatt, bluetoothGattCharacteristic, i);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onCharacteristicWrite$2(BluetoothGatt bluetoothGatt, BluetoothGattCharacteristic bluetoothGattCharacteristic, int i) {
            if (bluetoothGatt != BoardWriter.this.gatt || bluetoothGattCharacteristic != BoardWriter.this.data) {
                return;
            }
            if (i != 0) {
                BoardWriter.this.finish("发送配置失败，请重试。");
                return;
            }
            if (BoardWriter.this.offset == BoardWriter.this.bytes.length) {
                BoardWriter.this.read();
                return;
            }
            int iMin = Math.min(17, BoardWriter.this.bytes.length - BoardWriter.this.offset);
            byte[] bArr = new byte[iMin + 3];
            bArr[0] = 2;
            bArr[1] = (byte) BoardWriter.this.offset;
            bArr[2] = (byte) (BoardWriter.this.offset >> 8);
            System.arraycopy(BoardWriter.this.bytes, BoardWriter.this.offset, bArr, 3, iMin);
            BoardWriter.this.offset += iMin;
            BoardWriter.this.write(bArr);
        }

        @Override // android.bluetooth.BluetoothGattCallback
        public void onCharacteristicRead(final BluetoothGatt bluetoothGatt, final BluetoothGattCharacteristic bluetoothGattCharacteristic, final byte[] bArr, final int i) {
            BoardWriter.this.main.post(new Runnable() { // from class: local.phonemirror.viewer.BoardWriter$2$$ExternalSyntheticLambda3
                @Override // java.lang.Runnable
                public final void run() {
                    BoardWriter.AnonymousClass2.this.lambda$onCharacteristicRead$3(bluetoothGatt, bluetoothGattCharacteristic, i, bArr);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onCharacteristicRead$3(BluetoothGatt bluetoothGatt, BluetoothGattCharacteristic bluetoothGattCharacteristic, int i, byte[] bArr) {
            if (bluetoothGatt != BoardWriter.this.gatt || bluetoothGattCharacteristic != BoardWriter.this.status) {
                return;
            }
            if (i != 0 || bArr.length != 1) {
                BoardWriter.this.finish("无法读取保存结果，请重试。");
                return;
            }
            switch (bArr[0]) {
                case 2:
                    if (!BoardWriter.this.sent) {
                        BoardWriter.this.sent = true;
                        BoardWriter.this.feedback.accept("配置已传到板子。请短按一下第 2 块板的 BOOT 确认保存。", true);
                    }
                    Handler handler = BoardWriter.this.main;
                    final BoardWriter boardWriter = BoardWriter.this;
                    handler.postDelayed(new Runnable() { // from class: local.phonemirror.viewer.BoardWriter$2$$ExternalSyntheticLambda2
                        @Override // java.lang.Runnable
                        public final void run() {
                            boardWriter.read();
                        }
                    }, 450L);
                    break;
                case 3:
                    BoardWriter.this.finish("第 2 块板已确认保存，单机配置已生效。");
                    break;
                case 4:
                    BoardWriter.this.finish("板子没有保存配置。请检查固件和闪存，再重试。");
                    break;
                case 5:
                default:
                    BoardWriter.this.finish("板子没有接收完整配置，请重新长按 BOOT 后再试。");
                    break;
                case 6:
                    Handler handler2 = BoardWriter.this.main;
                    final BoardWriter boardWriter2 = BoardWriter.this;
                    handler2.postDelayed(new Runnable() { // from class: local.phonemirror.viewer.BoardWriter$2$$ExternalSyntheticLambda2
                        @Override // java.lang.Runnable
                        public final void run() {
                            boardWriter2.read();
                        }
                    }, 450L);
                    break;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void write(byte[] bArr) {
        if (this.gatt.writeCharacteristic(this.data, bArr, 2) != 0) {
            finish("手机无法发送蓝牙数据，请重试。");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void read() {
        if (this.gatt == null || this.gatt.readCharacteristic(this.status)) {
            return;
        }
        finish("无法读取板子的保存结果，请重试。");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static byte crc(byte[] bArr) {
        int i = 0;
        for (byte b : bArr) {
            i ^= b & 255;
            for (int i2 = 0; i2 < 8; i2++) {
                i = (((i & 128) == 0 ? 0 : 7) ^ (i << 1)) & 255;
            }
        }
        return (byte) i;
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

    /* JADX INFO: Access modifiers changed from: private */
    public void finish(String str) {
        close();
        this.feedback.accept(str, false);
    }

    @Override // java.lang.AutoCloseable
    public void close() {
        this.active = false;
        this.main.removeCallbacksAndMessages(null);
        stopScan();
        if (this.gatt != null) {
            BluetoothGatt bluetoothGatt = this.gatt;
            this.gatt = null;
            try {
                bluetoothGatt.disconnect();
            } catch (SecurityException e) {
            }
            try {
                bluetoothGatt.close();
            } catch (SecurityException e2) {
            }
        }
    }
}
