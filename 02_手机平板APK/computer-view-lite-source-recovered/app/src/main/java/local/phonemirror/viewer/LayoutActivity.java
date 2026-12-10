package local.phonemirror.viewer;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.function.IntPredicate;
import java.util.function.Predicate;
import org.json.JSONException;

/* JADX INFO: loaded from: classes.dex */
public final class LayoutActivity extends Activity {
    private static final int BG = -15854043;
    private static final int BLUETOOTH = 4;
    private static final String DRAFT = ".draft";
    private static final int EXPORT = 3;
    private static final int IMAGE = 2;
    private static final int IMPORT = 1;
    private static final int INK = -1380101;
    private static final int MUTED = -5916460;
    private static final ExecutorService io = Executors.newSingleThreadExecutor();
    private Button boardButton;
    private TextView boardStatus;
    private LayoutCanvas canvas;
    private TextView description;
    private boolean destroyed;
    private boolean editCameraStart;
    private LayoutFiles files;
    private Keymap map;
    private byte[] pending;
    private Bitmap picture;
    private TextView status;
    private int tab;
    private LinearLayout tools;
    private boolean working;
    private BoardWriter writer;
    private boolean writing;
    private String name = "未命名配置";
    private int selected = -1;

    @Override // android.app.Activity
    public void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        this.files = new LayoutFiles(new File(getFilesDir(), "keymaps"), getContentResolver());
        this.writer = new BoardWriter(this, new BiConsumer() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda45
            @Override // java.util.function.BiConsumer
            public final void accept(Object obj, Object obj2) {
                LayoutActivity.this.lambda$onCreate$0((String) obj, (Boolean) obj2);
            }
        });
        if (bundle != null) {
            this.name = bundle.getString("name", this.name);
            this.tab = bundle.getInt("tab");
            this.selected = bundle.getInt("selected", -1);
        } else {
            this.name = getPreferences(0).getString("layout-name", this.name);
        }
        build();
        loadAsync(new Callable() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda46
            @Override // java.util.concurrent.Callable
            public final Object call() throws Exception {
                return LayoutActivity.this.lambda$onCreate$1();
            }
        }, this.name);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0(String str, Boolean bool) {
        this.writing = bool.booleanValue();
        setEditingEnabled(!bool.booleanValue());
        this.boardButton.setText(bool.booleanValue() ? "取消蓝牙写入" : "写入第 2 块板");
        this.boardStatus.setText(str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ Keymap lambda$onCreate$1() throws Exception {
        if (this.files.exists(DRAFT)) {
            return this.files.load(DRAFT);
        }
        return null;
    }

    private int dp(int i) {
        return Math.round(i * getResources().getDisplayMetrics().density);
    }

    private LinearLayout column() {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(IMPORT);
        return linearLayout;
    }

    private TextView text(String str, int i, int i2) {
        TextView textView = new TextView(this);
        textView.setText(str);
        textView.setTextSize(i);
        textView.setTextColor(i2);
        return textView;
    }

    private Button button(LinearLayout linearLayout, String str, final Runnable runnable) {
        Button button = new Button(this);
        button.setText(str);
        button.setAllCaps(false);
        button.setOnClickListener(new View.OnClickListener() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                runnable.run();
            }
        });
        linearLayout.addView(button);
        return button;
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: feedback, reason: merged with bridge method [inline-methods] */
    public void lambda$task$58(String str) {
        this.status.setText(str);
    }

    private void build() {
        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        scrollView.setBackgroundColor(BG);
        LinearLayout linearLayoutColumn = column();
        linearLayoutColumn.setPadding(dp(14), dp(10), dp(14), dp(14));
        scrollView.addView(linearLayoutColumn);
        linearLayoutColumn.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda6
            @Override // android.view.View.OnApplyWindowInsetsListener
            public final WindowInsets onApplyWindowInsets(View view, WindowInsets windowInsets) {
                return LayoutActivity.this.lambda$build$3(view, windowInsets);
            }
        });
        setContentView(scrollView);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayoutColumn.addView(linearLayout);
        button(linearLayout, "返回", new Runnable() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda7
            @Override // java.lang.Runnable
            public final void run() {
                LayoutActivity.this.finish();
            }
        });
        TextView textViewText = text("  单机映射", 24, INK);
        textViewText.setTypeface(Typeface.DEFAULT, IMPORT);
        linearLayout.addView(textViewText);
        this.description = text("从截图新建，或者打开已有的映射 JSON。", 14, MUTED);
        linearLayoutColumn.addView(this.description);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayoutColumn.addView(linearLayout2);
        compact(linearLayout2, "打开", new Runnable() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda8
            @Override // java.lang.Runnable
            public final void run() {
                LayoutActivity.this.openMenu();
            }
        });
        compact(linearLayout2, "导入截图", new Runnable() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda9
            @Override // java.lang.Runnable
            public final void run() {
                LayoutActivity.this.lambda$build$4();
            }
        });
        compact(linearLayout2, "保存 / 导出", new Runnable() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda10
            @Override // java.lang.Runnable
            public final void run() {
                LayoutActivity.this.saveMenu();
            }
        });
        this.status = text("先截一张游戏画面，再点「导入截图」。", 14, MUTED);
        this.status.setAccessibilityLiveRegion(IMPORT);
        linearLayoutColumn.addView(this.status);
        LinearLayout linearLayout3 = new LinearLayout(this);
        int i = getResources().getConfiguration().screenWidthDp >= 760 ? IMPORT : 0;
        linearLayout3.setOrientation(i ^ IMPORT);
        linearLayoutColumn.addView(linearLayout3);
        this.canvas = new LayoutCanvas(this, new Runnable() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda11
            @Override // java.lang.Runnable
            public final void run() {
                LayoutActivity.this.changed();
            }
        });
        linearLayout3.addView(this.canvas, i != 0 ? new LinearLayout.LayoutParams(0, dp(440), 1.0f) : new LinearLayout.LayoutParams(-1, dp(getResources().getConfiguration().screenHeightDp < 470 ? 210 : 325)));
        LinearLayout linearLayoutColumn2 = column();
        if (i != 0) {
            linearLayoutColumn2.setPadding(dp(12), 0, 0, 0);
        }
        linearLayout3.addView(linearLayoutColumn2, new LinearLayout.LayoutParams(i != 0 ? dp(330) : -1, -2));
        LinearLayout linearLayout4 = new LinearLayout(this);
        linearLayoutColumn2.addView(linearLayout4);
        compact(linearLayout4, "摇杆", new Runnable() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda12
            @Override // java.lang.Runnable
            public final void run() {
                LayoutActivity.this.lambda$build$5();
            }
        });
        compact(linearLayout4, "视角", new Runnable() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda13
            @Override // java.lang.Runnable
            public final void run() {
                LayoutActivity.this.lambda$build$6();
            }
        });
        compact(linearLayout4, "动作", new Runnable() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda14
            @Override // java.lang.Runnable
            public final void run() {
                LayoutActivity.this.lambda$build$7();
            }
        });
        this.tools = column();
        linearLayoutColumn2.addView(this.tools);
        this.boardButton = button(linearLayoutColumn2, "写入第 2 块板", new Runnable() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda15
            @Override // java.lang.Runnable
            public final void run() {
                LayoutActivity.this.startWrite();
            }
        });
        this.boardStatus = text("", 14, MUTED);
        this.boardStatus.setAccessibilityLiveRegion(IMPORT);
        linearLayoutColumn2.addView(this.boardStatus);
        refresh();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ WindowInsets lambda$build$3(View view, WindowInsets windowInsets) {
        Insets insets = windowInsets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
        view.setPadding(dp(14) + insets.left, dp(10) + insets.top, dp(14) + insets.right, dp(14) + insets.bottom);
        return windowInsets;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$build$4() {
        choose(IMAGE, "image/*");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$build$5() {
        tool(0);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$build$6() {
        tool(IMPORT);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$build$7() {
        tool(IMAGE);
    }

    private void compact(LinearLayout linearLayout, String str, Runnable runnable) {
        button(linearLayout, str, runnable).setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1.0f));
    }

    private void tool(int i) {
        if (this.working || this.writing) {
            return;
        }
        this.tab = i;
        refresh();
    }

    private void refresh() {
        String str;
        this.tools.removeAllViews();
        this.boardButton.setEnabled(this.map != null);
        if (this.map == null) {
            this.canvas.model(null, this.picture);
            this.canvas.tool(this.tab, this.selected);
            this.description.setText(this.name + "  ·  尚未创建布局");
            this.tools.addView(text("请先导入游戏截图或打开已有映射 JSON，再开始编辑。", 14, MUTED));
            return;
        }
        if (this.selected >= this.map.actions.size()) {
            this.selected = -1;
        }
        this.canvas.model(this.map, this.picture);
        this.canvas.tool((this.tab == IMPORT && this.editCameraStart) ? EXPORT : this.tab, this.selected);
        this.description.setText(this.name + "  ·  " + this.map.width + " × " + this.map.height);
        button(this.tools, "触控方向：" + String.valueOf(this.map.rotation < 0 ? "未设置" : Integer.valueOf(this.map.rotation)), new Runnable() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda16
            @Override // java.lang.Runnable
            public final void run() {
                LayoutActivity.this.rotation();
            }
        });
        switch (this.tab) {
            case 0:
                this.tools.addView(text("摇杆 · 在画面上点按或拖动以放置中心", 14, INK));
                LinearLayout linearLayout = new LinearLayout(this);
                this.tools.addView(linearLayout);
                String[] strArr = {"上", "左", "下", "右"};
                for (int i = 0; i < BLUETOOTH; i += IMPORT) {
                    final int directionIndex = i;
                    compact(linearLayout, strArr[directionIndex] + " " + this.map.directions[directionIndex], new Runnable() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda22
                        @Override // java.lang.Runnable
                        public final void run() {
                            LayoutActivity.this.lambda$refresh$8(directionIndex);
                        }
                    });
                }
                button(this.tools, "摇杆半径（%） · " + readable(this.map.radius * 100.0d), new Runnable() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda23
                    @Override // java.lang.Runnable
                    public final void run() {
                        LayoutActivity.this.lambda$refresh$10();
                    }
                });
                button(this.tools, "奔跑键 · " + this.map.sprintKey, new Runnable() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda24
                    @Override // java.lang.Runnable
                    public final void run() {
                        LayoutActivity.this.lambda$refresh$11();
                    }
                });
                button(this.tools, "奔跑额外距离（%） · " + readable(this.map.sprintExtra * 100.0d), new Runnable() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda25
                    @Override // java.lang.Runnable
                    public final void run() {
                        LayoutActivity.this.lambda$refresh$13();
                    }
                });
                break;
            case IMPORT /* 1 */:
                LinearLayout linearLayout2 = new LinearLayout(this);
                this.tools.addView(linearLayout2);
                compact(linearLayout2, this.editCameraStart ? "滑动边界" : "✓ 滑动边界", new Runnable() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda26
                    @Override // java.lang.Runnable
                    public final void run() {
                        LayoutActivity.this.lambda$refresh$14();
                    }
                });
                String cameraStartLabel = "随机起点范围";
                compact(linearLayout2, this.editCameraStart ? "✓ " + cameraStartLabel : cameraStartLabel, new Runnable() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda27
                    @Override // java.lang.Runnable
                    public final void run() {
                        LayoutActivity.this.lambda$refresh$15();
                    }
                });
                LinearLayout linearLayout3 = this.tools;
                str = this.editCameraStart
                        ? "在蓝框内拖出黄色起点范围。普通视角每次开始滑动时会在黄框内随机选点。"
                        : "在画面上拖出蓝框，限定普通视角滑动的边界。自由视角在动作页单独设置。";
                linearLayout3.addView(text(str, 14, INK));
                if (this.editCameraStart && this.map.cameraStart != null) {
                    button(this.tools, "恢复固定中心", new Runnable() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda28
                        @Override // java.lang.Runnable
                        public final void run() {
                            LayoutActivity.this.lambda$refresh$16();
                        }
                    });
                }
                button(this.tools, "水平灵敏度 · " + readable(this.map.gainX), new Runnable() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda29
                    @Override // java.lang.Runnable
                    public final void run() {
                        LayoutActivity.this.lambda$refresh$18();
                    }
                });
                button(this.tools, "垂直灵敏度 · " + readable(this.map.gainY), new Runnable() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda30
                    @Override // java.lang.Runnable
                    public final void run() {
                        LayoutActivity.this.lambda$refresh$20();
                    }
                });
                break;
            case IMAGE /* 2 */:
                this.tools.addView(text("动作 · 选择按键后，在画面上点按放置中心。自由视角按住键后从该中心随鼠标拖动，松键抬起；可添加多个。", 14, INK));
                for (String key : this.map.freeLookKeys) {
                    if (this.map.actions.stream().noneMatch(action -> action.key.equals(key))) {
                        this.tools.addView(text("旧配置的自由视角键「" + key + "」尚无中心，请通过‘添加自由视角’选择该键并放置。", 14, INK));
                    }
                }
                button(this.tools, (this.selected < 0 ? new StringBuilder().append("选取动作（").append(this.map.actions.size()).append("）") : new StringBuilder().append("当前动作：").append(this.map.actions.get(this.selected).key)).toString(), new Runnable() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda17
                    @Override // java.lang.Runnable
                    public final void run() {
                        LayoutActivity.this.selectAction();
                    }
                });
                LinearLayout linearLayout4 = new LinearLayout(this);
                this.tools.addView(linearLayout4);
                compact(linearLayout4, "添加点击", new Runnable() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda18
                    @Override // java.lang.Runnable
                    public final void run() {
                        LayoutActivity.this.lambda$refresh$21();
                    }
                });
                button(this.tools, "添加自由视角", () -> addFreeLook());
                if (this.selected >= 0) {
                    Keymap.Action selectedAction = this.map.actions.get(this.selected);
                    button(this.tools, "类型 · " + (this.map.isFreeLook(selectedAction) ? "自由视角" : "普通点击"), () -> chooseActionType());
                    button(this.tools, (this.map.isFreeLook(selectedAction) ? "拖动半径 · " : "点击范围 · ") + readable(selectedAction.radiusMm) + " mm", new Runnable() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda19
                        @Override // java.lang.Runnable
                        public final void run() {
                            LayoutActivity.this.lambda$refresh$23();
                        }
                    });
                    compact(linearLayout4, "改键", new Runnable() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda20
                        @Override // java.lang.Runnable
                        public final void run() {
                            LayoutActivity.this.lambda$refresh$24();
                        }
                    });
                    compact(linearLayout4, "删除", new Runnable() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda21
                        @Override // java.lang.Runnable
                        public final void run() {
                            LayoutActivity.this.lambda$refresh$26();
                        }
                    });
                }
                break;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refresh$8(int i) {
        chooseKey(i, -1);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refresh$10() {
        number("摇杆半径（%）", this.map.radius * 100.0d, 0.5d, 45.0d, new DoubleConsumer() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda33
            @Override // java.util.function.DoubleConsumer
            public final void accept(double d) {
                LayoutActivity.this.lambda$refresh$9(d);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refresh$9(double d) {
        this.map.radius = d / 100.0d;
        double dMin = this.map.radius * ((double) Math.min(this.map.width, this.map.height));
        this.map.x = Math.max(dMin / ((double) this.map.width), Math.min(1.0d - (dMin / ((double) this.map.width)), this.map.x));
        this.map.y = Math.max(dMin / ((double) this.map.height), Math.min(1.0d - (dMin / ((double) this.map.height)), this.map.y));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refresh$13() {
        number("奔跑额外距离（%）", this.map.sprintExtra * 100.0d, 0.0d, 100.0d, new DoubleConsumer() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda36
            @Override // java.util.function.DoubleConsumer
            public final void accept(double d) {
                LayoutActivity.this.lambda$refresh$12(d);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refresh$12(double d) {
        this.map.sprintExtra = d / 100.0d;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refresh$14() {
        editCameraStart(false);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refresh$15() {
        editCameraStart(true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refresh$16() {
        this.map.cameraStart = null;
        changed();
        refresh();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refresh$17(double d) {
        this.map.gainX = d;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refresh$18() {
        number("水平灵敏度", this.map.gainX, 0.1d, 8.0d, new DoubleConsumer() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda60
            @Override // java.util.function.DoubleConsumer
            public final void accept(double d) {
                LayoutActivity.this.lambda$refresh$17(d);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refresh$19(double d) {
        this.map.gainY = d;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refresh$20() {
        number("垂直灵敏度", this.map.gainY, 0.1d, 8.0d, new DoubleConsumer() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda41
            @Override // java.util.function.DoubleConsumer
            public final void accept(double d) {
                LayoutActivity.this.lambda$refresh$19(d);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refresh$21() {
        chooseKey(-1, -1);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refresh$23() {
        boolean freeLook = this.map.isFreeLook(this.map.actions.get(this.selected));
        number(freeLook ? "拖动半径（毫米，0=屏幕短边10%）" : "点击范围半径（毫米，0=单点）", this.map.actions.get(this.selected).radiusMm, 0.0d, freeLook ? 100.0d : 10.0d, new DoubleConsumer() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda70
            @Override // java.util.function.DoubleConsumer
            public final void accept(double d) {
                LayoutActivity.this.lambda$refresh$22(d);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refresh$22(double d) {
        this.map.actions.get(this.selected).radiusMm = d;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refresh$24() {
        chooseKey(-1, this.selected);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refresh$26() {
        new AlertDialog.Builder(this).setTitle("删除选中动作？").setMessage("将从当前草稿移除「" + this.map.actions.get(this.selected).key + "」。已保存文件不受影响。").setNegativeButton("取消", (DialogInterface.OnClickListener) null).setPositiveButton("删除", new DialogInterface.OnClickListener() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda64
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                LayoutActivity.this.lambda$refresh$25(dialogInterface, i);
            }
        }).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refresh$25(DialogInterface dialogInterface, int i) {
        this.map.freeLookKeys.remove(this.map.actions.get(this.selected).key);
        this.map.actions.remove(this.selected);
        this.selected = -1;
        changed();
        refresh();
    }

    private void editCameraStart(boolean z) {
        this.editCameraStart = z;
        refresh();
    }

    private static String readable(double d) {
        return BigDecimal.valueOf(d).setScale(EXPORT, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void rotation() {
        new AlertDialog.Builder(this).setTitle("触控方向").setSingleChoiceItems(new String[]{"未指定", "0 · 竖屏", "1 · 横屏", "2 · 倒置", "3 · 横屏反向"}, this.map.rotation + IMPORT, new DialogInterface.OnClickListener() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda40
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                LayoutActivity.this.lambda$rotation$27(dialogInterface, i);
            }
        }).setNegativeButton("取消", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$rotation$27(DialogInterface dialogInterface, int i) {
        this.map.rotation = i - 1;
        dialogInterface.dismiss();
        changed();
        refresh();
    }

    private void number(String str, double d, final double d2, final double d3, final DoubleConsumer doubleConsumer) {
        final EditText editText = new EditText(this);
        editText.setInputType(8194);
        editText.setText(readable(d));
        editText.selectAll();
        final AlertDialog alertDialogShow = new AlertDialog.Builder(this).setTitle(str).setMessage(readable(d2) + "–" + readable(d3)).setView(editText).setNegativeButton("取消", (DialogInterface.OnClickListener) null).setPositiveButton("确定", (DialogInterface.OnClickListener) null).show();
        alertDialogShow.getButton(-1).setOnClickListener(new View.OnClickListener() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda50
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                LayoutActivity.this.lambda$number$28(editText, d2, d3, doubleConsumer, alertDialogShow, view);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$number$28(EditText editText, double d, double d2, DoubleConsumer doubleConsumer, AlertDialog alertDialog, View view) {
        double d3;
        try {
            d3 = Double.parseDouble(editText.getText().toString());
        } catch (NumberFormatException e) {
            d3 = Double.NaN;
        }
        if (d3 < d || d3 > d2) {
            editText.setError("请输入范围内的数字。");
            return;
        }
        doubleConsumer.accept(d3);
        changed();
        refresh();
        alertDialog.dismiss();
    }

    static /* synthetic */ String[] lambda$selectAction$30(int i) {
        return new String[i];
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void selectAction() {
        String[] strArr = (String[]) this.map.actions.stream().map(new Function() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda37
            @Override // java.util.function.Function
            public final Object apply(Object obj) {
                Keymap.Action action = (Keymap.Action) obj;
                return action.key + (LayoutActivity.this.map.isFreeLook(action) ? " · 自由视角" : " · 点击");
            }
        }).toArray(new IntFunction() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda38
            @Override // java.util.function.IntFunction
            public final Object apply(int i) {
                return LayoutActivity.lambda$selectAction$30(i);
            }
        });
        if (strArr.length == 0) {
            lambda$task$58("请先添加动作点。");
        } else {
            new AlertDialog.Builder(this).setTitle("选择动作").setItems(strArr, new DialogInterface.OnClickListener() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda39
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    LayoutActivity.this.lambda$selectAction$31(dialogInterface, i);
                }
            }).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$selectAction$31(DialogInterface dialogInterface, int i) {
        this.selected = i;
        refresh();
    }

    private static String[] keyChoiceLabels(java.util.List<?> keys) {
        String[] labels = new String[keys.size()];
        for (int index = 0; index < keys.size(); index++) {
            String key = (String) keys.get(index);
            labels[index] = "MouseMiddle".equals(key) ? "MouseMiddle · 鼠标中键（按下滚轮）" : key;
        }
        return labels;
    }

    private void chooseKey(final int i, final int i2) {
        final ArrayList arrayList = new ArrayList(Keymap.KEYS.keySet());
        if (i >= 0) {
            arrayList.removeIf(new Predicate() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda3
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return ((String) obj).startsWith("Mouse");
                }
            });
        }
        for (int i3 = 0; i3 < BLUETOOTH; i3 += IMPORT) {
            if (i3 != i) {
                arrayList.remove(this.map.directions[i3]);
            }
        }
        boolean editingFreeLook = i2 >= 0 && this.map.isFreeLook(this.map.actions.get(i2));
        for (String key : this.map.freeLookKeys) {
            if (i2 < 0 || !this.map.actions.get(i2).key.equals(key)) arrayList.remove(key);
        }
        if (editingFreeLook) {
            arrayList.remove(this.map.sprintKey);
            arrayList.remove(this.map.medicineWheelKey);
            for (int index = 0; index < this.map.actions.size(); index++) {
                if (index != i2) arrayList.remove(this.map.actions.get(index).key);
            }
        }
        if (arrayList.isEmpty()) {
            lambda$task$58("没有可用按键，请先删除一个动作。");
        } else {
            new AlertDialog.Builder(this).setTitle("选择按键").setItems(keyChoiceLabels(arrayList), new DialogInterface.OnClickListener() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda4
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i4) {
                    LayoutActivity.this.lambda$chooseKey$33(arrayList, i, i2, dialogInterface, i4);
                }
            }).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$chooseKey$33(ArrayList arrayList, int i, int i2, DialogInterface dialogInterface, int i3) {
        String str = (String) arrayList.get(i3);
        if (i >= 0) {
            this.map.directions[i] = str;
        } else if (i2 >= 0) {
            Keymap.Action action = this.map.actions.get(i2);
            if (this.map.freeLookKeys.remove(action.key)) this.map.freeLookKeys.add(str);
            action.key = str;
        } else {
            this.selected = this.map.actions.size();
            this.map.actions.add(new Keymap.Action(str, 0.8d, 0.8d));
        }
        changed();
        refresh();
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: chooseSprintKey, reason: merged with bridge method [inline-methods] */
    public void lambda$refresh$11() {
        final ArrayList arrayList = new ArrayList(Keymap.KEYS.keySet());
        arrayList.removeIf(new Predicate() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda67
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return ((String) obj).startsWith("Mouse");
            }
        });
        String[] strArr = this.map.directions;
        int length = strArr.length;
        for (int i = 0; i < length; i += IMPORT) {
            arrayList.remove(strArr[i]);
        }
        arrayList.removeAll(this.map.freeLookKeys);
        new AlertDialog.Builder(this).setTitle("选择奔跑键").setItems((CharSequence[]) arrayList.toArray(new String[0]), new DialogInterface.OnClickListener() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda68
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i2) {
                LayoutActivity.this.lambda$chooseSprintKey$35(arrayList, dialogInterface, i2);
            }
        }).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$chooseSprintKey$35(ArrayList arrayList, DialogInterface dialogInterface, int i) {
        this.map.sprintKey = (String) arrayList.get(i);
        changed();
        refresh();
    }

    private void chooseMedicineWheelKey() {
        final ArrayList<String> keys = new ArrayList<>(Keymap.KEYS.keySet());
        keys.removeIf(name -> name.startsWith("Mouse") || name.equals(this.map.sprintKey)
                || "Escape".equals(name) || "`".equals(name));
        for (String direction : this.map.directions) {
            keys.remove(direction);
        }
        if (keys.isEmpty()) {
            lambda$task$58("没有可用按键，请先更改奔跑键或摇杆方向键。");
            return;
        }
        final ArrayList<String> choices = new ArrayList<>();
        choices.add("不启用药品轮盘");
        choices.addAll(keys);
        new AlertDialog.Builder(this).setTitle("选择药品轮盘触发键").setItems((CharSequence[]) choices.toArray(new String[0]), new DialogInterface.OnClickListener() {
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialog, int index) {
                LayoutActivity.this.map.medicineWheelKey = index == 0 ? "" : choices.get(index);
                LayoutActivity.this.changed();
                LayoutActivity.this.refresh();
            }
        }).setNegativeButton("关闭", null).show();
    }

    private boolean freeLookKeyAvailable(String key, Keymap.Action self) {
        if (key.equals(this.map.sprintKey) || key.equals(this.map.medicineWheelKey)) return false;
        for (String direction : this.map.directions) if (key.equals(direction)) return false;
        for (Keymap.Action action : this.map.actions) {
            if (action != self && action.key.equals(key)) return false;
        }
        return true;
    }

    private void addFreeLook() {
        final ArrayList<String> keys = new ArrayList<>();
        for (String key : Keymap.KEYS.keySet()) {
            if (freeLookKeyAvailable(key, null)
                    && (this.map.freeLookKeys.contains(key) || this.map.freeLookKeys.size() < 8)) keys.add(key);
        }
        if (keys.isEmpty()) {
            lambda$task$58("最多添加 8 个自由视角；每个按键需要一个独立中心，请先删除或更改已有动作。");
            return;
        }
        new AlertDialog.Builder(this).setTitle("添加自由视角 · 选择按住的键")
                .setItems(keyChoiceLabels(keys), (dialog, index) -> {
                    String key = keys.get(index);
                    if (!this.map.freeLookKeys.contains(key)) this.map.freeLookKeys.add(key);
                    this.selected = this.map.actions.size();
                    this.map.actions.add(new Keymap.Action(key, 0.8d, 0.8d, 15.0d));
                    changed();
                    refresh();
                    lambda$task$58("请在截图上点按游戏的自由视角按钮，设置这个键的中心位置，再保存并写入板 2。");
                }).setNegativeButton("取消", null).show();
    }

    private void chooseActionType() {
        final Keymap.Action action = this.map.actions.get(this.selected);
        new AlertDialog.Builder(this).setTitle("动作类型")
                .setSingleChoiceItems(new String[]{"普通点击", "自由视角（按住拖动）"}, this.map.isFreeLook(action) ? 1 : 0,
                        (dialog, which) -> {
                            if (which == 1 && !this.map.isFreeLook(action)) {
                                if (!freeLookKeyAvailable(action.key, action) || this.map.freeLookKeys.size() >= 8) {
                                    lambda$task$58("这个键已用于其他动作、方向或奔跑，或自由视角已达 8 个。请先改键。");
                                    dialog.dismiss();
                                    return;
                                }
                                this.map.freeLookKeys.add(action.key);
                                action.radiusMm = 15.0d;
                            } else if (which == 0 && this.map.freeLookKeys.remove(action.key)) {
                                action.radiusMm = 3.0d;
                            }
                            dialog.dismiss();
                            changed();
                            refresh();
                        }).setNegativeButton("取消", null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void changed() {
        lambda$task$58("草稿已修改。选择「保存 / 导出」可保留一份配置。");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void openMenu() {
        if (this.working || this.writing) {
            return;
        }
        final String[] strArrNames = this.files.names();
        String[] strArr = new String[strArrNames.length + IMPORT];
        strArr[0] = "从文件导入 JSON";
        System.arraycopy(strArrNames, 0, strArr, IMPORT, strArrNames.length);
        new AlertDialog.Builder(this).setTitle("打开映射配置").setItems(strArr, new DialogInterface.OnClickListener() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda32
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                LayoutActivity.this.lambda$openMenu$40(strArrNames, dialogInterface, i);
            }
        }).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$openMenu$36() {
        choose(IMPORT, "*/*");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ Keymap lambda$openMenu$37(String[] strArr, int i) throws Exception {
        return this.files.load(strArr[i - 1]);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$openMenu$38(final String[] strArr, final int i) {
        loadAsync(new Callable() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda44
            @Override // java.util.concurrent.Callable
            public final Object call() throws Exception {
                return LayoutActivity.this.lambda$openMenu$37(strArr, i);
            }
        }, strArr[i - 1]);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$openMenu$40(final String[] strArr, DialogInterface dialogInterface, final int i) {
        final Runnable runnable = i == 0 ? new Runnable() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda57
            @Override // java.lang.Runnable
            public final void run() {
                LayoutActivity.this.lambda$openMenu$36();
            }
        } : new Runnable() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda58
            @Override // java.lang.Runnable
            public final void run() {
                LayoutActivity.this.lambda$openMenu$38(strArr, i);
            }
        };
        if (this.map != null) {
            new AlertDialog.Builder(this).setTitle("打开另一份配置？").setMessage("会替换当前草稿。若要保留当前修改，请先保存。").setNegativeButton("取消", (DialogInterface.OnClickListener) null).setPositiveButton("继续", new DialogInterface.OnClickListener() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda59
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface2, int i2) {
                    runnable.run();
                }
            }).show();
        } else {
            runnable.run();
        }
    }

    private void choose(int i, String str) {
        String str2;
        if (this.working || this.writing) {
            return;
        }
        Intent intent = new Intent(i == EXPORT ? "android.intent.action.CREATE_DOCUMENT" : "android.intent.action.OPEN_DOCUMENT");
        intent.addCategory("android.intent.category.OPENABLE");
        intent.setType(str);
        if (i == EXPORT) {
            if (this.name.endsWith(".json")) {
                str2 = this.name;
            } else {
                str2 = this.name + ".json";
            }
            intent.putExtra("android.intent.extra.TITLE", str2);
        }
        startActivityForResult(intent, i);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void saveMenu() {
        if (this.map == null) {
            lambda$task$58("请先打开配置或导入截图。");
        } else {
            if (this.working || this.writing) {
                return;
            }
            new AlertDialog.Builder(this).setTitle("保存映射").setItems(new String[]{"在此设备保存一份", "导出 JSON 文件"}, new DialogInterface.OnClickListener() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda63
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    LayoutActivity.this.lambda$saveMenu$41(dialogInterface, i);
                }
            }).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$saveMenu$41(DialogInterface dialogInterface, int i) {
        if (i == 0) {
            saveName();
        } else {
            choose(EXPORT, "application/json");
        }
    }

    private void saveName() {
        final EditText editText = new EditText(this);
        editText.setSingleLine();
        editText.setText(this.name.replaceFirst("[.]json$", ""));
        editText.selectAll();
        final AlertDialog alertDialogShow = new AlertDialog.Builder(this).setTitle("配置名称").setView(editText).setNegativeButton("取消", (DialogInterface.OnClickListener) null).setPositiveButton("保存", (DialogInterface.OnClickListener) null).show();
        alertDialogShow.getButton(-1).setOnClickListener(new View.OnClickListener() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda71
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                LayoutActivity.this.lambda$saveName$46(editText, alertDialogShow, view);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$saveName$46(EditText editText, AlertDialog alertDialog, View view) {
        String strTrim = editText.getText().toString().trim();
        if (strTrim.isEmpty() || strTrim.length() > 60 || strTrim.startsWith(".") || strTrim.indexOf(47) >= 0 || strTrim.indexOf(92) >= 0 || strTrim.codePoints().anyMatch(new IntPredicate() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda47
            @Override // java.util.function.IntPredicate
            public final boolean test(int i) {
                return Character.isISOControl(i);
            }
        })) {
            editText.setError("请输入 1–60 个字符，不能使用斜杠或以点开头。");
            return;
        }
        if (!strTrim.endsWith(".json")) {
            strTrim = strTrim + ".json";
        }
        final String fileName = strTrim;
        alertDialog.dismiss();
        final Runnable runnable = new Runnable() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda48
            @Override // java.lang.Runnable
            public final void run() {
                LayoutActivity.this.lambda$saveName$44(fileName);
            }
        };
        if (this.files.exists(fileName)) {
            new AlertDialog.Builder(this).setTitle("覆盖已保存的配置？").setMessage("「" + fileName + "」将被当前草稿替换。").setNegativeButton("取消", (DialogInterface.OnClickListener) null).setPositiveButton("覆盖", new DialogInterface.OnClickListener() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda49
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    runnable.run();
                }
            }).show();
        } else {
            runnable.run();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$saveName$44(final String str) {
        final Keymap keymapCopy = this.map.copy();
        task("正在保存配置…", new Callable() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda34
            @Override // java.util.concurrent.Callable
            public final Object call() throws Exception {
                return LayoutActivity.this.lambda$saveName$42(str, keymapCopy);
            }
        }, new Consumer() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda35
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                LayoutActivity.this.lambda$saveName$43((String) obj);
            }
        }, "无法保存，请检查设备存储。");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ String lambda$saveName$42(String str, Keymap keymap) throws Exception {
        this.files.save(str, keymap);
        return str;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$saveName$43(String str) {
        this.name = str;
        refresh();
        lambda$task$58("已保存：" + str);
        persistDraft();
    }

    @Override // android.app.Activity
    protected void onActivityResult(int i, int i2, Intent intent) {
        super.onActivityResult(i, i2, intent);
        if (i2 != -1 || intent == null || intent.getData() == null) {
            return;
        }
        final Uri data = intent.getData();
        if (i != IMPORT) {
            if (i != IMAGE) {
                if (i == EXPORT && this.map != null) {
                    final Keymap keymapCopy = this.map.copy();
                    task("正在导出…", new Callable() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda54
                        @Override // java.util.concurrent.Callable
                        public final Object call() throws Exception {
                            return LayoutActivity.this.lambda$onActivityResult$52(data, keymapCopy);
                        }
                    }, new Consumer() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda55
                        @Override // java.util.function.Consumer
                        public final void accept(Object obj) {
                            LayoutActivity.this.lambda$onActivityResult$53((Boolean) obj);
                        }
                    }, "无法写入所选位置，请更换保存位置。");
                    return;
                }
                return;
            }
            task("正在读取截图…", new Callable() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda52
                @Override // java.util.concurrent.Callable
                public final Object call() throws Exception {
                    return LayoutActivity.this.lambda$onActivityResult$48(data);
                }
            }, new Consumer() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda53
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    LayoutActivity.this.lambda$onActivityResult$51((LayoutFiles.Screenshot) obj);
                }
            }, "无法读取截图。请另选一张 PNG 或 JPEG。");
            return;
        }
        loadAsync(new Callable() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda51
            @Override // java.util.concurrent.Callable
            public final Object call() throws Exception {
                return LayoutActivity.this.lambda$onActivityResult$47(data);
            }
        }, "导入的配置");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ Keymap lambda$onActivityResult$47(Uri uri) throws Exception {
        return this.files.read(uri);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ LayoutFiles.Screenshot lambda$onActivityResult$48(Uri uri) throws Exception {
        return this.files.image(uri);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onActivityResult$51(final LayoutFiles.Screenshot screenshot) {
        if (this.map != null) {
            new AlertDialog.Builder(this).setTitle("如何使用这张截图？").setMessage("保留当前布局适合换底图或改成平板布局；新建会替换当前草稿，已保存文件不受影响。").setNegativeButton("取消", (DialogInterface.OnClickListener) null).setNeutralButton("新建布局", new DialogInterface.OnClickListener() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda65
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    LayoutActivity.this.lambda$onActivityResult$49(screenshot, dialogInterface, i);
                }
            }).setPositiveButton("保留当前布局", new DialogInterface.OnClickListener() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda66
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    LayoutActivity.this.lambda$onActivityResult$50(screenshot, dialogInterface, i);
                }
            }).show();
        } else {
            useImage(screenshot, true);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onActivityResult$49(LayoutFiles.Screenshot screenshot, DialogInterface dialogInterface, int i) {
        useImage(screenshot, true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onActivityResult$50(LayoutFiles.Screenshot screenshot, DialogInterface dialogInterface, int i) {
        useImage(screenshot, false);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ Boolean lambda$onActivityResult$52(Uri uri, Keymap keymap) throws Exception {
        this.files.export(uri, keymap);
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onActivityResult$53(Boolean bool) {
        lambda$task$58("已导出 JSON，可在电脑工作台打开。");
    }

    private void useImage(LayoutFiles.Screenshot screenshot, boolean z) {
        int width = screenshot.bitmap().getWidth();
        int height = screenshot.bitmap().getHeight();
        if (z) {
            this.map = new Keymap(width, height);
            this.name = "未命名配置";
            this.selected = -1;
        } else {
            if ((width > height) != (this.map.width > this.map.height)) {
                this.map.rotation = -1;
            }
            this.map.width = width;
            this.map.height = height;
            double dMin = this.map.radius * ((double) Math.min(width, height));
            double d = dMin / ((double) width);
            this.map.x = Math.max(d, Math.min(1.0d - d, this.map.x));
            double d2 = dMin / ((double) height);
            this.map.y = Math.max(d2, Math.min(1.0d - d2, this.map.y));
        }
        float f = getResources().getDisplayMetrics().xdpi;
        if (f >= 72.0f) {
            this.map.displayDpi = f;
        }
        this.map.screenshot = screenshot.encoded();
        this.picture = screenshot.bitmap();
        refresh();
        lambda$task$58("截图已更新。请检查落点与触控方向，再保存或写入板子。");
        persistDraft();
    }

    /* JADX INFO: Access modifiers changed from: private */
    static final class Loaded {
        private final Keymap map;
        private final Bitmap preview;

        private /* synthetic */ boolean $record$equals(Object obj) {
            if (!(obj instanceof Loaded)) {
                return false;
            }
            Loaded loaded = (Loaded) obj;
            return Objects.equals(this.map, loaded.map) && Objects.equals(this.preview, loaded.preview);
        }

        private /* synthetic */ Object[] $record$getFieldsAsObjects() {
            return new Object[]{this.map, this.preview};
        }

        private Loaded(Keymap map, Bitmap preview) {
            this.map = map;
            this.preview = preview;
        }

        public final boolean equals(Object obj) {
            return $record$equals(obj);
        }

        public final int hashCode() {
            return LayoutActivity$Loaded$$ExternalSyntheticRecord0.m(this.map, this.preview);
        }

        public Keymap map() {
            return this.map;
        }

        public Bitmap preview() {
            return this.preview;
        }

        public final String toString() {
            return RecordStrings.m($record$getFieldsAsObjects(), Loaded.class, "map;preview");
        }
    }

    private void loadAsync(final Callable<Keymap> callable, final String str) {
        task("正在打开配置…", new Callable() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda0
            @Override // java.util.concurrent.Callable
            public final Object call() throws Exception {
                return LayoutActivity.lambda$loadAsync$54(callable);
            }
        }, new Consumer() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda1
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                LayoutActivity.this.lambda$loadAsync$55(str, (LayoutActivity.Loaded) obj);
            }
        }, "无法打开配置，请选择有效的映射 JSON。");
    }

    static /* synthetic */ Loaded lambda$loadAsync$54(Callable callable) throws Exception {
        Keymap keymap = (Keymap) callable.call();
        if (keymap == null) {
            return null;
        }
        return new Loaded(keymap, LayoutFiles.preview(keymap));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadAsync$55(String str, Loaded loaded) {
        if (loaded == null) {
            lambda$task$58("先截一张游戏画面，再点「导入截图」。");
            return;
        }
        this.map = loaded.map();
        float f = getResources().getDisplayMetrics().xdpi;
        if (f >= 72.0f) {
            this.map.displayDpi = f;
        }
        this.picture = loaded.preview();
        this.name = str;
        refresh();
        lambda$task$58(this.picture != null ? "配置与截图已打开。" : "配置已打开。可导入截图校准落点。");
        persistDraft();
    }

    private <T> void task(String str, final Callable<T> callable, final Consumer<T> consumer, final String str2) {
        if (this.working) {
            return;
        }
        this.working = true;
        setEditingEnabled(false);
        lambda$task$58(str);
        io.execute(new Runnable() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda42
            @Override // java.lang.Runnable
            public final void run() {
                LayoutActivity.this.lambda$task$60(callable, consumer, str2);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$task$57(final Consumer consumer, final Object obj) {
        endTask(new Runnable() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda69
            @Override // java.lang.Runnable
            public final void run() {
                consumer.accept(obj);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$task$60(Callable callable, final Consumer consumer, final String str) {
        try {
            final Object objCall = callable.call();
            runOnUiThread(new Runnable() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda61
                @Override // java.lang.Runnable
                public final void run() {
                    LayoutActivity.this.lambda$task$57(consumer, objCall);
                }
            });
        } catch (Exception e) {
            runOnUiThread(new Runnable() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda62
                @Override // java.lang.Runnable
                public final void run() {
                    LayoutActivity.this.lambda$task$59(str);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$task$59(final String str) {
        endTask(new Runnable() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda56
            @Override // java.lang.Runnable
            public final void run() {
                LayoutActivity.this.lambda$task$58(str);
            }
        });
    }

    private void endTask(Runnable runnable) {
        if (this.destroyed) {
            return;
        }
        this.working = false;
        setEditingEnabled(true);
        runnable.run();
    }

    private void setEditingEnabled(boolean z) {
        this.canvas.setEnabled(z);
        for (int i = 0; i < this.tools.getChildCount(); i += IMPORT) {
            setTreeEnabled(this.tools.getChildAt(i), z);
        }
    }

    private static void setTreeEnabled(View view, boolean z) {
        view.setEnabled(z);
        if (view instanceof ViewGroup) {
            ViewGroup viewGroup = (ViewGroup) view;
            for (int i = 0; i < viewGroup.getChildCount(); i += IMPORT) {
                setTreeEnabled(viewGroup.getChildAt(i), z);
            }
        }
    }

    private void persistDraft() {
        if (this.map == null) {
            return;
        }
        final Keymap keymapCopy = this.map.copy();
        getPreferences(0).edit().putString("layout-name", this.name).apply();
        io.execute(new Runnable() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda43
            @Override // java.lang.Runnable
            public final void run() {
                LayoutActivity.this.lambda$persistDraft$62(keymapCopy);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$persistDraft$62(Keymap keymap) {
        try {
            this.files.save(DRAFT, keymap);
        } catch (Exception e) {
            runOnUiThread(new Runnable() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda31
                @Override // java.lang.Runnable
                public final void run() {
                    LayoutActivity.this.lambda$persistDraft$61();
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$persistDraft$61() {
        if (this.destroyed) {
            return;
        }
        lambda$task$58("无法保存草稿，请检查存储空间。");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void startWrite() {
        if (this.writing) {
            this.writer.close();
            this.writing = false;
            setEditingEnabled(true);
            this.boardButton.setText("写入第 2 块板");
            this.boardStatus.setText("已停止等待。若已短按 BOOT，请以板上的实际配置为准。");
            return;
        }
        if (this.working) {
            return;
        }
        if (this.map == null) {
            lambda$task$58("请先打开配置或导入截图。");
            return;
        }
        try {
            final byte[] bArrWire = this.map.wire();
            new AlertDialog.Builder(this).setTitle("写入单机配置？").setMessage("这将替换第 2 块板上现有的单机布局。长按已上电板子的 BOOT 两秒，开始连接；收到提示后再短按 BOOT 保存。").setNegativeButton("取消", (DialogInterface.OnClickListener) null).setPositiveButton("开始查找", new DialogInterface.OnClickListener() { // from class: local.phonemirror.viewer.LayoutActivity$$ExternalSyntheticLambda5
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    LayoutActivity.this.lambda$startWrite$63(bArrWire, dialogInterface, i);
                }
            }).show();
        } catch (JSONException e) {
            this.boardStatus.setText(e.getMessage());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startWrite$63(byte[] bArr, DialogInterface dialogInterface, int i) {
        this.pending = bArr;
        if (checkSelfPermission("android.permission.BLUETOOTH_SCAN") != 0 || checkSelfPermission("android.permission.BLUETOOTH_CONNECT") != 0) {
            requestPermissions(new String[]{"android.permission.BLUETOOTH_SCAN", "android.permission.BLUETOOTH_CONNECT"}, BLUETOOTH);
        } else {
            connectBoard();
        }
    }

    @Override // android.app.Activity
    public void onRequestPermissionsResult(int i, String[] strArr, int[] iArr) {
        super.onRequestPermissionsResult(i, strArr, iArr);
        if (i != BLUETOOTH) {
            return;
        }
        if (iArr.length == IMAGE && iArr[0] == 0 && iArr[IMPORT] == 0 && this.pending != null) {
            connectBoard();
        } else {
            this.boardStatus.setText("需要允许「附近设备」权限才能连接板子，可在手机设置中开启后重试。");
        }
    }

    private void connectBoard() {
        byte[] bArr = this.pending;
        this.pending = null;
        try {
            this.writer.start(bArr);
        } catch (SecurityException e) {
            this.writer.close();
            this.writing = false;
            setEditingEnabled(true);
            this.boardButton.setText("写入第 2 块板");
            this.boardStatus.setText("请允许「附近设备」权限后重试。");
        }
    }

    @Override // android.app.Activity
    protected void onSaveInstanceState(Bundle bundle) {
        super.onSaveInstanceState(bundle);
        bundle.putString("name", this.name);
        bundle.putInt("tab", this.tab);
        bundle.putInt("selected", this.selected);
    }

    @Override // android.app.Activity
    protected void onStop() {
        persistDraft();
        super.onStop();
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        this.destroyed = true;
        this.writer.close();
        super.onDestroy();
    }
}
