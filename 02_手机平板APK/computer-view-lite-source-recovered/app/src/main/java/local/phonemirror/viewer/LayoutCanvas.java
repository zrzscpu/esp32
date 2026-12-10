package local.phonemirror.viewer;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

/* JADX INFO: loaded from: classes.dex */
final class LayoutCanvas extends View {
    static final int CAMERA_START = 3;
    private final RectF area;
    private final Runnable changed;
    private Keymap map;
    private final Paint p;
    private Bitmap picture;
    private int selected;
    private int tool;
    private boolean tracking;
    private float x0;
    private float x1;
    private float y0;
    private float y1;

    LayoutCanvas(Context context, Runnable runnable) {
        super(context);
        this.area = new RectF();
        this.p = new Paint(CAMERA_START);
        this.selected = -1;
        this.changed = runnable;
        setContentDescription("映射画布。视角页框选普通视角的随机起点范围；动作页点按放置普通按键或自由视角中心。");
    }

    void model(Keymap keymap, Bitmap bitmap) {
        this.map = keymap;
        this.picture = bitmap;
        this.tracking = false;
        invalidate();
    }

    void tool(int i, int i2) {
        this.tool = i;
        this.selected = i2;
        this.tracking = false;
        invalidate();
    }

    private float px(double d) {
        return this.area.left + (((float) d) * this.area.width());
    }

    private float py(double d) {
        return this.area.top + (((float) d) * this.area.height());
    }

    @Override // android.view.View
    protected void onDraw(Canvas canvas) {
        Canvas canvas2;
        super.onDraw(canvas);
        canvas.drawColor(-16183525);
        if (this.map == null) {
            return;
        }
        // Cast before dividing: integer division collapses the scale to zero
        // whenever the source screenshot is larger than this view.
        if (getWidth() <= 0 || getHeight() <= 0 || this.map.width <= 0 || this.map.height <= 0) {
            return;
        }
        float fMin = Math.min((float) getWidth() / (float) this.map.width,
                (float) getHeight() / (float) this.map.height);
        float f = this.map.width * fMin;
        float f2 = this.map.height * fMin;
        this.area.set((getWidth() - f) / 2.0f, (getHeight() - f2) / 2.0f, (getWidth() + f) / 2.0f, (getHeight() + f2) / 2.0f);
        this.p.setStyle(Paint.Style.FILL);
        this.p.setColor(-14405046);
        if (this.picture == null) {
            canvas.drawRect(this.area, this.p);
        } else {
            canvas.drawBitmap(this.picture, (Rect) null, this.area, this.p);
        }
        canvas.save();
        canvas.clipRect(this.area);
        this.p.setColor(-10036737);
        this.p.setStyle(Paint.Style.STROKE);
        this.p.setStrokeWidth(this.tool == 1 ? 4.0f : 2.0f);
        canvas.drawRect(px(this.map.left), py(this.map.top), px(this.map.right), py(this.map.bottom), this.p);
        if (this.tracking && this.tool == 1) {
            canvas2 = canvas;
            canvas2.drawRect(px(Math.min(this.x0, this.x1)), py(Math.min(this.y0, this.y1)), px(Math.max(this.x0, this.x1)), py(Math.max(this.y0, this.y1)), this.p);
        } else {
            canvas2 = canvas;
        }
        if (this.tool == 1 || this.tool == CAMERA_START) {
            drawCameraStart(canvas);
        }
        this.p.setColor(-9047638);
        this.p.setStrokeWidth(this.tool == 0 ? 4.0f : 2.0f);
        canvas2.drawCircle(px(this.map.x), py(this.map.y), ((float) this.map.radius) * Math.min(f, f2), this.p);
        this.p.setStyle(Paint.Style.FILL);
        canvas2.drawCircle(px(this.map.x), py(this.map.y), 5.0f, this.p);
        this.p.setTextSize(getResources().getDisplayMetrics().scaledDensity * 13.0f);
        int i = 0;
        while (i < this.map.actions.size()) {
            Keymap.Action action = this.map.actions.get(i);
            this.p.setColor((i == this.selected && this.tool == 2) ? -13991 : -6736);
            float fActionRadiusPixels = (float) (this.map.actionRadiusPixels(action) * ((double) fMin));
            this.p.setStyle(Paint.Style.STROKE);
            if (fActionRadiusPixels > 0.0f) {
                canvas2.drawCircle(px(action.x), py(action.y), fActionRadiusPixels, this.p);
            }
            this.p.setStyle(Paint.Style.FILL);
            canvas2.drawCircle(px(action.x), py(action.y), (i == this.selected && this.tool == 2) ? 10.0f : 6.0f, this.p);
            this.p.setShadowLayer(4.0f, 1.0f, 2.0f, -16777216);
            this.p.setTextAlign(action.x > 0.7d ? Paint.Align.RIGHT : Paint.Align.LEFT);
            canvas2.drawText(this.map.isFreeLook(action) ? action.key + " · 自由视角" : action.key, px(action.x) + (action.x > 0.7d ? -12 : 12), py(action.y) - 6.0f, this.p);
            this.p.clearShadowLayer();
            i++;
        }
        canvas2.restore();
    }

