package local.phonemirror.viewer;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/* JADX INFO: loaded from: classes.dex */
final class Keymap {
    private static final int BOARD_PROFILE_BYTES = 384;
    private static final int MAX_FREE_LOOK_KEYS = 8;
    static final Map<String, Integer> KEYS = new LinkedHashMap();
    static final int MAX_ACTIONS;
    static final double MIN_START_SPAN = 0.005d;
    CameraStart cameraStart;
    int height;
    String screenshot;
    int width;
    int rotation = -1;
    final String[] directions = {"W", "A", "S", "D"};
    double x = 0.23d;
    double y = 0.73d;
    double radius = 0.115d;
    double left = 0.5d;
    double top = 0.17d;
    double right = 0.94d;
    double bottom = 0.57d;
    double gainX = 1.3d;
    double gainY = 1.3d;
    String sprintKey = "Shift";
    String medicineWheelKey = "";
    final ArrayList<String> freeLookKeys = new ArrayList<>();
    double sprintExtra = 0.5d;
    double displayDpi = 400.0d;
    final ArrayList<Action> actions = new ArrayList<>();

    static {
        for (int i = 0; i < 26; i++) {
            KEYS.put(String.valueOf((char) (i + 65)), Integer.valueOf(i + 4));
        }
        for (int i2 = 0; i2 < 10; i2++) {
            KEYS.put(String.valueOf("1234567890".charAt(i2)), Integer.valueOf(i2 + 30));
        }
        String[] strArr = {"Enter", "Tab", "Space", "Caps Lock", "Right", "Left", "Down", "Up", "Ctrl", "Shift", "Alt"};
        int[] iArr = {40, 43, 44, 57, 79, 80, 81, 82, 160, 161, 162};
        for (int i3 = 0; i3 < 11; i3++) {
            KEYS.put(strArr[i3], Integer.valueOf(iArr[i3]));
        }
        for (int i4 = 1; i4 <= 12; i4++) {
            KEYS.put("F" + i4, Integer.valueOf(i4 + 57));
        }
        KEYS.put("MouseLeft", 176);
        KEYS.put("MouseRight", 177);
        KEYS.put("MouseMiddle", 178);
        KEYS.put("MouseX1", 179);
        KEYS.put("MouseX2", 180);
        MAX_ACTIONS = KEYS.size() - 4;
    }

    static final class Action {
        String key;
        double radiusMm;
        double x;
        double y;

        Action(String str, double d, double d2) {
            this(str, d, d2, 3.0d);
        }

        Action(String str, double d, double d2, double d3) {
            this.key = str;
            this.x = d;
            this.y = d2;
            this.radiusMm = d3;
        }
    }

    static final class CameraStart {
        private final double bottom;
        private final double left;
        private final double right;
        private final double top;

        private /* synthetic */ boolean $record$equals(Object obj) {
            if (!(obj instanceof CameraStart)) {
                return false;
            }
            CameraStart cameraStart = (CameraStart) obj;
            return this.left == cameraStart.left && this.top == cameraStart.top && this.right == cameraStart.right && this.bottom == cameraStart.bottom;
        }

        private /* synthetic */ Object[] $record$getFieldsAsObjects() {
            return new Object[]{Double.valueOf(this.left), Double.valueOf(this.top), Double.valueOf(this.right), Double.valueOf(this.bottom)};
        }

        CameraStart(double left, double top, double right, double bottom) {
            this.left = left;
            this.top = top;
            this.right = right;
            this.bottom = bottom;
        }

        public double bottom() {
            return this.bottom;
        }

        public final boolean equals(Object obj) {
            return $record$equals(obj);
        }

        public final int hashCode() {
            return Keymap$CameraStart$$ExternalSyntheticRecord0.m(this.left, this.top, this.right, this.bottom);
        }

        public double left() {
            return this.left;
        }

        public double right() {
            return this.right;
        }

        public final String toString() {
            return RecordStrings.m($record$getFieldsAsObjects(), CameraStart.class, "left;top;right;bottom");
        }

