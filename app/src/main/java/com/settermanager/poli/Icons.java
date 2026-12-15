package com.settermanager.poli;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

/**
 * Original line icons drawn on Canvas (24-unit view box, round caps/joins).
 * No emoji, no third-party assets. Color is supplied by the caller so icons
 * adapt to light/dark appearance and every color scheme.
 */
final class Icons {
    private Icons() {}

    static Drawable make(String name, int color, int sizePx) {
        return new IconDrawable(name == null ? "file" : name, color, sizePx, 0, false);
    }

    /** File-type icon: tinted rounded tile with a colored glyph. */
    static Drawable file(String kind, int sizePx, boolean dark) {
        int c;
        if ("folder".equals(kind)) c = Color.rgb(217, 164, 65);
        else if ("image".equals(kind)) c = Color.rgb(13, 148, 136);
        else if ("video".equals(kind)) c = Color.rgb(190, 60, 90);
        else if ("audio".equals(kind)) c = Color.rgb(225, 120, 40);
        else if ("archive".equals(kind)) c = Color.rgb(160, 110, 45);
        else if ("apk".equals(kind)) c = Color.rgb(55, 160, 80);
        else if ("pdf".equals(kind)) c = Color.rgb(205, 55, 55);
        else if ("sheet".equals(kind)) c = Color.rgb(40, 150, 90);
        else if ("slides".equals(kind)) c = Color.rgb(230, 125, 45);
        else if ("code".equals(kind)) c = Color.rgb(95, 95, 200);
        else if ("text".equals(kind) || "doc".equals(kind)) c = Color.rgb(60, 120, 205);
        else c = Color.rgb(115, 128, 145);
        if (dark) c = lighten(c, 0.22f);
        return new IconDrawable(kind == null ? "file" : kind, c, sizePx, c, true);
    }

    private static int lighten(int c, float r) {
        return Color.rgb(
            Math.round(Color.red(c) + (255 - Color.red(c)) * r),
            Math.round(Color.green(c) + (255 - Color.green(c)) * r),
            Math.round(Color.blue(c) + (255 - Color.blue(c)) * r));
    }

    private static final class IconDrawable extends Drawable {
        private final String name;
        private final int color;
        private final int sizePx;
        private final int tileColor;
        private final boolean tile;
        private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int alpha = 255;

        IconDrawable(String name, int color, int sizePx, int tileColor, boolean tile) {
            this.name = name;
            this.color = color;
            this.sizePx = Math.max(8, sizePx);
            this.tileColor = tileColor;
            this.tile = tile;
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeCap(Paint.Cap.ROUND);
            stroke.setStrokeJoin(Paint.Join.ROUND);
            fill.setStyle(Paint.Style.FILL);
        }

        @Override public int getIntrinsicWidth() { return sizePx; }
        @Override public int getIntrinsicHeight() { return sizePx; }
        @Override public void setAlpha(int a) { alpha = a; invalidateSelf(); }
        @Override public void setColorFilter(ColorFilter cf) {
            stroke.setColorFilter(cf); fill.setColorFilter(cf); invalidateSelf();
        }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }

        // --- drawing helpers in 24-unit space, set up in draw() ---
        private Canvas cv;
        private float sc, ox, oy;

        private float x(float v) { return ox + v * sc; }
        private float y(float v) { return oy + v * sc; }

        private void line(float x1, float y1, float x2, float y2) {
            cv.drawLine(x(x1), y(y1), x(x2), y(y2), stroke);
        }
        private void circle(float cx, float cy, float r, boolean filled) {
            cv.drawCircle(x(cx), y(cy), r * sc, filled ? fill : stroke);
        }
        private void rrect(float l, float t, float r, float b, float rad, boolean filled) {
            cv.drawRoundRect(new RectF(x(l), y(t), x(r), y(b)), rad * sc, rad * sc,
                filled ? fill : stroke);
        }
        private void poly(boolean close, boolean filled, float... pts) {
            Path p = new Path();
            p.moveTo(x(pts[0]), y(pts[1]));
            for (int i = 2; i + 1 < pts.length; i += 2) p.lineTo(x(pts[i]), y(pts[i + 1]));
            if (close) p.close();
            cv.drawPath(p, filled ? fill : stroke);
        }
        private void arc(float l, float t, float r, float b, float start, float sweep) {
            cv.drawArc(new RectF(x(l), y(t), x(r), y(b)), start, sweep, false, stroke);
        }
        private void docShape() {
            // document outline with folded corner
            poly(false, false, 6, 3.5f, 14, 3.5f, 18, 7.5f, 18, 20.5f, 6, 20.5f, 6, 3.5f);
            poly(false, false, 14, 3.5f, 14, 7.5f, 18, 7.5f);
        }