    private void drawCameraStart(Canvas canvas) {
        this.p.setColor(-13991);
        this.p.setStyle(Paint.Style.STROKE);
        this.p.setStrokeWidth(this.tool == CAMERA_START ? 4.0f : 2.0f);
        double width = this.map.right - this.map.left;
        double height = this.map.bottom - this.map.top;
        Keymap.CameraStart start = this.map.cameraStart;
        if (this.tool == CAMERA_START && this.tracking) {
            canvas.drawRect(px(Math.min(this.x0, this.x1)), py(Math.min(this.y0, this.y1)),
                    px(Math.max(this.x0, this.x1)), py(Math.max(this.y0, this.y1)), this.p);
        } else if (start != null) {
            canvas.drawRect(px(this.map.left + start.left() * width), py(this.map.top + start.top() * height),
                    px(this.map.left + start.right() * width), py(this.map.top + start.bottom() * height), this.p);
        } else if (this.tool == CAMERA_START) {
            canvas.drawCircle(px(this.map.left + width / 2), py(this.map.top + height / 2), 5.0f, this.p);
        }
    }

    private static float unit(float f) {
        return Math.max(0.0f, Math.min(1.0f, f));
    }

    @Override // android.view.View
    public boolean onTouchEvent(android.view.MotionEvent event) {
        if (!isEnabled() || this.map == null || this.area.isEmpty()) return false;

        final int action = event.getActionMasked();
        float x = unit((event.getX() - this.area.left) / this.area.width());
        float y = unit((event.getY() - this.area.top) / this.area.height());
        if (this.tool == CAMERA_START) {
            if (action == MotionEvent.ACTION_DOWN &&
                    (x < this.map.left || x > this.map.right || y < this.map.top || y > this.map.bottom)) {
                return false;
            }
            x = (float) Math.max(this.map.left, Math.min(this.map.right, x));
            y = (float) Math.max(this.map.top, Math.min(this.map.bottom, y));
        }

        if (action == MotionEvent.ACTION_DOWN) {
            if (!this.area.contains(event.getX(), event.getY()) || (this.tool == 2 && this.selected < 0)) return false;
            if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
            this.tracking = true;
            this.x0 = this.x1 = x;
            this.y0 = this.y1 = y;
            return true;
        }
        if (!this.tracking) return false;
        if (action == MotionEvent.ACTION_MOVE) {
            this.x1 = x;
            this.y1 = y;
            invalidate();
            return true;
        }
        if (action == MotionEvent.ACTION_CANCEL) {
            this.tracking = false;
            invalidate();
            return true;
        }
        if (action != MotionEvent.ACTION_UP) return true;

        this.tracking = false;
        performClick();
        if (this.tool == 0) {
            double radius = this.map.radius * Math.min(this.map.width, this.map.height);
            this.map.x = Math.max(radius / this.map.width, Math.min(1.0d - radius / this.map.width, x));
            this.map.y = Math.max(radius / this.map.height, Math.min(1.0d - radius / this.map.height, y));
        } else if (this.tool == 1) {
            if (Math.abs(x - this.x0) < 0.02d || Math.abs(y - this.y0) < 0.02d) {
                invalidate();
                return true;
            }
            this.map.left = Math.min(x, this.x0);
            this.map.right = Math.max(x, this.x0);
            this.map.top = Math.min(y, this.y0);
            this.map.bottom = Math.max(y, this.y0);
        } else if (this.tool == CAMERA_START) {
            double width = this.map.right - this.map.left;
            double height = this.map.bottom - this.map.top;
            if (Math.abs(x - this.x0) / width < Keymap.MIN_START_SPAN ||
                    Math.abs(y - this.y0) / height < Keymap.MIN_START_SPAN) {
                invalidate();
                return true;
            }
            this.map.cameraStart = new Keymap.CameraStart(
                    unit((float) ((Math.min(x, this.x0) - this.map.left) / width)),
                    unit((float) ((Math.min(y, this.y0) - this.map.top) / height)),
                    unit((float) ((Math.max(x, this.x0) - this.map.left) / width)),
                    unit((float) ((Math.max(y, this.y0) - this.map.top) / height)));
        } else {
            this.map.actions.get(this.selected).x = x;
            this.map.actions.get(this.selected).y = y;
        }
        this.changed.run();
        invalidate();
        return true;
    }

    @Override // android.view.View
    public boolean performClick() {
        return super.performClick();
    }
}