        public double top() {
            return this.top;
        }
    }

    Keymap(int i, int i2) {
        this.width = i;
        this.height = i2;
    }

    boolean isFreeLook(Action action) { return this.freeLookKeys.contains(action.key); }

    double actionRadiusPixels(Action action) {
        if (isFreeLook(action) && action.radiusMm == 0.0d) return .10d * Math.min(this.width, this.height);
        if (action.radiusMm == 0.0d) {
            return 0.0d;
        }
        return this.displayDpi * (action.radiusMm / 25.4d);
    }

    Keymap copy() {
        Keymap keymap = new Keymap(this.width, this.height);
        keymap.rotation = this.rotation;
        keymap.screenshot = this.screenshot;
        System.arraycopy(this.directions, 0, keymap.directions, 0, this.directions.length);
        keymap.x = this.x;
        keymap.y = this.y;
        keymap.radius = this.radius;
        keymap.left = this.left;
        keymap.top = this.top;
        keymap.right = this.right;
        keymap.bottom = this.bottom;
        keymap.cameraStart = this.cameraStart;
        keymap.gainX = this.gainX;
        keymap.gainY = this.gainY;
        keymap.displayDpi = this.displayDpi;
        keymap.sprintKey = this.sprintKey;
        keymap.medicineWheelKey = this.medicineWheelKey;
        keymap.freeLookKeys.addAll(this.freeLookKeys);
        keymap.sprintExtra = this.sprintExtra;
        for (Action action : this.actions) {
            keymap.actions.add(new Action(action.key, action.x, action.y, action.radiusMm));
        }
        return keymap;
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:64:0x01d2  */
    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r10v11, types: [java.lang.String] */
    /* JADX WARN: Type inference failed for: r10v12, types: [java.lang.String] */
    /* JADX WARN: Type inference failed for: r10v13, types: [java.lang.String] */
    /* JADX WARN: Type inference failed for: r10v14, types: [java.lang.String] */
    /* JADX WARN: Type inference failed for: r10v15, types: [java.lang.String] */
    /* JADX WARN: Type inference failed for: r10v7, types: [java.lang.Object] */
    static Keymap parse(String str) throws JSONException {
        String strSubstring = str;
        if (strSubstring.startsWith("\ufeff")) {
            strSubstring = strSubstring.substring(1);
        }
        JSONObject jSONObject = new JSONObject(strSubstring);
        int iInteger = integer(jSONObject.get("version"));
        if (iInteger < 1 || iInteger > 4) {
            throw new JSONException("不支持这个配置版本。");
        }
        JSONArray jSONArrayVector = vector(jSONObject.getJSONArray("size"), 2);
        Keymap keymap = new Keymap(integer(jSONArrayVector.get(0)), integer(jSONArrayVector.get(1)));
        if (jSONObject.has("display_dpi")) {
            keymap.displayDpi = number(jSONObject.get("display_dpi"));
        }
        if (!jSONObject.isNull("rotation")) {
            keymap.rotation = integer(jSONObject.get("rotation"));
            if (keymap.rotation < 0 || keymap.rotation > 3) {
                throw new JSONException("触控方向无效。");
            }
        }
        JSONObject jSONObject2 = jSONObject.getJSONObject("joystick");
        JSONObject jSONObject3 = jSONObject.getJSONObject("camera");
        JSONArray jSONArrayVector2 = vector(jSONObject2.getJSONArray("center"), 2);
        JSONArray jSONArrayVector3 = vector(jSONObject2.getJSONArray("keys"), 4);
        for (int i = 0; i < 4; i++) {
            keymap.directions[i] = key(jSONArrayVector3.get(i));
        }
        keymap.x = number(jSONArrayVector2.get(0));
        keymap.y = number(jSONArrayVector2.get(1));
        keymap.radius = number(jSONObject2.get("radius"));
        if (jSONObject2.has("sprint_key")) {
            keymap.sprintKey = key(jSONObject2.get("sprint_key"));
        }
        if (jSONObject2.has("sprint_extra")) {
            keymap.sprintExtra = number(jSONObject2.get("sprint_extra"));
        }
        if (jSONObject2.has("medicine_wheel_key")) {
            keymap.medicineWheelKey = key(jSONObject2.get("medicine_wheel_key"));
        }
        JSONArray jSONArrayVector4 = vector(jSONObject3.getJSONArray("bounds"), 4);
        keymap.left = number(jSONArrayVector4.get(0));
        keymap.top = number(jSONArrayVector4.get(1));
        keymap.right = number(jSONArrayVector4.get(2));
        keymap.bottom = number(jSONArrayVector4.get(3));
        if (jSONObject3.has("start_range")) {
            JSONArray jSONArrayVector5 = vector(jSONObject3.getJSONArray("start_range"), 4);
            keymap.cameraStart = new CameraStart(number(jSONArrayVector5.get(0)), number(jSONArrayVector5.get(1)), number(jSONArrayVector5.get(2)), number(jSONArrayVector5.get(3)));
        }
        if (jSONObject3.has("free_look_keys")) {
            JSONArray freeLookKeys = jSONObject3.getJSONArray("free_look_keys");
            if (freeLookKeys.length() > MAX_FREE_LOOK_KEYS) {
                throw new JSONException("自由视角触发键最多设置 " + MAX_FREE_LOOK_KEYS + " 个。");
            }
            for (int i = 0; i < freeLookKeys.length(); i++) {
                keymap.freeLookKeys.add(key(freeLookKeys.get(i)));
            }
        }
        boolean hasAxisSensitivity = jSONObject3.has("sensitivity_x") && jSONObject3.has("sensitivity_y");
        keymap.gainX = number(jSONObject3.get(hasAxisSensitivity ? "sensitivity_x" : "sensitivity"));
        keymap.gainY = hasAxisSensitivity ? number(jSONObject3.get("sensitivity_y")) : keymap.gainX;
        JSONArray jSONArray = jSONObject.getJSONArray("actions");
        if (jSONArray.length() > MAX_ACTIONS) {
            throw new JSONException("动作点过多。");
        }
        for (int i2 = 0; i2 < jSONArray.length(); i2++) {
            JSONObject jSONObject4 = jSONArray.getJSONObject(i2);
            Object obj = jSONObject4.get("key");
            if (iInteger == 1 && (obj instanceof String)) {
                obj = (String) obj;
                switch ((String) obj) {
                    case "L":
                        obj = "MouseLeft";
                        break;
                    case "R":
                        obj = "MouseRight";
                        break;
                    case "X1":
                        obj = "MouseX1";
                        break;
                    case "X2":
                        obj = "MouseX2";
                        break;
                }
            }
            JSONArray jSONArrayVector6 = vector(jSONObject4.getJSONArray("point"), 2);
            keymap.actions.add(new Action(key(obj), number(jSONArrayVector6.get(0)), number(jSONArrayVector6.get(1)), jSONObject4.has("radius_mm") ? number(jSONObject4.get("radius_mm")) : 0.0d));
        }
        Object objOpt = jSONObject.opt("screenshot_png");
        if (objOpt instanceof String) {
            keymap.screenshot = (String) objOpt;
        }
        keymap.validate(false);
        return keymap;
    }

    private static JSONArray vector(JSONArray jSONArray, int i) throws JSONException {
        if (jSONArray.length() != i) {
            throw new JSONException("配置字段数量不正确。");
        }
        return jSONArray;
    }

    private static double number(Object obj) throws JSONException {
        if (obj instanceof Number) {
            Number number = (Number) obj;
            if (Double.isFinite(number.doubleValue())) {
                return number.doubleValue();
            }
        }
        throw new JSONException("配置含有无效数值。");
    }

    private static int integer(Object obj) throws JSONException {
        double dNumber = number(obj);
        int i = (int) dNumber;
        if (dNumber != i) {
            throw new JSONException("配置含有无效整数。");
        }
        return i;
    }

    private static String key(Object obj) throws JSONException {
        if (obj instanceof String) {
            String str = (String) obj;
            if (KEYS.containsKey(str)) {
                return str;
            }
        }
        throw new JSONException("配置含有不支持的按键。");
    }

    private static boolean range(double d, double d2, double d3) {
        return d >= d2 && d <= d3;
    }

    void validate(boolean z) throws JSONException {
        if (this.width < 1 || this.height < 1 || this.width > 65535 || this.height > 65535 || this.rotation < -1 || this.rotation > 3) {
            throw new JSONException("截图尺寸或触控方向无效。");
        }
        if (!range(this.displayDpi, 72.0d, 1000.0d)) {
            throw new JSONException("屏幕 DPI 信息无效。");
        }
        if (z && this.width > this.height && this.rotation < 0) {
            throw new JSONException("请先选择横屏触控方向（1 或 3）。");
        }
        double dMin = this.radius * ((double) Math.min(this.width, this.height));
        if (!range(this.radius, MIN_START_SPAN, 0.45d) || (Math.min(this.x, 1.0d - this.x) * ((double) this.width)) + 1.0E-9d < dMin || (Math.min(this.y, 1.0d - this.y) * ((double) this.height)) + 1.0E-9d < dMin) {
            throw new JSONException("摇杆超出画面，请调整中心或半径。");
        }
        if (!range(this.left, 0.0d, 1.0d) || !range(this.top, 0.0d, 1.0d) || !range(this.right, 0.0d, 1.0d) || !range(this.bottom, 0.0d, 1.0d) || this.right - this.left < 0.02d || this.bottom - this.top < 0.02d) {
            throw new JSONException("请框选一个有效的视角区域。");
        }
        CameraStart cameraStart = this.cameraStart;
        if (cameraStart != null && (!range(cameraStart.left(), 0.0d, 1.0d) || !range(cameraStart.right(), 0.0d, 1.0d) || !range(cameraStart.top(), 0.0d, 1.0d) || !range(cameraStart.bottom(), 0.0d, 1.0d) || cameraStart.right() - cameraStart.left() < MIN_START_SPAN || cameraStart.bottom() - cameraStart.top() < MIN_START_SPAN)) {
            throw new JSONException("请在视角区域内重新框选起点范围。");
        }
        if (!range(this.gainX, 0.1d, 8.0d) || !range(this.gainY, 0.1d, 8.0d)) {
            throw new JSONException("两轴灵敏度须在 0.1–8 之间。");
        }
        if (!range(this.sprintExtra, 0.0d, 1.0d) || !KEYS.containsKey(this.sprintKey) || KEYS.get(this.sprintKey).intValue() >= 176) {
            throw new JSONException("奔跑键必须是键盘按键，额外距离须在 0%–100% 之间。");
        }
        if (this.freeLookKeys.size() > MAX_FREE_LOOK_KEYS) {
            throw new JSONException("自由视角触发键最多设置 " + MAX_FREE_LOOK_KEYS + " 个。");
        }
        HashSet freeLookSet = new HashSet();
        for (String freeLookKey : this.freeLookKeys) {
            if (!KEYS.containsKey(freeLookKey) || "Escape".equals(freeLookKey) || "`".equals(freeLookKey)
                    || !freeLookSet.add(freeLookKey)) {
                throw new JSONException("自由视角触发键无效或重复，请重新选择。");
            }
        }
        for (String freeLookKey : this.freeLookKeys) {
            if (freeLookKey.equals(this.sprintKey) || freeLookKey.equals(this.medicineWheelKey))
                throw new JSONException("自由视角键不能与奔跑键或轮盘键重叠。");
            for (String direction : this.directions) if (freeLookKey.equals(direction))
                throw new JSONException("自由视角键不能与摇杆方向键重叠。");
            int anchors = 0;
            for (Action action : this.actions) if (action.key.equals(freeLookKey)) anchors++;
            if (anchors > 1 || (z && anchors != 1))
                throw new JSONException("请在动作页为自由视角键「" + freeLookKey + "」设置一个独立的中心点。");
        }
        HashSet hashSet = new HashSet();
        for (String str : this.directions) {
            if (key(str).startsWith("Mouse")) {
                throw new JSONException("摇杆方向只能绑定键盘。");
            }
            if (!hashSet.add(str)) {
                throw new JSONException("同一个按键只能绑定一次。");
            }
        }
        if (!this.medicineWheelKey.isEmpty()) {
            Integer wheelCode = KEYS.get(this.medicineWheelKey);
            if (wheelCode == null || wheelCode.intValue() >= 176 || hashSet.contains(this.medicineWheelKey)
                    || "Escape".equals(this.medicineWheelKey) || "`".equals(this.medicineWheelKey)) {
                throw new JSONException("药品轮盘键必须是未用于摇杆方向的键盘按键。");
            }
            int anchors = 0;
            for (Action action : this.actions) {
                if (action.key.equals(this.medicineWheelKey)) anchors++;
            }
            if (anchors != 1) {
                throw new JSONException("请在动作页只放置一个与药品轮盘键同键的动作点，并把它放在游戏轮盘中心。");
            }
        }
        if (this.actions.size() > MAX_ACTIONS) {
            throw new JSONException("动作点过多。");
        }
        for (Action action : this.actions) {
            if (hashSet.contains(key(action.key))) {
                throw new JSONException("动作按键不能占用摇杆方向键。");
            }
            if (!range(action.x, 0.0d, 1.0d) || !range(action.y, 0.0d, 1.0d)) {
                throw new JSONException("动作点超出画面。");
            }
            if (isFreeLook(action)) {
                if (action.radiusMm != 0.0d && (!range(action.radiusMm, 0.5d, 100.0d)
                        || actionRadiusPixels(action) > Math.min(this.width, this.height)))
                    throw new JSONException("自由视角拖动半径须为 0（默认）或 0.5–100 毫米，且不大于屏幕短边。");
            } else if (action.radiusMm != 0.0d && !range(action.radiusMm, 0.5d, 10.0d)) {
                throw new JSONException("按键点击范围须为 0（单点）或 0.5–10 毫米。");
            }
        }
    }

    JSONObject json() throws JSONException {
        JSONArray jSONArray = new JSONArray();
        for (Action action : this.actions) {
            jSONArray.put(new JSONObject().put("key", action.key).put("point", array(Double.valueOf(action.x), Double.valueOf(action.y))).put("radius_mm", action.radiusMm));
        }
        JSONObject jSONObjectPut = new JSONObject().put("bounds", array(Double.valueOf(this.left), Double.valueOf(this.top), Double.valueOf(this.right), Double.valueOf(this.bottom)));
        if (this.cameraStart != null) {
            jSONObjectPut.put("start_range", array(Double.valueOf(this.cameraStart.left()), Double.valueOf(this.cameraStart.top()), Double.valueOf(this.cameraStart.right()), Double.valueOf(this.cameraStart.bottom())));
        }
        if (!this.freeLookKeys.isEmpty()) {
            JSONArray freeLookKeys = new JSONArray();
            for (String freeLookKey : this.freeLookKeys) freeLookKeys.put(freeLookKey);
            jSONObjectPut.put("free_look_keys", freeLookKeys);
        }
        boolean z = this.gainX != this.gainY;
        if (z) {
            jSONObjectPut.put("sensitivity_x", this.gainX).put("sensitivity_y", this.gainY);
        } else {
            jSONObjectPut.put("sensitivity", this.gainX);
        }
        JSONObject joystick = new JSONObject().put("keys", array(this.directions)).put("center", array(Double.valueOf(this.x), Double.valueOf(this.y))).put("radius", this.radius).put("sprint_key", this.sprintKey).put("sprint_extra", this.sprintExtra);
        if (!this.medicineWheelKey.isEmpty()) {
            joystick.put("medicine_wheel_key", this.medicineWheelKey);
        }
        JSONObject jSONObjectPut2 = new JSONObject().put("version", this.freeLookKeys.isEmpty() ? (z ? 3 : 2) : 4).put("size", array(Integer.valueOf(this.width), Integer.valueOf(this.height))).put("rotation", this.rotation < 0 ? JSONObject.NULL : Integer.valueOf(this.rotation)).put("display_dpi", this.displayDpi).put("joystick", joystick).put("camera", jSONObjectPut).put("actions", jSONArray);
        if (this.screenshot != null) {
            jSONObjectPut2.put("screenshot_png", this.screenshot);
        }
        return jSONObjectPut2;
    }

    private static JSONArray array(Object... objArr) {
        JSONArray jSONArray = new JSONArray();
        for (Object obj : objArr) {
            jSONArray.put(obj);
        }
        return jSONArray;
    }

    private static short axis(double d) {
        return (short) Math.rint(d * 32767.0d);
    }

    byte[] wire() throws JSONException {
        validate(true);
        int i = this.gainX != this.gainY ? 1 : 0;
        CameraStart cameraStart = this.cameraStart;
        boolean hasMedicineWheel = !this.medicineWheelKey.isEmpty();
        boolean hasFreeLook = !this.freeLookKeys.isEmpty();
        int i2 = (cameraStart == null ? 5 : 7) + i + (hasMedicineWheel ? 4 : 0) + (hasFreeLook ? 8 : 0);
        int i3 = cameraStart == null ? 0 : 8;
        int size = (i != 0 ? 29 : 27) + 3 + i3 + (hasMedicineWheel ? 1 : 0)
                + (hasFreeLook ? 1 + this.freeLookKeys.size() : 0) + (this.actions.size() * 7);
        if (size > BOARD_PROFILE_BYTES) {
            throw new JSONException("动作点太多，无法写入板 2。请减少动作点后重试。");
        }
        ByteBuffer byteBufferOrder = ByteBuffer.allocate(size).order(ByteOrder.LITTLE_ENDIAN);
        byteBufferOrder.put((byte) i2).put((byte) Math.max(0, this.rotation)).putShort((short) this.width).putShort((short) this.height);
        for (String str : this.directions) {
            byteBufferOrder.put(KEYS.get(str).byteValue());
        }
        int i4 = i;
        double[] dArr = {this.x, this.y, this.radius, this.left, this.top, this.right, this.bottom};
        for (int i5 = 0; i5 < 7; i5++) {
            byteBufferOrder.putShort(axis(dArr[i5]));
        }
        byteBufferOrder.putShort((short) Math.rint(this.gainX * 1000.0d));
        if (i4 != 0) {
            byteBufferOrder.putShort((short) Math.rint(this.gainY * 1000.0d));
        }
        byteBufferOrder.put(KEYS.get(this.sprintKey).byteValue()).putShort(axis(this.sprintExtra));
        if (cameraStart != null) {
            byteBufferOrder.putShort(axis(cameraStart.left())).putShort(axis(cameraStart.top())).putShort(axis(cameraStart.right())).putShort(axis(cameraStart.bottom()));
        }
        if (hasMedicineWheel) {
            byteBufferOrder.put(KEYS.get(this.medicineWheelKey).byteValue());
        }
        if (hasFreeLook) {
            byteBufferOrder.put((byte) this.freeLookKeys.size());
            for (String freeLookKey : this.freeLookKeys) byteBufferOrder.put(KEYS.get(freeLookKey).byteValue());
        }
        byteBufferOrder.put((byte) this.actions.size());
        for (Action action : this.actions) {
            byteBufferOrder.put(KEYS.get(action.key).byteValue()).putShort(axis(action.x)).putShort(axis(action.y));
            byteBufferOrder.putShort(axis(Math.min(1.0d, ((action.radiusMm / 25.4d) * this.displayDpi) / ((double) Math.min(this.width, this.height)))));
        }
        return byteBufferOrder.array();
    }
}