        @Override public void draw(Canvas canvas) {
            android.graphics.Rect b = getBounds();
            int w = b.width() > 0 ? b.width() : sizePx;
            int h = b.height() > 0 ? b.height() : sizePx;
            float side = Math.min(w, h);
            cv = canvas;
            sc = side / 24f;
            ox = b.left + (w - side) / 2f;
            oy = b.top + (h - side) / 2f;
            stroke.setColor(color);
            stroke.setAlpha(alpha);
            stroke.setStrokeWidth(Math.max(1.3f, 1.85f * sc));
            fill.setColor(color);
            fill.setAlpha(alpha);

            if (tile && !"folder".equals(name)) {
                fill.setColor(tileColor);
                fill.setAlpha(Math.min(alpha, 42));
                rrect(1.5f, 1.5f, 22.5f, 22.5f, 6f, true);
                fill.setColor(color);
                fill.setAlpha(alpha);
                // glyph slightly inset
                float keepSc = sc, keepOx = ox, keepOy = oy;
                sc = keepSc * 0.82f;
                ox = keepOx + 24f * keepSc * 0.09f;
                oy = keepOy + 24f * keepSc * 0.09f;
                stroke.setStrokeWidth(Math.max(1.3f, 2.0f * sc));
                calibratedGlyph();
                sc = keepSc; ox = keepOx; oy = keepOy;
                return;
            }
            calibratedGlyph();
        }


        // 图标校准：按各字形包围盒中心偏移 dx/dy（24 单位）与缩放，
        // 使所有图标视觉中心落在 (12,12)、大小统一，不再歪斜/参差。
        private void calibratedGlyph() {
            float dx = 0, dy = 0, k = 1f;
            String n = name;
            if ("search".equals(n)) { dx = -0.5f; dy = -0.5f; }
            else if ("health".equals(n)) { k = 0.94f; }
            else if ("star".equals(n)) { dy = 0.55f; k = 0.98f; }
            else if ("inbox".equals(n) || "paste".equals(n) || "share".equals(n) || "openWith".equals(n)) { dy = 0.5f; }
            else if ("toolbox".equals(n)) { dy = -0.5f; k = 0.94f; }
            else if ("terminal".equals(n)) { k = 0.94f; }
            else if ("list".equals(n) || "changelog".equals(n)) { dx = 0.15f; }
            else if ("menu".equals(n)) { k = 1.08f; }
            else if ("plus".equals(n) || "new".equals(n)) { k = 1.1f; }
            else if ("close".equals(n)) { k = 1.18f; }
            else if ("chevronLeft".equals(n)) { dx = 0.5f; k = 1.05f; }
            else if ("chevronRight".equals(n)) { dx = -0.5f; k = 1.05f; }
            else if ("refresh".equals(n)) { k = 1.02f; }
            else if ("edit".equals(n)) { dx = -0.25f; dy = 0.25f; }
            else if ("sort".equals(n)) { dx = -0.5f; }
            else if ("audio".equals(n)) { dx = 0.9f; dy = -0.45f; }
            else if ("slides".equals(n)) { dy = -0.5f; }
            else if ("warning".equals(n)) { dy = 0.25f; k = 0.95f; }
            else if ("open".equals(n)) { dx = -0.15f; dy = -1f; k = 0.98f; }
            else if ("key".equals(n)) { dx = 0.25f; dy = 0.25f; }
            else if ("copy".equals(n)) { dx = -0.1f; dy = -0.1f; }
            else if ("map".equals(n) || "basket".equals(n) || "home".equals(n)) { k = 1.04f; }
            else if ("up".equals(n)) { k = 1.04f; }
            cv.save();
            cv.translate(x(12 + dx), y(12 + dy));
            cv.scale(k, k);
            cv.translate(-x(12), -y(12));
            glyph();
            cv.restore();
        }

        private void glyph() {
            String n = name;
            if ("folder".equals(n) || "folderOpen".equals(n)) {
                // 最早一代那种立体文件夹：后盖深黄带标签页，中间露出白纸，
                // 前盖亮黄渐变+顶部高光+底部软阴影，一眼立体。
                Paint fp = new Paint(Paint.ANTI_ALIAS_FLAG);
                // 底部软阴影
                fp.setColor(Color.argb(55, 120, 80, 0));
                cv.drawOval(new RectF(x(3f), y(19.2f), x(21.5f), y(21.6f)), fp);
                // 后盖 + 标签页
                fp.setShader(new android.graphics.LinearGradient(x(2f), y(4f), x(2f), y(20f),
                    Color.rgb(238, 183, 74), Color.rgb(205, 142, 38),
                    android.graphics.Shader.TileMode.CLAMP));
                Path back = new Path();
                back.moveTo(x(2.5f), y(20f));
                back.lineTo(x(2.5f), y(6.2f));
                back.quadTo(x(2.5f), y(4.6f), x(4.1f), y(4.6f));
                back.lineTo(x(9.2f), y(4.6f));
                back.lineTo(x(11.6f), y(7.6f));
                back.lineTo(x(20f), y(7.6f));
                back.quadTo(x(21.6f), y(7.6f), x(21.6f), y(9.2f));
                back.lineTo(x(21.6f), y(20f));
                back.close();
                cv.drawPath(back, fp);
                // 中间白纸
                fp.setShader(null); fp.setColor(Color.rgb(255, 252, 240));
                Path paper = new Path();
                paper.moveTo(x(4.6f), y(18.6f));
                paper.lineTo(x(5.6f), y(9.4f));
                paper.lineTo(x(20.4f), y(9.4f));
                paper.lineTo(x(20.4f), y(18.6f));
                paper.close();
                cv.drawPath(paper, fp);
                // 前盖渐变
                fp.setShader(new android.graphics.LinearGradient(x(2f), y(10f), x(2f), y(20.5f),
                    Color.rgb(255, 214, 110), Color.rgb(242, 176, 62),
                    android.graphics.Shader.TileMode.CLAMP));
                Path front = new Path();
                front.moveTo(x(2.5f), y(20f));
                front.lineTo(x(4.4f), y(11.2f));
                front.quadTo(x(4.6f), y(10.4f), x(5.4f), y(10.4f));
                front.lineTo(x(21.6f), y(10.4f));
                front.lineTo(x(21.6f), y(20f));
                front.quadTo(x(21.6f), y(20.8f), x(20.8f), y(20.8f));
                front.lineTo(x(3.3f), y(20.8f));
                front.quadTo(x(2.5f), y(20.8f), x(2.5f), y(20f));
                front.close();
                cv.drawPath(front, fp);
                // 前盖顶部高光
                fp.setShader(new android.graphics.LinearGradient(x(2f), y(10.4f), x(2f), y(14f),
                    Color.argb(150, 255, 255, 255), Color.argb(0, 255, 255, 255),
                    android.graphics.Shader.TileMode.CLAMP));
                cv.drawPath(front, fp);
                fp.setShader(null);
                fill.setColor(color); fill.setAlpha(alpha);
            } else if ("search".equals(n)) {
                circle(10.5f, 10.5f, 6f, false);
                line(15f, 15f, 20.5f, 20.5f);
            } else if ("health".equals(n)) {
                poly(false, false, 3, 12, 8, 12, 10.5f, 6.5f, 14, 17.5f, 16, 12, 21, 12);
            } else if ("clock".equals(n) || "recent".equals(n) || "history".equals(n)) {
                circle(12, 12, 8.5f, false);
                poly(false, false, 12, 7.8f, 12, 12, 15.2f, 13.8f);
                if ("history".equals(n)) poly(false, false, 4.5f, 5, 4.5f, 9, 8.5f, 9);
            } else if ("map".equals(n)) {
                poly(false, false, 4, 6, 9, 4, 15, 6, 20, 4, 20, 18, 15, 20, 9, 18, 4, 20, 4, 6);
                line(9, 4, 9, 18); line(15, 6, 15, 20);
            } else if ("star".equals(n)) {
                Path p = new Path();
                for (int i = 0; i < 10; i++) {
                    double ang = -Math.PI / 2 + i * Math.PI / 5;
                    float rad = i % 2 == 0 ? 8.6f : 3.8f;
                    float px = 12 + (float) (rad * Math.cos(ang));
                    float py = 12 + (float) (rad * Math.sin(ang));
                    if (i == 0) p.moveTo(x(px), y(py)); else p.lineTo(x(px), y(py));
                }
                p.close();
                cv.drawPath(p, stroke);
            } else if ("inbox".equals(n) || "paste".equals(n)) {
                poly(false, false, 3.5f, 13, 7, 13, 8.5f, 16, 15.5f, 16, 17, 13, 20.5f, 13);
                poly(false, false, 3.5f, 13, 3.5f, 19.5f, 20.5f, 19.5f, 20.5f, 13);
                poly(false, false, 12, 3.5f, 12, 10.5f);
                poly(false, false, 8.5f, 7.5f, 12, 11, 15.5f, 7.5f);
            } else if ("basket".equals(n) || "trash".equals(n)) {
                if ("trash".equals(n)) {
                    line(4.5f, 6.5f, 19.5f, 6.5f);
                    poly(false, false, 6, 6.5f, 7, 20, 17, 20, 18, 6.5f);
                    poly(false, false, 9.5f, 6.5f, 9.5f, 4, 14.5f, 4, 14.5f, 6.5f);
                    line(10, 10.5f, 10.4f, 16.5f); line(14, 10.5f, 13.6f, 16.5f);
                } else {
                    poly(false, false, 4, 10, 20, 10, 18.5f, 20, 5.5f, 20, 4, 10);
                    poly(false, false, 8, 10, 12, 4, 16, 10);
                    line(9, 13.5f, 9.4f, 17); line(15, 13.5f, 14.6f, 17);
                }
            } else if ("toolbox".equals(n)) {
                rrect(3, 8, 21, 19.5f, 2.5f, false);
                poly(false, false, 9, 8, 9, 5.5f, 15, 5.5f, 15, 8);
                line(3, 13, 21, 13);
                rrect(10.2f, 11.8f, 13.8f, 14.6f, 1f, false);
            } else if ("app".equals(n) || "phone".equals(n)) {
                rrect(7, 2.8f, 17, 21.2f, 2.5f, false);
                line(10.5f, 18.6f, 13.5f, 18.6f);
            } else if ("terminal".equals(n)) {
                rrect(3, 4.5f, 21, 19.5f, 3f, false);
                poly(false, false, 7, 9, 10.5f, 12, 7, 15);
                line(12.5f, 15.5f, 17, 15.5f);
            } else if ("globe".equals(n)) {
                circle(12, 12, 8.5f, false);
                line(3.5f, 12, 20.5f, 12);
                arc(8, 3.5f, 16, 20.5f, 90, 180);
                arc(8, 3.5f, 16, 20.5f, 270, 180);
            } else if ("convert".equals(n)) {
                arc(5, 4.5f, 19, 18.5f, -30, 150);
                poly(false, false, 16.2f, 3.8f, 19.2f, 7.2f, 15.2f, 8.2f);
                arc(5, 5.5f, 19, 19.5f, 150, 150);
                poly(false, false, 7.8f, 20.2f, 4.8f, 16.8f, 8.8f, 15.8f);
            } else if ("ratio".equals(n) || "swap".equals(n)) {
                poly(false, false, 4, 8, 17, 8);
                poly(false, false, 14.5f, 5, 17.5f, 8, 14.5f, 11);
                poly(false, false, 20, 16, 7, 16);
                poly(false, false, 9.5f, 13, 6.5f, 16, 9.5f, 19);
            } else if ("info".equals(n)) {
                circle(12, 12, 8.5f, false);
                circle(12, 8, 1.15f, true);
                line(12, 11.2f, 12, 16.5f);
            } else if ("list".equals(n) || "changelog".equals(n)) {
                line(8.5f, 6.5f, 20, 6.5f); line(8.5f, 12, 20, 12); line(8.5f, 17.5f, 20, 17.5f);
                circle(4.8f, 6.5f, 1.1f, true); circle(4.8f, 12, 1.1f, true); circle(4.8f, 17.5f, 1.1f, true);
            } else if ("menu".equals(n)) {
                line(4.5f, 7, 19.5f, 7); line(4.5f, 12, 19.5f, 12); line(4.5f, 17, 19.5f, 17);
            } else if ("plus".equals(n) || "new".equals(n)) {
                line(12, 5, 12, 19); line(5, 12, 19, 12);
            } else if ("sun".equals(n)) {
                circle(12, 12, 4f, false);
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4;
                    line(12 + (float) (6.2 * Math.cos(a)), 12 + (float) (6.2 * Math.sin(a)),
                         12 + (float) (8.4 * Math.cos(a)), 12 + (float) (8.4 * Math.sin(a)));
                }
            } else if ("moon".equals(n)) {
                // 对称月牙：外圆心 (12,12) r=8，内切圆心 (15.5,9.5) r=6.8
                Path p = new Path();
                p.arcTo(new RectF(x(4), y(4), x(20), y(20)), -55, 290, false);
                p.arcTo(new RectF(x(8.7f), y(2.7f), x(22.3f), y(16.3f)), 125, -250, false);
                p.close();
                cv.drawPath(p, stroke);
            } else if ("settings".equals(n)) {
                circle(12, 12, 3.2f, false);
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4;
                    line(12 + (float) (6.4 * Math.cos(a)), 12 + (float) (6.4 * Math.sin(a)),
                         12 + (float) (8.6 * Math.cos(a)), 12 + (float) (8.6 * Math.sin(a)));
                }
                circle(12, 12, 6.4f, false);
            } else if ("more".equals(n)) {
                circle(12, 5.5f, 1.5f, true); circle(12, 12, 1.5f, true); circle(12, 18.5f, 1.5f, true);
            } else if ("close".equals(n)) {
                line(6, 6, 18, 18); line(18, 6, 6, 18);
            } else if ("copy".equals(n)) {
                rrect(8.5f, 8.5f, 20, 20, 2.5f, false);
                poly(false, false, 15.5f, 8.5f, 15.5f, 6f, 15.5f, 4.2f, 13.7f, 4.2f, 6f, 4.2f, 4.2f, 6f, 4.2f, 13.7f, 6f, 15.5f, 8.5f, 15.5f);
            } else if ("cut".equals(n)) {
                circle(6.5f, 6.5f, 2.6f, false); circle(6.5f, 17.5f, 2.6f, false);
                line(8.6f, 8.2f, 19.5f, 19); line(8.6f, 15.8f, 19.5f, 5);
            } else if ("share".equals(n) || "openWith".equals(n)) {
                poly(false, false, 12, 15, 12, 4);
                poly(false, false, 7.5f, 8, 12, 3.5f, 16.5f, 8);
                poly(false, false, 5.5f, 12, 5.5f, 19.5f, 18.5f, 19.5f, 18.5f, 12);
            } else if ("chevronLeft".equals(n)) {
                poly(false, false, 15, 5, 8, 12, 15, 19);
            } else if ("chevronRight".equals(n)) {
                poly(false, false, 9, 5, 16, 12, 9, 19);
            } else if ("up".equals(n)) {
                poly(false, false, 12, 19.5f, 12, 5);
                poly(false, false, 6, 10.5f, 12, 4.5f, 18, 10.5f);
            } else if ("home".equals(n)) {
                poly(false, false, 4, 11, 12, 4, 20, 11);
                poly(false, false, 6.5f, 9.5f, 6.5f, 20, 17.5f, 20, 17.5f, 9.5f);
                poly(false, false, 10, 20, 10, 14.5f, 14, 14.5f, 14, 20);
            } else if ("refresh".equals(n)) {
                // 圆弧开口在右上，箭头尖正好落在弧的端点上，不再错位走样
                arc(5.2f, 5.2f, 18.8f, 18.8f, -55, 295);
                poly(false, false, 15.9f, 6.4f, 16.1f, 3.1f);
                poly(false, false, 15.9f, 6.4f, 19.2f, 6.2f);
            } else if ("edit".equals(n)) {
                poly(false, false, 5, 19, 6.2f, 14.8f, 16.5f, 4.5f, 19.5f, 7.5f, 9.2f, 17.8f, 5, 19);
                line(14.5f, 6.5f, 17.5f, 9.5f);
            } else if ("archive".equals(n) || "compress".equals(n)) {
                rrect(4.5f, 3.5f, 19.5f, 20.5f, 2.5f, false);
                line(4.5f, 8, 19.5f, 8);
                line(12, 8, 12, 11); line(12, 13, 12, 15.5f);
                rrect(10.4f, 16.6f, 13.6f, 19.2f, 0.8f, false);
            } else if ("extract".equals(n) || "package".equals(n) || "apk".equals(n)) {
                poly(false, false, 12, 3.5f, 20, 7.5f, 20, 16.5f, 12, 20.5f, 4, 16.5f, 4, 7.5f, 12, 3.5f);
                poly(false, false, 4, 7.5f, 12, 11.5f, 20, 7.5f);
                line(12, 11.5f, 12, 20.5f);
                if ("apk".equals(n)) { circle(12, 15.8f, 1.2f, true); }
            } else if ("link".equals(n)) {
                arc(3.5f, 9, 12.5f, 18, 90, 180);
                arc(11.5f, 6, 20.5f, 15, 270, 180);
                line(8.5f, 15.5f, 15.5f, 8.5f);
            } else if ("checkSquare".equals(n) || "selectAll".equals(n)) {
                rrect(4.5f, 4.5f, 19.5f, 19.5f, 3.5f, false);
                poly(false, false, 8, 12.5f, 11, 15.5f, 16.5f, 8.5f);
            } else if ("eye".equals(n)) {
                Path p = new Path();
                p.moveTo(x(2.8f), y(12));
                p.quadTo(x(12), y(4.5f), x(21.2f), y(12));
                p.quadTo(x(12), y(19.5f), x(2.8f), y(12));
                p.close();
                cv.drawPath(p, stroke);
                circle(12, 12, 3.2f, false);
            } else if ("key".equals(n) || "lock".equals(n) || "hash".equals(n)) {
                if ("hash".equals(n)) {
                    line(9.5f, 4, 8, 20); line(16, 4, 14.5f, 20);
                    line(4.5f, 9.5f, 20, 9.5f); line(4, 15, 19.5f, 15);
                } else if ("lock".equals(n)) {
                    rrect(5.5f, 10.5f, 18.5f, 20, 2.5f, false);
                    arc(8, 4, 16, 13, 180, 180);
                    circle(12, 15.2f, 1.4f, true);
                } else {
                    circle(8, 15.5f, 4.5f, false);
                    line(11.2f, 12.3f, 20, 3.5f);
                    line(16.5f, 7, 19.5f, 10);
                    line(13.8f, 9.7f, 16.3f, 12.2f);
                }
            } else if ("sort".equals(n)) {
                line(5, 6.5f, 15, 6.5f); line(5, 12, 12, 12); line(5, 17.5f, 9, 17.5f);
                poly(false, false, 17, 9, 17, 19);
                poly(false, false, 14, 16, 17, 19.2f, 20, 16);
            } else if ("image".equals(n)) {
                rrect(3.5f, 5, 20.5f, 19, 3f, false);
                circle(8.5f, 10, 1.8f, false);
                poly(false, false, 4, 17.5f, 9.5f, 12.5f, 13, 15.5f, 15.5f, 13, 20, 17.5f);
            } else if ("video".equals(n)) {
                rrect(3, 5.5f, 21, 18.5f, 3.5f, false);
                poly(true, true, 10.2f, 9.2f, 10.2f, 14.8f, 15.2f, 12);
            } else if ("audio".equals(n)) {
                poly(false, false, 9.5f, 18, 9.5f, 6, 18, 4.2f, 18, 16);
                circle(6.8f, 18, 2.7f, false); circle(15.3f, 16, 2.7f, false);
            } else if ("text".equals(n)) {
                docShape();
                line(9, 12, 15, 12); line(9, 15.5f, 15, 15.5f);
            } else if ("pdf".equals(n) || "doc".equals(n)) {
                docShape();
                line(9, 12.5f, 15, 12.5f); line(9, 16, 13.5f, 16);
            } else if ("sheet".equals(n)) {
                docShape();
                line(6, 12, 18, 12); line(12, 7.5f, 12, 20.5f);
            } else if ("slides".equals(n)) {
                rrect(3.5f, 4.5f, 20.5f, 16.5f, 2.5f, false);
                poly(true, true, 10.5f, 8, 10.5f, 13, 14.8f, 10.5f);
                line(12, 16.5f, 12, 19.5f); line(8, 20.5f, 16, 20.5f);
            } else if ("code".equals(n)) {
                poly(false, false, 8.5f, 7, 4, 12, 8.5f, 17);
                poly(false, false, 15.5f, 7, 20, 12, 15.5f, 17);
                line(13.5f, 5, 10.5f, 19);
            } else if ("warning".equals(n)) {
                poly(false, false, 12, 4, 21.5f, 19.5f, 2.5f, 19.5f, 12, 4);
                line(12, 10, 12, 14.5f); circle(12, 17.2f, 1.1f, true);
            } else if ("check".equals(n)) {
                poly(false, false, 5, 12.5f, 10, 17.5f, 19, 6.5f);
            } else if ("open".equals(n)) {
                poly(false, false, 5, 19, 5, 7, 13, 7, 15.5f, 9.5f, 19, 9.5f);
                poly(false, false, 3.8f, 19, 6.5f, 12.5f, 20.5f, 12.5f, 18.5f, 19, 3.8f, 19);
            } else if ("play".equals(n)) {
                poly(true, true, 8.5f, 5.5f, 8.5f, 18.5f, 19, 12);
            } else if ("pause".equals(n)) {
                rrect(7, 5.5f, 10.2f, 18.5f, 1.2f, true);
                rrect(13.8f, 5.5f, 17, 18.5f, 1.2f, true);
            } else if ("fullscreen".equals(n)) {
                poly(false, false, 4, 9.5f, 4, 4, 9.5f, 4);
                poly(false, false, 14.5f, 4, 20, 4, 20, 9.5f);
                poly(false, false, 20, 14.5f, 20, 20, 14.5f, 20);
                poly(false, false, 9.5f, 20, 4, 20, 4, 14.5f);
            } else if ("exitFullscreen".equals(n)) {
                poly(false, false, 9.5f, 4, 9.5f, 9.5f, 4, 9.5f);
                poly(false, false, 20, 9.5f, 14.5f, 9.5f, 14.5f, 4);
                poly(false, false, 14.5f, 20, 14.5f, 14.5f, 20, 14.5f);
                poly(false, false, 4, 14.5f, 9.5f, 14.5f, 9.5f, 20);
            } else if ("rewind".equals(n)) {
                poly(true, true, 11, 6, 11, 18, 4.5f, 12);
                poly(true, true, 19.5f, 6, 19.5f, 18, 13, 12);
            } else if ("forward".equals(n)) {
                poly(true, true, 13, 6, 13, 18, 19.5f, 12);
                poly(true, true, 4.5f, 6, 4.5f, 18, 11, 12);
            } else { // file / unknown
                docShape();
            }
        }
    }
}
