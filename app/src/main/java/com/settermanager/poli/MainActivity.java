package com.settermanager.poli;
import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.app.ProgressDialog;
import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.ClipData;
import android.content.DialogInterface;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.IntentSender;
import android.content.UriPermission;
import android.database.Cursor;
import android.provider.DocumentsContract;
import android.content.pm.Signature;
import android.app.WallpaperManager;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.PlaybackParams;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.StateListDrawable;
import android.graphics.Outline;
import android.view.ViewOutlineProvider;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.StatFs;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.graphics.drawable.Drawable;
import android.graphics.LinearGradient;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import java.net.*;
import java.util.regex.*;
import android.os.Looper;
import android.provider.Settings;
import android.text.InputType;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.util.DisplayMetrics;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.view.animation.DecelerateInterpolator;
import android.view.Window;
import android.view.WindowManager;
import android.view.WindowInsets;
import android.view.WindowInsetsAnimation;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.MimeTypeMap;
import android.widget.*;
import java.io.*;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import java.util.zip.ZipFile;

public class MainActivity extends Activity {
    // glassMode: 0=无玻璃 1=柔光 2=液态玻璃(默认)
    int glassMode = 2;
    boolean dark = false;
    int themeMode = 0; //0跟随系统(默认) 1浅色 2深色
    int langMode = 1; //0跟随系统 1简体中文(默认) 2English
    boolean en = false;
    int lightPalette = 6, darkPalette = 6; // 默认纯白/纯黑
    // 背景：0=跟随配色（纯白就是纯白、纯黑就是纯黑，不强加渐变） 1=渐变色（用户自己选）
    int bgMode = 0;
    int layoutStyle = 0; // 0原生安卓(默认) 1简洁侧边导航 2底部导航+卡片
    int gradPreset = 0; // 0-3 预设，4=自定义
    int gradCount = 3;  // 自定义用 2 色还是 3 色
    int gradSlot = 0;   // 自定义当前在改第几个颜色
    int[] gradCustom = {0xFF38BDF8, 0xFFA78BFA, 0xFFF472B6};
    static final String[] GRAD_PRESET_NAMES = {"青紫粉","海洋","日落","薄荷柠檬","自定义"};
    static final int[][] GRAD_PRESETS = {
        {0xFF38BDF8, 0xFFA78BFA, 0xFFF472B6},
        {0xFF22D3EE, 0xFF3B82F6, 0xFF1E3A8A},
        {0xFFFBBF24, 0xFFF97316, 0xFFDB2777},
        {0xFF6EE7B7, 0xFFA3E635, 0xFFFDE68A}};
    int[] gradColors() {
        if (gradPreset >= 0 && gradPreset < GRAD_PRESETS.length) return GRAD_PRESETS[gradPreset];
        return gradCount == 2 ? new int[]{gradCustom[0], gradCustom[1]}
                              : new int[]{gradCustom[0], gradCustom[1], gradCustom[2]};
    }
    volatile boolean searchCancelled = false;
    // 纯白 / 纯黑追加在末尾，避免已保存的配色序号错位；设置中置于首位展示
    static final String[] LIGHT_PALETTE_NAMES = {"雾蓝","玫粉","薄荷绿","薰衣草","蜜桃橙","奶油黄","纯白"};
    static final int[][] LIGHT_PALETTES = {
        {90,140,200, 214,232,248}, {215,110,150, 252,226,236}, {70,175,140, 218,244,232},
        {145,120,205, 234,226,252}, {235,145,85, 255,236,220}, {205,165,60, 252,243,205},
        {71,85,105, 255,255,255}};
    static final String[] DARK_PALETTE_NAMES = {"深海蓝","炭灰","深紫","墨绿","酒红","午夜黑","纯黑"};
    static final int[][] DARK_PALETTES = {
        {90,180,255, 18,34,56}, {175,190,205, 32,36,42}, {180,140,255, 38,28,64},
        {90,205,165, 16,44,38}, {240,120,145, 56,22,34}, {150,170,220, 8,10,16},
        {203,213,225, 0,0,0}};
    boolean sidebarVisible = true;
    boolean trashDefault = true;
    boolean splashEnabled = true;
    View splashView; Runnable splashFinish;
    LinearLayout sidebar, rightBox;
    TextView storageView; ProgressBar storageBar;
    File termCwd; List<String> termHistory = new ArrayList<>();
    ServerSocket remoteServer; volatile boolean remoteRunning=false;
    File editorFile;
    String editorCharset = "UTF-8";
    float fontScale = 1.0f;
    int sortMode = 0; //0名称 1大小 2时间
    boolean showHidden = false;
    float splitRatio = 0.5f; // 左栏占比
    boolean splitLocked = false; // 分栏锁定防误触（长按分隔条5秒锁/3秒解）
    FogView[] fogViews = new FogView[2];
    AlertDialog settingsDlg; int settingsScrollY = 0; ScrollView settingsSv;
    SharedPreferences prefs;
    final Handler ui = new Handler(Looper.getMainLooper());

    // 双栏分隔条：视觉为 1-2dp 细线 + 中央胶囊小手柄，触摸热区保持 12dp 宽好拖；
    // 颜色跟随主题（纯白浅灰、彩色配色柔和同色系、深色深灰），拖动时手柄高亮。
    class DividerView extends View {
        boolean dragging = false;
        float lockProgress = 0f; // 长按锁定/解锁进度 0~1
        DividerView() { super(MainActivity.this); }
        @Override protected void onDraw(Canvas c) {
            super.onDraw(c);
            int w = getWidth(), h = getHeight();
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            int line = isPureWhite() ? Color.rgb(203, 213, 225)
                : isPureBlack() ? Color.rgb(51, 65, 85)
                : dark ? withAlpha(blend(accent(), Color.rgb(100,116,139), 0.55f), 170)
                       : withAlpha(blend(accent(), Color.rgb(148,163,184), 0.6f), 190);
            paint.setColor(dragging ? accent() : line);
            float lineW = Math.max(1f, dp(1.5f));
            c.drawRect(w / 2f - lineW / 2f, dp(10), w / 2f + lineW / 2f, h - dp(10), paint);
            // 中央胶囊手柄
            float hw = dp(5), hh = dp(44);
            RectF handle = new RectF(w / 2f - hw / 2f, h / 2f - hh / 2f,
                w / 2f + hw / 2f, h / 2f + hh / 2f);
            paint.setColor(dragging ? accent()
                : isPureWhite() ? Color.rgb(148, 163, 184)
                : isPureBlack() ? Color.rgb(100, 116, 139)
                : withAlpha(blend(accent(), dark ? Color.WHITE : Color.rgb(100,116,139), 0.35f), 230));
            c.drawRoundRect(handle, hw / 2f, hw / 2f, paint);
            if (glassMode == 2) {
                paint.setColor(withAlpha(Color.WHITE, dark ? 150 : 210));
                RectF hi = new RectF(handle.left + hw * 0.18f, handle.top + dp(4),
                    handle.left + hw * 0.45f, handle.bottom - dp(4));
                c.drawRoundRect(hi, hw / 4f, hw / 4f, paint);
            }
            // 锁定小提示：手柄正上方一个小锁，不加框不碍眼
            if (splitLocked) {
                float cx = w / 2f, cy = h / 2f - hh / 2f - dp(16);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(Math.max(1.4f, dp(1.6f)));
                paint.setColor(accentText());
                c.drawArc(new RectF(cx - dp(4), cy - dp(7), cx + dp(4), cy + dp(1)), 180, 180, false, paint);
                paint.setStyle(Paint.Style.FILL);
                c.drawRoundRect(new RectF(cx - dp(5), cy - dp(2), cx + dp(5), cy + dp(6)), dp(2), dp(2), paint);
                paint.setColor(dark ? Color.BLACK : Color.WHITE);
                c.drawCircle(cx, cy + dp(2), dp(1.4f), paint);
            }
            // 长按进度弧：绕手柄一圈，满了就锁/解锁
            if (lockProgress > 0.01f) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(Math.max(1.6f, dp(2)));
                paint.setStrokeCap(Paint.Cap.ROUND);
                paint.setColor(accentText());
                float rr = dp(16);
                c.drawArc(new RectF(w/2f-rr, h/2f-rr, w/2f+rr, h/2f+rr), -90, 360*lockProgress, false, paint);
                paint.setStyle(Paint.Style.FILL);
            }
        }
    }
    // 上下雾化条：内容滚到边缘雾化消失；文件夹行靠近边缘时边缘泛黄折射，越近越浓
    class FogView extends View {
        final boolean topFog; float yellow = 0f;
        FogView(boolean top) { super(MainActivity.this); topFog = top; setClickable(false); setFocusable(false); }
        @Override protected void onDraw(Canvas c) {
            int base = isPureWhite() ? Color.WHITE : isPureBlack() ? Color.BLACK
                : dark ? Color.rgb(12,18,36) : Color.rgb(240,246,252);
            int a = bgMode == 1 ? 150 : 235;
            Paint fp = new Paint();
            fp.setShader(new LinearGradient(0, 0, 0, getHeight(),
                topFog ? withAlpha(base, a) : withAlpha(base, 0),
                topFog ? withAlpha(base, 0) : withAlpha(base, a), Shader.TileMode.CLAMP));
            c.drawRect(0, 0, getWidth(), getHeight(), fp);
            if (glassMode == 2 && yellow > 0.02f) {
                int yc = Color.rgb(255, 190, 40);
                fp.setShader(new LinearGradient(0, 0, 0, getHeight(),
                    topFog ? withAlpha(yc, (int)(170*yellow)) : withAlpha(yc, 0),
                    topFog ? withAlpha(yc, 0) : withAlpha(yc, (int)(170*yellow)), Shader.TileMode.CLAMP));
                c.drawRect(0, 0, getWidth(), getHeight(), fp);
                // 边缘折射亮线
                fp.setShader(null);
                fp.setColor(withAlpha(Color.rgb(255, 205, 70), (int)(220*yellow)));
                float lh = Math.max(1.5f, dp(2));
                if (topFog) c.drawRect(0, 0, getWidth(), lh, fp);
                else c.drawRect(0, getHeight()-lh, getWidth(), getHeight(), fp);
            }
        }
        void setYellow(float y) {
            y = Math.max(0f, Math.min(1f, y));
            if (Math.abs(y - yellow) > 0.02f) { yellow = y; invalidate(); }
        }
    }
    // 根布局：抽屉手势拖拽（左边缘右滑打开、打开时左滑关闭，跟手并吸附），
    // 其余触摸原样分发，不影响双栏双指操作与列表滚动。
    class RootLayout extends FrameLayout {
        float shineX = -9999, shineY = -9999, shineA = 0;
        RootLayout() { super(MainActivity.this); setWillNotDraw(false); }
        @Override protected void dispatchDraw(Canvas c) {
            super.dispatchDraw(c);
            if (glassMode == 2 && shineA > 0.01f) {
                Paint sp = new Paint(Paint.ANTI_ALIAS_FLAG);
                float r = dp(150);
                sp.setShader(new RadialGradient(shineX, shineY, r,
                    new int[]{withAlpha(Color.WHITE, (int)(70 * shineA)), withAlpha(Color.WHITE, 0)},
                    null, Shader.TileMode.CLAMP));
                c.drawCircle(shineX, shineY, r, sp);
            }
        }
        @Override public boolean dispatchTouchEvent(MotionEvent e) {
            // 液态玻璃拖动：手指拖到哪，高光跟到哪，松手淡出
            if (glassMode == 2) {
                int act = e.getActionMasked();
                if (act == MotionEvent.ACTION_DOWN || act == MotionEvent.ACTION_MOVE) {
                    shineX = e.getX(); shineY = e.getY(); shineA = 1f; invalidate();
                } else if (act == MotionEvent.ACTION_UP || act == MotionEvent.ACTION_CANCEL) {
                    final float[] a = {1f};
                    ValueAnimator va = ValueAnimator.ofFloat(1f, 0f);
                    va.setDuration(350);
                    va.addUpdateListener(an -> { shineA = (Float) an.getAnimatedValue(); invalidate(); });
                    va.start();
                }
            }
            if (drawerSidebar == null || splashView != null
                    || "tabletLandscape".equals(layoutMode)) {
                return super.dispatchTouchEvent(e);
            }
            int a = e.getActionMasked();
            int slop = ViewConfiguration.get(MainActivity.this).getScaledTouchSlop();
            switch (a) {
                case MotionEvent.ACTION_DOWN: {
                    float x = e.getX();
                    drawerDragCandidate = drawerOpen || x <= dp(28);
                    drawerDragging = false;
                    drawerDragFromOpen = drawerOpen;
                    drawerDragPointerId = e.getPointerId(0);
                    drawerDragStartX = drawerDragLastX = x;
                    drawerDragStartY = e.getY();
                    drawerDragStartTrans = drawerOpen ? drawerSidebar.getTranslationX() : -drawerWidthPx;
                    drawerDragVelocity = 0;
                    drawerDragLastTime = e.getEventTime();
                    break;
                }
                case MotionEvent.ACTION_POINTER_DOWN:
                    // 第二根手指落下：放弃抽屉拖拽候选，保双栏双指操作
                    if (!drawerDragging) drawerDragCandidate = false;
                    break;
                case MotionEvent.ACTION_MOVE: {
                    if (!drawerDragCandidate) break;
                    int idx = e.findPointerIndex(drawerDragPointerId);
                    if (idx < 0) break;
                    float x = e.getX(idx), y = e.getY(idx);
                    float dx = x - drawerDragStartX, dy = y - drawerDragStartY;
                    if (!drawerDragging) {
                        boolean horizontal = Math.abs(dx) > slop && Math.abs(dx) > Math.abs(dy) * 1.2f;
                        boolean rightDir = drawerDragFromOpen ? dx < 0 : dx > 0;
                        if (!horizontal || !rightDir) break;
                        drawerDragging = true;
                        if (drawerAnimator != null) drawerAnimator.cancel();
                        drawerAnimating = false;
                        drawerScrim.setVisibility(View.VISIBLE);
                        drawerSidebar.setVisibility(View.VISIBLE);
                        // 通知子控件取消按下态，避免按钮/列表残留高亮
                        MotionEvent cancel = MotionEvent.obtain(e);
                        cancel.setAction(MotionEvent.ACTION_CANCEL);
                        super.dispatchTouchEvent(cancel);
                        cancel.recycle();
                    }
                    long dt = Math.max(1, e.getEventTime() - drawerDragLastTime);
                    drawerDragVelocity = (x - drawerDragLastX) * 1000f / dt;
                    drawerDragLastX = x; drawerDragLastTime = e.getEventTime();
                    float trans = Math.max(-drawerWidthPx,
                        Math.min(0f, drawerDragStartTrans + dx));
                    drawerSidebar.setTranslationX(trans);
                    drawerScrim.setAlpha(drawerWidthPx == 0 ? 0f : 1f + trans / drawerWidthPx);
                    return true;
                }
                case MotionEvent.ACTION_POINTER_UP:
                    if (drawerDragging
                            && e.getPointerId(e.getActionIndex()) == drawerDragPointerId) {
                        finishDrawerDrag(false);
                        return true;
                    }
                    break;
                case MotionEvent.ACTION_UP:
                    if (drawerDragging) { finishDrawerDrag(false); return true; }
                    drawerDragCandidate = false;
                    break;
                case MotionEvent.ACTION_CANCEL:
                    if (drawerDragging) { finishDrawerDrag(true); return true; }
                    drawerDragCandidate = false;
                    break;
                default:
                    break;
            }
            return super.dispatchTouchEvent(e);
        }
    }
    void finishDrawerDrag(boolean cancelled) {
        drawerDragging = false;
        drawerDragCandidate = false;
        float trans = drawerSidebar == null ? -drawerWidthPx : drawerSidebar.getTranslationX();
        boolean open;
        if (cancelled) open = drawerDragFromOpen;
        else if (drawerDragVelocity > 600) open = true;
        else if (drawerDragVelocity < -600) open = false;
        else open = trans > -drawerWidthPx / 2f;
        animateDrawerTo(open);
    }
    // 抽屉滑入/滑出：约 280ms 减速曲线，遮罩同步淡入淡出；从当前位置续播，可中途反向
    void animateDrawerTo(final boolean open) {
        if (drawerSidebar == null || drawerScrim == null) { drawerOpen = open; return; }
        drawerOpen = open;
        if (drawerAnimator != null) drawerAnimator.cancel();
        final LinearLayout side = drawerSidebar;
        final View scrim = drawerScrim;
        final float from = side.getVisibility() == View.VISIBLE
            ? side.getTranslationX() : -drawerWidthPx;
        final float to = open ? 0f : -drawerWidthPx;
        scrim.setVisibility(View.VISIBLE);
        side.setVisibility(View.VISIBLE);
        side.setTranslationX(from);
        scrim.setAlpha(drawerWidthPx == 0 ? (open ? 1f : 0f) : 1f + from / drawerWidthPx);
        float dist = Math.abs(to - from);
        if (dist < 1f) {
            side.setTranslationX(to);
            scrim.setAlpha(open ? 1f : 0f);
            if (!open) { side.setVisibility(View.GONE); scrim.setVisibility(View.GONE); }
            drawerAnimating = false;
            return;
        }
        long dur = Math.max(120, Math.min(300, Math.round(280f * dist / Math.max(1, drawerWidthPx))));
        drawerAnimating = true;
        drawerAnimator = ValueAnimator.ofFloat(from, to);
        drawerAnimator.setDuration(dur);
        drawerAnimator.setInterpolator(new DecelerateInterpolator(1.6f));
        drawerAnimator.addUpdateListener(anim -> {
            float t = (Float) anim.getAnimatedValue();
            side.setTranslationX(t);
            scrim.setAlpha(drawerWidthPx == 0 ? 0f : Math.max(0f, Math.min(1f, 1f + t / drawerWidthPx)));
        });
        drawerAnimator.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) {
                drawerAnimating = false;
                if (!open && drawerSidebar == side) {
                    side.setVisibility(View.GONE);
                    scrim.setVisibility(View.GONE);
                }
            }
            @Override public void onAnimationCancel(Animator animation) {
                drawerAnimating = false;
            }
        });
        drawerAnimator.start();
    }
    void openDrawerAnimated() { animateDrawerTo(true); }
    void closeDrawerAnimated() {
        if (!drawerOpen && !drawerAnimating && !drawerDragging) return;
        animateDrawerTo(false);
    }
    // 平板横屏常驻侧栏展开：插入固定宽度内层，外层容器宽度平滑展开推开双栏
    void expandResidentSidebar() {
        if (sidebarAnimating || residentSidebarWrap != null || mainRow == null) return;
        sidebarVisible = true; savePrefs();
        DisplayMetrics dm = getResources().getDisplayMetrics();
        float wDp = dm.widthPixels / dm.density;
        residentSidebarWidth = dp(Math.max(232, Math.min(300, wDp * 0.24f)));
        sidebar = buildSidebar();
        residentSidebarWrap = new FrameLayout(this);
        residentSidebarWrap.setClipChildren(true);
        residentSidebarWrap.addView(sidebar, new FrameLayout.LayoutParams(
            residentSidebarWidth, ViewGroup.LayoutParams.MATCH_PARENT));
        residentGap = new View(this);
        mainRow.addView(residentGap, 0, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT));
        mainRow.addView(residentSidebarWrap, 0, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT));
        sidebarAnimating = true;
        final FrameLayout wrap = residentSidebarWrap;
        final View gap = residentGap;
        sidebarAnimator = ValueAnimator.ofFloat(0f, 1f);
        sidebarAnimator.setDuration(280);
        sidebarAnimator.setInterpolator(new DecelerateInterpolator(1.6f));
        sidebarAnimator.addUpdateListener(anim -> {
            float f = (Float) anim.getAnimatedValue();
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) wrap.getLayoutParams();
            lp.width = Math.round(residentSidebarWidth * f);
            wrap.setLayoutParams(lp);
            LinearLayout.LayoutParams glp = (LinearLayout.LayoutParams) gap.getLayoutParams();
            glp.width = Math.round(dp(6) * f);
            gap.setLayoutParams(glp);
        });
        sidebarAnimator.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) { sidebarAnimating = false; }
            @Override public void onAnimationCancel(Animator animation) { sidebarAnimating = false; }
        });
        sidebarAnimator.start();
        updateStorageView();
    }
    // 平板横屏常驻侧栏折叠：宽度平滑收拢后移除，不整页重建
    void collapseResidentSidebar() {
        if (sidebarAnimating || residentSidebarWrap == null || mainRow == null) return;
        sidebarAnimating = true;
        final FrameLayout wrap = residentSidebarWrap;
        final View gap = residentGap;
        final int fromW = wrap.getWidth() > 0 ? wrap.getWidth() : residentSidebarWidth;
        sidebarAnimator = ValueAnimator.ofFloat(1f, 0f);
        sidebarAnimator.setDuration(260);
        sidebarAnimator.setInterpolator(new DecelerateInterpolator(1.6f));
        sidebarAnimator.addUpdateListener(anim -> {
            float f = (Float) anim.getAnimatedValue();
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) wrap.getLayoutParams();
            lp.width = Math.round(fromW * f);
            wrap.setLayoutParams(lp);
            if (gap != null) {
                LinearLayout.LayoutParams glp = (LinearLayout.LayoutParams) gap.getLayoutParams();
                glp.width = Math.round(dp(6) * f);
                gap.setLayoutParams(glp);
            }
        });
        sidebarAnimator.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) {
                sidebarAnimating = false;
                if (residentSidebarWrap == wrap) {
                    mainRow.removeView(wrap);
                    if (gap != null) mainRow.removeView(gap);
                    residentSidebarWrap = null; residentGap = null;
                    sidebar = null; storageView = null; storageBar = null;
                    sidebarVisible = false; savePrefs();
                }
            }
            @Override public void onAnimationCancel(Animator animation) { sidebarAnimating = false; }
        });
        sidebarAnimator.start();
    }

    // 整栏触摸拦截层：任意触摸（文件项/长按/滚动/空白/栏头按钮）先登记活动栏，
    // 再把事件原样交给子控件，不影响点击打开与滚动手势。
    // 按 pointer 追踪每栏正在触摸的手指：两指分别落在左右栏且真正同时按下时，
    // 两栏标签前都带小圆点，底部状态显示「双栏（同时操作）」；
    // 快速交替点击不重叠，不会误判为双栏。
    class PaneContainer extends LinearLayout {
        final int paneIndex;
        PaneContainer(int index) { super(MainActivity.this); paneIndex = index; }
        @Override public boolean dispatchTouchEvent(MotionEvent e) {
            onPaneTouch(paneIndex, e);
            return super.dispatchTouchEvent(e);
        }
    }
    static class Pane {
        File dir;
        List<File> items = new ArrayList<>();
        Set<String> selected = new LinkedHashSet<>();
        boolean multi = false;
        ListView list;
        TextView pathView, infoView, dirNameView, labelView;
        Button headUp, headHome, headRefresh, headMore;
        PaneContainer container;
        FileAdapter adapter;
        int index;
        boolean priv = false; // Root 只读浏览模式
        String privMode = ""; // root
        boolean unreadable = false;
        // 特权目录条目元数据：路径 -> {是否目录, 大小, 修改时间秒}
        Map<String, long[]> privMeta = new HashMap<>();
    }
    Pane[] panes = new Pane[2];
    int active = 0; // 最后触摸/操作的栏，双栏同时操作时依赖活动栏的功能以它为准
    int activeUiMask = -1; // 当前界面上已标小圆点的栏位掩码，-1 表示需重画（新建界面后）
    // 每栏当前按下的 pointerId 集合（多点触控追踪）
    @SuppressWarnings("unchecked")
    final Set<Integer>[] panePointers = new Set[]{new HashSet<Integer>(), new HashSet<Integer>()};
    boolean dualTouch() {
        return !singlePane() && !panePointers[0].isEmpty() && !panePointers[1].isEmpty();
    }
    void onPaneTouch(int idx, MotionEvent e) {
        int a = e.getActionMasked();
        int pid = e.getPointerId(e.getActionIndex());
        switch (a) {
            case MotionEvent.ACTION_DOWN:
                // 本栏新一轮触摸开始，清掉可能残留的旧 pointer 再登记
                panePointers[idx].clear();
                panePointers[idx].add(pid);
                setActive(idx);
                break;
            case MotionEvent.ACTION_POINTER_DOWN:
                panePointers[idx].add(pid);
                setActive(idx);
                break;
            case MotionEvent.ACTION_MOVE: {
                // 正常情况下 DOWN 已登记；这里兜底补登记本栏事件里的 pointer。
                // 分流触摸下本栏只收到属于本栏的 pointer，不会把对栏手指记到本栏。
                boolean changed = false;
                for (int i = 0; i < e.getPointerCount(); i++)
                    if (panePointers[idx].add(e.getPointerId(i))) changed = true;
                if (changed) setActive(idx);
                break;
            }
            case MotionEvent.ACTION_POINTER_UP:
                panePointers[idx].remove(pid);
                afterPaneTouchEnd(idx);
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                panePointers[idx].clear();
                afterPaneTouchEnd(idx);
                break;
            default:
                break;
        }
    }
    void afterPaneTouchEnd(int idx) {
        if (dualTouch()) { setActive(active); return; } // 仍有两指分落双栏，两边都标着
        int other = 1 - idx;
        if (!panePointers[other].isEmpty()) setActive(other); // 只剩对栏手指，标记切到对栏
        else setActive(active); // 全部抬起：保留最后触摸栏的标记，状态由双栏恢复单栏
    }
    List<File> clipboard = new ArrayList<>();
    boolean clipboardCut = false;
    FrameLayout root;
    LinearLayout mainRow, splitBox, topBar, actionBar, paneSwitchBar;
    TextView actionInfo;
    boolean drawerOpen = false;
    String layoutMode = "";
    // 抽屉侧栏动画状态：覆盖层常驻于 root，靠位移/透明度滑入滑出，不整页重建
    View drawerScrim;
    LinearLayout drawerSidebar;
    int drawerWidthPx = 0;
    ValueAnimator drawerAnimator;
    boolean drawerAnimating = false;
    boolean drawerDragCandidate = false, drawerDragging = false, drawerDragFromOpen = false;
    float drawerDragStartX = 0, drawerDragStartY = 0, drawerDragStartTrans = 0;
    float drawerDragLastX = 0; long drawerDragLastTime = 0; float drawerDragVelocity = 0;
    int drawerDragPointerId = -1;
    // 平板横屏常驻侧栏展开/折叠动画（外层容器宽度动画，内层固定宽度不挤压内容）
    FrameLayout residentSidebarWrap;
    View residentGap;
    int residentSidebarWidth = 0;
    ValueAnimator sidebarAnimator;
    boolean sidebarAnimating = false;
    int[] savedScrollPos = new int[2];
    int[] savedScrollTop = new int[2];
    TextView titleView, statusView;
    Button topSearch, topStar, topRecent, topPlus, topTheme, topSettings;
    View divider;
    Button[] toolBtns;
    boolean videoFullscreen = false;
    Button permBtn;
    Boolean lastPermState = null;
    String pendingSafKind = null; // data / obb
    Runnable videoExitFullscreen, videoImmersive;

    String storageRoot() {
        File f = Environment.getExternalStorageDirectory();
        return f != null ? f.getAbsolutePath() : "/sdcard";
    }
    int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    boolean computeEnglish() {
        if (langMode == 2) return true;
        if (langMode == 1) return false;
        String lang = getResources().getConfiguration().locale.getLanguage();
        if (lang != null && lang.startsWith("zh")) return false;
        if ("en".equals(lang)) return true;
        return false;
    }
    String tr(String s) {
        if (!en || s == null) return s;
        if (s.startsWith("/storage/") || s.startsWith("/sdcard")) return s;
        return I18n.translate(s);
    }
    CharSequence trCs(CharSequence s) { return s == null ? null : tr(s.toString()); }
    boolean isPureWhite() { return !dark && lightPalette == LIGHT_PALETTES.length - 1; }
    boolean isPureBlack() { return dark && darkPalette == DARK_PALETTES.length - 1; }
    int textColor() { return isPureWhite() ? Color.rgb(17,24,39)
        : dark ? Color.rgb(240,246,252) : Color.rgb(24,34,48); }
    int subColor() { return dark ? Color.rgb(196,212,230) : Color.rgb(51,65,85); }
    // 强调色作文字时加深（浅色）/提亮（深色），保证与背景对比度足够
    int accentText() { return dark ? blend(accent(), Color.WHITE, 0.25f)
                                   : blend(accent(), Color.BLACK, 0.38f); }
    int dividerColor() { return dark ? Color.argb(90, 175, 192, 212)
                                     : Color.argb(120, 100, 116, 139); }
    int[] palette() { return dark ? DARK_PALETTES[Math.max(0,Math.min(darkPalette,DARK_PALETTES.length-1))]
                                   : LIGHT_PALETTES[Math.max(0,Math.min(lightPalette,LIGHT_PALETTES.length-1))]; }
    int accent() { int[] q = palette(); return Color.rgb(q[0],q[1],q[2]); }
    int tintBase() { int[] q = palette(); return Color.rgb(q[3],q[4],q[5]); }
    int blend(int c1, int c2, float r) {
        return Color.rgb(Math.round(Color.red(c1)+(Color.red(c2)-Color.red(c1))*r),
            Math.round(Color.green(c1)+(Color.green(c2)-Color.green(c1))*r),
            Math.round(Color.blue(c1)+(Color.blue(c2)-Color.blue(c1))*r));
    }
    int withAlpha(int c, int a) { return Color.argb(a, Color.red(c), Color.green(c), Color.blue(c)); }

    // ===== 液态玻璃绘制 =====
    // 边缘折射/色散/镜面高光的画法借鉴了两个开源项目（许可证见 LICENSES）：
    // Kyant0/AndroidLiquidGlass（Apache-2.0）的 SDF 透镜思路，和
    // QWEA0/Liquid-Glass-Android（MIT）的边缘色散与高光。原项目是 Compose/
    // AGSL 实现，这里按纯 Java Canvas 重新写了一遍核心绘制，没有搬代码。
    // 背景颜色听用户的：选纯白就是纯白、纯黑就是纯黑；想要渐变去设置里
    // 自己选（预设或自定义 2~3 色）。玻璃感靠面板自己的高光和折射边，
    // 不靠偷偷给背景上色。静态绘制，无逐帧模糊，列表行不套玻璃。
    class AuroraDrawable extends Drawable {
        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        @Override public void draw(Canvas c) {
            Rect b = getBounds();
            int w = b.width(), h = b.height();
            if (w <= 0 || h <= 0) return;
            int tint = tintBase(), acc = accent();
            // 纯白/纯黑 + 跟随配色：就给纯色，不加任何渐变光晕
            if (bgMode == 0 && (isPureWhite() || isPureBlack())) {
                paint.setShader(null);
                paint.setColor(isPureWhite() ? Color.WHITE : Color.BLACK);
                c.drawRect(b, paint);
                return;
            }
            if (bgMode == 1) {
                // 用户自选渐变：2~3 色斜向渐变 + 同色系柔光团（模拟模糊后的底色）
                int[] gc = gradColors();
                // 整体渐变：整个界面一张图，左浅右深、过渡拉长不跳色。
                // 按钮/面板是半透明玻璃，透出的就是它所在位置的背景色，
                // 所以每个元素颜色随位置走、和背景融在一起，不会断层。
                int[] soft = new int[gc.length];
                for (int i = 0; i < gc.length; i++) {
                    float f = gc.length == 1 ? 0f : i / (float) (gc.length - 1);
                    soft[i] = dark ? blend(gc[i], Color.BLACK, 0.25f + 0.45f * f)
                                   : blend(gc[i], Color.WHITE, 0.62f - 0.42f * f);
                }
                paint.setShader(new LinearGradient(0, 0, w, h * 0.35f, soft, null, Shader.TileMode.CLAMP));
                c.drawRect(b, paint);
                paint.setShader(null);
                if (glassMode == 0) return;
                float[][] pos = {{0.08f,0.06f},{0.9f,0.12f},{0.82f,0.9f}};
                for (int i = 0; i < gc.length; i++) {
                    float cx = w * pos[i][0], cy = h * pos[i][1];
                    float r = Math.max(w, h) * 0.55f;
                    int a = glassMode == 2 ? 70 : 38;
                    paint.setShader(new RadialGradient(cx, cy, r,
                        new int[]{withAlpha(gc[i], a), withAlpha(gc[i], a / 3), withAlpha(gc[i], 0)},
                        new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
                    c.drawCircle(cx, cy, r, paint);
                }
                paint.setShader(null);
                return;
            }
            // 跟随配色：纯色背景，不偷偷加极光/粉色渐变。渐变只在用户选了渐变色时出现。
            paint.setShader(null);
            paint.setColor(tint);
            c.drawRect(b, paint);
        }
        @Override public void setAlpha(int a) { paint.setAlpha(a); }
        @Override public void setColorFilter(ColorFilter f) { paint.setColorFilter(f); }
        @Override public int getOpacity() { return PixelFormat.OPAQUE; }
    }

    class GlassDrawable extends Drawable {
        final float radius; final boolean strong; final boolean sheet;
        int strokeColor = 0; float strokeW = 0;
        float edgeYellow = 0f; float dragOffsetX = 0f; // 拖动/靠近文件夹时的黄色边缘折射
        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        GlassDrawable(float radiusDp, boolean strong, boolean sheet) {
            this.radius = dp(radiusDp); this.strong = strong; this.sheet = sheet;
        }
        void setStroke(float wPx, int color) { strokeW = wPx; strokeColor = color; invalidateSelf(); }
        void setEdgeYellow(float y, float offX) {
            edgeYellow = Math.max(0f, Math.min(1f, y)); dragOffsetX = offX; invalidateSelf();
        }
        @Override public void draw(Canvas c) {
            Rect b = getBounds();
            float w = b.width(), h = b.height();
            if (w <= 0 || h <= 0) return;
            float r = Math.min(radius, Math.min(w, h) / 2f);
            RectF rect = new RectF(b.left, b.top, b.right, b.bottom);
            Path clip = new Path();
            if (sheet) {
                clip.addRoundRect(rect, new float[]{r,r,r,r,0,0,0,0}, Path.Direction.CW);
            } else {
                clip.addRoundRect(rect, r, r, Path.Direction.CW);
            }
            int acc = accent(), tint = tintBase();
            c.save();
            c.clipPath(clip);
            if (glassMode == 0) {
                paint.setShader(null);
                paint.setColor(isPureWhite() ? Color.WHITE : isPureBlack() ? Color.rgb(12,12,14)
                    : blend(dark ? Color.rgb(28,36,48) : Color.WHITE, tint, dark ? 0.45f : 0.35f));
                c.drawRect(rect, paint);
            } else {
                boolean liquid = glassMode == 2;
                int top, mid, bot;
                if (bgMode == 1) {
                    // 渐变背景下玻璃只加一层中性透光，不自己上色：
                    // 透出来的是全局渐变在它那个位置的颜色。
                    int a = liquid ? (strong ? 96 : 72) : (strong ? 150 : 128);
                    int base = dark ? Color.rgb(18,22,32) : Color.WHITE;
                    top = withAlpha(base, Math.min(255, a + 40));
                    mid = withAlpha(base, a);
                    bot = withAlpha(base, a + 16);
                } else if (isPureWhite()) {
                    // 背景纯白，但玻璃本身要看得见：淡蓝透光渐变+折射边框，
                    // 不是雾粉、不是灰。无玻璃档才是全白（上面 glassMode==0）。
                    if (liquid) {
                        top = Color.argb(235, 255, 255, 255);
                        mid = Color.argb(215, 232, 244, 255);
                        bot = Color.argb(225, 219, 236, 255);
                    } else if (glassMode == 1) {
                        top = Color.WHITE; mid = Color.rgb(240, 247, 255); bot = Color.rgb(232, 242, 255);
                    } else top = mid = bot = Color.WHITE;
                } else if (isPureBlack()) {
                    top = mid = bot = Color.rgb(10,10,12);
                } else if (dark) {
                    int a = liquid ? (strong ? 170 : 145) : (strong ? 225 : 205);
                    top = withAlpha(blend(tint, Color.WHITE, 0.10f), a);
                    mid = withAlpha(tint, a);
                    bot = withAlpha(tint, a);
                } else {
                    int a = liquid ? (strong ? 205 : 185) : (strong ? 235 : 220);
                    top = withAlpha(Color.WHITE, Math.min(255, a + 35));
                    mid = withAlpha(blend(Color.WHITE, tint, 0.55f), a);
                    bot = withAlpha(blend(Color.WHITE, accent(), 0.28f), a);
                }
                paint.setShader(new LinearGradient(0, 0, w * 0.55f, h,
                    new int[]{top, mid, bot}, new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
                c.drawRect(rect, paint);
                // 穹顶高光：顶部椭圆白光，玻璃凸起感的来源
                float domeH = Math.min(h * 0.5f, dp(72));
                int domeA = liquid ? (dark ? 56 : 110) : (dark ? 24 : 52);
                paint.setShader(new LinearGradient(0, 0, 0, domeH,
                    withAlpha(Color.WHITE, domeA), withAlpha(Color.WHITE, 0), Shader.TileMode.CLAMP));
                RectF dome = new RectF(rect.left + w * 0.06f, rect.top - domeH * 0.72f,
                    rect.right - w * 0.06f, rect.top + domeH * 0.28f);
                c.drawOval(dome, paint);
                if (liquid) {
                    // 斜向反光带：一条柔和的亮带斜扫过面板
                    float sh = dragOffsetX;
                    paint.setShader(new LinearGradient(sh - w * 0.3f, 0, sh + w * 1.3f, h * 0.35f,
                        new int[]{withAlpha(Color.rgb(125,211,252), 0), withAlpha(dark ? Color.WHITE : Color.rgb(186,230,253), dark ? 40 : 85),
                                  withAlpha(Color.WHITE, 0)},
                        new float[]{0.18f, 0.42f, 0.66f}, Shader.TileMode.CLAMP));
                    c.drawRect(rect, paint);
                    { // 底部彩色折射：浅色模式也要看得见玻璃
                    paint.setShader(new LinearGradient(0, 0, w, 0,
                        new int[]{withAlpha(Color.rgb(56,189,248), 0),
                                  withAlpha(blend(acc, Color.rgb(56,189,248), 0.5f), dark ? 52 : 72),
                                  withAlpha(Color.rgb(244,114,182), 0)},
                        new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
                    c.drawRect(rect.left, rect.bottom - dp(3), rect.right, rect.bottom, paint);
                    }
                }
                paint.setShader(null);
                if (liquid && edgeYellow > 0.02f) {
                    // 黄色边缘折射：越靠近越浓，沿圆角内侧一圈柔光，不描硬边
                    int yc = Color.rgb(255, 190, 40);
                    paint.setStyle(Paint.Style.STROKE);
                    for (int i = 0; i < 3; i++) {
                        float inset = dp(1.5f) + i * dp(2.2f);
                        paint.setStrokeWidth(dp(2.4f));
                        paint.setColor(withAlpha(yc, (int)((150 - i * 42) * edgeYellow)));
                        RectF er = new RectF(rect.left + inset, rect.top + inset,
                            rect.right - inset, rect.bottom - inset);
                        float erad = Math.max(0f, r - inset);
                        if (sheet) {
                            Path ep = new Path();
                            ep.addRoundRect(er, new float[]{erad,erad,erad,erad,0,0,0,0}, Path.Direction.CW);
                            c.drawPath(ep, paint);
                        } else c.drawRoundRect(er, erad, erad, paint);
                    }
                    paint.setStyle(Paint.Style.FILL);
                }
            }
            c.restore();
            // 面板框要在，但不要灰框：液态玻璃边缘折射框——
            // 上边白亮、左边青、右边紫蓝、下边淡蓝，渐变描边一圈。
            if (glassMode != 0) {
                boolean liquid2 = glassMode == 2;
                float inset = dp(0.9f);
                RectF fr = new RectF(rect.left + inset, rect.top + inset,
                    rect.right - inset, rect.bottom - inset);
                float frad = Math.max(0f, r - inset);
                int aTop = liquid2 ? (dark ? 200 : 255) : 150;
                int aSide = liquid2 ? (dark ? 150 : 190) : 110;
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(Math.max(1.2f, dp(liquid2 ? 1.6f : 1.1f)));
                paint.setShader(new LinearGradient(fr.left, fr.top, fr.right, fr.bottom,
                    new int[]{withAlpha(Color.WHITE, aTop),
                              withAlpha(Color.rgb(56,189,248), aSide),
                              withAlpha(Color.rgb(129,140,248), aSide),
                              withAlpha(dark ? Color.rgb(125,211,252) : Color.rgb(147,197,253), aSide)},
                    new float[]{0f, 0.38f, 0.72f, 1f}, Shader.TileMode.CLAMP));
                if (sheet) {
                    Path fp2 = new Path();
                    fp2.addRoundRect(fr, new float[]{frad,frad,frad,frad,0,0,0,0}, Path.Direction.CW);
                    c.drawPath(fp2, paint);
                } else c.drawRoundRect(fr, frad, frad, paint);
                // 内侧第二道细高光，玻璃厚度的感觉
                if (liquid2) {
                    float in2 = dp(2.6f);
                    RectF fr2 = new RectF(rect.left + in2, rect.top + in2,
                        rect.right - in2, rect.bottom - in2);
                    float frad2 = Math.max(0f, r - in2);
                    paint.setStrokeWidth(Math.max(1f, dp(1f)));
                    paint.setShader(new LinearGradient(0, fr2.top, 0, fr2.bottom,
                        withAlpha(Color.WHITE, dark ? 90 : 170),
                        withAlpha(Color.rgb(125,211,252), dark ? 40 : 70), Shader.TileMode.CLAMP));
                    if (sheet) {
                        Path fp3 = new Path();
                        fp3.addRoundRect(fr2, new float[]{frad2,frad2,frad2,frad2,0,0,0,0}, Path.Direction.CW);
                        c.drawPath(fp3, paint);
                    } else c.drawRoundRect(fr2, frad2, frad2, paint);
                }
                paint.setShader(null);
            }
            paint.setStyle(Paint.Style.FILL);
        }
        @Override public void setAlpha(int a) { paint.setAlpha(a); }
        @Override public void setColorFilter(ColorFilter f) { paint.setColorFilter(f); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    GlassDrawable glassBg(int radiusDp, boolean strong) {
        return new GlassDrawable(radiusDp, strong, false);
    }
    Drawable rootBg() { return new AuroraDrawable(); }
    // 按钮按下态：玻璃加深+描边点亮，按下有反馈而不是毫无反应
    Drawable glassBtnBg(int radiusDp) {
        GlassDrawable normal = glassBg(radiusDp, false);
        GlassDrawable pressed = glassBg(radiusDp, true);
        StateListDrawable st = new StateListDrawable();
        st.addState(new int[]{android.R.attr.state_pressed}, pressed);
        st.addState(new int[]{}, normal);
        return st;
    }
    // 浮动投影按圆角裁剪，避免 elevation 投出矩形影子
    void glassElevation(View v, final int radiusDp, int elevDp) {
        // 不加投影（灰影也是一圈灰框），只按圆角裁剪内容防切边
        v.setElevation(0);
        v.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), dp(radiusDp));
            }
        });
        v.setClipToOutline(true);
    }
    // 去掉按钮默认投影动画：不然圆角按钮底下投出一个方形大黑边
    void noShadow(View v) {
        v.setElevation(0);
        v.setStateListAnimator(null);
    }
    void setGlassDragState(View v, float yellow, float offX) {
        Drawable d = v.getBackground();
        if (d instanceof GlassDrawable) ((GlassDrawable) d).setEdgeYellow(yellow, offX);
        else if (d instanceof StateListDrawable) {
            StateListDrawable st = (StateListDrawable) d;
            for (int i = 0; i < 2; i++) {
                Drawable cur = st.getStateDrawable(i);
                if (cur instanceof GlassDrawable) ((GlassDrawable) cur).setEdgeYellow(yellow, offX);
            }
        } else if (d instanceof LayerDrawable) {
            Drawable first = ((LayerDrawable) d).getDrawable(0);
            if (first instanceof GlassDrawable) ((GlassDrawable) first).setEdgeYellow(yellow, offX);
        }
    }
    // 液态玻璃长按拖动：长按玻璃按钮后左右拖，玻璃跟手拉伸、高光跟随、
    // 靠近边缘泛黄折射，松手弹性回位。无框。普通点按不受影响。
    void installLiquidDrag(final View v) {
        v.setOnTouchListener(new View.OnTouchListener() {
            float downX, downY; boolean dragging = false, longFired = false;
            Runnable longRun;
            @Override public boolean onTouch(View view, MotionEvent e) {
                if (glassMode != 2) return false;
                int a = e.getActionMasked();
                if (a == MotionEvent.ACTION_DOWN) {
                    downX = e.getRawX(); downY = e.getRawY(); dragging = false; longFired = false;
                    longRun = () -> {
                        longFired = true; dragging = true;
                        view.setPressed(false);
                        if (view.getParent() != null) view.getParent().requestDisallowInterceptTouchEvent(true);
                        view.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
                        view.animate().scaleX(1.05f).scaleY(1.05f).setDuration(140).start();
                    };
                    view.postDelayed(longRun, 420);
                    return false;
                } else if (a == MotionEvent.ACTION_MOVE) {
                    float dx = e.getRawX() - downX, dy = e.getRawY() - downY;
                    if (!dragging) {
                        if (Math.abs(dx) > dp(14) || Math.abs(dy) > dp(14)) {
                            if (longRun != null) view.removeCallbacks(longRun);
                        }
                        return false;
                    }
                    float max = dp(96);
                    float tx = Math.max(-max, Math.min(max, dx));
                    view.setTranslationX(tx);
                    float stretch = Math.min(0.20f, Math.abs(tx) / dp(520));
                    view.setScaleX(1.05f + stretch);
                    view.setScaleY(1.05f - stretch * 0.45f);
                    // 靠近父容器/屏幕边缘越近，黄色折射越浓
                    float yellow = Math.min(1f, Math.abs(tx) / max);
                    View parent = view.getParent() instanceof View ? (View) view.getParent() : null;
                    if (parent != null && parent.getWidth() > 0) {
                        float left = view.getLeft() + tx, right = view.getRight() + tx;
                        float edgeDist = Math.min(left, parent.getWidth() - right);
                        float prox = Math.max(0f, 1f - Math.max(0f, edgeDist) / dp(90));
                        yellow = Math.max(yellow * 0.65f, prox);
                    }
                    setGlassDragState(view, yellow, tx);
                    return true;
                } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                    if (longRun != null) view.removeCallbacks(longRun);
                    if (!dragging) return false;
                    dragging = false;
                    final float fromY = Math.min(1f, Math.abs(view.getTranslationX()) / dp(96));
                    ValueAnimator va = ValueAnimator.ofFloat(1f, 0f);
                    va.setDuration(380);
                    va.setInterpolator(new android.view.animation.OvershootInterpolator(1.6f));
                    final float fromTx = view.getTranslationX();
                    va.addUpdateListener(an -> {
                        float f = (Float) an.getAnimatedValue();
                        view.setTranslationX(fromTx * f);
                        view.setScaleX(1f + 0.05f * f);
                        view.setScaleY(1f + 0.05f * f);
                        setGlassDragState(view, fromY * f, fromTx * f);
                    });
                    va.start();
                    if (view.getParent() != null) view.getParent().requestDisallowInterceptTouchEvent(false);
                    return true; // 吃掉这次抬起，不触发点击
                }
                return dragging;
            }
        });
    }
    // 全局去滚动条大灰条 + 去边缘光晕，功能页内部统一新样子
    void polishTree(View v) {
        if (v == null) return;
        noShadow(v); // 方形黑边投影全去掉，圆角就是圆角
        v.setVerticalScrollBarEnabled(false);
        v.setHorizontalScrollBarEnabled(false);
        if (v instanceof AbsListView) {
            ((AbsListView) v).setFastScrollEnabled(false);
            ((AbsListView) v).setOverScrollMode(View.OVER_SCROLL_NEVER);
        }
        if (v instanceof ScrollView || v instanceof HorizontalScrollView)
            v.setOverScrollMode(View.OVER_SCROLL_NEVER);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) polishTree(g.getChildAt(i));
        }
    }
    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        ShareProvider.authority = getPackageName() + ".share";
        prefs = getSharedPreferences("glassfm", MODE_PRIVATE);
        glassMode = prefs.getInt("glassMode", 2);
        // v1.5 迁移：液态玻璃大改版，旧版默认柔光在纯白下几乎看不见玻璃，
        // 升级后一次性切到液态玻璃；之后用户在设置里改的档位正常保留。
        if (!prefs.contains("glassLiquidV15")) {
            glassMode = 2;
            prefs.edit().putBoolean("glassLiquidV15", true).putInt("glassMode", 2).apply();
        }
        langMode = prefs.contains("langMode") ? prefs.getInt("langMode", 1) : 1;
        en = computeEnglish();
        // 首次安装默认跟随系统；已手动选择过的用户保留其选择
        themeMode = prefs.contains("themeMode") ? prefs.getInt("themeMode", 0) : 0;
        bgMode = prefs.getInt("bgMode", 0);
        layoutStyle = prefs.getInt("layoutStyle", 0);
        gradPreset = prefs.getInt("gradPreset", 0);
        gradCount = prefs.getInt("gradCount", 3);
        gradCustom = new int[]{prefs.getInt("gradC0", 0xFF38BDF8),
            prefs.getInt("gradC1", 0xFFA78BFA), prefs.getInt("gradC2", 0xFFF472B6)};
        lightPalette = prefs.getInt("lightPalette", 6);
        darkPalette = prefs.getInt("darkPalette", 6);
        // v1.4.4 迁移：旧版默认雾蓝/深海蓝(序号0)视为未手动选配色，改为纯白/纯黑；
        // 手动选过其他配色的保留。迁移后在设置里点选任意配色都会正常保存。
        if (!prefs.contains("paletteDefaultV144")) {
            if (lightPalette == 0) lightPalette = 6;
            if (darkPalette == 0) darkPalette = 6;
            prefs.edit().putBoolean("paletteDefaultV144", true)
                .putInt("lightPalette", lightPalette).putInt("darkPalette", darkPalette).putInt("bgMode", bgMode).putInt("layoutStyle", layoutStyle).putInt("gradPreset", gradPreset).putInt("gradCount", gradCount).putInt("gradC0", gradCustom[0]).putInt("gradC1", gradCustom[1]).putInt("gradC2", gradCustom[2]).apply();
        }
        dark = themeMode == 0 ? ((getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES)
                               : themeMode == 2;
        sidebarVisible = prefs.getBoolean("sidebarVisible", true);
        trashDefault = prefs.getBoolean("trashDefault", true);
        splashEnabled = prefs.getBoolean("splashEnabled", true);
        fontScale = prefs.getFloat("fontScale", 1.0f);
        sortMode = prefs.getInt("sortMode", 0);
        showHidden = prefs.getBoolean("showHidden", false);
        splitRatio = prefs.getFloat("splitRatio", 0.5f);
        splitLocked = prefs.getBoolean("splitLocked", false);
        active = Math.max(0, Math.min(1, prefs.getInt("activePane", 0)));
        String leftPath = prefs.getString("leftPath", storageRoot());
        String rightPath = prefs.getString("rightPath", storageRoot() + "/Download");
        if (!new File(rightPath).isDirectory()) rightPath = storageRoot();
        if (!new File(leftPath).isDirectory()) leftPath = storageRoot();
        lastPermState = hasStoragePermission();
        buildUi(leftPath, rightPath);
        refreshBoth();
        updateStatus();
        if (splashEnabled) showSplash(() -> checkPermission(false));
        else checkPermission(false);
    }
    @Override protected void onResume() {
        super.onResume();
        if (panes[0] != null) {
            boolean now = hasStoragePermission();
            if (lastPermState != null && !lastPermState && now) {
                toast("全部文件访问已授权，已刷新");
            }
            lastPermState = now;
            refreshBoth(); updateStatus(); updateStorageView(); updatePermButton();
        }
    }
    @Override protected void onPause() {
        super.onPause();
        savePrefs();
    }
    @Override public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        if (videoFullscreen) {
            // 全屏播放中旋转只调整视频舞台，不重建界面打断播放
            if (videoImmersive != null) ui.postDelayed(videoImmersive, 120);
            return;
        }
        String mode = computeLayoutMode();
        if (!mode.equals(layoutMode)) {
            // 旋转/折叠屏切换布局，保留双栏路径、选中和滚动位置
            rebuildUi();
        } else {
            applySplit();
            updateStatus();
        }
    }
    void savePrefs() {
        if (prefs == null) return;
        SharedPreferences.Editor e = prefs.edit();
        e.putInt("glassMode", glassMode).putBoolean("dark", dark).putInt("themeMode", themeMode).putInt("langMode", langMode).putInt("lightPalette", lightPalette).putInt("darkPalette", darkPalette).putBoolean("sidebarVisible", sidebarVisible).putBoolean("trashDefault", trashDefault).putBoolean("splashEnabled", splashEnabled)
         .putFloat("fontScale", fontScale).putInt("sortMode", sortMode)
         .putBoolean("showHidden", showHidden).putFloat("splitRatio", splitRatio).putBoolean("splitLocked", splitLocked).putInt("activePane", active)
         .putInt("bgMode", bgMode).putInt("layoutStyle", layoutStyle).putInt("gradPreset", gradPreset).putInt("gradCount", gradCount)
         .putInt("gradC0", gradCustom[0]).putInt("gradC1", gradCustom[1]).putInt("gradC2", gradCustom[2]);
        if (panes[0] != null && panes[0].dir != null) e.putString("leftPath", panes[0].dir.getAbsolutePath());
        if (panes[1] != null && panes[1].dir != null) e.putString("rightPath", panes[1].dir.getAbsolutePath());
        e.apply();
    }

    TextView tv(String s, float size, boolean bold, int color) {
        TextView t = new TextView(this);
        t.setText(tr(s)); t.setTextSize(size * fontScale); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }
    Button btn(String s, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(tr(s)); b.setTextSize(14 * fontScale); b.setTextColor(textColor());
        b.setAllCaps(false); b.setGravity(Gravity.CENTER); b.setIncludeFontPadding(false);
        b.setBackground(glassBtnBg(20)); // Material 胶囊按钮
        b.setPadding(dp(16), dp(4), dp(16), dp(4));
        b.setMinHeight(dp(40)); b.setMinimumHeight(dp(40)); b.setMinWidth(dp(64));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(4), dp(4), dp(4), dp(4));
        b.setLayoutParams(lp);
        if (l != null) b.setOnClickListener(l);
        noShadow(b); installLiquidDrag(b);
        return b;
    }

    // 自绘线条图标（Icons.java），跟随主题配色，无 emoji
    Drawable icon(String name, int sizeDp) {
        return Icons.make(name, accentText(), dp(sizeDp));
    }
    Drawable iconTinted(String name, int color, int sizeDp) {
        return Icons.make(name, color, dp(sizeDp));
    }
    Button withIcon(Button b, String name) {
        // 统一 20dp 图标 + 8dp 间距，图标与文字作为一组水平/垂直居中
        b.setCompoundDrawablesWithIntrinsicBounds(icon(name, 20), null, null, null);
        b.setCompoundDrawablePadding(dp(8));
        b.setGravity(Gravity.CENTER);
        b.setIncludeFontPadding(false);
        return b;
    }
    Button btnIcon(String name, String label, View.OnClickListener l) {
        return withIcon(btn(label, l), name);
    }

    GradientDrawable roundedBg(float radiusDp, int fill, int stroke) {
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(radiusDp));
        g.setColor(fill);
        if (stroke != 0) g.setStroke(dp(1), stroke);
        return g;
    }
    Button iconBtn(String iconName, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(""); b.setTextColor(textColor());
        b.setContentDescription(iconName);
        b.setGravity(Gravity.CENTER);
        b.setIncludeFontPadding(false);
        b.setAllCaps(false);
        // 图标作为背景图层严格居中（22dp），避免空文本时 compound drawable 偏位
        // Material 图标按钮：48dp 触摸区，圆形玻璃底，24dp 图标
        LayerDrawable layer = new LayerDrawable(new Drawable[]{glassBg(24, false), icon(iconName, 24)});
        layer.setLayerGravity(1, Gravity.CENTER);
        layer.setLayerSize(1, dp(24), dp(24));
        b.setBackground(layer);
        b.setPadding(0, 0, 0, 0);
        b.setMinHeight(dp(48)); b.setMinimumHeight(dp(48));
        b.setMinWidth(dp(48)); b.setMinimumWidth(dp(48));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(48), dp(48));
        lp.setMargins(dp(2), dp(2), dp(2), dp(2));
        b.setLayoutParams(lp);
        if (l != null) b.setOnClickListener(l);
        noShadow(b); installLiquidDrag(b);
        return b;
    }
    EditText roundedEdit() {
        EditText et = new EditText(this);
        et.setTextColor(textColor());
        et.setHintTextColor(subColor());
        et.setBackground(glassBg(12, true)); // Material 输入框圆角
        et.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(6), dp(6), dp(6), dp(6));
        et.setLayoutParams(lp);
        return et;
    }
    // 布局模式：phoneDrawer=手机/小屏抽屉+单栏，tabletPortrait=平板竖屏抽屉+双栏，tabletLandscape=平板横屏常驻侧栏+双栏
    String computeLayoutMode() {
        DisplayMetrics dm = getResources().getDisplayMetrics();
        Configuration c = getResources().getConfiguration();
        float widthDp = dm.widthPixels / dm.density;
        boolean portrait = c.orientation == Configuration.ORIENTATION_PORTRAIT;
        // 以实际可用宽度为准（兼容折叠屏展开/折叠、分屏窗口、各种 DPI）：
        // <600dp 单栏抽屉；600-839dp 双栏抽屉；>=840dp 横屏常驻侧栏+双栏
        if (widthDp < 600) return "phone";
        if (portrait) return "tabletPortrait";
        if (widthDp < 840) return "phoneLandscape";
        return "tabletLandscape";
    }
    boolean residentSidebar() {
        return sidebarVisible && "tabletLandscape".equals(layoutMode);
    }
    boolean singlePane() { return "phone".equals(layoutMode); }

    Button sideBtn(String iconName, String label, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(tr(label));
        b.setCompoundDrawablesWithIntrinsicBounds(icon(iconName, 24), null, null, null);
        b.setCompoundDrawablePadding(dp(12));
        b.setIncludeFontPadding(false);
        b.setTextSize(15 * fontScale); b.setTextColor(textColor());
        b.setAllCaps(false); b.setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
        // 所有按钮都套透明玻璃边框（安卓原生描边按钮的样子），不再无边框
        b.setBackground(glassBtnBg(24));
        b.setPadding(dp(16), dp(6), dp(16), dp(6));
        b.setMinHeight(dp(52)); b.setMinimumHeight(dp(52));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(8), dp(3), dp(8), dp(3));
        b.setLayoutParams(lp);
        if (l != null) b.setOnClickListener(l);
        noShadow(b);
        return b;
    }
    void updateStorageView() {
        if (storageView == null) return;
        try {
            StatFs sf = new StatFs(storageRoot());
            long total = sf.getTotalBytes(), free = sf.getAvailableBytes(), used = total - free;
            int pct = total > 0 ? (int)(used * 100 / total) : 0;
            storageView.setText(tr("内部存储  " + pct + "%\n" + fmtSize(used) + " 已用，" + fmtSize(free) + " 可用"));
            if (storageBar != null) storageBar.setProgress(pct);
        } catch (Exception e) { storageView.setText(tr("内部存储：读取失败")); }
    }
    LinearLayout buildSidebar() {
        LinearLayout side = new LinearLayout(this);
        side.setOrientation(LinearLayout.VERTICAL);
        side.setBackground(glassBg(20, true));
        glassElevation(side, 20, 6);
        side.setPadding(dp(8), dp(12), dp(8), dp(12));
        TextView appTitle = tv("Setter管理器", 22, true, textColor());
        appTitle.setSingleLine(true);
        appTitle.setPadding(dp(6), dp(4), dp(6), 0);
        side.addView(appTitle);
        TextView appSub = tv("双栏文件空间", 12, false, subColor());
        appSub.setSingleLine(true);
        appSub.setPadding(dp(6), dp(2), dp(6), dp(6));
        side.addView(appSub);
        if (layoutStyle == 1) {
        // 顶部搜索栏（胶囊形，点开搜索），设置和深浅色挪到侧栏底部
        Button searchPill = btnIcon("search", "搜索文件", v -> showSearch(ap()));
        searchPill.setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
        searchPill.setTextColor(subColor());
        searchPill.setBackground(glassBg(24, true));
        searchPill.setPadding(dp(16), dp(4), dp(16), dp(4));
        LinearLayout.LayoutParams splp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        splp.setMargins(dp(8), dp(8), dp(8), dp(4));
        side.addView(searchPill, splp);
        }
        if (!residentSidebar()) {
            Button closeBtn = btnIcon("close", "关闭", v -> closeDrawerAnimated());
            side.addView(closeBtn);
        }
        storageView = tv("", 12, false, subColor());
        storageView.setPadding(dp(6), dp(8), dp(6), dp(2));
        side.addView(storageView);
        storageBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        storageBar.setMax(100);
        storageBar.setProgressTintList(ColorStateList.valueOf(accentText()));
        storageBar.setProgressBackgroundTintList(ColorStateList.valueOf(
            dark ? Color.rgb(51,65,85) : Color.rgb(203,213,225)));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(10));
        blp.setMargins(dp(6), dp(2), dp(6), dp(6));
        side.addView(storageBar, blp);
        permBtn = sideBtn("key", "文件访问权限", v -> showPermissionCenter());
        side.addView(permBtn);
        updatePermButton();
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.addView(tv("探索", 13, true, subColor()));
        box.addView(sideBtn("health", "文件体检", v -> showHealthCheck()));
        box.addView(sideBtn("clock", "时光机", v -> showTimeline()));
        box.addView(sideBtn("map", "空间地图", v -> showSpaceMap()));
        box.addView(tv("我的空间", 13, true, subColor()));
        box.addView(sideBtn("star", "收藏夹", v -> showFavorites()));
        box.addView(sideBtn("inbox", "剪贴板收件箱", v -> showClipboardInbox()));
        box.addView(sideBtn("basket", "暂存箱", v -> showTrash()));
        box.addView(tv("工具箱", 13, true, subColor()));
        box.addView(sideBtn("toolbox", "工具箱", v -> showToolbox()));
        box.addView(sideBtn("app", "应用速览", v -> showInstalledApps()));
        box.addView(sideBtn("terminal", "命令台", v -> showTerminal()));
        box.addView(sideBtn("globe", "局域网共享", v -> showRemote()));
        box.addView(tv("常用", 13, true, subColor()));
        box.addView(sideBtn("folder", "根目录", v -> navigate(ap(), new File("/"))));
        box.addView(sideBtn("folder", "Android/data", v -> openRestrictedEntry("data")));
        box.addView(sideBtn("folder", "Android/obb", v -> openRestrictedEntry("obb")));
        box.addView(sideBtn("lock", "Root 只读浏览", v -> openRootBrowser()));
        box.addView(sideBtn("recent", "最近足迹", v -> showRecent()));
        box.addView(sideBtn("ratio", "分栏比例", v -> showRatio()));
        box.addView(sideBtn("info", "关于", v -> showAbout()));
        box.addView(sideBtn("changelog", "更新日志", v -> showChangelog()));
        sv.addView(box);
        side.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        // 底部：左侧长条设置，右侧短胶囊深浅色（仿简洁侧边导航的样子）
        LinearLayout foot = new LinearLayout(this);
        foot.setOrientation(LinearLayout.HORIZONTAL);
        foot.setGravity(Gravity.CENTER_VERTICAL);
        Button setBtn = btnIcon("settings", "设置", v -> showSettings());
        setBtn.setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
        foot.addView(setBtn, new LinearLayout.LayoutParams(0, dp(52), 1.6f));
        Button themeBtn = btnIcon(dark ? "sun" : "moon", dark ? "浅色" : "深色", v -> {
            themeMode = dark ? 1 : 2; dark = themeMode == 2; savePrefs(); rebuildUi();
        });
        foot.addView(themeBtn, new LinearLayout.LayoutParams(0, dp(52), 1f));
        side.addView(foot);
        updateStorageView();
        return side;
    }

    void buildUi(String leftPath, String rightPath) {
        // 先按当前深浅色切换 Activity 主题，后续新建的系统控件
        // （列表、下拉框、勾选框、进度条等）默认文字颜色随之自适应，
        // 避免浅色界面里出现白色文字看不清。
        setTheme(dark ? R.style.AppThemeDark : R.style.AppThemeLight);
        layoutMode = computeLayoutMode();
        if (drawerAnimator != null) { drawerAnimator.cancel(); drawerAnimator = null; }
        if (sidebarAnimator != null) { sidebarAnimator.cancel(); sidebarAnimator = null; }
        drawerAnimating = false; sidebarAnimating = false;
        drawerDragging = false; drawerDragCandidate = false;
        drawerScrim = null; drawerSidebar = null;
        residentSidebarWrap = null; residentGap = null;
        sidebar = null; storageView = null; storageBar = null;
        if ("tabletLandscape".equals(layoutMode)) drawerOpen = false;
        root = new RootLayout();
        root.setBackground(rootBg());
        mainRow = new LinearLayout(this);
        mainRow.setOrientation(LinearLayout.HORIZONTAL);
        mainRow.setPadding(dp(10), dp(10), dp(10), dp(10));
        root.addView(mainRow, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        if (residentSidebar()) {
            sidebar = buildSidebar();
            // 常驻侧栏宽度钳制 260-360dp：大屏不过宽、840dp 横屏也不过窄
            // 外层容器供展开/折叠宽度动画，内层固定宽度，内容不被挤压
            DisplayMetrics dm0 = getResources().getDisplayMetrics();
            float wDp0 = dm0.widthPixels / dm0.density;
            residentSidebarWidth = dp(Math.max(232, Math.min(300, wDp0 * 0.24f)));
            residentSidebarWrap = new FrameLayout(this);
            residentSidebarWrap.setClipChildren(true);
            residentSidebarWrap.addView(sidebar, new FrameLayout.LayoutParams(
                residentSidebarWidth, ViewGroup.LayoutParams.MATCH_PARENT));
            mainRow.addView(residentSidebarWrap, new LinearLayout.LayoutParams(
                residentSidebarWidth, ViewGroup.LayoutParams.MATCH_PARENT));
            residentGap = new View(this);
            mainRow.addView(residentGap, new LinearLayout.LayoutParams(dp(10), ViewGroup.LayoutParams.MATCH_PARENT));
        }

        rightBox = new LinearLayout(this);
        rightBox.setOrientation(LinearLayout.VERTICAL);

        // slim 顶栏：只留图标按钮，操作都进长按菜单/更多菜单/底部操作条
        topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setBackground(glassBg(16, true)); // Material 顶栏
        glassElevation(topBar, 16, 4);
        topBar.setPadding(dp(8), dp(8), dp(8), dp(8));
        topBar.setMinimumHeight(dp(56));
        topBar.addView(iconBtn("menu", v -> {
            if (sidebarAnimating) return;
            if (residentSidebar()) collapseResidentSidebar();
            else if ("tabletLandscape".equals(layoutMode)) expandResidentSidebar();
            else if (drawerOpen) closeDrawerAnimated();
            else openDrawerAnimated();
        }));
        titleView = tv(singlePane() ? "文件" : "双栏浏览", 20, true, textColor());
        titleView.setSingleLine(true);
        titleView.setPadding(dp(6), 0, dp(6), 0);
        topBar.addView(titleView, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        topPlus = iconBtn("plus", v -> showNew(ap())); topBar.addView(topPlus);
        topSearch = btnIcon("search", "搜索", v -> showSearch(ap()));
        topSearch.setTextColor(accentText());
        topBar.addView(topSearch, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(48)));
        if (!singlePane()) {
            topStar = iconBtn("star", v -> showFavorites()); topBar.addView(topStar);
            topRecent = iconBtn("recent", v -> showRecent()); topBar.addView(topRecent);
        }
        topBar.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, orr, ob) -> adjustTopBar(r - l));
        // 竖屏顶栏只留菜单/标题/新建/搜索/更多，深浅色和设置在抽屉里，不挤
        topTheme = iconBtn(dark ? "sun" : "moon", v -> {
            themeMode = dark ? 1 : 2; dark = themeMode == 2; savePrefs(); rebuildUi();
        });
        if (!singlePane()) topBar.addView(topTheme);
        topSettings = iconBtn("settings", v -> showSettings());
        if (!singlePane()) topBar.addView(topSettings);
        topBar.addView(iconBtn("more", v -> showMore(ap())));
        rightBox.addView(topBar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        splitBox = new LinearLayout(this);
        splitBox.setMotionEventSplittingEnabled(true); // 两指可分别操作左右栏，互不抢事件
        splitBox.setOrientation(LinearLayout.HORIZONTAL);
        panes[0] = makePane(0, leftPath);
        panes[1] = makePane(1, rightPath);
        divider = new DividerView();
        setupDividerDrag();
        splitBox.addView(panes[0].container, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, splitRatio));
        splitBox.addView(divider, new LinearLayout.LayoutParams(dp(12), ViewGroup.LayoutParams.MATCH_PARENT));
        splitBox.addView(panes[1].container, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f - splitRatio));
        LinearLayout.LayoutParams splitLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        splitLp.setMargins(0, dp(8), 0, 0);
        // 雾化渐变遮罩：内容滚到上下边缘时从浅到深雾化消失，不硬切
        FrameLayout splitWrap = new FrameLayout(this);
        splitWrap.addView(splitBox, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        for (int fi = 0; fi < 2; fi++) {
            FogView fog = new FogView(fi == 0);
            fogViews[fi] = fog;
            FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52));
            flp.gravity = fi == 0 ? Gravity.TOP : Gravity.BOTTOM;
            splitWrap.addView(fog, flp);
        }
        rightBox.addView(splitWrap, splitLp);

        // 选中后才浮现的底部操作条（不选中不占高度）
        actionBar = new LinearLayout(this);
        actionBar.setOrientation(LinearLayout.HORIZONTAL);
        actionBar.setGravity(Gravity.CENTER_VERTICAL);
        actionBar.setBackground(glassBg(20, true));
        glassElevation(actionBar, 20, 6);
        actionBar.setPadding(dp(12), dp(8), dp(12), dp(8));
        actionInfo = tv("", 13, true, textColor());
        actionInfo.setSingleLine(true);
        actionInfo.setPadding(dp(4), 0, dp(8), 0);
        actionBar.addView(actionInfo);
        HorizontalScrollView actScroll = new HorizontalScrollView(this);
        actScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout actBox = new LinearLayout(this);
        actBox.setOrientation(LinearLayout.HORIZONTAL);
        actBox.setGravity(Gravity.CENTER_VERTICAL);
        String[][] acts = {{"copy","复制"},{"cut","剪切"},{"swap","对栏"},{"share","分享"},{"trash","删除"},{"more","更多"},{"close","取消"}};
        for (int i = 0; i < acts.length; i++) {
            final int ai = i;
            Button ab = btnIcon(acts[i][0], acts[i][1], v -> onActionBar(ai));
            ab.setMinHeight(dp(46)); ab.setMinimumHeight(dp(46));
            actBox.addView(ab);
        }
        actScroll.addView(actBox);
        actionBar.addView(actScroll, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        actionBar.setVisibility(View.GONE);
        LinearLayout.LayoutParams abLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        abLp.setMargins(0, dp(6), 0, 0);
        rightBox.addView(actionBar, abLp);

        // 手机单栏：底部左右栏切换
        paneSwitchBar = new LinearLayout(this);
        paneSwitchBar.setOrientation(LinearLayout.HORIZONTAL);
        paneSwitchBar.setBackground(glassBg(20, true));
        glassElevation(paneSwitchBar, 20, 6);
        paneSwitchBar.setPadding(dp(8), dp(6), dp(8), dp(6));
        for (int i = 0; i < 2; i++) {
            final int pi = i;
            Button pb = btnIcon(i == 0 ? "chevronLeft" : "chevronRight", i == 0 ? "左栏" : "右栏", v -> setActive(pi));
            pb.setGravity(Gravity.CENTER);
            pb.setTag("paneSwitch" + i);
            paneSwitchBar.addView(pb, new LinearLayout.LayoutParams(0, dp(56), 1f)); // Material 底栏
        }
        paneSwitchBar.setVisibility(singlePane() ? View.VISIBLE : View.GONE);
        LinearLayout.LayoutParams psLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        psLp.setMargins(0, dp(6), 0, 0);
        rightBox.addView(paneSwitchBar, psLp);

        if (layoutStyle == 2) {
            // 底部导航：文件 / 搜索 / 工具箱 / 设置
            LinearLayout bottomNav = new LinearLayout(this);
            bottomNav.setOrientation(LinearLayout.HORIZONTAL);
            bottomNav.setGravity(Gravity.CENTER_VERTICAL);
            bottomNav.setBackground(glassBg(20, true));
            glassElevation(bottomNav, 20, 6);
            bottomNav.setPadding(dp(8), dp(6), dp(8), dp(6));
            String[][] nav = {{"folder","文件"},{"search","搜索"},{"toolbox","工具箱"},{"settings","设置"}};
            for (int i = 0; i < nav.length; i++) {
                final int ni = i;
                Button nb = btnIcon(nav[i][0], nav[i][1], v -> {
                    if (ni == 1) showSearch(ap());
                    else if (ni == 2) showToolbox();
                    else if (ni == 3) showSettings();
                });
                if (ni == 0) nb.setTextColor(accentText());
                bottomNav.addView(nb, new LinearLayout.LayoutParams(0, dp(56), 1f));
            }
            LinearLayout.LayoutParams bnLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            bnLp.setMargins(0, dp(8), 0, 0);
            rightBox.addView(bottomNav, bnLp);
        }
        statusView = tv("", 11, false, subColor());
        statusView.setSingleLine(true);
        statusView.setEllipsize(android.text.TextUtils.TruncateAt.END);
        statusView.setPadding(dp(8), dp(5), dp(8), dp(2));
        rightBox.addView(statusView, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        mainRow.addView(rightBox, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));

        // 手机/竖屏抽屉式侧边栏：覆盖层常驻，关闭时隐藏在左侧外，
        // 打开/关闭靠位移与遮罩透明度动画，不再直接蹦出或整页重建。
        // 旋转等重建时按 drawerOpen 直接落在终点位置，不重播动画。
        if (!"tabletLandscape".equals(layoutMode)) {
            drawerScrim = new View(this);
            drawerScrim.setBackgroundColor(Color.argb(140, 0, 0, 0));
            drawerScrim.setOnClickListener(v -> closeDrawerAnimated());
            root.addView(drawerScrim, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            sidebar = buildSidebar();
            drawerSidebar = sidebar;
            DisplayMetrics dm = getResources().getDisplayMetrics();
            drawerWidthPx = Math.min((int)(dm.widthPixels * 0.86f), dp(320)) + dp(6); // Material 抽屉宽上限 320dp
            FrameLayout.LayoutParams dlp = new FrameLayout.LayoutParams(
                drawerWidthPx - dp(6), ViewGroup.LayoutParams.MATCH_PARENT);
            dlp.gravity = Gravity.LEFT;
            dlp.setMargins(dp(6), dp(6), 0, dp(6));
            root.addView(drawerSidebar, dlp);
            if (drawerOpen) {
                drawerSidebar.setTranslationX(0f);
                drawerScrim.setAlpha(1f);
            } else {
                drawerSidebar.setTranslationX(-drawerWidthPx);
                drawerSidebar.setVisibility(View.GONE);
                drawerScrim.setAlpha(0f);
                drawerScrim.setVisibility(View.GONE);
            }
        }

        polishTree(root);
        setContentView(root);
        try {
            int bar = glassMode == 0
                ? (isPureWhite() ? Color.WHITE : isPureBlack() ? Color.BLACK
                    : dark ? Color.rgb(16,22,32) : Color.rgb(238,242,247))
                : dark ? Color.rgb(12,18,36) : Color.rgb(226,240,255);
            getWindow().setStatusBarColor(bar);
            getWindow().setNavigationBarColor(bar);
            int flags = getWindow().getDecorView().getSystemUiVisibility();
            if (dark) flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            else flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            getWindow().getDecorView().setSystemUiVisibility(flags);
        } catch (Exception ignored) {}
        applyPaneVisibility();
        panePointers[0].clear(); panePointers[1].clear();
        activeUiMask = -1;
        setActive(active);
        updateStorageView();
        updateActionBar();
    }

    void applyPaneVisibility() {
        if (panes[0] == null || panes[0].container == null) return;
        if (singlePane()) {
            panes[0].container.setVisibility(active == 0 ? View.VISIBLE : View.GONE);
            panes[1].container.setVisibility(active == 1 ? View.VISIBLE : View.GONE);
            if (divider != null) divider.setVisibility(View.GONE);
            panes[active].container.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        } else {
            panes[0].container.setVisibility(View.VISIBLE);
            panes[1].container.setVisibility(View.VISIBLE);
            if (divider != null) divider.setVisibility(View.VISIBLE);
            applySplit();
        }
        if (paneSwitchBar != null) {
            paneSwitchBar.setVisibility(singlePane() ? View.VISIBLE : View.GONE);
            for (int i = 0; i < paneSwitchBar.getChildCount(); i++) {
                View ch = paneSwitchBar.getChildAt(i);
                if (ch instanceof Button) {
                    ch.setBackground(glassBg(18, i == active));
                    ((Button) ch).setTextColor(i == active ? accentText() : subColor());
                }
            }
        }
    }
    void onActionBar(int ai) {
        Pane p = ap();
        switch (ai) {
            case 0: setClipboard(p, false); break;
            case 1: setClipboard(p, true); break;
            case 2: moveToOther(p); break;
            case 3: shareSelected(p, null); break;
            case 4: confirmDelete(p); break;
            case 5: {
                List<File> sel = selectedFiles(p);
                if (!sel.isEmpty()) showFileMenu(p, sel.get(0)); else showMore(p);
                break;
            }
            case 6:
                p.multi = false; p.selected.clear(); refresh(p); break;
        }
        updateStatus(); updateActionBar();
    }
    void updateActionBar() {
        if (actionBar == null || panes[0] == null || panes[0].dir == null) return;
        Pane p = ap();
        if (p != null && p.multi && !p.selected.isEmpty()) {
            actionBar.setVisibility(View.VISIBLE);
            actionInfo.setText(tr("已选 " + p.selected.size() + " 项"));
        } else {
            actionBar.setVisibility(View.GONE);
        }
    }

    Pane makePane(int index, String path) {
        Pane p = new Pane();
        p.index = index;
        p.dir = new File(path);
        p.container = new PaneContainer(index);
        p.container.setOrientation(LinearLayout.VERTICAL);
        p.container.setBackground(glassBg(16, false));
        glassElevation(p.container, 16, 3);
        p.container.setPadding(dp(8), dp(8), dp(8), dp(8));
        // 栏头两行式：第一行标签+目录名+固定尺寸按钮，第二行完整路径小字+项数。
        // 宽度核算(2000px/1.75=1142dp,侧栏28%后右侧~822dp,50:50每栏~405dp,40:60窄栏~325dp):
        // 标签~54dp + 按钮44dp*个数 + 目录名弹性省略，总宽不超栏宽；窄栏隐藏主页/刷新收进更多。
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView label = tv(index == 0 ? "左栏" : "右栏", 13, true, accentText());
        p.labelView = label;
        label.setSingleLine(true);
        label.setBackground(glassBg(8, true));
        label.setPadding(dp(10), dp(6), dp(10), dp(6));
        label.setOnClickListener(v -> setActive(index));
        head.addView(label, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        p.dirNameView = tv(dirDisplayName(p.dir), 15, true, textColor());
        p.dirNameView.setSingleLine(true);
        p.dirNameView.setEllipsize(android.text.TextUtils.TruncateAt.END);
        p.dirNameView.setPadding(dp(8), dp(4), dp(2), dp(4));
        p.dirNameView.setOnClickListener(v -> inputPath(p));
        head.addView(p.dirNameView, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        p.headUp = iconBtn("up", v -> { setActive(index); goUp(p); });
        p.headHome = iconBtn("home", v -> { setActive(index); navigate(p, new File(storageRoot())); });
        p.headRefresh = iconBtn("refresh", v -> {
            setActive(index); refresh(p);
            v.setRotation(0f);
            v.animate().rotation(360f).setDuration(450)
                .setInterpolator(new DecelerateInterpolator()).start();
        });
        p.headMore = iconBtn("more", v -> { setActive(index); showPaneHeadMenu(p); });
        head.addView(p.headUp); head.addView(p.headHome); head.addView(p.headRefresh); head.addView(p.headMore);
        p.container.addView(head);
        LinearLayout subHead = new LinearLayout(this);
        subHead.setOrientation(LinearLayout.HORIZONTAL);
        subHead.setGravity(Gravity.CENTER_VERTICAL);
        p.pathView = tv(path, 11, false, subColor());
        p.pathView.setSingleLine(true);
        p.pathView.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
        p.pathView.setPadding(dp(8), 0, dp(4), dp(3));
        p.pathView.setOnClickListener(v -> inputPath(p));
        subHead.addView(p.pathView, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        p.infoView = tv("", 11, false, subColor());
        p.infoView.setSingleLine(true);
        p.infoView.setPadding(dp(2), 0, dp(8), dp(3));
        p.infoView.setOnClickListener(v -> {
            setActive(index);
            if (p.priv || p.unreadable) showRestrictedGuide(p, p.dir.getAbsolutePath());
        });
        subHead.addView(p.infoView, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        p.container.addView(subHead);
        p.container.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, orr, ob) -> adjustPaneHead(p, r - l));
        p.list = new ListView(this);
        p.list.setDivider(new ColorDrawable(dividerColor()));
        p.list.setDividerHeight(dp(1));
        p.list.setCacheColorHint(Color.TRANSPARENT);
        p.list.setSelector(new ColorDrawable(Color.TRANSPARENT));
        p.adapter = new FileAdapter(p);
        p.list.setAdapter(p.adapter);
        p.list.setOnItemClickListener((parent, view, pos, id) -> onItemClick(p, pos));
        p.list.setOnItemLongClickListener((parent, view, pos, id) -> { onItemLong(p, pos); return true; });
        // 滚动（含拖滚动条/惯性滑动开始）与键盘焦点进入该栏时同样切活动栏；
        // 触摸本身已由 PaneContainer.dispatchTouchEvent 覆盖，这里兜底非触摸滚动。
        p.list.setOnScrollListener(new AbsListView.OnScrollListener() {
            @Override public void onScrollStateChanged(AbsListView view, int state) {
                if (state != AbsListView.OnScrollListener.SCROLL_STATE_IDLE) setActive(index);
            }
            @Override public void onScroll(AbsListView view, int first, int count, int total) {
                updateFolderEdgeYellow(p, view, first);
            }
        });
        p.list.setOnFocusChangeListener((v, hasFocus) -> { if (hasFocus) setActive(index); });
        p.container.setOnClickListener(v -> setActive(index));
        p.container.addView(p.list, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return p;
    }

    // 文件夹行滚到列表上下边缘时，雾化条边缘泛黄折射，越近越浓，离开淡掉
    void updateFolderEdgeYellow(Pane p, AbsListView view, int first) {
        if (glassMode != 2 || fogViews[0] == null) return;
        float topY = 0f, botY = 0f;
        int listH = view.getHeight();
        for (int i = 0; i < view.getChildCount(); i++) {
            int pos = first + i;
            if (pos < 0 || pos >= p.items.size()) continue;
            if (!p.items.get(pos).isDirectory()) continue;
            View child = view.getChildAt(i);
            float dTop = Math.abs(child.getTop());
            float dBot = Math.abs(listH - child.getBottom());
            topY = Math.max(topY, Math.max(0f, 1f - dTop / dp(76)));
            botY = Math.max(botY, Math.max(0f, 1f - dBot / dp(76)));
        }
        if (fogViews[0] != null) fogViews[0].setYellow(topY);
        if (fogViews[1] != null) fogViews[1].setYellow(botY);
    }
    void setupDividerDrag() {
        divider.setOnTouchListener(new View.OnTouchListener() {
            float startX, startY, startRatio;
            boolean moved = false, toggled = false;
            Runnable lockRun; ValueAnimator progAnim;
            void cancelLock(View v) {
                if (lockRun != null) v.removeCallbacks(lockRun);
                if (progAnim != null) progAnim.cancel();
                if (v instanceof DividerView) { ((DividerView) v).lockProgress = 0f; v.invalidate(); }
            }
            @Override public boolean onTouch(final View v, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) {
                    startX = e.getRawX(); startY = e.getRawY(); startRatio = splitRatio;
                    moved = false; toggled = false;
                    if (v instanceof DividerView) { ((DividerView) v).dragging = true; v.invalidate(); }
                    // 长按锁定防误触：未锁时长按5秒锁定，已锁时长按3秒解锁
                    final long need = splitLocked ? 3000 : 5000;
                    progAnim = ValueAnimator.ofFloat(0f, 1f);
                    progAnim.setDuration(need);
                    progAnim.addUpdateListener(an -> {
                        if (v instanceof DividerView) {
                            ((DividerView) v).lockProgress = (Float) an.getAnimatedValue();
                            v.invalidate();
                        }
                    });
                    progAnim.start();
                    lockRun = () -> {
                        toggled = true;
                        splitLocked = !splitLocked;
                        savePrefs();
                        v.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
                        toast(splitLocked ? "分栏已锁定，长按3秒解锁" : "分栏已解锁");
                        cancelLock(v);
                        v.invalidate();
                    };
                    v.postDelayed(lockRun, need);
                    return true;
                } else if (e.getAction() == MotionEvent.ACTION_MOVE) {
                    float dx = e.getRawX() - startX, dy = e.getRawY() - startY;
                    if (!moved && (Math.abs(dx) > dp(10) || Math.abs(dy) > dp(18))) {
                        moved = true;
                        cancelLock(v); // 开始拖了就不算长按
                    }
                    if (splitLocked || toggled) return true; // 锁定后拖不动，防误触
                    int w = splitBox.getWidth();
                    if (w > 0 && moved) {
                        splitRatio = Math.max(0.25f, Math.min(0.75f, startRatio + dx / w));
                        applySplit();
                    }
                    return true;
                } else if (e.getAction() == MotionEvent.ACTION_UP
                        || e.getAction() == MotionEvent.ACTION_CANCEL) {
                    cancelLock(v);
                    if (v instanceof DividerView) { ((DividerView) v).dragging = false; v.invalidate(); }
                    savePrefs(); updateStatus(); return true;
                }
                return false;
            }
        });
    }
    void applySplit() {
        if (panes[0] == null || panes[0].container == null) return;
        if (splitBox != null && splitBox.getWidth() > 0 && !singlePane()) {
            float wdp = splitBox.getWidth() / getResources().getDisplayMetrics().density;
            if (wdp > 480) {
                float minR = 230f / wdp;
                splitRatio = Math.max(minR, Math.min(1f - minR, splitRatio));
            }
        }
        panes[0].container.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, splitRatio));
        panes[1].container.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f - splitRatio));
    }
    void rebuildUi() {
        String l = panes[0].dir.getAbsolutePath(), r = panes[1].dir.getAbsolutePath();
        Set<String> s0 = new LinkedHashSet<>(panes[0].selected), s1 = new LinkedHashSet<>(panes[1].selected);
        boolean m0 = panes[0].multi, m1 = panes[1].multi;
        for (int i = 0; i < 2; i++) {
            if (panes[i].list != null) {
                savedScrollPos[i] = panes[i].list.getFirstVisiblePosition();
                View first = panes[i].list.getChildAt(0);
                savedScrollTop[i] = first == null ? 0 : first.getTop();
            }
        }
        buildUi(l, r);
        panes[0].selected = s0; panes[1].selected = s1;
        panes[0].multi = m0; panes[1].multi = m1;
        refreshBoth();
        for (int i = 0; i < 2; i++) {
            if (panes[i].list != null && savedScrollPos[i] > 0)
                panes[i].list.setSelectionFromTop(savedScrollPos[i], savedScrollTop[i]);
        }
        updateStatus(); updateActionBar(); savePrefs();
    }

    class FileAdapter extends BaseAdapter {
        Pane pane;
        FileAdapter(Pane p) { pane = p; }
        public int getCount() { return pane.items.size(); }
        public Object getItem(int i) { return pane.items.get(i); }
        public long getItemId(int i) { return i; }
        public View getView(int pos, View convert, ViewGroup parent) {
            File f = pane.items.get(pos);
            LinearLayout row = new LinearLayout(MainActivity.this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            if (layoutStyle == 2) {
                // 卡片样式：一行一张大卡片，图标放大居左，留白多
                row.setPadding(dp(16), dp(14), dp(16), dp(14));
                row.setMinimumHeight(dp(84));
                LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                cardLp.setMargins(dp(8), dp(5), dp(8), dp(5));
                row.setLayoutParams(cardLp);
                row.setBackground(glassBg(20, false));
            } else {
                row.setPadding(dp(16), dp(8), dp(16), dp(8));
                row.setMinimumHeight(dp(64));
            }
            boolean sel = pane.selected.contains(f.getAbsolutePath());
            if (sel) {
                row.setBackground(glassBg(18, true));
            }
            boolean isDir = paneIsDir(pane, f);
            ImageView icon = new ImageView(MainActivity.this);
            icon.setImageDrawable(Icons.file(isDir ? "folder" : iconFor(f), dp(34), dark));
            icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            icon.setPadding(0, 0, 0, 0);
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(40), dp(40));
            ilp.gravity = Gravity.CENTER_VERTICAL;
            ilp.setMargins(0, 0, dp(4), 0);
            row.addView(icon, ilp);
            LinearLayout texts = new LinearLayout(MainActivity.this);
            texts.setOrientation(LinearLayout.VERTICAL);
            TextView name = tv(f.getName().isEmpty() ? "/" : f.getName(), 15, isDir, textColor());
            name.setSingleLine(true);
            name.setEllipsize(android.text.TextUtils.TruncateAt.END);
            texts.addView(name);
            long[] meta = pane.priv ? pane.privMeta.get(f.getAbsolutePath()) : null;
            String sub = (isDir ? "文件夹" : fmtSize(meta != null ? meta[1] : f.length()))
                + "  ·  " + fmtTime(meta != null ? meta[2] * 1000L : f.lastModified())
                + (pane.priv ? "  ·  只读" : "");
            texts.addView(tv(sub, 11, false, subColor()));
            row.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            if (pane.multi || sel) {
                CheckBox cb = new CheckBox(MainActivity.this);
                cb.setButtonTintList(ColorStateList.valueOf(accentText()));
                cb.setChecked(sel);
                cb.setFocusable(false); cb.setClickable(false);
                row.addView(cb);
            } else if (isDir) {
                ImageView chev = new ImageView(MainActivity.this);
                chev.setImageDrawable(iconTinted("chevronRight", subColor(), 20));
                chev.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
                LinearLayout.LayoutParams clp2 = new LinearLayout.LayoutParams(dp(22), dp(22));
                clp2.gravity = Gravity.CENTER_VERTICAL;
                row.addView(chev, clp2);
            }
            return row;
        }
    }
    String iconFor(File f) {
        if (f.isDirectory()) return "folder";
        String n = f.getName().toLowerCase(Locale.US);
        if (n.matches(".*\\.(jpg|jpeg|png|gif|webp|bmp|svg|heic)$")) return "image";
        if (n.matches(".*\\.(mp4|mkv|avi|mov|webm|3gp|m4v|ts|flv)$")) return "video";
        if (n.matches(".*\\.(mp3|wav|flac|ogg|m4a|aac|amr|opus|wma|aiff|ape|ncm)$")) return "audio";
        if (ArchiveUtil.isArchive(f)) return "archive";
        if (n.endsWith(".apk")) return "apk";
        if (n.endsWith(".pdf")) return "pdf";
        if (n.matches(".*\\.(xls|xlsx|csv)$")) return "sheet";
        if (n.matches(".*\\.(ppt|pptx)$")) return "slides";
        if (n.matches(".*\\.(doc|docx|odt|rtf)$")) return "doc";
        if (n.matches(".*\\.(java|py|html|htm|css|js|json|xml|c|cpp|h|kt|sh|ustx|yaml|yml|ini|cfg|properties)$")) return "code";
        if (n.matches(".*\\.(txt|md|log|csv)$")) return "text";
        return "file";
    }
    String fmtSize(long s) {
        if (s < 1024) return s + " B";
        String[] u = {"KB","MB","GB","TB"};
        double v = s;
        int i = -1;
        while (v >= 1024 && i < u.length - 1) { v /= 1024; i++; }
        return String.format(Locale.US, "%.1f %s", v, u[i]);
    }
    String fmtTime(long t) {
        if (t <= 0) return "-";
        return new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA).format(new Date(t));
    }

    void setActive(int i) {
        i = Math.max(0, Math.min(1, i));
        // 不画框了：正在用的那栏，标签前多一个小圆点，底色也稍微亮一点。
        // 双指同时操作双栏时两边都带圆点；否则只标最后触摸的那栏。
        int mask = dualTouch() ? 0x3 : (1 << i);
        if (i == active && mask == activeUiMask && panes[i] != null && panes[i].container != null
                && statusView != null) {
            // 活动状态未变：触摸/滚动高频回调直接返回，不重设背景与布局，避免打断滚动手势
            return;
        }
        active = i;
        for (int k = 0; k < 2; k++) {
            if (panes[k] == null || panes[k].container == null) continue;
            boolean on = (mask & (1 << k)) != 0;
            panes[k].container.setBackground(glassBg(16, on));
            if (panes[k].labelView != null) {
                panes[k].labelView.setText(on ? (k == 0 ? "● 左栏" : "● 右栏")
                                              : (k == 0 ? "左栏" : "右栏"));
                panes[k].labelView.setTextColor(on ? accentText() : subColor());
                panes[k].labelView.setBackground(glassBg(8, on));
            }
        }
        activeUiMask = mask;
        applyPaneVisibility();
        updateStatus();
        updateActionBar();
        if (prefs != null) prefs.edit().putInt("activePane", active).apply();
    }
    Pane ap() { return panes[active]; }
    Pane other() { return panes[1 - active]; }
    Pane otherOf(Pane p) { return panes[1 - p.index]; }

    void refreshBoth() { refresh(panes[0]); refresh(panes[1]); }
    boolean paneIsDir(Pane p, File f) {
        if (p != null && p.priv) {
            long[] m = p.privMeta.get(f.getAbsolutePath());
            if (m != null) return m[0] == 1;
        }
        return f.isDirectory();
    }
    void refresh(Pane p) {
        if (p == null || p.dir == null) return;
        if (p.priv) { refreshPrivileged(p); return; }
        List<File> list = new ArrayList<>();
        File[] arr = null;
        try { arr = p.dir.listFiles(); } catch (Exception ignored) {}
        if (arr != null) {
            for (File f : arr) {
                if (!showHidden && f.getName().startsWith(".")) continue;
                list.add(f);
            }
        }
        Collections.sort(list, (a, b) -> {
            if (a.isDirectory() != b.isDirectory()) return a.isDirectory() ? -1 : 1;
            if (sortMode == 1) return Long.compare(b.length(), a.length());
            if (sortMode == 2) return Long.compare(b.lastModified(), a.lastModified());
            return a.getName().compareToIgnoreCase(b.getName());
        });
        p.items = list;
        p.selected.retainAll(pathsOf(list));
        if (p.selected.isEmpty()) p.multi = false;
        p.pathView.setText(p.dir.getAbsolutePath());
        if (p.dirNameView != null) p.dirNameView.setText(tr(dirDisplayName(p.dir)));
        String perm = hasStoragePermission() ? "" : "  未授权全部文件访问";
        p.unreadable = arr == null;
        if (arr == null) p.infoView.setText(tr("无法读取 · 点这里授权"));
        else p.infoView.setText(tr(list.size() + " 项" + (p.multi ? " · 已选 " + p.selected.size() : "") + perm));
        p.adapter.notifyDataSetChanged();
        if (panes[active] == p || dualTouch()) { updateActionBar(); updateStatus(); }
    }
    Set<String> pathsOf(List<File> list) {
        Set<String> s = new HashSet<>();
        for (File f : list) s.add(f.getAbsolutePath());
        return s;
    }
    // 内部存储根目录为浏览边界：规范化路径并判断是否越界
    String canonPath(File f) {
        try { return f.getCanonicalPath(); } catch (Exception e) { return f.getAbsolutePath(); }
    }
    boolean withinStorage(File dir) {
        String root = canonPath(new File(storageRoot()));
        String path = canonPath(dir);
        return path.equals(root) || path.startsWith(root + "/");
    }
    boolean isRestrictedPath(String path) {
        if (path == null) return false;
        String sr = storageRoot();
        return path.equals("/data") || path.startsWith("/data/")
            || path.equals(sr + "/Android/data") || path.startsWith(sr + "/Android/data/")
            || path.equals(sr + "/Android/obb") || path.startsWith(sr + "/Android/obb/")
            || path.startsWith("/storage/emulated/0/Android/data")
            || path.startsWith("/storage/emulated/0/Android/obb");
    }
    void navigate(Pane p, File dir) {
        if (dir == null || p == null) return;
        setActive(p.index);
        String path = dir.getAbsolutePath();
        // 受限目录普通权限读不了时给出友好提示（全部文件权限 / SAF / Root）
        boolean readable = dir.isDirectory() && dir.listFiles() != null;
        if (isRestrictedPath(path) && !readable) {
            showRestrictedGuide(p, path);
            return;
        }
        if (!dir.isDirectory()) {
            // 不存在或无权限（如 /work、/data 子目录）：给出授权引导而不是只弹提示
            if (!withinStorage(dir) || isRestrictedPath(path)) {
                showRestrictedGuide(p, path);
            } else {
                toast("不是文件夹或无权限：" + path);
            }
            return;
        }
        p.priv = false; p.privMode = ""; p.privMeta.clear();
        p.dir = dir; p.selected.clear(); p.multi = false;
        addRecent(path); logAct("打开目录 " + path);
        refresh(p); savePrefs(); updateStatus();
    }
    void goUp(Pane p) {
        if (p == null || p.dir == null) return;
        setActive(p.index);
        File parent = p.dir.getParentFile();
        if (parent == null) { toast("已经是系统根目录了"); return; }
        if (p.priv) {
            String pp = parent.getAbsolutePath();
            if (withinStorage(parent) && !isRestrictedPath(pp)) {
                navigate(p, parent);
            } else {
                navigatePrivileged(p, pp, p.privMode);
            }
            return;
        }
        navigate(p, parent);
    }
    void inputPath(Pane p) {
        setActive(p.index);
        EditText et = roundedEdit();
        et.setText(p.dir.getAbsolutePath());
        et.setSingleLine(true);
        dlg().setTitle("输入路径").setView(et)
            .setPositiveButton("前往", (d, w) -> navigate(p, new File(et.getText().toString().trim())))
            .setNegativeButton("取消", null).show();
    }
    void updateStatus() {
        if (statusView == null || panes[0] == null || panes[0].dir == null) return;
        DisplayMetrics dm = getResources().getDisplayMetrics();
        Configuration c = getResources().getConfiguration();
        String glass = glassMode == 0 ? "无玻璃" : glassMode == 1 ? "柔光" : "液态玻璃";
        String head = (dualTouch() && panes[1] != null && panes[1].dir != null)
            ? "当前：双栏（同时操作） · 左栏 " + panes[0].dir.getAbsolutePath()
                + " · 右栏 " + panes[1].dir.getAbsolutePath()
            : "当前：" + (active == 0 ? "左栏" : "右栏") + " · " + ap().dir.getAbsolutePath();
        statusView.setText(tr(head
            + "  |  " + dm.widthPixels + "×" + dm.heightPixels + " · " + dm.densityDpi + "dpi"
            + " · 最小宽 " + c.smallestScreenWidthDp + "dp · " + (c.orientation == Configuration.ORIENTATION_LANDSCAPE ? "横屏" : "竖屏")
            + " · " + glass + " · " + (dark ? "深色" : "浅色") + (clipboard.isEmpty() ? "" : " · 剪贴板 " + clipboard.size() + " 项" + (clipboardCut ? "(剪切)" : "(复制)"))));
    }
    void toast(String s) { Toast.makeText(this, tr(s), Toast.LENGTH_SHORT).show(); }
    // 系统 simple_list_item_1 / spinner 布局的文字颜色来自 Activity 主题，
    // 在浅色弹窗中会残留白色文字；这里统一强制为主题文字色。
    ArrayAdapter<String> textAdapter(String[] labels) {
        String[] shown = new String[labels.length];
        for (int i = 0; i < labels.length; i++) shown[i] = tr(labels[i]);
        return new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, shown) {
            @Override public View getView(int pos, View convert, ViewGroup parent) {
                View v = super.getView(pos, convert, parent);
                if (v instanceof TextView) {
                    TextView t = (TextView) v;
                    t.setTextColor(textColor());
                    t.setTextSize(14 * fontScale);
                    t.setPadding(dp(16), dp(12), dp(16), dp(12));
                }
                v.setBackgroundColor(Color.TRANSPARENT);
                return v;
            }
            @Override public View getDropDownView(int pos, View convert, ViewGroup parent) {
                View v = super.getDropDownView(pos, convert, parent);
                if (v instanceof TextView) {
                    TextView t = (TextView) v;
                    t.setTextColor(textColor());
                    t.setTextSize(14 * fontScale);
                    t.setPadding(dp(16), dp(12), dp(16), dp(12));
                }
                v.setBackgroundColor(dark ? Color.rgb(30,40,56) : Color.WHITE);
                return v;
            }
        };
    }
    ArrayAdapter<String> textAdapter(List<String> labels) {
        return textAdapter(labels.toArray(new String[0]));
    }
    ListView themedList() {
        ListView lv = new ListView(this);
        lv.setDivider(new ColorDrawable(dividerColor()));
        lv.setDividerHeight(dp(1));
        lv.setCacheColorHint(Color.TRANSPARENT);
        lv.setSelector(new ColorDrawable(withAlpha(accent(), 40)));
        return lv;
    }

    // 底部面板背景：液态玻璃贴底面板，仅顶部大圆角，底部直角贴边
    Drawable sheetBg() { return new GlassDrawable(28, true, true); }
    // 真正贴底：gravity=BOTTOM、y=0 无间隙；手机铺满，平板居中限宽但底部贴边
    void applyBottomSheet(Dialog dialog, int maxWidthDp) {
        Window w = dialog.getWindow();
        if (w == null) return;
        // 统一贴底面板背景（顶圆角、底直角）+ 从底部滑入动画。
        // 必须在 show() 之前调用：gravity/宽高/动画一次设好，
        // 避免先在中间出现再往下掉的跳动。
        w.setBackgroundDrawable(sheetBg());
        w.setWindowAnimations(R.style.SheetAnimation);
        WindowManager.LayoutParams attrs = w.getAttributes();
        DisplayMetrics dm = getResources().getDisplayMetrics();
        float widthDp = dm.widthPixels / dm.density;
        attrs.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        attrs.width = widthDp < 640 ? dm.widthPixels
                                     : Math.min(dm.widthPixels, dp(maxWidthDp));
        attrs.height = WindowManager.LayoutParams.WRAP_CONTENT;
        attrs.x = 0;
        attrs.y = 0;
        // 输入法联动由 WindowInsets 手动同步位移（见 attachImeSync），
        // 关掉系统 adjustResize/adjustPan 的跳变式避让，避免键盘收起时面板直接掉落
        attrs.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
            | WindowManager.LayoutParams.SOFT_INPUT_STATE_UNCHANGED;
        w.setAttributes(attrs);
        w.setDimAmount(0.45f);
        try { w.setElevation(0f); } catch (Exception ignored) {}
        // 装饰层按顶部圆角裁剪，背景/内容都不许方形超出圆角成大黑边
        View decor = w.getDecorView();
        decor.setBackgroundColor(Color.TRANSPARENT);
        noShadow(decor);
        decor.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight() + dp(28), dp(28));
            }
        });
        decor.setClipToOutline(true);
        attachImeSync(dialog);
        dialog.setOnShowListener(d -> polishTree(w.getDecorView()));
    }
    // 贴底面板与输入法同步：键盘弹起面板平滑上移贴键盘顶部，
    // 键盘收起平滑落回底部。API 30+ 用 WindowInsetsAnimation 逐帧跟随
    // IME 动画；旧系统用补间动画平滑过渡，不拉长不变形、不直接掉落。
    void attachImeSync(Dialog dialog) {
        final Window w = dialog.getWindow();
        if (w == null) return;
        final View decor = w.getDecorView();
        if ("imeSync".equals(decor.getTag())) return;
        decor.setTag("imeSync");
        final int[] curY = {0};
        final ValueAnimator[] anim = new ValueAnimator[1];
        final java.util.function.IntConsumer setY = ime -> {
            int screenH = getResources().getDisplayMetrics().heightPixels;
            int panelH = decor.getHeight();
            int cap = panelH > 0 ? Math.max(0, screenH - panelH) : ime;
            int target = Math.max(0, Math.min(ime, Math.max(cap, 0)));
            if (target == curY[0]) return;
            curY[0] = target;
            try {
                WindowManager.LayoutParams a = w.getAttributes();
                a.y = target;
                w.setAttributes(a);
            } catch (Exception ignored) {}
        };
        if (Build.VERSION.SDK_INT >= 30) {
            decor.setWindowInsetsAnimationCallback(
                new WindowInsetsAnimation.Callback(WindowInsetsAnimation.Callback.DISPATCH_MODE_CONTINUE_ON_SUBTREE) {
                    @Override public WindowInsets onProgress(WindowInsets insets,
                            java.util.List<WindowInsetsAnimation> running) {
                        int ime = insets.getInsets(WindowInsets.Type.ime()).bottom;
                        int nav = insets.getInsets(WindowInsets.Type.navigationBars()).bottom;
                        setY.accept(Math.max(0, ime - nav));
                        return insets;
                    }
                });
            decor.setOnApplyWindowInsetsListener((v, insets) -> {
                int ime = insets.getInsets(WindowInsets.Type.ime()).bottom;
                int nav = insets.getInsets(WindowInsets.Type.navigationBars()).bottom;
                setY.accept(Math.max(0, ime - nav));
                return insets;
            });
        } else {
            decor.setOnApplyWindowInsetsListener((v, insets) -> {
                android.graphics.Rect rect = new android.graphics.Rect();
                decor.getWindowVisibleDisplayFrame(rect);
                int screenH = getResources().getDisplayMetrics().heightPixels;
                int target = Math.max(0, screenH - rect.bottom);
                if (anim[0] != null) anim[0].cancel();
                final int from = curY[0];
                if (from == target) return insets;
                anim[0] = ValueAnimator.ofInt(from, target);
                anim[0].setDuration(280);
                anim[0].setInterpolator(new DecelerateInterpolator());
                anim[0].addUpdateListener(a -> setY.accept((Integer) a.getAnimatedValue()));
                anim[0].start();
                return insets;
            });
        }
    }
    class TBuilder extends AlertDialog.Builder {
        TBuilder() { super(MainActivity.this, dark ? R.style.DialogThemeDark : R.style.DialogThemeLight); }
        @Override public AlertDialog.Builder setTitle(CharSequence t) { return super.setTitle(trCs(t)); }
        @Override public AlertDialog.Builder setMessage(CharSequence m) { return super.setMessage(trCs(m)); }
        @Override public AlertDialog.Builder setItems(CharSequence[] items, DialogInterface.OnClickListener l) {
            CharSequence[] shown = new CharSequence[items.length];
            for (int i = 0; i < items.length; i++) shown[i] = trCs(items[i]);
            return super.setItems(shown, l);
        }
        @Override public AlertDialog.Builder setSingleChoiceItems(CharSequence[] items, int checked, DialogInterface.OnClickListener l) {
            CharSequence[] shown = new CharSequence[items.length];
            for (int i = 0; i < items.length; i++) shown[i] = trCs(items[i]);
            return super.setSingleChoiceItems(shown, checked, l);
        }
        @Override public AlertDialog.Builder setMultiChoiceItems(CharSequence[] items, boolean[] checked, DialogInterface.OnMultiChoiceClickListener l) {
            CharSequence[] shown = new CharSequence[items.length];
            for (int i = 0; i < items.length; i++) shown[i] = trCs(items[i]);
            return super.setMultiChoiceItems(shown, checked, l);
        }
        @Override public AlertDialog.Builder setPositiveButton(CharSequence t, DialogInterface.OnClickListener l) { return super.setPositiveButton(trCs(t), l); }
        @Override public AlertDialog.Builder setNegativeButton(CharSequence t, DialogInterface.OnClickListener l) { return super.setNegativeButton(trCs(t), l); }
        @Override public AlertDialog.Builder setNeutralButton(CharSequence t, DialogInterface.OnClickListener l) { return super.setNeutralButton(trCs(t), l); }
        @Override public AlertDialog create() {
            // 统一贴底必须在 create 阶段就设好：有些调用方用 .create() 拿到
            // dialog 后再自行 .show()（文件详情、搜索结果、随手记、时光机、
            // 空间地图），只重写 show() 会被它们绕过、仍居中出现。
            AlertDialog d = super.create();
            applyBottomSheet(d, 760);
            return d;
        }
        @Override public AlertDialog show() {
            AlertDialog d = create();
            d.show();
            return d;
        }
    }
    AlertDialog.Builder dlg() { return new TBuilder(); }
    // 自绘玻璃菜单：底部圆角面板，图标+文字，跟随深浅色和玻璃三档
    static class MenuItem {
        String icon, label; Runnable action;
        MenuItem(String icon, String label, Runnable action) {
            this.icon = icon; this.label = label; this.action = action;
        }
    }
    void showGlassMenu(String title, String subtitle, List<MenuItem> items) {
        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackgroundColor(Color.TRANSPARENT);
        panel.setPadding(dp(14), dp(10), dp(14), dp(18));
        View handle = new View(this);
        handle.setBackground(roundedBg(4, subColor(), 0));
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(dp(52), dp(6));
        hlp.gravity = Gravity.CENTER_HORIZONTAL;
        hlp.setMargins(0, dp(2), 0, dp(10));
        panel.addView(handle, hlp);
        TextView t = tv(title, 17, true, textColor());
        t.setSingleLine(true);
        t.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
        t.setPadding(dp(8), 0, dp(8), dp(2));
        panel.addView(t);
        if (subtitle != null && !subtitle.isEmpty()) {
            TextView st = tv(subtitle, 12, false, subColor());
            st.setSingleLine(false);
            st.setMaxLines(10);
            st.setLineSpacing(dp(2), 1.15f);
            st.setPadding(dp(8), 0, dp(8), dp(10));
            panel.addView(st);
        }
        ScrollView sv = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        for (MenuItem mi : items) {
            Button row = new Button(this);
            row.setText(tr(mi.label));
            row.setCompoundDrawablesWithIntrinsicBounds(icon(mi.icon, 20), null, null, null);
            row.setCompoundDrawablePadding(dp(10));
            row.setIncludeFontPadding(false);
            row.setTextSize(16 * fontScale);
            row.setTextColor(textColor());
            row.setAllCaps(false);
            row.setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
            row.setBackground(glassBtnBg(18));
            row.setPadding(dp(18), dp(8), dp(14), dp(8));
            row.setMinHeight(dp(56)); row.setMinimumHeight(dp(56));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(dp(2), dp(3), dp(2), dp(3));
            row.setLayoutParams(lp);
            row.setOnClickListener(v -> { dialog.dismiss(); if (mi.action != null) mi.action.run(); });
            box.addView(row);
        }
        sv.addView(box);
        // 关键：显示之前就把滚动区高度定死。工具箱/更多菜单条目多，
        // 若先以超屏高度 show 再在 post 里缩高，面板会先占满/居中再往下掉贴底。
        int screenH = getResources().getDisplayMetrics().heightPixels;
        int contentH = items.size() * dp(62);
        int subLines = subtitle == null ? 0 : subtitle.split("\n").length;
        int maxSvH = Math.max(dp(180), (int)(screenH * 0.92f) - dp(150) - subLines * dp(20));
        panel.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
            Math.min(contentH, maxSvH)));
        Button cancel = btn("取消", v -> dialog.dismiss());
        cancel.setMinHeight(dp(52)); cancel.setMinimumHeight(dp(52));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.setMargins(dp(2), dp(10), dp(2), 0);
        panel.addView(cancel, clp);
        dialog.setContentView(panel);
        applyBottomSheet(dialog, 640);
        dialog.show();
    }
    String mimeFor(File f) {
        String name = f.getName().toLowerCase(Locale.US);
        int i = name.lastIndexOf('.');
        String ext = i >= 0 ? name.substring(i + 1) : "";
        if (ext.equals("xml")) return "text/xml";
        if (ext.matches("ustx|txt|md|log|ini|cfg|properties|yaml|yml|csv|java|kt|py|sh|css|js"))
            return "text/plain";
        if (ext.equals("json")) return "application/json";
        if (ext.equals("html") || ext.equals("htm")) return "text/html";
        String mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext);
        return mime == null ? "application/octet-stream" : mime;
    }
    // 软件自己的分享框：列出能接收的应用，点哪个发哪个，不弹安卓原生分享框
    void showOwnShare(Intent intent, String title) {
        List<android.content.pm.ResolveInfo> apps;
        try { apps = getPackageManager().queryIntentActivities(intent, 0); }
        catch (Exception e) { apps = new ArrayList<>(); }
        if (apps == null || apps.isEmpty()) { toast("没有能接收的应用"); return; }
        List<MenuItem> items = new ArrayList<>();
        for (android.content.pm.ResolveInfo ri : apps) {
            final android.content.pm.ResolveInfo r = ri;
            String label = String.valueOf(r.loadLabel(getPackageManager()));
            items.add(new MenuItem("share", label, () -> {
                try {
                    Intent it = new Intent(intent);
                    it.setClassName(r.activityInfo.packageName, r.activityInfo.name);
                    it.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivity(it);
                } catch (Exception e) { toast("打开失败：" + label); }
            }));
        }
        showGlassMenu(title, "选一个应用发送", items);
    }
    void shareSelected(Pane p, File single) {
        List<File> files = new ArrayList<>();
        if (p.multi && !p.selected.isEmpty()) files = selectedFiles(p);
        else if (single != null) files.add(single);
        List<File> shareable = new ArrayList<>();
        for (File f : files) if (f.isFile()) shareable.add(f);
        if (shareable.isEmpty()) {
            toast(files.isEmpty() ? "先选中要分享的文件" : "文件夹不能直接分享，先压缩为 ZIP 再分享");
            return;
        }
        try {
            Intent intent;
            if (shareable.size() == 1) {
                File f = shareable.get(0);
                intent = new Intent(Intent.ACTION_SEND);
                intent.setType(mimeFor(f));
                Uri uri = ShareProvider.uriFor(f);
                intent.putExtra(Intent.EXTRA_STREAM, uri);
                intent.setClipData(ClipData.newUri(getContentResolver(), f.getName(), uri));
            } else {
                intent = new Intent(Intent.ACTION_SEND_MULTIPLE);
                intent.setType("*/*");
                ArrayList<Uri> uris = new ArrayList<>();
                for (File f : shareable) uris.add(ShareProvider.uriFor(f));
                intent.putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris);
                ClipData clip = ClipData.newUri(getContentResolver(), shareable.get(0).getName(), uris.get(0));
                for (int i = 1; i < uris.size(); i++) clip.addItem(new ClipData.Item(uris.get(i)));
                intent.setClipData(clip);
            }
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            logAct("分享 " + shareable.size() + " 个文件");
            showOwnShare(intent, "分享文件");
        } catch (Exception e) {
            toast("分享失败：" + e.getMessage());
        }
    }
    synchronized void logAct(String msg) {
        try {
            File f = new File(getFilesDir(), "activity.log");
            List<String> lines = new ArrayList<>();
            if (f.exists()) {
                BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"));
                String l; while ((l = br.readLine()) != null) lines.add(l);
                br.close();
            }
            String ts = new SimpleDateFormat("MM-dd HH:mm:ss", Locale.CHINA).format(new Date());
            lines.add(ts + "  " + msg);
            while (lines.size() > 500) lines.remove(0);
            BufferedWriter bw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(f), "UTF-8"));
            for (String l : lines) { bw.write(l); bw.newLine(); }
            bw.close();
        } catch (Exception ignored) {}
    }
    List<String> readLog() {
        List<String> lines = new ArrayList<>();
        try {
            File f = new File(getFilesDir(), "activity.log");
            if (f.exists()) {
                BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"));
                String l; while ((l = br.readLine()) != null) lines.add(l);
                br.close();
            }
        } catch (Exception ignored) {}
        Collections.reverse(lines);
        return lines;
    }
    // 所有内置功能始终可用，不做开关拦截
    boolean checkPlugin(String id, String name) { return true; }

    boolean hasStoragePermission() {
        if (Build.VERSION.SDK_INT >= 30) return Environment.isExternalStorageManager();
        return checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
    }
    void updatePermButton() {
        if (permBtn == null) return;
        boolean ok = hasStoragePermission();
        permBtn.setText(tr(ok ? "文件访问权限：已授权" : "文件访问权限：未授权，点这里授予"));
        permBtn.setTextColor(ok ? textColor() : accentText());
        permBtn.setBackground(glassBg(18, !ok));
    }
    void openAllFilesSettings() {
        if (Build.VERSION.SDK_INT >= 30) {
            try {
                startActivity(new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    Uri.parse("package:" + getPackageName())));
            } catch (Exception e) {
                try { startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)); }
                catch (Exception e2) { toast("打开设置失败，请手动到设置里授权"); }
            }
        } else {
            requestPermissions(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE,
                Manifest.permission.WRITE_EXTERNAL_STORAGE}, 1001);
        }
    }
    void checkPermission(boolean force) {
        if (hasStoragePermission()) {
            if (force) { toast("全部文件访问已授权"); refreshBoth(); updatePermButton(); }
            return;
        }
        dlg()
            .setTitle("需要文件访问权限")
            .setMessage("要浏览设备中的全部文件，请在系统设置中为「Setter管理器」开启「允许管理所有文件」。授予后返回应用会自动刷新。Android/data、Android/obb 可单独授权目录，/data 等系统目录需 Root，点侧边栏「文件访问权限」可查看全部入口。")
            .setPositiveButton("去授权", (d, w) -> openAllFilesSettings())
            .setNeutralButton("权限中心", (d, w) -> showPermissionCenter())
            .setNegativeButton("先不授权", null).show();
    }
    void showPermissionCenter() {
        boolean ok = hasStoragePermission();
        String msg = "全部文件访问：" + (ok ? "已授权" : "未授权")
            + "\nAndroid/data 授权：" + (safGrantUri("data") != null ? "已授权" : "未授权")
            + "\nAndroid/obb 授权：" + (safGrantUri("obb") != null ? "已授权" : "未授权")
            + "\n通知：" + (Build.VERSION.SDK_INT < 33 || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED ? "已授权" : "未授权")
            + "\n安装应用：" + (Build.VERSION.SDK_INT < 26 || getPackageManager().canRequestPackageInstalls() ? "已授权" : "未授权")
            + "\n\n说明：全部文件访问用来浏览文件；应用列表用来在应用速览里看已装应用；安装应用是点 APK 时用的；通知是转换和局域网共享完成时提醒你；媒体读取是看图片视频音频的；Wi-Fi 状态是局域网共享看本机地址的；使用情况访问是看应用占用时才需要的，可选。不会一打开就全弹，用到哪项再申请哪项。通讯录、短信、定位这种跟文件管理没关系的，不加。";
        List<MenuItem> items = new ArrayList<>();
        items.add(new MenuItem("key", ok ? "全部文件访问已授权（点此重新检查）" : "授予全部文件访问权限",
            () -> { if (ok) { refreshBoth(); updatePermButton(); toast("已刷新"); } else openAllFilesSettings(); }));
        items.add(new MenuItem("folder", "授权并浏览 Android/data", () -> openRestrictedEntry("data")));
        items.add(new MenuItem("folder", "授权并浏览 Android/obb", () -> openRestrictedEntry("obb")));
        items.add(new MenuItem("lock", "Root 只读浏览", () -> openRootBrowser()));
        items.add(new MenuItem("folder", "打开根目录 /", () -> navigate(ap(), new File("/"))));
        items.add(new MenuItem("app", "安装应用权限（点 APK 安装用）", () -> {
            try { startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:" + getPackageName()))); }
            catch (Exception e) { toast("打开设置失败，请手动到设置里授权"); }
        }));
        items.add(new MenuItem("info", "通知权限（转换/共享完成提醒）", () -> {
            if (Build.VERSION.SDK_INT >= 33) requestPermissions(
                new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1002);
            else toast("这个系统版本不用单独授权通知");
        }));
        items.add(new MenuItem("app", "使用情况访问（看应用占用，可选）", () -> {
            try { startActivity(new Intent(android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS)); }
            catch (Exception e) { toast("打开设置失败"); }
        }));
        items.add(new MenuItem("info", "设备信息", () -> {
            android.os.BatteryManager bm = (android.os.BatteryManager) getSystemService(BATTERY_SERVICE);
            int level = bm != null ? bm.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY) : -1;
            StatFs sf = new StatFs(storageRoot());
            dlg().setTitle("设备信息").setMessage(
                "机型：" + Build.MANUFACTURER + " " + Build.MODEL
                + "\n安卓版本：" + Build.VERSION.RELEASE + "（API " + Build.VERSION.SDK_INT + "）"
                + "\n电池：" + (level >= 0 ? level + "%" : "读不到")
                + "\n内部存储：已用 " + fmtSize(sf.getTotalBytes() - sf.getAvailableBytes())
                + "，可用 " + fmtSize(sf.getAvailableBytes()))
                .setPositiveButton("关闭", null).show();
        }));
        showGlassMenu("文件访问权限", msg, items);
    }

    void showRestrictedGuide(Pane p, String path) {
        boolean safKind = path.contains("/Android/data") || path.contains("/Android/obb");
        String kind = path.contains("/Android/obb") ? "obb" : "data";
        String msg = "目录 " + path + " 受系统限制，普通权限读不了。"
            + "\n全部文件访问：" + (hasStoragePermission() ? "已授权" : "未授权")
            + "\n\n可选方式：" + (safKind ? "单独授权这个目录（SAF）；" : "")
            + "有 Root 时可用 Root 只读浏览；也可以查看根目录中普通权限可读的部分。";
        List<MenuItem> items = new ArrayList<>();
        if (safKind) items.add(new MenuItem("folder", "单独授权此目录（SAF）", () -> requestSaf(kind)));
        if (!hasStoragePermission())
            items.add(new MenuItem("key", "授予全部文件访问权限", () -> openAllFilesSettings()));
        items.add(new MenuItem("lock", "Root 只读浏览", () -> openRootBrowser()));
        items.add(new MenuItem("folder", "查看根目录可读部分", () -> navigate(p, new File("/"))));
        showGlassMenu("受限目录", msg, items);
    }

    // ---------- SAF 单独目录授权 ----------
    String safPrefKey(String kind) { return "saf_" + kind + "_uri"; }
    Uri safGrantUri(String kind) {
        if (prefs == null) return null;
        String s = prefs.getString(safPrefKey(kind), null);
        if (s == null) return null;
        Uri uri = Uri.parse(s);
        for (UriPermission up : getContentResolver().getPersistedUriPermissions()) {
            if (up.getUri().equals(uri) && up.isReadPermission()) return uri;
        }
        return null;
    }
    void openRestrictedEntry(String kind) {
        String path = storageRoot() + "/Android/" + kind;
        File dir = new File(path);
        if (dir.isDirectory() && dir.listFiles() != null && dir.listFiles().length > 0) {
            navigate(ap(), dir);
            return;
        }
        if (safGrantUri(kind) != null) { browseSaf(kind); return; }
        showRestrictedGuide(ap(), path);
    }
    void requestSaf(String kind) {
        pendingSafKind = kind;
        try {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
                | Intent.FLAG_GRANT_PREFIX_URI_PERMISSION);
            if (Build.VERSION.SDK_INT >= 26) {
                Uri initial = DocumentsContract.buildTreeDocumentUri(
                    "com.android.externalstorage.documents", "primary:Android/" + kind);
                i.putExtra(DocumentsContract.EXTRA_INITIAL_URI, initial);
            }
            toast("请在系统选择器里选中 Android/" + kind + " 并允许访问");
            startActivityForResult(i, 3001);
        } catch (Exception e) {
            toast("无法打开目录授权：" + e.getMessage());
        }
    }
    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 3001 && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            try {
                getContentResolver().takePersistableUriPermission(uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            } catch (Exception ignored) {}
            String kind = pendingSafKind == null ? "data" : pendingSafKind;
            prefs.edit().putString(safPrefKey(kind), uri.toString()).apply();
            toast("目录已授权");
            browseSaf(kind);
        }
        pendingSafKind = null;
    }
    void browseSaf(String kind) {
        Uri tree = safGrantUri(kind);
        if (tree == null) { requestSaf(kind); return; }
        String rootDoc = DocumentsContract.getTreeDocumentId(tree);
        showSafDir(kind, tree, rootDoc, "Android/" + kind);
    }
    void showSafDir(String kind, Uri tree, String docId, String title) {
        List<String[]> rows = new ArrayList<>(); // name, docId, mime, size
        Cursor c = null;
        try {
            Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, docId);
            c = getContentResolver().query(children, new String[]{
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_SIZE}, null, null, null);
            if (c != null) {
                while (c.moveToNext()) {
                    rows.add(new String[]{c.getString(1), c.getString(0), c.getString(2),
                        c.isNull(3) ? "" : String.valueOf(c.getLong(3))});
                }
            }
        } catch (Exception e) {
            toast("读取授权目录失败：" + e.getMessage());
        } finally { if (c != null) c.close(); }
        Collections.sort(rows, (a, b) -> {
            boolean ad = DocumentsContract.Document.MIME_TYPE_DIR.equals(a[2]);
            boolean bd = DocumentsContract.Document.MIME_TYPE_DIR.equals(b[2]);
            if (ad != bd) return ad ? -1 : 1;
            return String.valueOf(a[0]).compareToIgnoreCase(String.valueOf(b[0]));
        });
        List<MenuItem> items = new ArrayList<>();
        for (String[] r : rows) {
            boolean isDir = DocumentsContract.Document.MIME_TYPE_DIR.equals(r[2]);
            items.add(new MenuItem(isDir ? "folder" : "file",
                r[0] + (isDir ? "" : (r[3].isEmpty() ? "" : "  ·  " + fmtSize(Long.parseLong(r[3])))),
                () -> {
                    if (isDir) showSafDir(kind, tree, r[1], title + "/" + r[0]);
                    else {
                        try {
                            Uri doc = DocumentsContract.buildDocumentUriUsingTree(tree, r[1]);
                            Intent i = new Intent(Intent.ACTION_VIEW);
                            i.setDataAndType(doc, r[2] == null ? "*/*" : r[2]);
                            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                            startActivity(i);
                        } catch (Exception e) { toast("无法打开：" + e.getMessage()); }
                    }
                }));
        }
        if (items.isEmpty())
            items.add(new MenuItem("info", "空目录或无可读内容", null));
        showGlassMenu(title, "已单独授权目录（SAF）· " + rows.size() + " 项", items);
    }

    // ---------- Root 特权只读浏览 ----------
    String shellQuote(String s) { return "'" + s.replace("'", "'\\''") + "'"; }
    String privListCommand(String path) {
        String q = shellQuote(path);
        return "for f in " + q + "/* " + q + "/.[!.]*; do [ -e \"$f\" ] || continue; "
            + "if [ -d \"$f\" ]; then t=d; else t=f; fi; "
            + "s=$(stat -c %s \"$f\" 2>/dev/null); m=$(stat -c %Y \"$f\" 2>/dev/null); "
            + "printf '%s\\t%s\\t%s\\t%s\\n' \"$t\" \"$s\" \"$m\" \"${f##*/}\"; done";
    }
    static class ExecResult { int exit = 0; String out = ""; }
    ExecResult execPrivileged(String mode, String command) {
        if ("root".equals(mode)) {
            ExecResult r = new ExecResult();
            try {
                Process proc = Runtime.getRuntime().exec(new String[]{"su", "-c", command});
                StringBuilder sb = new StringBuilder();
                Thread t = new Thread(() -> {
                    try {
                        BufferedReader br = new BufferedReader(
                            new InputStreamReader(proc.getInputStream(), "UTF-8"));
                        String line;
                        while ((line = br.readLine()) != null) sb.append(line).append("\n");
                        BufferedReader er = new BufferedReader(
                            new InputStreamReader(proc.getErrorStream(), "UTF-8"));
                        while ((line = er.readLine()) != null) sb.append(line).append("\n");
                    } catch (Exception ignored) {}
                });
                t.start();
                boolean done = proc.waitFor(20, java.util.concurrent.TimeUnit.SECONDS);
                if (!done) { proc.destroy(); r.exit = -1; }
                else r.exit = proc.exitValue();
                t.join(2000);
                r.out = sb.toString();
            } catch (Exception e) {
                r.exit = -1;
                r.out = "Root 执行失败：" + e.getMessage();
            }
            return r;
        }
        ExecResult r = new ExecResult(); r.exit = -1; r.out = "需要 Root 授权"; return r;
    }
    void navigatePrivileged(Pane p, String path, String mode) {
        setActive(p.index);
        p.priv = true;
        p.privMode = mode;
        p.dir = new File(path);
        p.selected.clear(); p.multi = false;
        addRecent(path);
        logAct("Root" + " 浏览 " + path);
        refreshPrivileged(p);
        updateStatus();
    }
    void refreshPrivileged(Pane p) {
        if (p == null || p.dir == null) return;
        final String path = p.dir.getAbsolutePath();
        final String mode = p.privMode;
        p.pathView.setText(path);
        if (p.dirNameView != null) p.dirNameView.setText(tr(dirDisplayName(p.dir)));
        p.infoView.setText(tr("Root" + " 只读 · 加载中…"));
        new Thread(() -> {
            ExecResult r = execPrivileged(mode, privListCommand(path));
            ui.post(() -> {
                if (!p.priv || !path.equals(p.dir.getAbsolutePath())) return;
                List<File> list = new ArrayList<>();
                Map<String, long[]> meta = new HashMap<>();
                if (r.out != null) {
                    for (String line : r.out.split("\n")) {
                        String[] parts = line.split("\t", 4);
                        if (parts.length < 4 || parts[3].isEmpty()
                                || parts[3].equals(".") || parts[3].equals("..")) continue;
                        File f = new File(path, parts[3]);
                        long size = 0, mtime = 0;
                        try { size = Long.parseLong(parts[1].trim()); } catch (Exception ignored) {}
                        try { mtime = Long.parseLong(parts[2].trim()); } catch (Exception ignored) {}
                        meta.put(f.getAbsolutePath(),
                            new long[]{"d".equals(parts[0]) ? 1 : 0, size, mtime});
                        list.add(f);
                    }
                }
                Collections.sort(list, (a, b) -> {
                    boolean ad = meta.get(a.getAbsolutePath())[0] == 1;
                    boolean bd = meta.get(b.getAbsolutePath())[0] == 1;
                    if (ad != bd) return ad ? -1 : 1;
                    return a.getName().compareToIgnoreCase(b.getName());
                });
                p.items = list;
                p.privMeta = meta;
                p.unreadable = list.isEmpty() && r.exit != 0;
                if (p.unreadable) {
                    p.infoView.setText(tr("无法读取 · 点这里授权"));
                    toast("Root" + " 也读不了此目录（系统限制）");
                } else {
                    p.infoView.setText(tr(list.size() + " 项 · "
                        + "Root" + " 只读"));
                }
                p.adapter.notifyDataSetChanged();
                updateStatus(); updateActionBar();
            });
        }).start();
    }
    void showPrivilegedFileMenu(Pane p, File f) {
        boolean isDir = paneIsDir(p, f);
        long[] meta = p.privMeta.get(f.getAbsolutePath());
        String sub = f.getAbsolutePath()
            + (isDir ? " · 文件夹" : " · " + fmtSize(meta != null ? meta[1] : f.length()))
            + " · 只读模式（不删除、不写入）";
        List<MenuItem> items = new ArrayList<>();
        if (isDir) items.add(new MenuItem("folder", "打开", () -> navigatePrivileged(p, f.getAbsolutePath(), p.privMode)));
        items.add(new MenuItem("copy", "复制到内部存储（Download/Setter导出）", () -> copyOutPrivileged(p, f)));
        items.add(new MenuItem("info", "详情", () -> dlg().setTitle(f.getName())
            .setMessage(sub + "\n修改时间：" + fmtTime(meta != null ? meta[2] * 1000L : f.lastModified()))
            .setPositiveButton("关闭", null).show()));
        items.add(new MenuItem("refresh", "刷新", () -> refreshPrivileged(p)));
        showGlassMenu(f.getName(), sub, items);
    }
    void copyOutPrivileged(Pane p, File f) {
        String destDir = storageRoot() + "/Download/Setter导出";
        String dest = destDir + "/" + f.getName();
        dlg().setTitle("复制到内部存储")
            .setMessage("把 " + f.getAbsolutePath() + " 复制到 " + dest + "？只复制，不修改原文件。")
            .setPositiveButton("复制", (d, w) -> new Thread(() -> {
                String cmd = "mkdir -p " + shellQuote(destDir)
                    + " && cp -r " + shellQuote(f.getAbsolutePath()) + " " + shellQuote(destDir + "/")
                    + " && chmod -R a+rX " + shellQuote(dest) + " 2>/dev/null; echo done";
                ExecResult r = execPrivileged(p.privMode, cmd);
                ui.post(() -> {
                    boolean ok = new File(dest).exists();
                    toast(ok ? "已复制到 Download/Setter导出" : "复制失败：" + String.valueOf(r.out).trim());
                    refreshBoth();
                });
            }).start())
            .setNegativeButton("取消", null).show();
    }
    void openRootBrowser() {
        toast("正在检测 Root…");
        new Thread(() -> {
            ExecResult r = execPrivileged("root", "id");
            boolean ok = r.out != null && r.out.contains("uid=0");
            ui.post(() -> {
                if (ok) {
                    navigatePrivileged(ap(), "/", "root");
                } else {
                    dlg().setTitle("未检测到 Root")
                        .setMessage("这台设备没有可用的 Root（su）授权，无法以 Root 身份浏览 /data 等系统目录。可以查看根目录中普通权限可读的内容，Android/data 与 Android/obb 可单独授权目录（SAF）。")
                        .setNeutralButton("查看根目录可读部分", (d, w) -> navigate(ap(), new File("/")))
                        .setNegativeButton("关闭", null).show();
                }
            });
        }).start();
    }
    @Override public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        super.onRequestPermissionsResult(code, perms, res);
        refreshBoth(); updateStatus();
    }
    @Override public void onBackPressed() {
        if (videoFullscreen && videoExitFullscreen != null) { videoExitFullscreen.run(); return; }
        if (drawerOpen || drawerAnimating || drawerDragging) { closeDrawerAnimated(); return; }
        Pane p = ap();
        if (p.multi) { p.multi = false; p.selected.clear(); refresh(p); return; }
        File parent = p.dir.getParentFile();
        if (parent != null) goUp(p);
        else super.onBackPressed();
    }

    void onItemClick(Pane p, int pos) {
        setActive(p.index);
        if (pos < 0 || pos >= p.items.size()) return;
        File f = p.items.get(pos);
        if (p.priv) {
            if (paneIsDir(p, f)) navigatePrivileged(p, f.getAbsolutePath(), p.privMode);
            else showPrivilegedFileMenu(p, f);
            return;
        }
        if (p.multi) { toggleSelect(p, f); return; }
        if (f.isDirectory()) navigate(p, f);
        else openFile(p, f);
    }
    void onItemLong(Pane p, int pos) {
        setActive(p.index);
        if (pos < 0 || pos >= p.items.size()) return;
        File f = p.items.get(pos);
        if (p.priv) { showPrivilegedFileMenu(p, f); return; }
        if (!p.multi) { p.multi = true; p.selected.clear(); }
        p.selected.add(f.getAbsolutePath());
        refresh(p); updateStatus(); updateActionBar();
        showFileMenu(p, f);
    }
    void toggleSelect(Pane p, File f) {
        setActive(p.index);
        String path = f.getAbsolutePath();
        if (p.selected.contains(path)) p.selected.remove(path); else p.selected.add(path);
        if (p.selected.isEmpty()) p.multi = false;
        refresh(p); updateStatus();
    }
    List<File> selectedFiles(Pane p) {
        List<File> out = new ArrayList<>();
        for (String s : p.selected) out.add(new File(s));
        return out;
    }

    void onTool(int idx) {
        Pane p = ap();
        switch (idx) {
            case 0: showNew(p); break;
            case 1: setClipboard(p, false); break;
            case 2: setClipboard(p, true); break;
            case 3: pasteTo(p); break;
            case 4: moveToOther(p); break;
            case 5: confirmDelete(p); break;
            case 6:
                p.multi = true; p.selected.clear();
                for (File f : p.items) p.selected.add(f.getAbsolutePath());
                refresh(p); toast("已全选 " + p.selected.size() + " 项"); break;
            case 7: {
                p.multi = true;
                Set<String> next = new LinkedHashSet<>();
                for (File f : p.items) if (!p.selected.contains(f.getAbsolutePath())) next.add(f.getAbsolutePath());
                p.selected = next;
                if (p.selected.isEmpty()) p.multi = false;
                refresh(p); toast("反选后 " + p.selected.size() + " 项"); break;
            }
            case 8: showSearch(p); break;
            case 9: showMore(p); break;
        }
        updateStatus();
    }
    void showMore(Pane p) {
        setActive(p.index);
        List<MenuItem> items = new ArrayList<>();
        items.add(new MenuItem("home", "内部存储", () -> navigate(p, new File(storageRoot()))));
        items.add(new MenuItem("folder", "根目录", () -> navigate(p, new File("/"))));
        items.add(new MenuItem("edit", "输入路径跳转", () -> inputPath(p)));
        items.add(new MenuItem("plus", "新建文件夹 / 文件", () -> showNew(p)));
        items.add(new MenuItem("paste", "粘贴到当前栏" + (clipboard.isEmpty() ? "（剪贴板空）" : "（" + clipboard.size() + " 项）"), () -> pasteTo(p)));
        items.add(new MenuItem("checkSquare", "全选", () -> onTool(6)));
        items.add(new MenuItem("refresh", "反选", () -> onTool(7)));
        items.add(new MenuItem("search", "搜索当前目录", () -> { showSearch(p); }));
        items.add(new MenuItem("star", "收藏夹", () -> showFavorites()));
        items.add(new MenuItem("recent", "最近足迹", () -> showRecent()));
        items.add(new MenuItem("ratio", "分栏比例", () -> showRatio()));
        items.add(new MenuItem("sort", "排序：名称", () -> { sortMode = 0; savePrefs(); refreshBoth(); }));
        items.add(new MenuItem("sort", "排序：大小", () -> { sortMode = 1; savePrefs(); refreshBoth(); }));
        items.add(new MenuItem("sort", "排序：时间", () -> { sortMode = 2; savePrefs(); refreshBoth(); }));
        items.add(new MenuItem("eye", showHidden ? "隐藏隐藏文件" : "显示隐藏文件",
            () -> { showHidden = !showHidden; savePrefs(); refreshBoth(); }));
        items.add(new MenuItem("star", "加入收藏夹（当前目录）",
            () -> { addBookmark(p.dir.getAbsolutePath()); toast("已加入收藏夹"); }));
        if (isFfmpegEdition()) {
            items.add(new MenuItem("convert", "音频格式转换（FFmpeg）", () -> showMediaConvert(p, false)));
            items.add(new MenuItem("convert", "视频转换 / 提取音频（FFmpeg）", () -> showMediaConvert(p, true)));
        }
        items.add(new MenuItem("key", "授权全部文件访问", () -> checkPermission(true)));
        items.add(new MenuItem("info", "关于", () -> showAbout()));
        items.add(new MenuItem("text", "开源许可证", () -> showLicenses()));
        items.add(new MenuItem("changelog", "更新日志", () -> showChangelog()));
        showGlassMenu("更多功能", (p.index == 0 ? "左栏 · " : "右栏 · ") + p.dir.getAbsolutePath(), items);
    }
    void showFileMenu(Pane p, File f) {
        setActive(p.index);
        List<MenuItem> items = new ArrayList<>();
        int selCount = p.selected.size();
        items.add(new MenuItem("eye", f.isDirectory() ? "打开文件夹" : "查看", () -> {
            if (f.isDirectory()) navigate(p, f); else openFile(p, f);
        }));
        if (isApkFile(f)) items.add(new MenuItem("apk", "安装", () -> installApk(f)));
        if (isNcmFile(f)) items.add(new MenuItem("convert", "为什么不能转换 ncm", () -> showNcmNotice(p, f)));
        else if (isFfmpegEdition() && isConvertibleFile(f))
            items.add(new MenuItem("convert", isVideoFile(f) ? "转换 / 提取音频" : "转换格式",
                () -> showMediaConvertFile(p, f, isVideoFile(f))));
        if (ArchiveUtil.isArchive(f)) items.add(new MenuItem("archive", "查看压缩包内容", () -> openFile(p, f)));
        if (!f.isDirectory())
            items.add(new MenuItem("openWith", "用其他应用打开", () -> openWithSystem(f)));
        items.add(new MenuItem("share", selCount > 1 ? "分享选中的 " + selCount + " 项" : "分享",
            () -> shareSelected(p, f)));
        items.add(new MenuItem("copy", "复制", () -> setClipboard(p, false)));
        items.add(new MenuItem("cut", "剪切", () -> setClipboard(p, true)));
        items.add(new MenuItem("swap", "移到对栏", () -> moveToOther(p)));
        items.add(new MenuItem("edit", "重命名", () -> renameFile(p, f)));
        items.add(new MenuItem("trash", "删除", () -> confirmDelete(p)));
        items.add(new MenuItem("compress", "压缩为 ZIP", () -> { zipSelected(p); }));
        if (isFfmpegEdition()) {
            items.add(new MenuItem("compress", "压缩为 7Z", () -> compressExtra(p, "7z")));
            items.add(new MenuItem("compress", "压缩为 TAR.GZ", () -> compressExtra(p, "tar.gz")));
        }
        if (ArchiveUtil.isArchive(f))
            items.add(new MenuItem("extract", "解压到当前目录", () -> extractArchive(p, f, null)));
        items.add(new MenuItem("info", "详情 / 校验", () -> showDetailsFile(f)));
        items.add(new MenuItem("link", "复制路径", () -> { copyText(f.getAbsolutePath()); toast("路径已复制"); }));
        items.add(new MenuItem("star", "加入收藏夹", () -> {
            addBookmark(f.isDirectory() ? f.getAbsolutePath() : p.dir.getAbsolutePath());
            toast("已加入收藏夹");
        }));
        items.add(new MenuItem("checkSquare", "多选：全选", () -> onTool(6)));
        items.add(new MenuItem("close", "取消多选", () -> {
            p.multi = false; p.selected.clear(); refresh(p); updateActionBar();
        }));
        String sub = (f.isDirectory() ? "文件夹" : fmtSize(f.length())) + " · " + fmtTime(f.lastModified())
            + (selCount > 1 ? " · 已选 " + selCount + " 项" : "");
        showGlassMenu(f.getName(), sub, items);
        updateStatus();
    }
    void copyText(String s) {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("path", s));
    }
    void copyPath(Pane p) {
        List<File> sel = selectedFiles(p);
        copyText(sel.isEmpty() ? p.dir.getAbsolutePath() : sel.get(0).getAbsolutePath());
        toast("路径已复制");
    }
    void showNew(Pane p) {
        setActive(p.index);
        String[] items = {"新建文件夹","新建文本文件"};
        List<MenuItem> menu = new ArrayList<>();
        for (int w0 = 0; w0 < items.length; w0++) {
            final int w = w0;
            menu.add(new MenuItem(w == 0 ? "folder" : "text", items[w], () -> {
                EditText et = roundedEdit();
                et.setHint(tr(w == 0 ? "文件夹名" : "文件名，如 笔记.txt"));
                dlg().setTitle(items[w]).setView(et)
                    .setPositiveButton("创建", (d2, w2) -> {
                        String name = et.getText().toString().trim();
                        if (name.isEmpty() || name.contains("/")) { toast("名字不能为空，也不能带 /"); return; }
                        File target = new File(p.dir, name);
                        try {
                            boolean ok = w == 0 ? target.mkdirs() : target.createNewFile();
                            toast(ok ? "创建成功" : "创建失败，可能已存在或没权限");
                        } catch (Exception e) { toast("创建失败：" + e.getMessage()); }
                        refresh(p);
                    }).setNegativeButton("取消", null).show();
            }));
        }
        showGlassMenu("在当前目录新建", p.dir.getAbsolutePath(), menu);
    }
    void setClipboard(Pane p, boolean cut) {
        setActive(p.index);
        List<File> sel = selectedFiles(p);
        if (sel.isEmpty()) { toast("先长按文件选中，再复制/剪切"); return; }
        clipboard = new ArrayList<>(sel);
        clipboardCut = cut;
        toast((cut ? "已剪切 " : "已复制 ") + sel.size() + " 项，去另一栏点粘贴");
        updateStatus();
    }
    void pasteTo(Pane p) {
        setActive(p.index);
        if (clipboard.isEmpty()) { toast("剪贴板是空的，先复制或剪切"); return; }
        List<File> src = new ArrayList<>(clipboard);
        boolean cut = clipboardCut;
        runTask((cut ? "正在移动…" : "正在复制…"), () -> {
            int ok = 0, fail = 0;
            for (File f : src) {
                try {
                    File dest = uniqueDest(new File(p.dir, f.getName()));
                    if (cut && f.renameTo(dest)) { ok++; continue; }
                    copyRecursive(f, dest);
                    if (cut) deleteRecursive(f);
                    ok++;
                } catch (Exception e) { fail++; }
            }
            if (cut && fail == 0) { clipboard.clear(); clipboardCut = false; }
            return "完成：成功 " + ok + " 项" + (fail > 0 ? "，失败 " + fail + " 项" : "");
        });
    }
    void moveToOther(Pane p) {
        setActive(p.index);
        List<File> sel = selectedFiles(p);
        if (sel.isEmpty()) { toast("先长按选中要移动的文件"); return; }
        Pane dest = otherOf(p);
        dlg().setTitle("移到对栏？")
            .setMessage("把选中的 " + sel.size() + " 项移到：\n" + dest.dir.getAbsolutePath())
            .setPositiveButton("移动", (d, w) -> {
                clipboard = new ArrayList<>(sel); clipboardCut = true;
                pasteTo(dest);
                setActive(p.index); // 移到对栏后活动栏仍停留在操作栏
                p.selected.clear(); p.multi = false;
            }).setNegativeButton("取消", null).show();
    }
    File trashDir() {
        File d = new File(storageRoot(), ".GlassFMTrash");
        if (!d.exists()) d.mkdirs();
        return d;
    }
    boolean moveToTrash(File f) {
        try {
            File td = trashDir();
            String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(new Date());
            File dest = uniqueDest(new File(td, stamp + "_" + f.getName()));
            // 先写原路径记录
            File meta = new File(td, dest.getName() + ".meta");
            try (OutputStream os = new FileOutputStream(meta)) {
                os.write(f.getAbsolutePath().getBytes("UTF-8"));
            }
            if (f.renameTo(dest)) return true;
            copyRecursive(f, dest);
            return deleteRecursive(f);
        } catch (Exception e) { return false; }
    }
    void confirmDelete(Pane p) {
        List<File> sel = selectedFiles(p);
        if (sel.isEmpty()) { toast("先长按选中要删除的文件"); return; }
        StringBuilder sb = new StringBuilder("选中 " + sel.size() + " 项：\n");
        for (int i = 0; i < Math.min(8, sel.size()); i++) sb.append("· ").append(sel.get(i).getName()).append("\n");
        if (sel.size() > 8) sb.append("…等 ").append(sel.size()).append(" 项\n");
        sb.append(trashDefault ? "\n默认移入暂存箱，之后可以还原。" : "\n注意：你已设置默认直接删除，删了找不回来！");
        AlertDialog.Builder b = dlg().setTitle("删除").setMessage(sb.toString())
            .setNegativeButton("取消", null);
        if (trashDefault) {
            b.setPositiveButton("移入暂存箱", (d, w) -> runTask("正在移入暂存箱…", () -> {
                int ok = 0; for (File f : sel) if (moveToTrash(f)) ok++;
                p.selected.clear(); p.multi = false;
                return "已移入暂存箱 " + ok + " / " + sel.size() + " 项";
            }));
            b.setNeutralButton("直接删除", (d, w) -> directDelete(p, sel));
        } else {
            b.setPositiveButton("直接删除", (d, w) -> directDelete(p, sel));
            b.setNeutralButton("移入暂存箱", (d, w) -> runTask("正在移入暂存箱…", () -> {
                int ok = 0; for (File f : sel) if (moveToTrash(f)) ok++;
                p.selected.clear(); p.multi = false;
                return "已移入暂存箱 " + ok + " / " + sel.size() + " 项";
            }));
        }
        b.show();
    }
    void directDelete(Pane p, List<File> sel) {
        dlg().setTitle("确认直接删除").setMessage("直接删除 " + sel.size() + " 项，删了找不回来，确定吗？")
            .setPositiveButton("确定删除", (d, w) -> runTask("正在删除…", () -> {
                int ok = 0; for (File f : sel) if (deleteRecursive(f)) ok++;
                p.selected.clear(); p.multi = false;
                return "已删除 " + ok + " / " + sel.size() + " 项";
            })).setNegativeButton("取消", null).show();
    }
    void renameSelected(Pane p) {
        List<File> sel = selectedFiles(p);
        if (sel.size() != 1) { toast("重命名要先选中正好 1 项"); return; }
        renameFile(p, sel.get(0));
    }
    void renameFile(Pane p, File f) {
        EditText et = roundedEdit();
        et.setText(f.getName());
        et.setSelection(f.getName().length());
        dlg().setTitle("重命名").setView(et)
            .setPositiveButton("确定", (d, w) -> {
                String name = et.getText().toString().trim();
                if (name.isEmpty() || name.contains("/")) { toast("名字不合法"); return; }
                boolean ok = f.renameTo(new File(f.getParentFile(), name));
                toast(ok ? "重命名成功" : "重命名失败，可能已存在或没权限");
                p.selected.clear(); p.multi = false; refresh(p);
            }).setNegativeButton("取消", null).show();
    }
    File uniqueDest(File dest) {
        if (!dest.exists()) return dest;
        String name = dest.getName();
        int dot = name.lastIndexOf('.');
        String base = dot > 0 ? name.substring(0, dot) : name;
        String ext = dot > 0 ? name.substring(dot) : "";
        for (int i = 1; i < 1000; i++) {
            File c = new File(dest.getParentFile(), base + " (" + i + ")" + ext);
            if (!c.exists()) return c;
        }
        return dest;
    }
    void copyRecursive(File src, File dest) throws IOException {
        if (src.isDirectory()) {
            if (!dest.exists() && !dest.mkdirs()) throw new IOException("建文件夹失败 " + dest);
            File[] kids = src.listFiles();
            if (kids != null) for (File k : kids) copyRecursive(k, new File(dest, k.getName()));
        } else {
            File parent = dest.getParentFile();
            if (parent != null && !parent.exists()) parent.mkdirs();
            try (InputStream in = new FileInputStream(src); OutputStream out = new FileOutputStream(dest)) {
                byte[] buf = new byte[65536]; int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            }
            dest.setLastModified(src.lastModified());
        }
    }
    boolean deleteRecursive(File f) {
        if (f.isDirectory()) {
            File[] kids = f.listFiles();
            if (kids != null) for (File k : kids) deleteRecursive(k);
        }
        return f.delete();
    }
    interface TaskBody { String run() throws Exception; }
    void runTask(String title, TaskBody body) {
        ProgressDialog pd = new ProgressDialog(this, dark ? R.style.DialogThemeDark : R.style.DialogThemeLight);
        pd.setMessage(tr(title)); pd.setCancelable(false);
        applyBottomSheet(pd, 760); pd.show();
        new Thread(() -> {
            String msg;
            try { msg = body.run(); }
            catch (Exception e) { msg = "失败：" + e.getMessage(); }
            String m = msg;
            logAct(title + " " + m);
            ui.post(() -> { try { pd.dismiss(); } catch (Exception ignored) {}
                toast(m); refreshBoth(); updateStatus(); });
        }).start();
    }

    void zipSelected(Pane p) {
        List<File> sel = selectedFiles(p);
        if (sel.isEmpty()) { toast("先长按选中要压缩的文件"); return; }
        EditText et = roundedEdit();
        String def = sel.size() == 1 ? sel.get(0).getName() + ".zip" : "打包.zip";
        et.setText(def);
        dlg().setTitle("压缩为 ZIP").setView(et)
            .setPositiveButton("压缩", (d, w) -> {
                String name = et.getText().toString().trim();
                if (name.isEmpty()) name = def;
                if (!name.toLowerCase(Locale.US).endsWith(".zip")) name += ".zip";
                File zipFile = uniqueDest(new File(p.dir, name));
                runTask("正在压缩…", () -> {
                    try (ZipOutputStream zos = new ZipOutputStream(new BufferedOutputStream(new FileOutputStream(zipFile)))) {
                        for (File f : sel) zipAdd(zos, f, f.getName());
                    }
                    return "压缩完成：" + zipFile.getName() + "（" + fmtSize(zipFile.length()) + "）";
                });
            }).setNegativeButton("取消", null).show();
    }
    void zipAdd(ZipOutputStream zos, File f, String entry) throws IOException {
        if (f.isDirectory()) {
            zos.putNextEntry(new ZipEntry(entry + "/")); zos.closeEntry();
            File[] kids = f.listFiles();
            if (kids != null) for (File k : kids) zipAdd(zos, k, entry + "/" + k.getName());
        } else {
            zos.putNextEntry(new ZipEntry(entry));
            try (InputStream in = new FileInputStream(f)) {
                byte[] buf = new byte[65536]; int n;
                while ((n = in.read(buf)) > 0) zos.write(buf, 0, n);
            }
            zos.closeEntry();
        }
    }
    void unzipSelected(Pane p) {
        List<File> sel = selectedFiles(p);
        File arc = null;
        for (File f : sel) if (ArchiveUtil.isArchive(f)) arc = f;
        if (arc == null) { toast("先长按选中一个压缩包文件"); return; }
        extractArchive(p, arc, null);
    }

    boolean isTextFile(File f) {
        String n = f.getName().toLowerCase(Locale.US);
        return n.matches(".*\\.(txt|md|log|json|xml|java|kt|py|html|htm|css|js|ts|csv|ini|cfg|conf|sh|bat|properties|yml|yaml|ustx|ust|toml|gradle|smali)$")
            || n.equals("license") || n.equals("readme") || !n.contains(".");
    }
    // 未知扩展名时嗅探文件头：像文本（含二进制 XML）就进文本查看器，不再只出详情页
    boolean sniffTextFile(File f) {
        try (InputStream in = new FileInputStream(f)) {
            byte[] head = new byte[8192];
            int off = 0, n;
            while (off < head.length && (n = in.read(head, off, head.length - off)) > 0) off += n;
            return XmlText.looksLikeText(java.util.Arrays.copyOf(head, off));
        } catch (Exception e) { return false; }
    }
    boolean isImageFile(File f) {
        return f.getName().toLowerCase(Locale.US).matches(".*\\.(jpg|jpeg|png|gif|webp|bmp)$");
    }
    String extOf(File f) {
        String n = f.getName().toLowerCase(Locale.US);
        int i = n.lastIndexOf('.');
        return i >= 0 ? n.substring(i + 1) : "";
    }
    boolean isApkFile(File f) { return "apk".equals(extOf(f)); }
    boolean isZipFile(File f) { return extOf(f).matches("zip|jar"); }
    boolean isAudioFile(File f) { return extOf(f).matches("mp3|wav|flac|ogg|m4a|aac|amr|opus|wma|aiff|ape"); }
    boolean isVideoFile(File f) { return extOf(f).matches("mp4|mkv|avi|mov|webm|3gp|m4v|ts|flv"); }
    boolean isNcmFile(File f) { return "ncm".equals(extOf(f)); }
    boolean isConvertibleFile(File f) { return f != null && f.isFile() && (isAudioFile(f) || isVideoFile(f)); }
    String dirDisplayName(File d) {
        if (d == null) return "";
        if ("/".equals(d.getAbsolutePath())) return "根目录";
        if (canonPath(d).equals(canonPath(new File(storageRoot())))) return "内部存储";
        String n = d.getName();
        return n == null || n.isEmpty() ? d.getAbsolutePath() : n;
    }
    // 顶栏自适应：按可用宽度精简，图标按钮固定尺寸不拉伸
    void adjustTopBar(int widthPx) {
        if (topBar == null || widthPx <= 0) return;
        float wdp = widthPx / getResources().getDisplayMetrics().density;
        if (topStar != null) topStar.setVisibility(wdp >= 600 ? View.VISIBLE : View.GONE);
        if (topRecent != null) topRecent.setVisibility(wdp >= 600 ? View.VISIBLE : View.GONE);
        if (topPlus != null) topPlus.setVisibility(wdp >= 380 ? View.VISIBLE : View.GONE);
        if (topSearch != null) {
            boolean narrow = wdp < 520;
            topSearch.setText(narrow ? "" : tr("搜索"));
            topSearch.setMinWidth(narrow ? dp(44) : dp(56));
            topSearch.setMinimumWidth(narrow ? dp(44) : dp(56));
        }
        if (titleView != null) titleView.setVisibility(wdp >= 360 ? View.VISIBLE : View.GONE);
    }
    // 栏头自适应：窄栏隐藏主页/刷新（收进更多菜单），按钮保持44dp可点尺寸
    void adjustPaneHead(Pane p, int widthPx) {
        if (p == null || p.headHome == null || widthPx <= 0) return;
        float wdp = widthPx / getResources().getDisplayMetrics().density;
        boolean narrow = wdp < 340;
        boolean veryNarrow = wdp < 260;
        p.headHome.setVisibility(narrow ? View.GONE : View.VISIBLE);
        p.headRefresh.setVisibility(narrow ? View.GONE : View.VISIBLE);
        p.headMore.setVisibility(narrow ? View.VISIBLE : View.GONE);
        if (p.labelView != null) {
            boolean on = (activeUiMask & (1 << p.index)) != 0;
            String base = veryNarrow ? (p.index == 0 ? "左" : "右") : (p.index == 0 ? "左栏" : "右栏");
            p.labelView.setText(tr(on ? "● " + base : base));
        }
        if (p.pathView != null) p.pathView.setVisibility(wdp < 280 ? View.GONE : View.VISIBLE);
    }
    void showPaneHeadMenu(Pane p) {
        setActive(p.index);
        List<MenuItem> items = new ArrayList<>();
        items.add(new MenuItem("home", "回到内部存储", () -> navigate(p, new File(storageRoot()))));
        items.add(new MenuItem("folder", "根目录", () -> navigate(p, new File("/"))));
        items.add(new MenuItem("refresh", "刷新", () -> refresh(p)));
        items.add(new MenuItem("edit", "输入路径跳转", () -> inputPath(p)));
        items.add(new MenuItem("plus", "新建文件夹 / 文件", () -> showNew(p)));
        items.add(new MenuItem("search", "搜索当前目录", () -> showSearch(p)));
        items.add(new MenuItem("ratio", "分栏比例", () -> showRatio()));
        showGlassMenu(dirDisplayName(p.dir), p.dir.getAbsolutePath(), items);
    }
    void selectOnly(Pane p, File f) {
        setActive(p.index);
        p.multi = true; p.selected.clear(); p.selected.add(f.getAbsolutePath());
        refresh(p); updateActionBar();
    }
    // 通用文件操作（查看页按钮与长按菜单共用语义）
    List<MenuItem> commonFileActions(Pane p, File f) {
        List<MenuItem> a = new ArrayList<>();
        a.add(new MenuItem("share", "分享", () -> shareSelected(p, f)));
        a.add(new MenuItem("compress", "压缩", () -> { selectOnly(p, f); zipSelected(p); }));
        a.add(new MenuItem("swap", "移到对栏", () -> { selectOnly(p, f); moveToOther(p); }));
        a.add(new MenuItem("info", "哈希校验", () -> showDetailsFile(f)));
        a.add(new MenuItem("link", "复制路径", () -> { copyText(f.getAbsolutePath()); toast("路径已复制"); }));
        a.add(new MenuItem("trash", "删除", () -> { selectOnly(p, f); confirmDelete(p); }));
        return a;
    }
    // 应用内查看页：底部玻璃圆角面板，内容区+操作按钮网格，关闭按钮
    Dialog showViewer(String title, String subtitle, View content, List<MenuItem> actions, Runnable onDismiss) {
        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackgroundColor(Color.TRANSPARENT);
        panel.setPadding(dp(16), dp(10), dp(16), dp(18));
        View handle = new View(this);
        handle.setBackground(roundedBg(4, subColor(), 0));
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(dp(52), dp(6));
        hlp.gravity = Gravity.CENTER_HORIZONTAL; hlp.setMargins(0, dp(2), 0, dp(10));
        panel.addView(handle, hlp);
        TextView t = tv(title, 17, true, textColor());
        t.setSingleLine(true); t.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
        panel.addView(t);
        if (subtitle != null && !subtitle.isEmpty()) {
            TextView st = tv(subtitle, 12, false, subColor());
            st.setSingleLine(true); st.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
            st.setPadding(0, dp(2), 0, dp(8));
            panel.addView(st);
        }
        ScrollView sv = new ScrollView(this);
        sv.addView(content);
        int maxH = (int)(getResources().getDisplayMetrics().heightPixels * (getResources().getDisplayMetrics().heightPixels / getResources().getDisplayMetrics().density < 500 ? 0.34f : 0.58f));
        // 显示前预测量并限高，避免 show 后再缩高导致面板往下掉
        int svH = ViewGroup.LayoutParams.WRAP_CONTENT;
        try {
            int panelW = Math.min(getResources().getDisplayMetrics().widthPixels, dp(760)) - dp(32);
            content.measure(View.MeasureSpec.makeMeasureSpec(Math.max(dp(200), panelW), View.MeasureSpec.EXACTLY),
                            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
            if (content.getMeasuredHeight() > maxH) svH = maxH;
        } catch (Exception ignored) { svH = maxH; }
        panel.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, svH));
        // 操作按钮：每行3个，等宽不挤压
        if (actions != null && !actions.isEmpty()) {
            LinearLayout grid = new LinearLayout(this);
            grid.setOrientation(LinearLayout.VERTICAL);
            grid.setPadding(0, dp(10), 0, 0);
            int cols = getResources().getDisplayMetrics().widthPixels / getResources().getDisplayMetrics().density < 480 ? 2 : 3;
            for (int i = 0; i < actions.size(); i += cols) {
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                for (int j = i; j < Math.min(i + cols, actions.size()); j++) {
                    MenuItem mi = actions.get(j);
                    Button b = btnIcon(mi.icon, mi.label, v -> { dialog.dismiss(); if (mi.action != null) mi.action.run(); });
                    b.setTextSize(13 * fontScale);
                    b.setSingleLine(true);
                    b.setEllipsize(android.text.TextUtils.TruncateAt.END);
                    row.addView(b, new LinearLayout.LayoutParams(0, dp(50), 1f));
                }
                for (int j = actions.size(); j < i + cols; j++)
                    row.addView(new View(this), new LinearLayout.LayoutParams(0, dp(50), 1f));
                grid.addView(row);
            }
            panel.addView(grid);
        }
        Button close = btn("关闭", v -> dialog.dismiss());
        close.setMinHeight(dp(50)); close.setMinimumHeight(dp(50));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.setMargins(dp(2), dp(8), dp(2), 0);
        panel.addView(close, clp);
        dialog.setContentView(panel);
        if (onDismiss != null) dialog.setOnDismissListener(d -> onDismiss.run());
        applyBottomSheet(dialog, 760);
        dialog.show();
        return dialog;
    }
    LinearLayout infoBox(String[][] rows) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        for (String[] row : rows) {
            if (row == null || row.length < 2 || row[1] == null || row[1].isEmpty()) continue;
            LinearLayout line = new LinearLayout(this);
            line.setOrientation(LinearLayout.HORIZONTAL);
            line.setPadding(dp(4), dp(5), dp(4), dp(5));
            TextView k = tv(row[0], 13, true, subColor());
            line.addView(k, new LinearLayout.LayoutParams(dp(104), ViewGroup.LayoutParams.WRAP_CONTENT));
            TextView v = tv(row[1], 13, false, textColor());
            v.setTextIsSelectable(true);
            line.addView(v, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            box.addView(line);
        }
        return box;
    }
    void openFile(Pane p, File f) {
        if (p != null) setActive(p.index);
        if (f == null || !f.exists()) { toast("文件不存在"); return; }
        logAct("查看 " + f.getAbsolutePath());
        if (isNcmFile(f)) showNcmNotice(p, f);
        else if (isApkFile(f)) showApkViewer(p, f);
        else if (isImageFile(f)) showImage(p, f);
        else if (isVideoFile(f)) showVideoViewer(p, f);
        else if (isAudioFile(f)) showAudioViewer(p, f);
        else if (ArchiveUtil.isArchive(f)) showArchiveViewer(p, f, null);
        else if (isTextFile(f)) showTextViewer(p, f);
        else if (f.length() <= 16L * 1024 * 1024 && sniffTextFile(f)) showTextViewer(p, f);
        else showFileDetailViewer(p, f);
    }
    void installApk(File f) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(ShareProvider.uriFor(f), "application/vnd.android.package-archive");
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(i);
        } catch (Exception e) { toast("打开安装器失败：" + e.getMessage()); }
    }
    String certSha256(PackageInfo pi) {
        try {
            Signature[] sigs = null;
            if (Build.VERSION.SDK_INT >= 28 && pi.signingInfo != null)
                sigs = pi.signingInfo.getApkContentsSigners();
            if ((sigs == null || sigs.length == 0) && pi.signatures != null) sigs = pi.signatures;
            if (sigs == null || sigs.length == 0) return "";
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(sigs[0].toByteArray());
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < digest.length; i++) {
                if (i > 0) sb.append(':');
                sb.append(String.format(Locale.US, "%02X", digest[i]));
            }
            return sb.toString();
        } catch (Exception e) { return ""; }
    }
    long versionCodeOf(PackageInfo pi) {
        return Build.VERSION.SDK_INT >= 28 ? pi.getLongVersionCode() : pi.versionCode;
    }
    void showApkViewer(Pane p, File f) {
        runTaskSilent(() -> {
            PackageManager pm = getPackageManager();
            int flags = PackageManager.GET_PERMISSIONS | PackageManager.GET_ACTIVITIES
                | PackageManager.GET_SERVICES | PackageManager.GET_RECEIVERS | PackageManager.GET_PROVIDERS;
            if (Build.VERSION.SDK_INT >= 28) flags |= PackageManager.GET_SIGNING_CERTIFICATES;
            else flags |= PackageManager.GET_SIGNATURES;
            PackageInfo pi = null;
            try { pi = pm.getPackageArchiveInfo(f.getAbsolutePath(), flags); } catch (Exception ignored) {}
            PackageInfo info = pi;
            ui.post(() -> {
                if (info == null || info.applicationInfo == null) {
                    showFileDetailViewer(p, f);
                    toast("无法解析这个 APK，已显示文件详情");
                    return;
                }
                ApplicationInfo ai = info.applicationInfo;
                ai.sourceDir = f.getAbsolutePath();
                ai.publicSourceDir = f.getAbsolutePath();
                String label = String.valueOf(ai.loadLabel(pm));
                Drawable appIcon = null;
                try { appIcon = ai.loadIcon(pm); } catch (Exception ignored) {}
                String pkg = info.packageName == null ? "" : info.packageName;
                PackageInfo installed = null;
                try { installed = pm.getPackageInfo(pkg, 0); } catch (Exception ignored) {}
                LinearLayout box = new LinearLayout(this);
                box.setOrientation(LinearLayout.VERTICAL);
                LinearLayout headRow = new LinearLayout(this);
                headRow.setOrientation(LinearLayout.HORIZONTAL);
                headRow.setGravity(Gravity.CENTER_VERTICAL);
                ImageView iv = new ImageView(this);
                if (appIcon != null) iv.setImageDrawable(appIcon);
                else iv.setImageDrawable(Icons.file("apk", dp(64), dark));
                headRow.addView(iv, new LinearLayout.LayoutParams(dp(72), dp(72)));
                LinearLayout texts = new LinearLayout(this);
                texts.setOrientation(LinearLayout.VERTICAL);
                texts.setPadding(dp(12), 0, 0, 0);
                texts.addView(tv(label, 18, true, textColor()));
                texts.addView(tv(pkg, 12, false, subColor()));
                texts.addView(tv("版本 " + (info.versionName == null ? "?" : info.versionName)
                    + "（" + versionCodeOf(info) + "）", 13, false, textColor()));
                headRow.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                box.addView(headRow);
                String installedText = installed == null ? "未安装"
                    : "已安装 " + (installed.versionName == null ? "?" : installed.versionName)
                      + "（" + versionCodeOf(installed) + "）"
                      + (versionCodeOf(info) > versionCodeOf(installed) ? "，此包可升级"
                         : versionCodeOf(info) == versionCodeOf(installed) ? "，与已安装版本相同" : "，此包版本较旧");
                String perms = info.requestedPermissions == null || info.requestedPermissions.length == 0
                    ? "无" : joinLines(info.requestedPermissions, 60);
                String comps = "Activity " + countOf(info.activities) + " · Service " + countOf(info.services)
                    + " · Receiver " + countOf(info.receivers) + " · Provider " + countOf(info.providers);
                box.addView(infoBox(new String[][]{
                    {"安装状态", installedText},
                    {"文件大小", fmtSize(f.length()) + "（" + f.length() + " 字节）"},
                    {"最低系统", "Android API " + ai.minSdkVersion},
                    {"目标系统", "Android API " + ai.targetSdkVersion},
                    {"签名 SHA-256", certSha256(info)},
                    {"组件概览", comps},
                    {"权限（" + (info.requestedPermissions == null ? 0 : info.requestedPermissions.length) + "）", perms},
                    {"文件路径", f.getAbsolutePath()},
                }));
                List<MenuItem> acts = new ArrayList<>();
                acts.add(new MenuItem("apk", "安装", () -> installApk(f)));
                if (installed != null) acts.add(new MenuItem("trash", "卸载", () -> {
                    try { startActivity(new Intent(Intent.ACTION_DELETE, Uri.parse("package:" + pkg))); }
                    catch (Exception e) { toast("打开卸载失败"); }
                }));
                Drawable iconForSave = appIcon;
                acts.add(new MenuItem("image", "提取图标", () -> extractApkIcon(label, iconForSave)));
                acts.add(new MenuItem("copy", "复制包名", () -> { copyText(pkg); toast("包名已复制"); }));
                acts.addAll(commonFileActions(p, f));
                acts.add(new MenuItem("openWith", "用其他应用打开", () -> openWithSystem(f)));
                showViewer(label, f.getName() + " · " + fmtSize(f.length()), box, acts, null);
            });
        });
    }
    int countOf(Object[] a) { return a == null ? 0 : a.length; }
    String joinLines(String[] a, int max) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(a.length, max); i++) {
            if (i > 0) sb.append("\n");
            sb.append(a[i]);
        }
        if (a.length > max) sb.append("\n…等 ").append(a.length).append(" 项");
        return sb.toString();
    }
    void extractApkIcon(String label, Drawable icon) {
        if (icon == null) { toast("没有可提取的图标"); return; }
        runTaskSilent(() -> {
            String msg;
            try {
                Bitmap bmp = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888);
                android.graphics.Canvas canvas = new android.graphics.Canvas(bmp);
                icon.setBounds(0, 0, 512, 512);
                icon.draw(canvas);
                File dir = new File(storageRoot(), "Download/SetterIcons");
                dir.mkdirs();
                String safe = label.replaceAll("[/\\\\:*?\"<>|]", "_");
                File out = uniqueDest(new File(dir, safe + ".png"));
                try (OutputStream os = new FileOutputStream(out)) {
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, os);
                }
                msg = "图标已保存到 " + out.getAbsolutePath();
            } catch (Exception e) { msg = "提取图标失败：" + e.getMessage(); }
            String m = msg;
            ui.post(() -> { toast(m); refreshBoth(); });
        });
    }
    // ncm 是网易云音乐加密格式，FFmpeg 无法直接解码，不能假装能转。
    void showNcmNotice(Pane p, File f) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        LinearLayout headRow = new LinearLayout(this);
        headRow.setOrientation(LinearLayout.HORIZONTAL);
        headRow.setGravity(Gravity.CENTER_VERTICAL);
        ImageView iv = new ImageView(this);
        iv.setImageDrawable(Icons.file("audio", dp(64), dark));
        headRow.addView(iv, new LinearLayout.LayoutParams(dp(72), dp(72)));
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPadding(dp(12), 0, 0, 0);
        TextView name = tv(f.getName(), 16, true, textColor());
        name.setSingleLine(true); name.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
        texts.addView(name);
        texts.addView(tv(fmtSize(f.length()) + " · " + fmtTime(f.lastModified()), 12, false, subColor()));
        headRow.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        box.addView(headRow);
        box.addView(tv("这是网易云音乐的加密格式（ncm），FFmpeg 不能直接解码，所以在这里没法直接转换或播放。先把 ncm 解密成 mp3 / flac，再回到这里点音频文件，下方就有「转换」按钮。", 14, false, textColor()));
        List<MenuItem> acts = new ArrayList<>();
        acts.add(new MenuItem("info", "文件详情", () -> showFileDetailViewer(p, f)));
        acts.add(new MenuItem("share", "分享", () -> shareSelected(p, f)));
        acts.add(new MenuItem("openWith", "用其他应用打开", () -> openWithSystem(f)));
        acts.addAll(commonFileActions(p, f));
        showViewer("ncm 加密音乐", f.getName(), box, acts, null);
    }
    // FFmpeg 版转换入口：查看器/长按菜单共用，醒目排在最前面
    void addConvertAction(List<MenuItem> acts, Pane p, File f) {
        if (!isFfmpegEdition() || !isConvertibleFile(f)) return;
        boolean video = isVideoFile(f);
        acts.add(0, new MenuItem("convert", video ? "转换 / 提取音频" : "转换格式",
            () -> showMediaConvertFile(p, f, video)));
    }
    void showFileDetailViewer(Pane p, File f) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        LinearLayout headRow = new LinearLayout(this);
        headRow.setOrientation(LinearLayout.HORIZONTAL);
        headRow.setGravity(Gravity.CENTER_VERTICAL);
        ImageView iv = new ImageView(this);
        iv.setImageDrawable(Icons.file(iconFor(f), dp(64), dark));
        headRow.addView(iv, new LinearLayout.LayoutParams(dp(72), dp(72)));
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPadding(dp(12), 0, 0, 0);
        TextView name = tv(f.getName(), 16, true, textColor());
        name.setSingleLine(true); name.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
        texts.addView(name);
        texts.addView(tv(fmtSize(f.length()) + " · " + fmtTime(f.lastModified()), 12, false, subColor()));
        headRow.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        box.addView(headRow);
        box.addView(infoBox(new String[][]{
            {"类型", mimeFor(f)},
            {"大小", fmtSize(f.length()) + "（" + f.length() + " 字节）"},
            {"修改时间", fmtTime(f.lastModified())},
            {"权限", (f.canRead() ? "可读 " : "不可读 ") + (f.canWrite() ? "可写" : "不可写")},
            {"文件路径", f.getAbsolutePath()},
        }));
        List<MenuItem> acts = new ArrayList<>();
        addConvertAction(acts, p, f);
        acts.add(new MenuItem("openWith", "用其他应用打开", () -> openWithSystem(f)));
        acts.addAll(commonFileActions(p, f));
        showViewer("文件详情", f.getName(), box, acts, null);
    }
    // 压缩包查看：普通版 ZIP/TAR/TAR.GZ/GZ；FFmpeg 版另支持 7Z/XZ/BZ2/RAR 等
    void showRarUnsupported(File f) {
        dlg().setTitle("暂不支持解压 rar 格式")
            .setMessage("「" + f.getName() + "」是 rar 压缩包，当前版本解压不了。\n\n"
                + (isFfmpegEdition()
                    ? "FFmpeg 版可解 RAR4 及密码包，此文件可能是 RAR5 或已损坏。建议在电脑上转成 zip / 7z 后再打开。"
                    : "建议使用 FFmpeg 版（可解 RAR4），或在电脑上转成 zip / 7z 后再打开。"))
            .setPositiveButton("知道了", null).show();
    }
    void showArchiveUnsupported(File f) {
        dlg().setTitle("普通版暂不支持此格式")
            .setMessage("「" + f.getName() + "」是 " + ArchiveUtil.kind(f)
                + " 压缩包，普通版为控制体积仅支持 zip / tar / tar.gz / gz。\n\n"
                + "建议使用 FFmpeg 版打开（支持 7z / xz / bz2 / rar 等），或转成 zip 后再打开。")
            .setPositiveButton("知道了", null).show();
    }
    boolean archiveNeedsPassword(Exception e) {
        String m = String.valueOf(e.getMessage()).toLowerCase(Locale.US);
        return m.contains("password") || m.contains("encrypted") || m.contains("密码");
    }
    void promptArchivePassword(Pane p, File f, java.util.function.Consumer<String> next) {
        EditText et = roundedEdit();
        et.setHint(tr("输入压缩包密码"));
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        dlg().setTitle("压缩包需要密码").setView(et)
            .setPositiveButton("确定", (d, w) -> next.accept(et.getText().toString()))
            .setNegativeButton("取消", null).show();
    }
    @SuppressWarnings("unchecked")
    List<ArchiveUtil.Entry> archiveList(File f, String password) throws Exception {
        if (isFfmpegEdition()) {
            try {
                java.lang.reflect.Method m = Class.forName(
                    "com.settermanager.poli.ArchiveExtra")
                    .getMethod("list", File.class, String.class);
                m.setAccessible(true);
                return (List<ArchiveUtil.Entry>) m.invoke(null, f, password);
            } catch (java.lang.reflect.InvocationTargetException e) {
                throw (Exception) e.getCause();
            }
        }
        return ArchiveUtil.list(f);
    }
    int archiveExtractAll(File f, File outDir, String password) throws Exception {
        if (isFfmpegEdition()) {
            try {
                java.lang.reflect.Method m = Class.forName(
                    "com.settermanager.poli.ArchiveExtra")
                    .getMethod("extractAll", File.class, File.class, String.class);
                m.setAccessible(true);
                return (Integer) m.invoke(null, f, outDir, password);
            } catch (java.lang.reflect.InvocationTargetException e) {
                throw (Exception) e.getCause();
            }
        }
        return ArchiveUtil.extractAll(f, outDir);
    }
    File archiveExtractOne(File f, String entry, File destDir, String password) throws Exception {
        if (isFfmpegEdition()) {
            try {
                java.lang.reflect.Method m = Class.forName(
                    "com.settermanager.poli.ArchiveExtra")
                    .getMethod("extractOne", File.class, String.class, File.class, String.class);
                m.setAccessible(true);
                return (File) m.invoke(null, f, entry, destDir, password);
            } catch (java.lang.reflect.InvocationTargetException e) {
                throw (Exception) e.getCause();
            }
        }
        return ArchiveUtil.extractOne(f, entry, destDir);
    }
    void showArchiveViewer(Pane p, File f, String password) {
        if (ArchiveUtil.isRar(f) && !isFfmpegEdition()) { showRarUnsupported(f); return; }
        if (!isFfmpegEdition() && !ArchiveUtil.supportedNormal(f)) {
            showArchiveUnsupported(f);
            return;
        }
        runTaskSilent(() -> {
            List<ArchiveUtil.Entry> entries = null;
            String error = null;
            boolean needPass = false;
            try {
                entries = archiveList(f, password);
            } catch (Exception e) {
                error = e.getMessage();
                needPass = archiveNeedsPassword(e);
            }
            List<ArchiveUtil.Entry> list = entries;
            String err = error;
            boolean np = needPass;
            ui.post(() -> {
                if (err != null) {
                    if (np && password == null) {
                        promptArchivePassword(p, f, pw -> showArchiveViewer(p, f, pw));
                    } else if (ArchiveUtil.isRar(f)) {
                        showRarUnsupported(f);
                    } else {
                        toast("压缩包读取失败：" + err);
                        showFileDetailViewer(p, f);
                    }
                    return;
                }
                List<String> labels = new ArrayList<>();
                for (ArchiveUtil.Entry e : list)
                    labels.add((e.dir ? "[文件夹] " : "") + e.name
                        + (e.dir || e.size < 0 ? "" : "  ·  " + fmtSize(e.size)));
                LinearLayout box = new LinearLayout(this);
                box.setOrientation(LinearLayout.VERTICAL);
                box.addView(tv("共 " + list.size() + " 项，点一项提取到当前目录", 13, false, subColor()));
                ListView lv = themedList();
                lv.setAdapter(textAdapter(labels));
                lv.setLayoutParams(new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(340)));
                lv.setOnItemClickListener((parent, view, pos, id) -> {
                    ArchiveUtil.Entry e = list.get(pos);
                    if (e.dir) { toast("这是文件夹，点解压全部"); return; }
                    runTask("正在提取…", () -> {
                        File out = archiveExtractOne(f, e.name, p.dir, password);
                        return "已提取 " + out.getName() + " 到当前目录";
                    });
                });
                box.addView(lv);
                List<MenuItem> acts = new ArrayList<>();
                acts.add(new MenuItem("extract", "解压全部",
                    () -> extractArchive(p, f, password)));
                acts.addAll(commonFileActions(p, f));
                showViewer("压缩包内容", f.getName() + " · " + fmtSize(f.length()), box, acts, null);
            });
        });
    }
    void extractArchive(Pane p, File f, String password) {
        if (ArchiveUtil.isRar(f) && !isFfmpegEdition()) { showRarUnsupported(f); return; }
        if (!isFfmpegEdition() && !ArchiveUtil.supportedNormal(f)) {
            showArchiveUnsupported(f);
            return;
        }
        String name = f.getName();
        String base = name.replaceFirst("(?i)\\.(tar\\.gz|tar\\.xz|tar\\.bz2|tgz|txz|tbz2|zip|jar|tar|7z|rar|gz|xz|bz2)$", "");
        File outDir = uniqueDest(new File(p.dir, base));
        runTaskSilent(() -> {
            String msg;
            boolean needPass = false;
            try {
                int count = archiveExtractAll(f, outDir, password);
                msg = "解压完成：" + count + " 个文件到 " + outDir.getName();
            } catch (Exception e) {
                msg = "解压失败：" + e.getMessage();
                needPass = archiveNeedsPassword(e);
            }
            String m = msg;
            boolean np = needPass;
            ui.post(() -> {
                if (np && password == null) {
                    promptArchivePassword(p, f, pw -> extractArchive(p, f, pw));
                } else if (ArchiveUtil.isRar(f) && m.startsWith("解压失败")) {
                    showRarUnsupported(f);
                } else {
                    toast(m);
                }
                refreshBoth();
            });
        });
    }
    void compressExtra(Pane p, String format) {
        List<File> sel = selectedFiles(p);
        if (sel.isEmpty()) { toast("先长按选中要压缩的文件"); return; }
        EditText et = roundedEdit();
        String def = (sel.size() == 1 ? sel.get(0).getName() : "打包")
            + (format.equals("7z") ? ".7z" : ".tar.gz");
        et.setText(def);
        dlg().setTitle(format.equals("7z") ? "压缩为 7Z" : "压缩为 TAR.GZ").setView(et)
            .setPositiveButton("压缩", (d, w) -> {
                String name = et.getText().toString().trim();
                if (name.isEmpty()) name = def;
                File out = uniqueDest(new File(p.dir, name));
                runTask("正在压缩…", () -> {
                    java.lang.reflect.Method m = Class.forName(
                        "com.settermanager.poli.ArchiveExtra")
                        .getMethod("compress", List.class, File.class, String.class);
                    m.setAccessible(true);
                    try {
                        m.invoke(null, sel, out, format);
                    } catch (java.lang.reflect.InvocationTargetException e) {
                        throw (Exception) e.getCause();
                    }
                    return "压缩完成：" + out.getName() + "（" + fmtSize(out.length()) + "）";
                });
            }).setNegativeButton("取消", null).show();
    }
    String fmtDuration(int ms) {
        int s = Math.max(0, ms / 1000);
        return String.format(Locale.US, "%d:%02d", s / 60, s % 60);
    }
    void showAudioViewer(Pane p, File f) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        ImageView iv = new ImageView(this);
        iv.setImageDrawable(Icons.file("audio", dp(84), dark));
        box.addView(iv, new LinearLayout.LayoutParams(dp(96), dp(96)));
        TextView name = tv(f.getName(), 15, true, textColor());
        name.setGravity(Gravity.CENTER);
        box.addView(name);
        SeekBar seek = new SeekBar(this);
        seek.setProgressTintList(ColorStateList.valueOf(accentText()));
        box.addView(seek, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView time = tv("0:00 / 0:00", 12, false, subColor());
        time.setGravity(Gravity.CENTER);
        box.addView(time);
        final MediaPlayer[] holder = new MediaPlayer[1];
        final boolean[] playing = {false};
        Button playBtn = btnIcon("open", "播放", null);
        box.addView(playBtn);
        if (isFfmpegEdition()) {
            Button convBtn = btnIcon("convert", "转换格式", v -> showMediaConvertFile(p, f, false));
            convBtn.setTextSize(16 * fontScale);
            convBtn.setTextColor(accentText());
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(56));
            clp.setMargins(dp(8), dp(8), dp(8), dp(4));
            box.addView(convBtn, clp);
        }
        try {
            MediaPlayer mp = new MediaPlayer();
            mp.setDataSource(f.getAbsolutePath());
            mp.prepare();
            holder[0] = mp;
            seek.setMax(Math.max(1, mp.getDuration()));
            time.setText("0:00 / " + fmtDuration(mp.getDuration()));
            mp.setOnCompletionListener(m -> { playing[0] = false; playBtn.setText(tr("播放")); });
        } catch (Exception e) {
            toast("音频播放失败，可用其他应用打开");
        }
        playBtn.setOnClickListener(v -> {
            MediaPlayer mp = holder[0];
            if (mp == null) { openWithSystem(f); return; }
            if (playing[0]) { mp.pause(); playing[0] = false; playBtn.setText(tr("播放")); }
            else { mp.start(); playing[0] = true; playBtn.setText(tr("暂停")); }
        });
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar sb, int prog, boolean fromUser) {
                if (fromUser && holder[0] != null) holder[0].seekTo(prog);
            }
            public void onStartTrackingTouch(SeekBar sb) {}
            public void onStopTrackingTouch(SeekBar sb) {}
        });
        final Runnable[] ticker = new Runnable[1];
        ticker[0] = () -> {
            MediaPlayer mp = holder[0];
            if (mp != null) {
                try {
                    seek.setProgress(mp.getCurrentPosition());
                    time.setText(fmtDuration(mp.getCurrentPosition()) + " / " + fmtDuration(mp.getDuration()));
                } catch (Exception ignored) {}
                ui.postDelayed(ticker[0], 500);
            }
        };
        ui.post(ticker[0]);
        List<MenuItem> acts = new ArrayList<>();
        addConvertAction(acts, p, f);
        acts.add(new MenuItem("openWith", "用其他应用打开", () -> openWithSystem(f)));
        acts.addAll(commonFileActions(p, f));
        showViewer("音频播放", f.getName(), box, acts, () -> {
            ui.removeCallbacks(ticker[0]);
            if (holder[0] != null) { try { holder[0].release(); } catch (Exception ignored) {} holder[0] = null; }
        });
    }
    // 视频控制条图标按钮：透明底 + 白色自绘图标，严格居中
    Button videoIconBtn(String iconName, String desc, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText("");
        b.setContentDescription(tr(desc));
        b.setAllCaps(false);
        b.setIncludeFontPadding(false);
        b.setPadding(0, 0, 0, 0);
        b.setMinWidth(dp(48)); b.setMinimumWidth(dp(48));
        b.setMinHeight(dp(48)); b.setMinimumHeight(dp(48));
        setVideoIcon(b, iconName);
        if (l != null) b.setOnClickListener(l);
        return b;
    }
    void setVideoIcon(Button b, String iconName) {
        LayerDrawable layer = new LayerDrawable(new Drawable[]{
            new ColorDrawable(Color.TRANSPARENT), Icons.make(iconName, Color.WHITE, dp(26))});
        layer.setLayerGravity(1, Gravity.CENTER);
        layer.setLayerSize(1, dp(26), dp(26));
        b.setBackground(layer);
    }
    String fmtSpeed(float s) {
        return (s == Math.round(s) ? String.valueOf(Math.round(s)) : String.valueOf(s)) + "x";
    }
    // 应用内视频播放：贴底面板内播放 + 真全屏（同一 VideoView 进出全屏，
    // 只改窗口与布局不重建播放器，进度不中断）
    void showVideoViewer(Pane p, File f) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        final FrameLayout stage = new FrameLayout(this);
        stage.setBackground(roundedBg(18, Color.BLACK, 0));
        final VideoView vv = new VideoView(this);
        vv.setVideoPath(f.getAbsolutePath());
        FrameLayout.LayoutParams vvLp = new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        vvLp.gravity = Gravity.CENTER;
        stage.addView(vv, vvLp);
        // 中央提示（快进/快退/亮度/音量）
        final TextView indicator = tv("", 16, true, Color.WHITE);
        indicator.setGravity(Gravity.CENTER);
        indicator.setBackground(roundedBg(16, Color.argb(170, 0, 0, 0), 0));
        indicator.setPadding(dp(16), dp(10), dp(16), dp(10));
        indicator.setVisibility(View.GONE);
        FrameLayout.LayoutParams indLp = new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        indLp.gravity = Gravity.CENTER;
        stage.addView(indicator, indLp);
        // 底部控制条：进度 + 播放/快退/快进/时间/倍速/全屏
        final LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.VERTICAL);
        controls.setBackgroundColor(Color.argb(165, 0, 0, 0));
        controls.setPadding(dp(10), dp(4), dp(10), dp(8));
        final SeekBar seek = new SeekBar(this);
        seek.setMax(1);
        seek.setProgressTintList(ColorStateList.valueOf(Color.WHITE));
        seek.setThumbTintList(ColorStateList.valueOf(Color.WHITE));
        seek.setProgressBackgroundTintList(ColorStateList.valueOf(Color.argb(120, 255, 255, 255)));
        controls.addView(seek, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout crow = new LinearLayout(this);
        crow.setOrientation(LinearLayout.HORIZONTAL);
        crow.setGravity(Gravity.CENTER_VERTICAL);
        final Button playBtn = videoIconBtn("play", "播放", null);
        final Button rewBtn = videoIconBtn("rewind", "快退 10 秒", null);
        final Button fwdBtn = videoIconBtn("forward", "快进 10 秒", null);
        final TextView time = tv("0:00 / 0:00", 12, false, Color.WHITE);
        time.setSingleLine(true);
        time.setPadding(dp(6), 0, dp(6), 0);
        final Button speedBtn = new Button(this);
        speedBtn.setText(tr("倍速") + " 1x");
        speedBtn.setTextColor(Color.WHITE);
        speedBtn.setTextSize(14 * fontScale);
        speedBtn.setAllCaps(false);
        speedBtn.setIncludeFontPadding(false);
        speedBtn.setBackground(new ColorDrawable(Color.TRANSPARENT));
        speedBtn.setContentDescription(tr("倍速"));
        speedBtn.setMinWidth(dp(84)); speedBtn.setMinimumWidth(dp(84));
        speedBtn.setMinHeight(dp(48)); speedBtn.setMinimumHeight(dp(48));
        final Button fsBtn = videoIconBtn("fullscreen", "全屏", null);
        crow.addView(playBtn);
        crow.addView(rewBtn);
        crow.addView(fwdBtn);
        crow.addView(time);
        crow.addView(new View(this), new LinearLayout.LayoutParams(0, dp(1), 1f));
        crow.addView(speedBtn);
        crow.addView(fsBtn);
        controls.addView(crow);
        FrameLayout.LayoutParams ctlLp = new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ctlLp.gravity = Gravity.BOTTOM;
        stage.addView(controls, ctlLp);
        // 全屏顶部栏目：标题 + 清晰度/分辨率 + 画面比例（默认隐藏，点屏显示）
        final LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setBackgroundColor(Color.argb(165, 0, 0, 0));
        topBar.setPadding(dp(14), dp(8), dp(10), dp(8));
        final TextView fsTitle = tv(f.getName(), 15, true, Color.WHITE);
        fsTitle.setSingleLine(true);
        fsTitle.setEllipsize(android.text.TextUtils.TruncateAt.END);
        topBar.addView(fsTitle, new LinearLayout.LayoutParams(0,
            ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final TextView resText = tv("", 13, false, Color.WHITE);
        resText.setSingleLine(true);
        resText.setPadding(dp(8), 0, dp(4), 0);
        topBar.addView(resText);
        final Button scaleBtn = new Button(this);
        scaleBtn.setText(tr("适应"));
        scaleBtn.setTextColor(Color.WHITE);
        scaleBtn.setTextSize(13 * fontScale);
        scaleBtn.setAllCaps(false);
        scaleBtn.setIncludeFontPadding(false);
        scaleBtn.setBackground(new ColorDrawable(Color.TRANSPARENT));
        scaleBtn.setMinWidth(dp(56)); scaleBtn.setMinimumWidth(dp(56));
        scaleBtn.setMinHeight(dp(44)); scaleBtn.setMinimumHeight(dp(44));
        scaleBtn.setContentDescription(tr("画面比例"));
        topBar.addView(scaleBtn);
        topBar.setVisibility(View.GONE);
        FrameLayout.LayoutParams topLp = new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        topLp.gravity = Gravity.TOP;
        stage.addView(topBar, topLp);
        box.addView(stage, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(360)));
        // 面板内一行：醒目的全屏按钮 + 手势说明
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        final Button rowFsBtn = btnIcon("fullscreen", "全屏", null);
        row.addView(rowFsBtn, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, dp(50)));
        if (isFfmpegEdition()) {
            Button convBtn = btnIcon("convert", "转换 / 提取音频", v -> showMediaConvertFile(p, f, true));
            convBtn.setTextColor(accentText());
            row.addView(convBtn, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(50)));
        }
        TextView hint = tv("双击左右快退/快进，上下滑调节亮度/音量", 11, false, subColor());
        hint.setPadding(dp(8), 0, dp(4), 0);
        row.addView(hint, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        box.addView(row);

        final Dialog[] dialogHolder = new Dialog[1];
        final MediaPlayer[] mpHolder = new MediaPlayer[1];
        final boolean[] fs = {false};
        final boolean[] seeking = {false};
        final int[] videoSize = {0, 0};
        final float[] speeds = {0.5f, 1f, 1.5f, 2f};
        final int[] speedIdx = {1};
        final int[] scaleMode = {0}; // 0 适应 1 填充 2 拉伸
        final int[] prevOrientation = {ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED};
        final int[] prevUiAct = {0};
        final int[] prevUiDlg = {0};
        final float[] origBrightness = {getWindow().getAttributes().screenBrightness};
        final float[] prevBrightness = {-1f};
        final List<View> hiddenViews = new ArrayList<>();
        final List<Integer> hiddenVis = new ArrayList<>();
        final ViewGroup.LayoutParams[] savedLp = new ViewGroup.LayoutParams[3]; // sv, box, stage
        final int[] savedPad = new int[4];
        final Drawable[] savedPanelBg = new Drawable[1];

        final Runnable[] hideControls = new Runnable[1];
        final Runnable[] showControls = new Runnable[1];
        final Runnable[] scheduleHide = new Runnable[1];
        final Runnable[] indicatorHide = new Runnable[1];
        final Runnable[] ticker = new Runnable[1];
        final Runnable[] enterFs = new Runnable[1];
        final Runnable[] exitFs = new Runnable[1];
        final String[] indicatorText = {""};

        final Runnable showIndicator = () -> {
            indicator.setText(tr(indicatorText[0]));
            indicator.setVisibility(View.VISIBLE);
            ui.removeCallbacks(indicatorHide[0]);
            ui.postDelayed(indicatorHide[0], 800);
        };
        indicatorHide[0] = () -> indicator.setVisibility(View.GONE);
        hideControls[0] = () -> {
            controls.setVisibility(View.GONE);
            topBar.setVisibility(View.GONE);
        };
        showControls[0] = () -> {
            controls.setVisibility(View.VISIBLE);
            topBar.setVisibility(fs[0] ? View.VISIBLE : View.GONE);
            ui.removeCallbacks(hideControls[0]);
        };
        scheduleHide[0] = () -> {
            ui.removeCallbacks(hideControls[0]);
            // 仅全屏时自动隐藏控制条，面板内保持可见方便操作
            if (fs[0]) ui.postDelayed(hideControls[0], 3000);
        };
        final Runnable fitVideo = () -> {
            int sw = stage.getWidth(), sh = stage.getHeight();
            if (sw <= 0 || sh <= 0 || videoSize[0] <= 0 || videoSize[1] <= 0) return;
            int w, h;
            if (scaleMode[0] == 2) { w = sw; h = sh; }
            else {
                float scale = scaleMode[0] == 1
                    ? Math.max((float) sw / videoSize[0], (float) sh / videoSize[1])
                    : Math.min((float) sw / videoSize[0], (float) sh / videoSize[1]);
                w = Math.max(1, Math.round(videoSize[0] * scale));
                h = Math.max(1, Math.round(videoSize[1] * scale));
            }
            ViewGroup.LayoutParams lp = vv.getLayoutParams();
            if (lp == null || Math.abs(lp.width - w) > 1 || Math.abs(lp.height - h) > 1) {
                FrameLayout.LayoutParams nlp = new FrameLayout.LayoutParams(w, h);
                nlp.gravity = Gravity.CENTER;
                vv.setLayoutParams(nlp);
            }
        };
        stage.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, orr, ob) -> fitVideo.run());
        final Runnable updatePlayIcon = () -> {
            boolean playing = false;
            try { playing = vv.isPlaying(); } catch (Exception ignored) {}
            setVideoIcon(playBtn, playing ? "pause" : "play");
            playBtn.setContentDescription(tr(playing ? "暂停" : "播放"));
        };
        final Runnable togglePlay = () -> {
            try {
                if (vv.isPlaying()) vv.pause(); else vv.start();
            } catch (Exception ignored) {}
            updatePlayIcon.run();
            showControls[0].run();
            scheduleHide[0].run();
        };
        final int[] seekDelta = {0};
        final Runnable seekBy = () -> {
            try {
                int dur = vv.getDuration();
                int target = vv.getCurrentPosition() + seekDelta[0];
                if (target < 0) target = 0;
                if (dur > 0 && target > dur) target = dur;
                vv.seekTo(target);
                seek.setProgress(target);
                time.setText(fmtDuration(target) + " / " + fmtDuration(Math.max(0, dur)));
            } catch (Exception ignored) {}
            indicatorText[0] = seekDelta[0] < 0 ? "快退 10 秒" : "快进 10 秒";
            showIndicator.run();
            showControls[0].run();
            scheduleHide[0].run();
        };
        playBtn.setOnClickListener(v -> togglePlay.run());
        rewBtn.setOnClickListener(v -> { seekDelta[0] = -10000; seekBy.run(); });
        fwdBtn.setOnClickListener(v -> { seekDelta[0] = 10000; seekBy.run(); });
        speedBtn.setOnClickListener(v -> {
            speedIdx[0] = (speedIdx[0] + 1) % speeds.length;
            float s = speeds[speedIdx[0]];
            speedBtn.setText(tr("倍速") + " " + fmtSpeed(s));
            MediaPlayer mp = mpHolder[0];
            if (mp != null) {
                try { mp.setPlaybackParams(new PlaybackParams().setSpeed(s)); }
                catch (Exception e) { toast("倍速调节不支持"); }
            }
            showControls[0].run();
            scheduleHide[0].run();
        });
        final String[] scaleNames = {"适应", "填充", "拉伸"};
        scaleBtn.setOnClickListener(v -> {
            scaleMode[0] = (scaleMode[0] + 1) % 3;
            scaleBtn.setText(tr(scaleNames[scaleMode[0]]));
            indicatorText[0] = "画面比例：" + scaleNames[scaleMode[0]];
            showIndicator.run();
            stage.post(fitVideo);
            showControls[0].run();
            scheduleHide[0].run();
        });
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar sb, int prog, boolean fromUser) {
                if (fromUser) {
                    try { vv.seekTo(prog); } catch (Exception ignored) {}
                    int dur = 0;
                    try { dur = vv.getDuration(); } catch (Exception ignored) {}
                    time.setText(fmtDuration(prog) + " / " + fmtDuration(Math.max(0, dur)));
                }
            }
            public void onStartTrackingTouch(SeekBar sb) {
                seeking[0] = true;
                ui.removeCallbacks(hideControls[0]);
            }
            public void onStopTrackingTouch(SeekBar sb) {
                seeking[0] = false;
                scheduleHide[0].run();
            }
        });
        vv.setOnPreparedListener(mp -> {
            mpHolder[0] = mp;
            videoSize[0] = mp.getVideoWidth();
            videoSize[1] = mp.getVideoHeight();
            if (videoSize[0] > 0 && videoSize[1] > 0) {
                int shortSide = Math.min(videoSize[0], videoSize[1]);
                String tag = shortSide >= 2160 ? "4K" : shortSide >= 1440 ? "2K"
                    : shortSide >= 1080 ? "1080P" : shortSide >= 720 ? "720P"
                    : shortSide >= 480 ? "480P" : shortSide + "P";
                resText.setText(videoSize[0] + "×" + videoSize[1] + " · " + tag);
            }
            int dur = mp.getDuration();
            if (dur > 0) seek.setMax(dur);
            time.setText("0:00 / " + fmtDuration(Math.max(0, dur)));
            try { mp.setPlaybackParams(new PlaybackParams().setSpeed(speeds[speedIdx[0]])); }
            catch (Exception ignored) {}
            vv.start();
            updatePlayIcon.run();
            stage.post(fitVideo);
            scheduleHide[0].run();
        });
        vv.setOnCompletionListener(mp -> {
            updatePlayIcon.run();
            showControls[0].run();
        });
        vv.setOnErrorListener((mp, what, extra) -> {
            toast("视频播放失败，可用其他应用打开");
            showControls[0].run();
            return true;
        });
        ticker[0] = () -> {
            if (dialogHolder[0] == null || !dialogHolder[0].isShowing()) return;
            try {
                int dur = vv.getDuration();
                int pos = vv.getCurrentPosition();
                if (dur > 0 && seek.getMax() != dur) seek.setMax(dur);
                if (!seeking[0]) seek.setProgress(Math.max(0, pos));
                time.setText(fmtDuration(Math.max(0, pos)) + " / " + fmtDuration(Math.max(0, dur)));
            } catch (Exception ignored) {}
            updatePlayIcon.run();
            ui.postDelayed(ticker[0], 500);
        };

        final Runnable applyImmersive = () -> {
            int flags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY;
            try { getWindow().getDecorView().setSystemUiVisibility(flags); } catch (Exception ignored) {}
            Dialog d = dialogHolder[0];
            if (d != null && d.getWindow() != null) {
                try { d.getWindow().getDecorView().setSystemUiVisibility(flags); } catch (Exception ignored) {}
            }
        };
        enterFs[0] = () -> {
            Dialog dialog = dialogHolder[0];
            if (fs[0] || dialog == null || dialog.getWindow() == null) return;
            if (!(box.getParent() instanceof ScrollView)) return;
            ScrollView sv = (ScrollView) box.getParent();
            if (!(sv.getParent() instanceof ViewGroup)) return;
            ViewGroup panel = (ViewGroup) sv.getParent();
            fs[0] = true;
            videoFullscreen = true;
            // 保存面板状态，退出时原样恢复（贴底面板不变）
            savedLp[0] = sv.getLayoutParams();
            savedLp[1] = box.getLayoutParams();
            savedLp[2] = stage.getLayoutParams();
            savedPad[0] = panel.getPaddingLeft(); savedPad[1] = panel.getPaddingTop();
            savedPad[2] = panel.getPaddingRight(); savedPad[3] = panel.getPaddingBottom();
            savedPanelBg[0] = panel.getBackground();
            hiddenViews.clear(); hiddenVis.clear();
            for (int i = 0; i < panel.getChildCount(); i++) {
                View c = panel.getChildAt(i);
                if (c != sv) { hiddenViews.add(c); hiddenVis.add(c.getVisibility()); c.setVisibility(View.GONE); }
            }
            for (int i = 0; i < box.getChildCount(); i++) {
                View c = box.getChildAt(i);
                if (c != stage) { hiddenViews.add(c); hiddenVis.add(c.getVisibility()); c.setVisibility(View.GONE); }
            }
            panel.setPadding(0, 0, 0, 0);
            panel.setBackgroundColor(Color.BLACK);
            sv.setFillViewport(true);
            sv.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            box.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            stage.setBackgroundColor(Color.BLACK);
            stage.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
            prevOrientation[0] = getRequestedOrientation();
            prevUiAct[0] = getWindow().getDecorView().getSystemUiVisibility();
            prevUiDlg[0] = dialog.getWindow().getDecorView().getSystemUiVisibility();
            prevBrightness[0] = getWindow().getAttributes().screenBrightness;
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
            Window w = dialog.getWindow();
            w.setBackgroundDrawable(new ColorDrawable(Color.BLACK));
            w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            w.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
            w.setDimAmount(0f);
            WindowManager.LayoutParams attrs = w.getAttributes();
            attrs.gravity = Gravity.CENTER;
            attrs.x = 0; attrs.y = 0;
            if (Build.VERSION.SDK_INT >= 28)
                attrs.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            w.setAttributes(attrs);
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            try { getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN); }
            catch (Exception ignored) {}
            videoExitFullscreen = exitFs[0];
            videoImmersive = applyImmersive;
            setVideoIcon(fsBtn, "exitFullscreen");
            fsBtn.setContentDescription(tr("退出全屏"));
            applyImmersive.run();
            // 默认隐藏全部栏目沉浸观看，点一下屏幕才显示
            controls.setVisibility(View.GONE);
            topBar.setVisibility(View.GONE);
            ui.removeCallbacks(hideControls[0]);
            stage.post(fitVideo);
        };
        exitFs[0] = () -> {
            Dialog dialog = dialogHolder[0];
            if (!fs[0]) return;
            fs[0] = false;
            videoFullscreen = false;
            videoExitFullscreen = null;
            videoImmersive = null;
            setRequestedOrientation(prevOrientation[0]);
            if (box.getParent() instanceof ScrollView) {
                ScrollView sv = (ScrollView) box.getParent();
                if (sv.getParent() instanceof ViewGroup) {
                    ViewGroup panel = (ViewGroup) sv.getParent();
                    panel.setPadding(savedPad[0], savedPad[1], savedPad[2], savedPad[3]);
                    panel.setBackground(savedPanelBg[0]);
                }
                sv.setFillViewport(false);
                if (savedLp[0] != null) sv.setLayoutParams(savedLp[0]);
            }
            if (savedLp[1] != null) box.setLayoutParams(savedLp[1]);
            stage.setBackground(roundedBg(18, Color.BLACK, 0));
            if (savedLp[2] != null) stage.setLayoutParams(savedLp[2]);
            for (int i = 0; i < hiddenViews.size(); i++)
                hiddenViews.get(i).setVisibility(hiddenVis.get(i));
            hiddenViews.clear(); hiddenVis.clear();
            try {
                getWindow().clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
                getWindow().getDecorView().setSystemUiVisibility(prevUiAct[0]);
                WindowManager.LayoutParams a = getWindow().getAttributes();
                a.screenBrightness = prevBrightness[0];
                getWindow().setAttributes(a);
            } catch (Exception ignored) {}
            if (dialog != null && dialog.getWindow() != null) {
                Window w = dialog.getWindow();
                w.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
                w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
                try {
                    WindowManager.LayoutParams attrs = w.getAttributes();
                    if (Build.VERSION.SDK_INT >= 28) attrs.layoutInDisplayCutoutMode = 0;
                    attrs.screenBrightness = prevBrightness[0];
                    w.setAttributes(attrs);
                    w.getDecorView().setSystemUiVisibility(prevUiDlg[0]);
                } catch (Exception ignored) {}
                // 恢复贴底面板窗口（底部贴边、限宽、滑入动画）
                applyBottomSheet(dialog, 760);
            }
            setVideoIcon(fsBtn, "fullscreen");
            fsBtn.setContentDescription(tr("全屏"));
            topBar.setVisibility(View.GONE);
            showControls[0].run();
            stage.post(fitVideo);
        };
        fsBtn.setOnClickListener(v -> { if (fs[0]) exitFs[0].run(); else enterFs[0].run(); });
        rowFsBtn.setOnClickListener(v -> enterFs[0].run());

        // 手势：单击显隐控制条、双击左右快退/快进、上下滑亮度（左）/音量（右）
        final float[] gestureStart = new float[2]; // 亮度、音量比例
        final AudioManager audio = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        GestureDetector gesture = new GestureDetector(this,
            new GestureDetector.SimpleOnGestureListener() {
                @Override public boolean onDown(MotionEvent e) {
                    Window w = dialogHolder[0] != null ? dialogHolder[0].getWindow() : getWindow();
                    float b = w != null ? w.getAttributes().screenBrightness : -1f;
                    gestureStart[0] = b >= 0 ? b : 0.5f;
                    if (audio != null) {
                        int max = Math.max(1, audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
                        gestureStart[1] = (float) audio.getStreamVolume(AudioManager.STREAM_MUSIC) / max;
                    }
                    if (stage.getParent() != null)
                        stage.getParent().requestDisallowInterceptTouchEvent(true);
                    return true;
                }
                @Override public boolean onSingleTapConfirmed(MotionEvent e) {
                    if (controls.getVisibility() == View.VISIBLE) {
                        ui.removeCallbacks(hideControls[0]);
                        controls.setVisibility(View.GONE);
                        topBar.setVisibility(View.GONE);
                    } else {
                        showControls[0].run();
                        scheduleHide[0].run();
                    }
                    return true;
                }
                @Override public boolean onDoubleTap(MotionEvent e) {
                    seekDelta[0] = e.getX() < stage.getWidth() / 2f ? -10000 : 10000;
                    seekBy.run();
                    return true;
                }
                @Override public boolean onScroll(MotionEvent e1, MotionEvent e2,
                                                  float distanceX, float distanceY) {
                    if (e1 == null || e2 == null || stage.getHeight() <= 0) return false;
                    float dy = e2.getY() - e1.getY();
                    float dx = e2.getX() - e1.getX();
                    if (Math.abs(dy) < dp(24) || Math.abs(dy) <= Math.abs(dx)) return false;
                    float ratio = Math.max(0f, Math.min(1f,
                        gestureStart[e1.getX() < stage.getWidth() / 2f ? 0 : 1]
                            - dy / stage.getHeight()));
                    if (e1.getX() < stage.getWidth() / 2f) {
                        float brightness = Math.max(0.01f, ratio);
                        try {
                            Window w = dialogHolder[0] != null && dialogHolder[0].getWindow() != null
                                ? dialogHolder[0].getWindow() : getWindow();
                            WindowManager.LayoutParams attrs = w.getAttributes();
                            attrs.screenBrightness = brightness;
                            w.setAttributes(attrs);
                            WindowManager.LayoutParams a = getWindow().getAttributes();
                            a.screenBrightness = brightness;
                            getWindow().setAttributes(a);
                        } catch (Exception ignored) {}
                        indicatorText[0] = "亮度 " + Math.round(brightness * 100) + "%";
                    } else if (audio != null) {
                        int max = Math.max(1, audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
                        int vol = Math.round(ratio * max);
                        try { audio.setStreamVolume(AudioManager.STREAM_MUSIC, vol, 0); }
                        catch (Exception ignored) {}
                        indicatorText[0] = "音量 " + Math.round(ratio * 100) + "%";
                    }
                    showIndicator.run();
                    return true;
                }
            });
        View.OnTouchListener touch = (v, event) -> gesture.onTouchEvent(event);
        vv.setOnTouchListener(touch);
        stage.setOnTouchListener(touch);

        List<MenuItem> acts = new ArrayList<>();
        addConvertAction(acts, p, f);
        acts.add(new MenuItem("openWith", "用其他应用打开", () -> openWithSystem(f)));
        acts.addAll(commonFileActions(p, f));
        Dialog dialog = showViewer("视频播放", f.getName() + " · " + fmtSize(f.length()), box, acts,
            () -> {
                ui.removeCallbacks(ticker[0]);
                ui.removeCallbacks(hideControls[0]);
                ui.removeCallbacks(indicatorHide[0]);
                if (fs[0]) exitFs[0].run();
                videoFullscreen = false;
                videoExitFullscreen = null;
                videoImmersive = null;
                try {
                    WindowManager.LayoutParams a = getWindow().getAttributes();
                    a.screenBrightness = origBrightness[0];
                    getWindow().setAttributes(a);
                } catch (Exception ignored) {}
                try { vv.stopPlayback(); } catch (Exception ignored) {}
            });
        dialogHolder[0] = dialog;
        // 返回键：全屏时先退出全屏，再按才关闭播放面板
        dialog.setOnKeyListener((d, keyCode, event) -> {
            if (keyCode == KeyEvent.KEYCODE_BACK && event.getAction() == KeyEvent.ACTION_DOWN
                    && fs[0]) {
                exitFs[0].run();
                return true;
            }
            return false;
        });
        ui.post(ticker[0]);
        vv.post(() -> { try { vv.start(); } catch (Exception ignored) {} });
    }
    // 文本/XML 查看器：应用内查看与编辑，语法高亮、格式化、复制、分享。
    // 普通 XML/JSON/ustx 等按 UTF-8/GB18030/UTF-16 自动解码；Android 二进制
    // XML（AXML）解析还原为可读 XML 只读显示；超大文件截断只读预览防卡死与误覆盖。
    void showTextViewer(Pane p, File f) {
        runTaskSilent(() -> {
            final int cap = 2 * 1024 * 1024;
            byte[] data = new byte[0];
            String error = null;
            try {
                int want = (int) Math.min(f.length(), cap);
                data = new byte[want];
                try (InputStream in = new FileInputStream(f)) {
                    int off = 0, n;
                    while (off < want && (n = in.read(data, off, want - off)) > 0) off += n;
                    if (off < want) data = java.util.Arrays.copyOf(data, off);
                }
            } catch (Exception e) { error = e.getMessage(); }
            final byte[] bytes = data;
            final String err = error;
            final boolean truncated = f.length() > cap;
            ui.post(() -> {
                XmlText.Decoded dec = err == null ? XmlText.decode(bytes) : null;
                String content = err != null ? "读取失败：" + err : dec.text;
                boolean readOnly = err != null || truncated || dec.binaryXml;
                String ext = extOf(f);
                LinearLayout box = new LinearLayout(this);
                box.setOrientation(LinearLayout.VERTICAL);
                StringBuilder info = new StringBuilder();
                info.append(fmtSize(f.length()));
                if (dec != null) info.append(" · ").append(dec.binaryXml ? "二进制 XML（已还原，只读）" : dec.charset);
                if (truncated) info.append(" · 文件较大，仅预览前 2MB（只读）");
                if (dec != null && dec.binaryFallback) info.append(" · 解析失败，已用十六进制预览");
                TextView infoView = tv(info.toString(), 12, false, subColor());
                infoView.setPadding(dp(4), 0, dp(4), dp(6));
                box.addView(infoView);
                EditText et = roundedEdit();
                et.setText(highlightCode(content, ext));
                et.setTextSize(13 * fontScale);
                et.setTypeface(Typeface.MONOSPACE);
                et.setGravity(Gravity.TOP | Gravity.LEFT);
                et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                    | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
                et.setHorizontallyScrolling(true);
                et.setVerticalScrollBarEnabled(true);
                et.setScrollBarStyle(View.SCROLLBARS_INSIDE_OVERLAY);
                if (readOnly) {
                    et.setFocusable(false);
                    et.setCursorVisible(false);
                }
                box.addView(et, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(380)));
                // 工具栏：格式化 / 复制全文 / 保存（不关闭面板）
                LinearLayout tools = new LinearLayout(this);
                tools.setOrientation(LinearLayout.HORIZONTAL);
                Button fmtBtn = btn("格式化", v -> {
                    if (readOnly && !dec.binaryXml) { toast("只读预览，不能格式化保存"); return; }
                    String cur = et.getText().toString();
                    String formatted = ext.equals("json") ? XmlText.formatJson(cur)
                        : (ext.matches("xml|html|htm") || dec.binaryXml) ? XmlText.formatXml(cur) : cur;
                    if (formatted.equals(cur)) { toast("此格式无需格式化"); return; }
                    int sel = Math.min(et.getSelectionStart(), formatted.length());
                    et.setText(highlightCode(formatted, ext));
                    try { et.setSelection(Math.max(0, sel)); } catch (Exception ignored) {}
                    toast(dec.binaryXml ? "已格式化显示（只读，不改原文件）" : "已格式化，点保存生效");
                });
                Button copyBtn = btn("复制全文", v -> {
                    copyText(et.getText().toString());
                    toast("全文已复制");
                });
                Button saveBtn = btn("保存", v -> {
                    if (readOnly) { toast(dec.binaryXml ? "二进制 XML 只读，不能保存覆盖" : "只读预览，不能保存"); return; }
                    runTaskSilent(() -> {
                        String msg;
                        try (OutputStream os = new FileOutputStream(f)) {
                            os.write(et.getText().toString().getBytes(dec.charset));
                            msg = "保存成功";
                        } catch (Exception e) { msg = "保存失败：" + e.getMessage(); }
                        String m = msg;
                        ui.post(() -> { toast(m); refreshBoth(); });
                    });
                });
                for (Button b : new Button[]{fmtBtn, copyBtn, saveBtn}) {
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(50), 1f);
                    lp.setMargins(dp(3), dp(6), dp(3), dp(3));
                    tools.addView(b, lp);
                }
                box.addView(tools);
                List<MenuItem> acts = new ArrayList<>();
                acts.add(new MenuItem("openWith", "用其他应用打开", () -> openWithSystem(f)));
                acts.addAll(commonFileActions(p, f));
                showViewer("文本查看", f.getName() + " · " + f.getAbsolutePath(), box, acts, null);
            });
        });
    }
    // 轻量语法高亮：XML 标签/属性名/属性值/注释、JSON 键/字符串/数字、YAML 键
    CharSequence highlightCode(String text, String ext) {
        if (text == null || text.length() > 300000) return text == null ? "" : text;
        SpannableStringBuilder ssb = new SpannableStringBuilder(text);
        int tagColor = accentText();
        int attrColor = dark ? Color.rgb(196, 165, 253) : Color.rgb(124, 58, 237);
        int strColor = dark ? Color.rgb(110, 231, 183) : Color.rgb(4, 120, 87);
        int numColor = dark ? Color.rgb(253, 186, 116) : Color.rgb(194, 65, 12);
        int commentColor = subColor();
        try {
            if (ext.matches("xml|html|htm")) {
                applySpan(ssb, Pattern.compile("<!--[\\s\\S]*?-->"), commentColor, false);
                applySpan(ssb, Pattern.compile("</?[\\w:.-]+|/>|>|<\\?|\\?>"), tagColor, true);
                applySpan(ssb, Pattern.compile("[\\w:.-]+(?=\\s*=)"), attrColor, false);
                applySpan(ssb, Pattern.compile("\"[^\"]*\"|'[^']*'"), strColor, false);
            } else if (ext.equals("json")) {
                applySpan(ssb, Pattern.compile("\"(?:\\\\.|[^\"\\\\])*\"(?=\\s*:)"), attrColor, false);
                applySpan(ssb, Pattern.compile("\"(?:\\\\.|[^\"\\\\])*\""), strColor, false);
                applySpan(ssb, Pattern.compile("-?\\b\\d+(\\.\\d+)?([eE][+-]?\\d+)?\\b"), numColor, false);
                applySpan(ssb, Pattern.compile("\\b(true|false|null)\\b"), tagColor, true);
            } else if (ext.matches("yaml|yml|ustx|ust|ini|cfg|properties|toml")) {
                applySpan(ssb, Pattern.compile("(?m)^\\s*[\\w.-]+(?=\\s*[:=])"), attrColor, false);
                applySpan(ssb, Pattern.compile("(?m)^\\s*#.*$"), commentColor, false);
            } else if (ext.matches("java|kt|py|js|ts|sh|css")) {
                applySpan(ssb, Pattern.compile("\"(?:\\\\.|[^\"\\\\])*\"|'(?:\\\\.|[^'\\\\])*'"), strColor, false);
                applySpan(ssb, Pattern.compile("\\b(class|public|private|static|void|int|return|if|else|for|while|new|import|package|def|function|var|let|const|fun|val)\\b"), tagColor, true);
                applySpan(ssb, Pattern.compile("//.*|#.*"), commentColor, false);
            }
        } catch (Exception ignored) {}
        return ssb;
    }
    void applySpan(SpannableStringBuilder ssb, Pattern pattern, int color, boolean bold) {
        Matcher m = pattern.matcher(ssb);
        int count = 0;
        while (m.find() && count++ < 20000) {
            ssb.setSpan(new ForegroundColorSpan(color), m.start(), m.end(),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            if (bold) ssb.setSpan(new StyleSpan(Typeface.BOLD), m.start(), m.end(),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
    }
    Bitmap decodeSampled(File f, int maxSide) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(f.getAbsolutePath(), o);
        int sample = 1;
        while (o.outWidth / sample > maxSide || o.outHeight / sample > maxSide) sample *= 2;
        BitmapFactory.Options o2 = new BitmapFactory.Options();
        o2.inSampleSize = sample;
        return BitmapFactory.decodeFile(f.getAbsolutePath(), o2);
    }
    void showImage(Pane p, File f) {
        runTaskSilent(() -> {
            Bitmap bmp = null;
            try { bmp = decodeSampled(f, 1600); } catch (Exception ignored) {}
            Bitmap b = bmp;
            ui.post(() -> {
                if (b == null) { toast("图片读取失败"); showFileDetailViewer(p, f); return; }
                LinearLayout box = new LinearLayout(this);
                box.setOrientation(LinearLayout.VERTICAL);
                ImageView iv = new ImageView(this);
                iv.setImageBitmap(b);
                iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
                iv.setAdjustViewBounds(true);
                final boolean[] zoomed = {false};
                iv.setOnClickListener(v -> {
                    zoomed[0] = !zoomed[0];
                    iv.setScaleX(zoomed[0] ? 2f : 1f);
                    iv.setScaleY(zoomed[0] ? 2f : 1f);
                    toast(zoomed[0] ? "已放大，再点恢复" : "已恢复");
                });
                box.addView(iv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(420)));
                box.addView(tv(b.getWidth() + " × " + b.getHeight() + " · " + fmtSize(f.length()) + " · 点图片放大/恢复", 12, false, subColor()));
                List<MenuItem> acts = new ArrayList<>();
                acts.add(new MenuItem("image", "设为壁纸", () -> runTaskSilent(() -> {
                    String msg;
                    try {
                        Bitmap full = decodeSampled(f, 2048);
                        WallpaperManager.getInstance(this).setBitmap(full);
                        msg = "壁纸设置成功";
                    } catch (Exception e) { msg = "壁纸设置失败：" + e.getMessage(); }
                    String m = msg;
                    ui.post(() -> toast(m));
                })));
                acts.add(new MenuItem("openWith", "用其他应用打开", () -> openWithSystem(f)));
                acts.addAll(commonFileActions(p, f));
                showViewer("图片预览", f.getName(), box, acts, null);
            });
        });
    }
    void runTaskSilent(Runnable r) { new Thread(r).start(); }
    void openWithSystem(File f) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(ShareProvider.uriFor(f), mimeFor(f));
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(i, tr("用其他应用打开")));
        } catch (Exception e) { toast("没有能打开它的应用，或打开失败"); }
    }
    void showDetails(Pane p) {
        List<File> sel = selectedFiles(p);
        if (sel.isEmpty()) { toast("先长按选中一个文件看详情"); return; }
        showDetailsFile(sel.get(0));
    }
    void showDetailsFile(File f) {
        StringBuilder sb = new StringBuilder();
        sb.append("名称：").append(f.getName()).append("\n");
        sb.append("路径：").append(f.getAbsolutePath()).append("\n");
        sb.append("类型：").append(f.isDirectory() ? "文件夹" : "文件").append("\n");
        if (!f.isDirectory()) sb.append("大小：").append(fmtSize(f.length())).append("（").append(f.length()).append(" 字节）\n");
        sb.append("修改时间：").append(fmtTime(f.lastModified())).append("\n");
        sb.append("隐藏文件：").append(f.isHidden() ? "是" : "否");
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(6), dp(18), dp(6));
        final TextView info = tv(sb.toString(), 14, false, textColor());
        info.setTextIsSelectable(true);
        box.addView(info);
        box.addView(tv("权限（所有者）", 15, true, textColor()));
        LinearLayout prow = new LinearLayout(this);
        prow.setOrientation(LinearLayout.HORIZONTAL);
        final CheckBox cbR = permCheck("可读", f.canRead());
        final CheckBox cbW = permCheck("可写", f.canWrite());
        final CheckBox cbX = permCheck("可执行", f.canExecute());
        prow.addView(cbR); prow.addView(cbW); prow.addView(cbX);
        box.addView(prow);
        final TextView permState = tv(permText(f), 12, false, subColor());
        box.addView(permState);
        final AlertDialog[] holder = new AlertDialog[1];
        box.addView(btnIcon("key", "保存权限", v ->
            applyPermissions(f, cbR.isChecked(), cbW.isChecked(), cbX.isChecked(),
                () -> {
                    cbR.setChecked(f.canRead());
                    cbW.setChecked(f.canWrite());
                    cbX.setChecked(f.canExecute());
                    permState.setText(permText(f));
                    refreshBoth();
                })));
        ScrollView sv = new ScrollView(this);
        sv.addView(box);
        AlertDialog dlg = dlg().setTitle("文件详情").setView(sv)
            .setPositiveButton("关闭", null)
            .setNeutralButton("复制路径", (d, w) -> { copyText(f.getAbsolutePath()); toast("路径已复制"); })
            .create();
        holder[0] = dlg;
        dlg.show();
        if (!f.isDirectory() && f.length() <= 512L * 1024 * 1024) {
            runTaskSilent(() -> {
                String md5 = hash(f, "MD5"), sha = hash(f, "SHA-256");
                ui.post(() -> {
                    if (dlg.isShowing())
                        info.setText(sb + "\n\nMD5：\n" + md5 + "\nSHA-256：\n" + sha);
                });
            });
        }
    }
    CheckBox permCheck(String label, boolean checked) {
        CheckBox cb = new CheckBox(this);
        cb.setText(tr(label));
        cb.setTextSize(15 * fontScale);
        cb.setTextColor(textColor());
        cb.setButtonTintList(ColorStateList.valueOf(accentText()));
        cb.setChecked(checked);
        cb.setMinHeight(dp(48));
        cb.setPadding(dp(4), 0, dp(14), 0);
        return cb;
    }
    String permText(File f) {
        return tr("当前权限：") + (f.canRead() ? tr("可读 ") : tr("不可读 "))
            + (f.canWrite() ? tr("可写 ") : tr("不可写 "))
            + (f.canExecute() ? tr("可执行") : tr("不可执行"));
    }
    boolean isPrivilegedPath(File f) {
        String path = f.getAbsolutePath();
        String root = storageRoot();
        if (path.startsWith(root + "/Android/data") || path.startsWith(root + "/Android/obb"))
            return true;
        return !(path.equals(root) || path.startsWith(root + "/")
            || path.startsWith("/sdcard/") || path.equals("/sdcard"));
    }
    void applyPermissions(File f, boolean r, boolean w, boolean x, Runnable after) {
        if (isPrivilegedPath(f)) {
            dlg().setTitle("修改系统目录权限")
                .setMessage("这是系统/受限目录，修改权限需要 Root 授权，改错可能导致应用或系统异常。确定要继续吗？")
                .setPositiveButton("确定修改", (d, which) -> doApplyPermissionsPrivileged(f, r, w, x, after))
                .setNegativeButton("取消", null).show();
            return;
        }
        boolean ok = chmodOwner(f, r, w, x);
        boolean match = f.canRead() == r && f.canWrite() == w && f.canExecute() == x;
        if (ok && match) toast("权限已保存");
        else if (match) toast("权限已是该状态");
        else toast("保存失败：内部存储可能不支持修改权限，或没有权限");
        if (after != null) after.run();
    }
    boolean chmodOwner(File f, boolean r, boolean w, boolean x) {
        try {
            android.system.StructStat st = android.system.Os.stat(f.getAbsolutePath());
            int mode = (st.st_mode & ~0700) | (r ? 0400 : 0) | (w ? 0200 : 0) | (x ? 0100 : 0);
            android.system.Os.chmod(f.getAbsolutePath(), mode);
            return true;
        } catch (Exception e) {
            boolean a = f.setReadable(r, true);
            boolean b = f.setWritable(w, true);
            boolean c = f.setExecutable(x, true);
            return a || b || c;
        }
    }
    void doApplyPermissionsPrivileged(File f, boolean r, boolean w, boolean x, Runnable after) {
        int owner = (r ? 4 : 0) + (w ? 2 : 0) + (x ? 1 : 0);
        // 保留组/其他位：先读当前模式再拼，读不到则用 755/644 兜底
        String cmd = "p=" + shellQuote(f.getAbsolutePath())
            + "; m=$(stat -c %a \"$p\" 2>/dev/null); "
            + "case \"$m\" in [0-9][0-9][0-9]) go=$(printf %s \"$m\" | cut -c2-3);; "
            + "[0-9][0-9][0-9][0-9]) go=$(printf %s \"$m\" | cut -c3-4);; *) go="
            + (f.isDirectory() ? "55" : "44") + ";; esac; "
            + "chmod " + owner + "\"$go\" \"$p\" && echo CHMOD_OK";
        toast("正在以特权方式修改权限…");
        new Thread(() -> {
            ExecResult res = execPrivileged("root", cmd);
            String mode = "Root";
            final boolean ok = res.out != null && res.out.contains("CHMOD_OK");
            final String usedMode = mode;
            ui.post(() -> {
                toast(ok ? "权限已保存（" + usedMode + "）"
                    : "修改失败：没有 Root 授权或该目录不允许修改");
                if (after != null) after.run();
            });
        }).start();
    }
    String hash(File f, String algo) {
        try {
            MessageDigest md = MessageDigest.getInstance(algo);
            try (InputStream in = new FileInputStream(f)) {
                byte[] buf = new byte[65536]; int n;
                while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
            }
            StringBuilder sb = new StringBuilder();
            for (byte b : md.digest()) sb.append(String.format(Locale.US, "%02x", b));
            return sb.toString();
        } catch (Exception e) { return "计算失败"; }
    }
    boolean matchSearchType(File f, int type) {
        if (type == 0) return true;
        if (type == 1) return f.isDirectory();
        if (f.isDirectory()) return false;
        String n = f.getName().toLowerCase(Locale.US);
        switch (type) {
            case 2: return n.matches(".*\\.(jpg|jpeg|png|gif|webp|bmp|heic)$");
            case 3: return n.matches(".*\\.(mp4|mkv|avi|mov|webm|3gp)$");
            case 4: return n.matches(".*\\.(mp3|wav|flac|ogg|m4a|aac)$");
            case 5: return n.matches(".*\\.(txt|md|pdf|doc|docx|xls|xlsx|ppt|pptx|log|json|xml|csv|ustx|yaml|yml|ini|cfg|properties|html|htm)$");
            case 6: return ArchiveUtil.isArchive(f);
            case 7: return n.endsWith(".apk");
            default: return true;
        }
    }
    void showSearch(Pane p) {
        setActive(p.index);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(8), dp(16), dp(8));
        EditText et = roundedEdit();
        et.setHint(tr("输入文件名关键词，如 旅行 / .mp3 / 作业"));
        et.setSingleLine(true);
        box.addView(et);
        box.addView(tv("搜索范围", 14, true, textColor()));
        RadioGroup scope = new RadioGroup(this);
        scope.setOrientation(LinearLayout.HORIZONTAL);
        String[] scopeNames = {"当前栏目录及子目录", "全部内部存储"};
        for (int k = 0; k < 2; k++) {
            RadioButton rb = new RadioButton(this);
            rb.setText(tr(scopeNames[k])); rb.setTextSize(13 * fontScale); rb.setTextColor(textColor());
            rb.setButtonTintList(ColorStateList.valueOf(accentText()));
            rb.setId(k + 1); rb.setChecked(k == 0);
            scope.addView(rb);
        }
        box.addView(scope);
        box.addView(tv("文件类型", 14, true, textColor()));
        Spinner typeSp = new Spinner(this);
        String[] types = {"全部","文件夹","图片","视频","音频","文档","压缩包","APK"};
        typeSp.setAdapter(textAdapter(types));
        typeSp.setBackground(glassBg(18, false));
        typeSp.setPadding(dp(8), dp(4), dp(8), dp(4));
        box.addView(typeSp);
        box.addView(tv("结果最多显示 500 项；搜索在后台进行，可取消。", 12, false, subColor()));
        dlg().setTitle("搜索文件").setView(box)
            .setPositiveButton("开始搜索", (d, w) -> {
                String kw = et.getText().toString().trim().toLowerCase(Locale.US);
                if (kw.isEmpty()) { toast("先输入关键词"); return; }
                File base = scope.getCheckedRadioButtonId() == 2 ? new File(storageRoot()) : p.dir;
                runSearch(p, base, kw, typeSp.getSelectedItemPosition());
            }).setNegativeButton("取消", null).show();
    }
    void runSearch(Pane p, File base, String kw, int type) {
        searchCancelled = false;
        ProgressDialog pd = new ProgressDialog(this, dark ? R.style.DialogThemeDark : R.style.DialogThemeLight);
        pd.setMessage(tr("正在搜索「" + kw + "」…\n范围：" + base.getAbsolutePath()));
        pd.setCancelable(true);
        pd.setButton(DialogInterface.BUTTON_NEGATIVE, tr("取消搜索"), (d, w) -> searchCancelled = true);
        pd.setOnCancelListener(d -> searchCancelled = true);
        applyBottomSheet(pd, 760); pd.show();
        new Thread(() -> {
            List<File> found = new ArrayList<>();
            int[] visited = {0};
            searchRecursive(base, kw, type, found, 500, 0, visited);
            boolean cancelled = searchCancelled;
            ui.post(() -> {
                try { pd.dismiss(); } catch (Exception ignored) {}
                if (cancelled) toast("搜索已取消，已找到 " + found.size() + " 项");
                showSearchResults(p, kw, found, cancelled);
            });
        }).start();
    }
    void searchRecursive(File dir, String kw, int type, List<File> found, int limit, int depth, int[] visited) {
        if (searchCancelled || found.size() >= limit || depth > 16 || visited[0] > 200000) return;
        File[] kids = null;
        try { kids = dir.listFiles(); } catch (Exception ignored) {}
        if (kids == null) return;
        for (File k : kids) {
            if (searchCancelled || found.size() >= limit) return;
            visited[0]++;
            if (k.getName().toLowerCase(Locale.US).contains(kw) && matchSearchType(k, type)) found.add(k);
            if (k.isDirectory() && (showHidden || !k.getName().startsWith(".")))
                searchRecursive(k, kw, type, found, limit, depth + 1, visited);
        }
    }
    void locateInPane(Pane p, File f) {
        setActive(p.index);
        File parent = f.isDirectory() ? f : f.getParentFile();
        if (parent == null) return;
        navigate(p, parent);
        if (!f.isDirectory()) {
            p.multi = true;
            p.selected.clear(); p.selected.add(f.getAbsolutePath());
            refresh(p);
            for (int k = 0; k < p.items.size(); k++)
                if (p.items.get(k).getAbsolutePath().equals(f.getAbsolutePath()) && p.list != null)
                    p.list.setSelection(k);
            updateActionBar();
            toast("已定位到 " + f.getName());
        }
    }
    void showSearchResults(Pane p, String kw, List<File> found, boolean cancelled) {
        setActive(p.index);
        if (found.isEmpty()) { toast("没找到包含「" + kw + "」的文件"); return; }
        ListView lv = themedList();
        String[] labels = new String[found.size()];
        for (int i = 0; i < found.size(); i++) {
            File f = found.get(i);
            labels[i] = f.getName() + "\n"
                + (f.isDirectory() ? "文件夹" : fmtSize(f.length())) + " · " + fmtTime(f.lastModified())
                + "\n" + f.getParent();
        }
        lv.setAdapter(textAdapter(labels));
        AlertDialog dlgRef = dlg().setTitle("搜索结果 " + found.size() + " 项"
                + (found.size() >= 500 ? "（已达上限 500）" : "") + (cancelled ? "（已取消）" : ""))
            .setView(lv).setNegativeButton("关闭", null).create();
        lv.setOnItemClickListener((parent, view, pos, id) -> {
            File f = found.get(pos);
            dlgRef.dismiss();
            if (f.isDirectory()) navigate(p, f);
            else { locateInPane(p, f); openFile(p, f); }
        });
        lv.setOnItemLongClickListener((parent, view, pos, id) -> {
            File f = found.get(pos);
            locateInPane(p, f);
            dlgRef.dismiss();
            showFileMenu(p, f);
            return true;
        });
        dlgRef.show();
        toast("点结果打开，长按出菜单");
    }

    List<String> getListPref(String key) {
        String s = prefs.getString(key, "");
        List<String> out = new ArrayList<>();
        if (s != null && !s.isEmpty()) for (String x : s.split("\n")) if (!x.isEmpty()) out.add(x);
        return out;
    }
    void putListPref(String key, List<String> list) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) { if (i > 0) sb.append("\n"); sb.append(list.get(i)); }
        prefs.edit().putString(key, sb.toString()).apply();
    }
    void addRecent(String path) {
        List<String> list = getListPref("recent");
        list.remove(path);
        list.add(0, path);
        while (list.size() > 20) list.remove(list.size() - 1);
        putListPref("recent", list);
    }
    void addBookmark(String path) {
        List<String> list = getListPref("bookmarks");
        if (!list.contains(path)) { list.add(path); putListPref("bookmarks", list); }
    }
    void showFavorites() {
        List<String> starred = getListPref("bookmarks");
        List<String> all = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        String[][] common = {{"根目录", "/"}, {"内部存储", storageRoot()}, {"下载", storageRoot()+"/Download"},
            {"相机照片", storageRoot()+"/DCIM"}, {"图片", storageRoot()+"/Pictures"},
            {"文档", storageRoot()+"/Documents"}};
        for (String[] c : common) { all.add(c[1]); labels.add(c[0] + "\n" + c[1]); }
        for (String path : starred) if (!all.contains(path)) {
            all.add(path);
            labels.add(new File(path).getName() + "\n" + path);
        }
        dlg().setTitle("收藏夹（打开到当前栏）")
            .setItems(labels.toArray(new String[0]), (d, w) -> {
                File f = new File(all.get(w));
                if (f.isDirectory()) navigate(ap(), f);
                else if (f.exists()) locateInPane(ap(), f);
                else toast("这个收藏已经不存在了");
            })
            .setNeutralButton("收藏当前目录", (d, w) -> { addBookmark(ap().dir.getAbsolutePath()); toast("已加入收藏夹"); })
            .setPositiveButton("管理收藏", (d, w) -> {
                if (starred.isEmpty()) { toast("还没有星标收藏，长按文件或目录可加入"); return; }
                dlg().setTitle("点一项移除收藏")
                    .setItems(starred.toArray(new String[0]), (d2, w2) -> {
                        starred.remove(w2); putListPref("bookmarks", starred); toast("已移除");
                    }).setNegativeButton("关闭", null).show();
            })
            .setNegativeButton("关闭", null).show();
    }
    void showRecent() {
        List<String> list = getListPref("recent");
        if (list.isEmpty()) { toast("还没有最近足迹记录"); return; }
        String[] labels = list.toArray(new String[0]);
        dlg().setTitle("最近足迹（打开到当前栏）")
            .setItems(labels, (d, w) -> navigate(ap(), new File(labels[w])))
            .setNegativeButton("关闭", null).show();
    }
    void showRatio() {
        String[] items = {"50 / 50（平均分）","40 / 60（左窄右宽）","60 / 40（左宽右窄）","35 / 65","65 / 35"};
        float[] vals = {0.5f, 0.4f, 0.6f, 0.35f, 0.65f};
        dlg().setTitle("左右栏比例（也可以拖中间分隔条）")
            .setItems(items, (d, w) -> { splitRatio = vals[w]; applySplit(); savePrefs(); updateStatus(); })
            .show();
    }
    // ---------- v2 侧边栏工具 ----------
    void showTrash() {
        File td = trashDir();
        File[] arr = td.listFiles();
        List<File> items = new ArrayList<>();
        if (arr != null) for (File f : arr) if (!f.getName().endsWith(".meta")) items.add(f);
        Collections.sort(items, (a,b) -> Long.compare(b.lastModified(), a.lastModified()));
        if (items.isEmpty()) { toast("暂存箱是空的"); logAct("打开暂存箱（空）"); return; }
        String[] labels = new String[items.size()];
        for (int i = 0; i < items.size(); i++) {
            File f = items.get(i);
            String orig = readMeta(f);
            labels[i] = f.getName() + "\n原位置：" + (orig.isEmpty() ? "未知" : orig);
        }
        dlg().setTitle("暂存箱（" + items.size() + " 项）点一项处理")
            .setItems(labels, (d, w) -> {
                File f = items.get(w);
                String[] ops = {"还原到原位置", "彻底删除", "取消"};
                dlg().setTitle(f.getName()).setItems(ops, (d2, w2) -> {
                    if (w2 == 0) {
                        String orig = readMeta(f);
                        if (orig.isEmpty()) { toast("没有原位置记录，无法还原"); return; }
                        runTask("正在还原…", () -> {
                            File dest = uniqueDest(new File(orig));
                            File parent = dest.getParentFile();
                            if (parent != null && !parent.exists()) parent.mkdirs();
                            boolean ok = f.renameTo(dest);
                            if (!ok) { copyRecursive(f, dest); ok = deleteRecursive(f); }
                            new File(trashDir(), f.getName() + ".meta").delete();
                            return ok ? "已还原到 " + dest.getAbsolutePath() : "还原失败";
                        });
                    } else if (w2 == 1) {
                        dlg().setTitle("彻底删除").setMessage("彻底删除「" + f.getName() + "」？删了找不回来。")
                            .setPositiveButton("彻底删除", (d3, w3) -> runTask("正在彻底删除…", () -> {
                                boolean ok = deleteRecursive(f);
                                new File(trashDir(), f.getName() + ".meta").delete();
                                return ok ? "已彻底删除" : "删除失败";
                            })).setNegativeButton("取消", null).show();
                    }
                }).show();
            })
            .setNeutralButton("清空暂存箱", (d, w) ->
                dlg().setTitle("清空暂存箱").setMessage("暂存箱里 " + items.size() + " 项全部彻底删除？")
                    .setPositiveButton("清空", (d2, w2) -> runTask("正在清空暂存箱…", () -> {
                        int ok = 0;
                        File[] all = trashDir().listFiles();
                        if (all != null) for (File f : all) if (deleteRecursive(f)) ok++;
                        return "暂存箱已清空";
                    })).setNegativeButton("取消", null).show())
            .setNegativeButton("关闭", null).show();
        logAct("打开暂存箱 " + items.size() + " 项");
    }
    String readMeta(File trashFile) {
        try {
            File meta = new File(trashDir(), trashFile.getName() + ".meta");
            if (!meta.exists()) return "";
            byte[] data = new byte[(int) Math.min(meta.length(), 4096)];
            try (InputStream in = new FileInputStream(meta)) {
                int n = in.read(data);
                return n > 0 ? new String(data, 0, n, "UTF-8").trim() : "";
            }
        } catch (Exception e) { return ""; }
    }



    String localIp() {
        try {
            Enumeration<NetworkInterface> en = NetworkInterface.getNetworkInterfaces();
            while (en.hasMoreElements()) {
                NetworkInterface ni = en.nextElement();
                if (!ni.isUp() || ni.isLoopback()) continue;
                Enumeration<InetAddress> addrs = ni.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    InetAddress a = addrs.nextElement();
                    if (a instanceof Inet4Address && !a.isLoopbackAddress()) return a.getHostAddress();
                }
            }
        } catch (Exception ignored) {}
        return "127.0.0.1";
    }
    String htmlEsc(String s) {
        return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;");
    }
    void showRemote() {
        int port = prefs.getInt("remotePort", 8899);
        String code = prefs.getString("remoteCode", "");
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(8), dp(16), dp(8));
        TextView info = tv(remoteRunning
            ? "运行中：在同一 WiFi 的电脑/手机浏览器打开\nhttp://" + localIp() + ":" + port + "/" + (code.isEmpty() ? "" : "  访问码：" + code)
            : "未启动。启动后，同一 WiFi 下的设备可用浏览器浏览和下载内部存储文件。\n注意：只在自己家里局域网用，不要在公共 WiFi 开；用完记得停止。", 13, false, textColor());
        box.addView(info);
        EditText portEt = roundedEdit(); portEt.setText(String.valueOf(port));
        portEt.setHint(tr("端口，如 8899")); portEt.setInputType(InputType.TYPE_CLASS_NUMBER);
        box.addView(portEt);
        EditText codeEt = roundedEdit(); codeEt.setText(code);
        codeEt.setHint(tr("访问码（可空，填了更安全）"));
        box.addView(codeEt);
        dlg().setTitle("局域网共享（局域网 HTTP）").setView(box)
            .setPositiveButton(remoteRunning ? "停止服务" : "启动服务", (d, w) -> {
                if (remoteRunning) stopRemote();
                else {
                    int p2; try { p2 = Integer.parseInt(portEt.getText().toString().trim()); } catch (Exception e) { p2 = 8899; }
                    if (p2 < 1024 || p2 > 65535) { toast("端口要 1024-65535"); return; }
                    prefs.edit().putInt("remotePort", p2).putString("remoteCode", codeEt.getText().toString().trim()).apply();
                    startRemote(p2, codeEt.getText().toString().trim());
                }
            })
            .setNegativeButton("关闭", null).show();
    }
    void startRemote(int port, String code) {
        runTaskSilent(() -> {
            try {
                remoteServer = new ServerSocket(port);
                remoteRunning = true;
                logAct("局域网共享启动 http://" + localIp() + ":" + port);
                ui.post(() -> toast("局域网共享已启动：http://" + localIp() + ":" + port));
                while (remoteRunning) {
                    Socket sock = remoteServer.accept();
                    new Thread(() -> handleRemote(sock, code)).start();
                }
            } catch (Exception e) {
                remoteRunning = false;
                ui.post(() -> toast("局域网共享启动失败：" + e.getMessage()));
            }
        });
    }
    void stopRemote() {
        remoteRunning = false;
        try { if (remoteServer != null) remoteServer.close(); } catch (Exception ignored) {}
        logAct("局域网共享停止");
        toast("局域网共享已停止");
    }
    void handleRemote(Socket sock, String code) {
        try {
            BufferedReader br = new BufferedReader(new InputStreamReader(sock.getInputStream(), "UTF-8"));
            String line = br.readLine();
            if (line == null) { sock.close(); return; }
            String[] parts = line.split(" ");
            String target = parts.length > 1 ? parts[1] : "/";
            Map<String,String> q = new HashMap<>();
            String pathPart = target;
            int qi = target.indexOf('?');
            if (qi >= 0) {
                pathPart = target.substring(0, qi);
                for (String kv : target.substring(qi + 1).split("&")) {
                    String[] a = kv.split("=", 2);
                    if (a.length == 2) q.put(URLDecoder.decode(a[0], "UTF-8"), URLDecoder.decode(a[1], "UTF-8"));
                }
            }
            OutputStream out = sock.getOutputStream();
            if (!code.isEmpty() && !code.equals(q.get("code"))) {
                String html = "<html><head><meta charset=utf-8></head><body><h3>需要访问码</h3>"
                    + "<form><input name=code placeholder=访问码><button>进入</button></form></body></html>";
                writeHttp(out, "text/html; charset=utf-8", html.getBytes("UTF-8"), null);
                sock.close(); return;
            }
            String rel = q.containsKey("path") ? q.get("path") : URLDecoder.decode(pathPart, "UTF-8");
            if (rel == null || rel.equals("/")) rel = "";
            File rootDir = new File(storageRoot());
            if (rel.startsWith(rootDir.getAbsolutePath())) rel = rel.substring(rootDir.getAbsolutePath().length());
            while (rel.startsWith("/")) rel = rel.substring(1);
            File f = rel.isEmpty() ? rootDir : new File(rootDir, rel);
            if (!f.getCanonicalPath().startsWith(rootDir.getCanonicalPath())) {
                writeHttp(out, "text/plain; charset=utf-8", "不允许访问此路径".getBytes("UTF-8"), null);
                sock.close(); return;
            }
            if (f.isDirectory()) {
                StringBuilder html = new StringBuilder("<html><head><meta charset=utf-8><meta name=viewport content='width=device-width,initial-scale=1'>");
                html.append("<title>Setter管理器共享</title></head><body style='font-family:sans-serif'>");
                html.append("<h3>").append(htmlEsc(f.getAbsolutePath())).append("</h3>");
                String codeQ = code.isEmpty() ? "" : "&code=" + URLEncoder.encode(code, "UTF-8");
                File parent = f.getParentFile();
                if (parent != null && parent.getCanonicalPath().startsWith(rootDir.getCanonicalPath())) {
                    String prel = parent.getCanonicalPath().substring(rootDir.getCanonicalPath().length());
                    html.append("<p><a href='/?path=").append(URLEncoder.encode(prel, "UTF-8")).append(codeQ).append("'>上级目录</a></p>");
                }
                File[] kids = f.listFiles();
                if (kids != null) {
                    Arrays.sort(kids, (a,b) -> a.isDirectory() != b.isDirectory() ? (a.isDirectory() ? -1 : 1)
                        : a.getName().compareToIgnoreCase(b.getName()));
                    for (File k : kids) {
                        String krel = k.getCanonicalPath().substring(rootDir.getCanonicalPath().length());
                        html.append("<p>").append(k.isDirectory() ? "[文件夹] " : "[文件] ")
                            .append(" <a href='/?path=").append(URLEncoder.encode(krel, "UTF-8")).append(codeQ).append("'>")
                            .append(htmlEsc(k.getName())).append("</a>");
                        if (!k.isDirectory()) html.append(" ").append(fmtSize(k.length()));
                        html.append("</p>");
                    }
                }
                html.append("</body></html>");
                writeHttp(out, "text/html; charset=utf-8", html.toString().getBytes("UTF-8"), null);
            } else if (f.isFile()) {
                String mime = "application/octet-stream";
                int dot = f.getName().lastIndexOf('.');
                if (dot >= 0) {
                    String m = MimeTypeMap.getSingleton().getMimeTypeFromExtension(f.getName().substring(dot + 1).toLowerCase(Locale.US));
                    if (m != null) mime = m;
                }
                String head = "HTTP/1.1 200 OK\r\nContent-Type: " + mime + "\r\nContent-Length: " + f.length()
                    + "\r\nContent-Disposition: attachment; filename*=UTF-8''" + URLEncoder.encode(f.getName(), "UTF-8").replace("+", "%20")
                    + "\r\nConnection: close\r\n\r\n";
                out.write(head.getBytes("UTF-8"));
                try (InputStream in = new FileInputStream(f)) {
                    byte[] buf = new byte[65536]; int n;
                    while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                }
                out.flush();
                logAct("远程下载 " + f.getAbsolutePath());
            } else {
                writeHttp(out, "text/plain; charset=utf-8", "文件不存在".getBytes("UTF-8"), null);
            }
            sock.close();
        } catch (Exception ignored) { try { sock.close(); } catch (Exception e2) {} }
    }
    void writeHttp(OutputStream out, String type, byte[] body, String extra) throws IOException {
        String head = "HTTP/1.1 200 OK\r\nContent-Type: " + type + "\r\nContent-Length: " + body.length
            + "\r\nConnection: close\r\n\r\n";
        out.write(head.getBytes("UTF-8")); out.write(body); out.flush();
    }

    static class AppInfo {
        String label, pkg, version; long size; Drawable icon; String sourceDir; boolean system;
    }
    void showInstalledApps() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(10), dp(6), dp(10), dp(6));
        // 顶部一行：搜索框 + 右上角三个点菜单（显示系统应用/排序都在里面）
        LinearLayout headRow = new LinearLayout(this);
        headRow.setOrientation(LinearLayout.HORIZONTAL);
        headRow.setGravity(Gravity.CENTER_VERTICAL);
        EditText search = roundedEdit();
        search.setHint(tr("搜索应用名或包名"));
        headRow.addView(search, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Button moreBtn = iconBtn("more", null);
        headRow.addView(moreBtn);
        box.addView(headRow);
        Button sortBtn = btn("排序：按名称（点我切换按大小）", null);
        box.addView(sortBtn);
        TextView info = tv("正在加载应用速览…", 12, false, subColor());
        box.addView(info);
        ListView lv = themedList();
        box.addView(lv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(420)));
        List<AppInfo> all = new ArrayList<>();
        List<AppInfo> shown = new ArrayList<>();
        boolean[] sortBySize = {false};
        boolean[] showSystem = {prefs.getBoolean("showSystemApps", false)}; // 默认不显示系统应用，难找
        BaseAdapter adapter = new BaseAdapter() {
            public int getCount() { return shown.size(); }
            public Object getItem(int i) { return shown.get(i); }
            public long getItemId(int i) { return i; }
            public View getView(int pos, View convert, ViewGroup parent) {
                AppInfo a = shown.get(pos);
                LinearLayout row = new LinearLayout(MainActivity.this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(6), dp(6), dp(6), dp(6));
                ImageView iv = new ImageView(MainActivity.this);
                if (a.icon != null) iv.setImageDrawable(a.icon);
                row.addView(iv, new LinearLayout.LayoutParams(dp(44), dp(44)));
                LinearLayout texts = new LinearLayout(MainActivity.this);
                texts.setOrientation(LinearLayout.VERTICAL);
                texts.setPadding(dp(10), 0, 0, 0);
                texts.addView(tv(a.label + (a.system ? "（系统）" : ""), 15, true, textColor()));
                texts.addView(tv(a.pkg + " · v" + a.version + " · " + fmtSize(a.size), 11, false, subColor()));
                row.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                return row;
            }
        };
        lv.setAdapter(adapter);
        Runnable refilter = () -> {
            String kw = search.getText().toString().trim().toLowerCase(Locale.US);
            shown.clear();
            for (AppInfo a : all)
                if ((showSystem[0] || !a.system)
                    && (kw.isEmpty() || a.label.toLowerCase(Locale.US).contains(kw) || a.pkg.toLowerCase(Locale.US).contains(kw)))
                    shown.add(a);
            Collections.sort(shown, (a,b) -> sortBySize[0] ? Long.compare(b.size, a.size)
                : a.label.compareToIgnoreCase(b.label));
            info.setText(tr("显示 " + shown.size() + " 个应用" + (showSystem[0] ? "（含系统应用）" : "（不含系统应用，右上角菜单可打开）")));
            adapter.notifyDataSetChanged();
        };
        search.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s,int a,int b,int c){}
            public void onTextChanged(CharSequence s,int a,int b,int c){ refilter.run(); }
            public void afterTextChanged(android.text.Editable s){}
        });
        lv.setOnItemClickListener((parent, view, pos, id) -> {
            if (pos < shown.size()) showAppOps(shown.get(pos));
        });
        moreBtn.setOnClickListener(v -> {
            List<MenuItem> items = new ArrayList<>();
            items.add(new MenuItem("app", showSystem[0] ? "隐藏系统应用" : "显示系统应用", () -> {
                showSystem[0] = !showSystem[0];
                prefs.edit().putBoolean("showSystemApps", showSystem[0]).apply();
                refilter.run();
            }));
            items.add(new MenuItem("ratio", sortBySize[0] ? "按名称排序" : "按大小排序", () -> {
                sortBySize[0] = !sortBySize[0]; refilter.run();
            }));
            showGlassMenu("应用速览", null, items);
        });
        sortBtn.setOnClickListener(v -> {
            sortBySize[0] = !sortBySize[0];
            sortBtn.setText(tr(sortBySize[0] ? "排序：按大小（点我切换按名称）" : "排序：按名称（点我切换按大小）"));
            refilter.run();
        });
        dlg().setTitle("应用速览").setView(box)
            .setPositiveButton("关闭", null).show();
        runTaskSilent(() -> {
            try {
                PackageManager pm = getPackageManager();
                List<ApplicationInfo> apps = pm.getInstalledApplications(0);
                for (ApplicationInfo ai : apps) {
                    AppInfo a = new AppInfo();
                    a.label = String.valueOf(ai.loadLabel(pm));
                    a.pkg = ai.packageName;
                    a.sourceDir = ai.sourceDir;
                    a.system = (ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
                    a.size = ai.sourceDir != null ? new File(ai.sourceDir).length() : 0;
                    try { a.icon = ai.loadIcon(pm); } catch (Exception ignored) {}
                    try {
                        PackageInfo pi = pm.getPackageInfo(ai.packageName, 0);
                        a.version = pi.versionName == null ? "?" : pi.versionName;
                    } catch (Exception e) { a.version = "?"; }
                    all.add(a);
                }
            } catch (Exception ignored) {}
            ui.post(refilter);
            logAct("查看应用速览 " + all.size() + " 个");
        });
    }
    void showAppOps(AppInfo a) {
        String[] ops = {"打开应用", "提取 APK 到当前栏目录", "提取 APK 到 Download",
            "系统应用设置", "复制包名", "详情"};
        dlg().setTitle(a.label).setItems(ops, (d, w) -> {
            switch (w) {
                case 0: {
                    Intent i = getPackageManager().getLaunchIntentForPackage(a.pkg);
                    if (i != null) startActivity(i); else toast("这个应用没有可打开的界面");
                    break;
                }
                case 1: case 2: {
                    File destDir = w == 1 ? ap().dir : new File(storageRoot(), "Download");
                    runTask("正在提取 APK…", () -> {
                        if (!destDir.exists()) destDir.mkdirs();
                        File dest = uniqueDest(new File(destDir, a.label.replaceAll("[/\\\\:*?\"<>|]", "_") + "_" + a.version + ".apk"));
                        copyRecursive(new File(a.sourceDir), dest);
                        return "已提取到 " + dest.getAbsolutePath();
                    });
                    break;
                }
                case 3:
                    try {
                        startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse("package:" + a.pkg)));
                    } catch (Exception e) { toast("打开设置失败"); }
                    break;
                case 4: copyText(a.pkg); toast("包名已复制：" + a.pkg); break;
                case 5:
                    dlg().setTitle(a.label).setMessage("包名：" + a.pkg + "\n版本：" + a.version
                        + "\nAPK 大小：" + fmtSize(a.size) + "\nAPK 路径：" + a.sourceDir
                        + "\n类型：" + (a.system ? "系统应用" : "用户应用"))
                        .setPositiveButton("关闭", null).show();
                    break;
            }
        }).show();
    }

    void showStandaloneEditor(File open) {
        if (open != null) editorFile = open;
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(10), dp(6), dp(10), dp(6));
        TextView info = tv(editorFile == null ? "新文件（未保存）" : editorFile.getAbsolutePath(), 12, false, subColor());
        box.addView(info);
        EditText et = roundedEdit();
        et.setGravity(Gravity.TOP);
        et.setTextSize(14 * fontScale);
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        ScrollView sv = new ScrollView(this);
        sv.addView(et);
        box.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(380)));
        LinearLayout row1 = new LinearLayout(this); row1.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout row2 = new LinearLayout(this); row2.setOrientation(LinearLayout.HORIZONTAL);
        box.addView(row1); box.addView(row2);
        AlertDialog dlgRef = dlg().setTitle("随手记").setView(box)
            .setNegativeButton("关闭", null).create();
        Button[] bs = {
            btn("新建", v -> { editorFile = null; et.setText(""); info.setText(tr("新文件（未保存）")); }),
            btn("打开", v -> {
                EditText pathEt = roundedEdit();
                List<File> sel = selectedFiles(ap());
                pathEt.setText(sel.size() == 1 ? sel.get(0).getAbsolutePath() : ap().dir.getAbsolutePath() + "/");
                dlg().setTitle("输入要打开的文件路径").setView(pathEt)
                    .setPositiveButton("打开", (d, w) -> {
                        File f = new File(pathEt.getText().toString().trim());
                        loadIntoEditor(f, et, info);
                    }).setNegativeButton("取消", null).show();
            }),
            btn("保存", v -> {
                if (editorFile == null) { toast("先点另存为选保存位置"); return; }
                saveEditor(editorFile, et);
            }),
            btn("另存为", v -> {
                EditText pathEt = roundedEdit();
                pathEt.setText(ap().dir.getAbsolutePath() + "/新文件.txt");
                dlg().setTitle("另存为路径").setView(pathEt)
                    .setPositiveButton("保存", (d, w) -> {
                        File f = new File(pathEt.getText().toString().trim());
                        if (saveEditor(f, et)) { editorFile = f; info.setText(f.getAbsolutePath()); }
                    }).setNegativeButton("取消", null).show();
            }),
            btn("查找替换", v -> showFindReplace(et)),
            btn("行数统计", v -> {
                String t = et.getText().toString();
                int lines = t.isEmpty() ? 0 : t.split("\n", -1).length;
                toast("共 " + lines + " 行，" + t.length() + " 个字符");
            })};
        for (int i = 0; i < 4; i++) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(50), 1f);
            lp.setMargins(dp(3), dp(3), dp(3), dp(3));
            row1.addView(bs[i], lp);
        }
        for (int i = 4; i < 6; i++) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(50), 1f);
            lp.setMargins(dp(3), dp(3), dp(3), dp(3));
            row2.addView(bs[i], lp);
        }
        if (editorFile != null) loadIntoEditor(editorFile, et, info);
        dlgRef.show();
        logAct("打开随手记");
    }
    void loadIntoEditor(File f, EditText et, TextView info) {
        if (!f.isFile()) { toast("文件不存在：" + f.getAbsolutePath()); return; }
        if (f.length() > 2 * 1024 * 1024) { toast("文件超过 2MB，编辑器打不开，防止卡死"); return; }
        runTaskSilent(() -> {
            try {
                byte[] data = new byte[(int) f.length()];
                try (InputStream in = new FileInputStream(f)) {
                    int off = 0, n;
                    while (off < data.length && (n = in.read(data, off, data.length - off)) > 0) off += n;
                }
                XmlText.Decoded dec = XmlText.decode(data);
                ui.post(() -> {
                    if (dec.binaryXml) {
                        // 二进制 XML 还原显示但禁止覆盖原文件
                        editorFile = null; editorCharset = "UTF-8";
                        et.setText(dec.text);
                        info.setText(tr("二进制 XML（已还原，只读，另存为可保存文本）"));
                        toast("二进制 XML 已还原显示，只读");
                    } else {
                        editorFile = f; editorCharset = dec.charset;
                        et.setText(dec.text);
                        info.setText(f.getAbsolutePath() + " · " + dec.charset);
                    }
                });
            } catch (Exception e) { ui.post(() -> toast("读取失败：" + e.getMessage())); }
        });
    }
    boolean saveEditor(File f, EditText et) {
        try {
            File parent = f.getParentFile();
            if (parent != null && !parent.exists()) parent.mkdirs();
            try (OutputStream os = new FileOutputStream(f)) {
                os.write(et.getText().toString().getBytes(editorCharset));
            }
            toast("保存成功：" + f.getName());
            logAct("保存文本 " + f.getAbsolutePath());
            refreshBoth();
            return true;
        } catch (Exception e) { toast("保存失败：" + e.getMessage()); return false; }
    }
    void showFindReplace(EditText et) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(8), dp(16), dp(8));
        EditText find = roundedEdit(); find.setHint(tr("查找内容"));
        EditText repl = roundedEdit(); repl.setHint(tr("替换为"));
        box.addView(find); box.addView(repl);
        dlg().setTitle("查找替换（全部）").setView(box)
            .setPositiveButton("全部替换", (d, w) -> {
                String f = find.getText().toString();
                if (f.isEmpty()) { toast("先输入查找内容"); return; }
                String t = et.getText().toString();
                int count = t.split(Pattern.quote(f), -1).length - 1;
                et.setText(t.replace(f, repl.getText().toString()));
                toast("替换了 " + count + " 处");
            }).setNegativeButton("取消", null).show();
    }

    void showTerminal() {
        if (termCwd == null || !termCwd.isDirectory()) termCwd = new File(storageRoot());
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(10), dp(6), dp(10), dp(6));
        TextView cwdView = tv("当前目录：" + termCwd.getAbsolutePath() + "（无 root，只能操作有权限的文件）", 12, false, subColor());
        box.addView(cwdView);
        TextView out = tv("命令台，输入命令点运行。试试：ls、pwd、df -h、cd Download、clear\n", 13, false, textColor());
        out.setTypeface(Typeface.MONOSPACE);
        ScrollView sv = new ScrollView(this);
        sv.addView(out);
        box.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(340)));
        LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL);
        EditText input = roundedEdit();
        input.setHint(tr("输入命令"));
        input.setSingleLine(true);
        row.addView(input, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        box.addView(row);
        final int[] histIdx = {termHistory.size()};
        Runnable run = () -> {
            String cmd = input.getText().toString().trim();
            if (cmd.isEmpty()) return;
            input.setText("");
            termHistory.add(cmd); histIdx[0] = termHistory.size();
            out.append("\n$ " + cmd + "\n");
            logAct("命令台命令 " + cmd);
            if (cmd.equals("clear")) { out.setText(""); return; }
            if (cmd.equals("history")) {
                for (int i = 0; i < termHistory.size(); i++) out.append((i + 1) + "  " + termHistory.get(i) + "\n");
                sv.post(() -> sv.fullScroll(View.FOCUS_DOWN)); return;
            }
            if (cmd.equals("cd") || cmd.startsWith("cd ")) {
                String target = cmd.length() > 3 ? cmd.substring(3).trim() : storageRoot();
                File nf = target.startsWith("/") ? new File(target) : new File(termCwd, target);
                try { nf = nf.getCanonicalFile(); } catch (Exception ignored) {}
                if (nf.isDirectory()) { termCwd = nf; cwdView.setText(tr("当前目录：") + termCwd.getAbsolutePath()); }
                else out.append("目录不存在：" + nf.getAbsolutePath() + "\n");
                sv.post(() -> sv.fullScroll(View.FOCUS_DOWN)); return;
            }
            runTaskSilent(() -> {
                StringBuilder sb = new StringBuilder();
                try {
                    ProcessBuilder pb = new ProcessBuilder("/system/bin/sh", "-c", cmd);
                    pb.directory(termCwd);
                    pb.redirectErrorStream(true);
                    pb.environment().put("HOME", storageRoot());
                    Process proc = pb.start();
                    BufferedReader br = new BufferedReader(new InputStreamReader(proc.getInputStream(), "UTF-8"));
                    String l; int lines = 0;
                    while ((l = br.readLine()) != null && lines < 500) { sb.append(l).append("\n"); lines++; }
                    proc.waitFor();
                    if (lines >= 500) sb.append("…输出太长，已截断\n");
                } catch (Exception e) { sb.append("执行失败：").append(e.getMessage()).append("\n"); }
                String result = sb.toString();
                ui.post(() -> { out.append(result); sv.post(() -> sv.fullScroll(View.FOCUS_DOWN)); });
            });
        };
        row.addView(btn("运行", v -> run.run()));
        row.addView(btnIcon("history", "历史", v -> {
            if (!termHistory.isEmpty() && histIdx[0] > 0) {
                histIdx[0]--; input.setText(termHistory.get(histIdx[0]));
                input.setSelection(input.getText().length());
            }
        }));
        row.addView(btn("清屏", v -> out.setText("")));
        input.setOnEditorActionListener((v, actionId, event) -> { run.run(); return true; });
        dlg().setTitle("命令台").setView(box).setNegativeButton("关闭", null).show();
    }







    void showActivityLog() {
        List<String> lines = readLog();
        if (lines.isEmpty()) { toast("还没有操作足迹"); return; }
        String[] labels = lines.toArray(new String[0]);
        dlg().setTitle("足迹本（最近 " + lines.size() + " 条）")
            .setItems(labels, null)
            .setNeutralButton("导出文本", (d, w) -> runTask("正在导出…", () -> {
                File dl = new File(storageRoot(), "Download"); if (!dl.exists()) dl.mkdirs();
                File out = uniqueDest(new File(dl, "Setter管理器-足迹本.txt"));
                List<String> asc = readLog(); Collections.reverse(asc);
                try (BufferedWriter bw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(out), "UTF-8"))) {
                    for (String l : asc) { bw.write(l); bw.newLine(); }
                }
                return "已导出到 " + out.getAbsolutePath();
            }))
            .setPositiveButton("清空", (d, w) ->
                dlg().setTitle("清空记录").setMessage("清空全部操作足迹？")
                    .setPositiveButton("清空", (d2, w2) -> {
                        new File(getFilesDir(), "activity.log").delete();
                        toast("记录已清空");
                    }).setNegativeButton("取消", null).show())
            .setNegativeButton("关闭", null).show();
    }

    void showToolbox() {
        Pane p = ap();
        List<MenuItem> items = new ArrayList<>();
        if (isFfmpegEdition()) {
            items.add(new MenuItem("convert", "音频格式转换（FFmpeg）", () -> showMediaConvert(p, false)));
            items.add(new MenuItem("convert", "视频转换 / 提取音频（FFmpeg）", () -> showMediaConvert(p, true)));
        }
        items.add(new MenuItem("health", "文件体检（当前栏）", () -> showHealthCheck()));
        items.add(new MenuItem("map", "空间地图", () -> showSpaceMap()));
        items.add(new MenuItem("clock", "时光机", () -> showTimeline()));
        items.add(new MenuItem("edit", "批量重命名选中项", () -> showBatchRename(p)));
        items.add(new MenuItem("image", "图片瘦身（选中图片缩放保存副本）", () -> shrinkImage(p)));
        items.add(new MenuItem("hash", "哈希 / 详情（选中项）", () -> showDetails(p)));
        items.add(new MenuItem("compress", "ZIP 压缩选中项", () -> zipSelected(p)));
        items.add(new MenuItem("extract", "解压选中压缩包", () -> unzipSelected(p)));
        items.add(new MenuItem("text", "随手记（文本编辑）", () -> showStandaloneEditor(null)));
        items.add(new MenuItem("terminal", "命令台", () -> showTerminal()));
        items.add(new MenuItem("globe", "局域网共享", () -> showRemote()));
        items.add(new MenuItem("inbox", "剪贴板收件箱", () -> showClipboardInbox()));
        items.add(new MenuItem("history", "足迹本", () -> showActivityLog()));
        items.add(new MenuItem("key", "授权全部文件访问", () -> checkPermission(true)));
        showGlassMenu("工具箱", p.dir.getAbsolutePath(), items);
    }
    // FFmpeg 版（包名 com.settermanager.poli_ffmpeg，可与普通版双装）：
    // ffmpeg 可执行文件以 lib/arm64-v8a/libffmpeg.so 打包，安装后位于
    // nativeLibraryDir（可执行目录），直接 exec，符合 Android 10+ W^X 限制。
    boolean isFfmpegEdition() { return getPackageName().endsWith("_ffmpeg"); }
    File ffmpegBin() {
        return new File(getApplicationInfo().nativeLibraryDir, "libffmpeg.so");
    }
    void showMediaConvert(Pane p, boolean videoMode) {
        List<File> sel = selectedFiles(p);
        File src = null;
        for (File f : sel) if (f.isFile() && (videoMode ? isVideoFile(f) : isAudioFile(f))) { src = f; break; }
        if (src == null) {
            // 没选中时给清楚指引，不再让人找不到入口
            dlg().setTitle(videoMode ? "视频转换 / 提取音频" : "音频格式转换")
                .setMessage(videoMode
                    ? "先点开一个视频文件，播放页里就有「转换 / 提取音频」按钮；也可以长按视频文件，在菜单里点「转换 / 提取音频」。"
                    : "先点开一个音频文件（mp3 / flac / wav 等），播放页里就有「转换格式」按钮；也可以长按音频文件，在菜单里点「转换格式」。ncm 是加密格式，不能直接转换。")
                .setPositiveButton("知道了", null).show();
            return;
        }
        showMediaConvertFile(p, src, videoMode);
    }
    void showMediaConvertFile(Pane p, File src, boolean videoMode) {
        if (src == null || !src.isFile()) { toast("文件不存在"); return; }
        if (isNcmFile(src)) { showNcmNotice(p, src); return; }
        final File input = src;
        String[] formats = videoMode
            ? new String[]{"提取音频 MP3", "提取音频 M4A", "视频转 MP4"}
            : new String[]{"MP3", "AAC", "M4A", "WAV", "FLAC", "OGG"};
        String[] exts = videoMode
            ? new String[]{"mp3", "m4a", "mp4"}
            : new String[]{"mp3", "aac", "m4a", "wav", "flac", "ogg"};
        String[] codecs = videoMode
            ? new String[]{"libmp3lame", "aac", "aac"}
            : new String[]{"libmp3lame", "aac", "aac", "pcm_s16le", "flac", "libvorbis"};
        int[] bitrates = {128, 192, 256, 320};
        int[] fmtSel = {0};
        int[] brSel = {1};
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(8), dp(16), dp(8));
        box.addView(tv("源文件：" + input.getName() + "（" + fmtSize(input.length()) + "）", 14, true, textColor()));
        box.addView(tv("1. 选要转换成的格式", 13, true, accentText()));
        LinearLayout fmtRow = new LinearLayout(this);
        fmtRow.setOrientation(LinearLayout.VERTICAL);
        List<Button> fmtBtns = new ArrayList<>();
        for (int i = 0; i < formats.length; i += 3) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int j = i; j < Math.min(i + 3, formats.length); j++) {
                final int idx = j;
                Button b = btn(formats[j], v -> {
                    fmtSel[0] = idx;
                    for (int k = 0; k < fmtBtns.size(); k++)
                        fmtBtns.get(k).setTextColor(k == idx ? accentText() : textColor());
                });
                if (j == 0) b.setTextColor(accentText());
                fmtBtns.add(b);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(50), 1f);
                lp.setMargins(dp(3), dp(3), dp(3), dp(3));
                row.addView(b, lp);
            }
            fmtRow.addView(row);
        }
        box.addView(fmtRow);
        box.addView(tv("2. 选码率（越大音质越好、文件越大）", 13, true, accentText()));
        Button brBtn = btn("码率：" + bitrates[brSel[0]] + " kbps（点我切换）", null);
        brBtn.setOnClickListener(v -> {
            brSel[0] = (brSel[0] + 1) % bitrates.length;
            brBtn.setText(tr("码率：") + bitrates[brSel[0]] + " kbps" + tr("（点我切换）"));
        });
        box.addView(brBtn);
        box.addView(tv("3. 点下方「开始转换」，成品保存到 Download/Setter转换", 13, true, accentText()));
        ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        bar.setProgress(0);
        box.addView(bar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(14)));
        TextView status = tv("就绪", 12, false, subColor());
        box.addView(status);
        Process[] proc = {null};
        AlertDialog dlgRef = dlg().setTitle(videoMode ? "视频转换 / 提取音频" : "音频格式转换")
            .setView(box)
            .setPositiveButton("开始转换", null)
            .setNegativeButton("关闭", (d, w) -> { if (proc[0] != null) proc[0].destroy(); })
            .create();
        dlgRef.setOnShowListener(d -> {
            Button start = dlgRef.getButton(AlertDialog.BUTTON_POSITIVE);
            start.setOnClickListener(v -> {
                if (proc[0] != null) { proc[0].destroy(); proc[0] = null; start.setText(tr("开始转换")); return; }
                File bin = ffmpegBin();
                if (!bin.exists()) { status.setText(tr("FFmpeg 组件缺失（仅 FFmpeg 版内置）")); return; }
                File outDir = new File(storageRoot(), "Download/Setter转换");
                outDir.mkdirs();
                String base = input.getName().replaceFirst("\\.[^.]+$", "");
                File out = uniqueDest(new File(outDir, base + "." + exts[fmtSel[0]]));
                List<String> cmd = new ArrayList<>();
                cmd.add(bin.getAbsolutePath());
                cmd.add("-y"); cmd.add("-i"); cmd.add(input.getAbsolutePath());
                boolean toVideo = videoMode && fmtSel[0] == 2;
                if (toVideo) {
                    cmd.add("-c:v"); cmd.add("mpeg4");
                    cmd.add("-q:v"); cmd.add("3");
                    cmd.add("-c:a"); cmd.add("aac");
                    cmd.add("-b:a"); cmd.add(bitrates[brSel[0]] + "k");
                } else {
                    cmd.add("-vn");
                    cmd.add("-c:a"); cmd.add(codecs[fmtSel[0]]);
                    if (!exts[fmtSel[0]].matches("wav|flac")) {
                        cmd.add("-b:a"); cmd.add(bitrates[brSel[0]] + "k");
                    }
                }
                cmd.add(out.getAbsolutePath());
                start.setText(tr("取消转换"));
                status.setText(tr("转换中…"));
                bar.setProgress(0);
                runTaskSilent(() -> {
                    String result;
                    try {
                        ProcessBuilder pb = new ProcessBuilder(cmd);
                        pb.redirectErrorStream(true);
                        Process pr = pb.start();
                        proc[0] = pr;
                        double[] duration = {0};
                        StringBuilder tail = new StringBuilder();
                        try (BufferedReader br = new BufferedReader(
                                new InputStreamReader(pr.getInputStream(), "UTF-8"))) {
                            String line;
                            while ((line = br.readLine()) != null) {
                                tail.append(line).append('\n');
                                if (tail.length() > 4000) tail.delete(0, tail.length() - 4000);
                                double dur = parseFfmpegTime(line, "Duration:");
                                if (dur > 0) duration[0] = dur;
                                double t = parseFfmpegTime(line, "time=");
                                if (t >= 0 && duration[0] > 0) {
                                    int pct = (int) Math.min(100, t * 100 / duration[0]);
                                    ui.post(() -> {
                                        bar.setProgress(pct);
                                        status.setText(tr("转换中…") + " " + pct + "%");
                                    });
                                }
                            }
                        }
                        int code = pr.waitFor();
                        proc[0] = null;
                        result = code == 0 && out.exists()
                            ? "转换完成：" + out.getName() + "（" + fmtSize(out.length()) + "）"
                            : "转换失败（代码 " + code + "）";
                        if (code != 0) {
                            String t = tail.toString();
                            result += "\n" + t.substring(Math.max(0, t.length() - 600));
                        }
                    } catch (Exception e) {
                        proc[0] = null;
                        result = "转换失败：" + e.getMessage();
                    }
                    String r = result;
                    ui.post(() -> {
                        status.setText(tr(r));
                        bar.setProgress(r.startsWith("转换完成") ? 100 : 0);
                        start.setText(tr("开始转换"));
                        refreshBoth();
                        if (r.startsWith("转换完成")) {
                            File done = out;
                            dlg().setTitle("转换完成")
                                .setMessage(done.getName() + "（" + fmtSize(done.length()) + "）\n已保存到 Download/Setter转换")
                                .setPositiveButton("播放", (d2, w2) -> openFile(p, done))
                                .setNeutralButton("打开所在文件夹", (d2, w2) -> navigate(ap(), done.getParentFile()))
                                .setNegativeButton("关闭", null).show();
                        } else {
                            toast("转换失败，看状态说明");
                        }
                    });
                });
            });
        });
        dlgRef.show();
    }
    double parseFfmpegTime(String line, String key) {
        int i = line.indexOf(key);
        if (i < 0) return -1;
        String rest = line.substring(i + key.length()).trim();
        Matcher m = Pattern.compile("(\\d+):(\\d+):(\\d+(\\.\\d+)?)").matcher(rest);
        if (!m.find() || m.start() > 2) return -1;
        return Integer.parseInt(m.group(1)) * 3600 + Integer.parseInt(m.group(2)) * 60
            + Double.parseDouble(m.group(3));
    }
    void shrinkImage(Pane p) {
        List<File> sel = selectedFiles(p);
        File img = null;
        for (File f : sel) if (matchSearchType(f, 2)) { img = f; break; }
        if (img == null) { toast("先长按选中一张图片"); return; }
        final File src = img;
        runTask("正在生成缩小副本…", () -> {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(src.getAbsolutePath(), o);
            int max = 1600, sample = 1;
            while (Math.max(o.outWidth, o.outHeight) / (sample * 2) >= max) sample *= 2;
            BitmapFactory.Options o2 = new BitmapFactory.Options();
            o2.inSampleSize = sample;
            Bitmap bmp = BitmapFactory.decodeFile(src.getAbsolutePath(), o2);
            if (bmp == null) return "图片读取失败";
            float scale = Math.min(1f, (float) max / Math.max(bmp.getWidth(), bmp.getHeight()));
            Bitmap out = scale < 1f
                ? Bitmap.createScaledBitmap(bmp, Math.max(1,(int)(bmp.getWidth()*scale)),
                        Math.max(1,(int)(bmp.getHeight()*scale)), true) : bmp;
            String base = src.getName().replaceFirst("\\.[^.]+$", "");
            File dest = uniqueDest(new File(src.getParentFile(), base + "_小图.jpg"));
            try (OutputStream os = new FileOutputStream(dest)) {
                out.compress(Bitmap.CompressFormat.JPEG, 85, os);
            }
            return "已保存 " + dest.getName() + "（" + fmtSize(dest.length()) + "，原图 " + fmtSize(src.length()) + "）";
        });
    }
    long dirSize(File f, int depth) {
        if (depth > 10) return 0;
        if (!f.isDirectory()) return f.length();
        long sum = 0;
        File[] kids = null;
        try { kids = f.listFiles(); } catch (Exception ignored) {}
        if (kids != null) for (File k : kids) sum += dirSize(k, depth + 1);
        return sum;
    }
    void showStorageAnalysis(Pane p) {
        runTask("正在统计大小…（文件多时稍等）", () -> {
            List<File> kids = new ArrayList<>();
            File[] arr = p.dir.listFiles();
            if (arr != null) kids.addAll(Arrays.asList(arr));
            Map<File,Long> sizes = new HashMap<>();
            for (File k : kids) sizes.put(k, dirSize(k, 0));
            Collections.sort(kids, (a,b) -> Long.compare(sizes.get(b), sizes.get(a)));
            StringBuilder sb = new StringBuilder(p.dir.getAbsolutePath() + "\n\n");
            long total = 0;
            for (File k : kids) {
                total += sizes.get(k);
                sb.append(k.getName())
                  .append("  —  ").append(fmtSize(sizes.get(k))).append("\n");
            }
            sb.append("\n合计约 ").append(fmtSize(total));
            String msg = sb.toString();
            ui.post(() -> {
                TextView tv2 = tv(msg, 13, false, textColor());
                tv2.setPadding(dp(16), dp(8), dp(16), dp(8));
                ScrollView sv = new ScrollView(this); sv.addView(tv2);
                dlg().setTitle("存储分析").setView(sv).setPositiveButton("关闭", null).show();
            });
            return "统计完成";
        });
    }
    void showBatchRename(Pane p) {
        List<File> sel = selectedFiles(p);
        if (sel.isEmpty()) { toast("先长按选中要批量重命名的文件"); return; }
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(8), dp(16), dp(8));
        box.addView(tv("选中 " + sel.size() + " 项。填哪项用哪项：加前缀、加后缀（扩展名前）、查找替换。", 13, false, subColor()));
        EditText prefix = roundedEdit(); prefix.setHint(tr("加前缀，如 旅行_"));
        EditText suffix = roundedEdit(); suffix.setHint(tr("加后缀，如 _备份"));
        EditText find = roundedEdit(); find.setHint(tr("查找（文件名里）"));
        EditText repl = roundedEdit(); repl.setHint(tr("替换为"));
        box.addView(prefix); box.addView(suffix); box.addView(find); box.addView(repl);
        dlg().setTitle("批量重命名").setView(box)
            .setPositiveButton("开始重命名", (d, w) -> runTask("正在批量重命名…", () -> {
                int ok = 0, fail = 0;
                for (File f : sel) {
                    String name = f.getName();
                    if (!find.getText().toString().isEmpty())
                        name = name.replace(find.getText().toString(), repl.getText().toString());
                    int dot = name.lastIndexOf('.');
                    String base = (dot > 0 && !f.isDirectory()) ? name.substring(0, dot) : name;
                    String ext = (dot > 0 && !f.isDirectory()) ? name.substring(dot) : "";
                    String nn = prefix.getText().toString() + base + suffix.getText().toString() + ext;
                    if (nn.equals(f.getName())) continue;
                    File dest = new File(f.getParentFile(), nn);
                    if (!dest.exists() && f.renameTo(dest)) ok++; else fail++;
                }
                p.selected.clear(); p.multi = false;
                return "批量重命名完成：成功 " + ok + " 项" + (fail > 0 ? "，失败 " + fail + " 项（可能重名）" : "");
            })).setNegativeButton("取消", null).show();
    }


    // ---------- Setter 原创功能 ----------
    void collectFiles(File dir, List<File> files, List<File> emptyDirs, int depth, int[] count) {
        if (depth > 12 || count[0] > 30000) return;
        File[] kids = null;
        try { kids = dir.listFiles(); } catch (Exception ignored) {}
        if (kids == null) return;
        if (kids.length == 0 && depth > 0) emptyDirs.add(dir);
        for (File k : kids) {
            if (++count[0] > 30000) return;
            if (k.isDirectory()) {
                if (!k.getName().startsWith(".")) collectFiles(k, files, emptyDirs, depth + 1, count);
            } else files.add(k);
        }
    }
    String sampleHash(File f) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            try (InputStream in = new FileInputStream(f)) {
                byte[] buf = new byte[65536];
                int n = in.read(buf);
                if (n > 0) md.update(buf, 0, n);
            }
            StringBuilder sb = new StringBuilder();
            for (byte b : md.digest()) sb.append(String.format(Locale.US, "%02x", b));
            return sb.toString();
        } catch (Exception e) { return ""; }
    }
    void showHealthCheck() {
        File base = ap().dir;
        runTask("正在给文件做体检…", () -> {
            List<File> files = new ArrayList<>(), emptyDirs = new ArrayList<>();
            collectFiles(base, files, emptyDirs, 0, new int[]{0});
            long total = 0;
            Map<String,Long> catSize = new LinkedHashMap<>();
            Map<String,Integer> catCount = new LinkedHashMap<>();
            String[] catNames = {"图片","视频","音频","文档","压缩包","APK","其他"};
            for (String c : catNames) { catSize.put(c, 0L); catCount.put(c, 0); }
            Map<Long,List<File>> bySize = new HashMap<>();
            for (File f : files) {
                total += f.length();
                int t = matchSearchType(f,2) ? 0 : matchSearchType(f,3) ? 1 : matchSearchType(f,4) ? 2
                      : matchSearchType(f,5) ? 3 : matchSearchType(f,6) ? 4 : matchSearchType(f,7) ? 5 : 6;
                catSize.put(catNames[t], catSize.get(catNames[t]) + f.length());
                catCount.put(catNames[t], catCount.get(catNames[t]) + 1);
                if (f.length() > 0) {
                    List<File> g = bySize.get(f.length());
                    if (g == null) { g = new ArrayList<>(); bySize.put(f.length(), g); }
                    g.add(f);
                }
            }
            List<File> sorted = new ArrayList<>(files);
            Collections.sort(sorted, (a,b) -> Long.compare(b.length(), a.length()));
            int dupGroups = 0; long dupWaste = 0; int hashed = 0;
            for (Map.Entry<Long,List<File>> e : bySize.entrySet()) {
                if (e.getValue().size() < 2 || hashed > 300) continue;
                Map<String,Integer> hashes = new HashMap<>();
                for (File f : e.getValue()) {
                    if (++hashed > 300) break;
                    String h = sampleHash(f);
                    hashes.put(h, hashes.containsKey(h) ? hashes.get(h) + 1 : 1);
                }
                for (int c : hashes.values()) if (c > 1) { dupGroups++; dupWaste += e.getKey() * (c - 1); }
            }
            StringBuilder sb = new StringBuilder();
            sb.append("检查范围：").append(base.getAbsolutePath()).append("\n");
            sb.append("共 ").append(files.size()).append(" 个文件，合计 ").append(fmtSize(total)).append("\n\n");
            sb.append("各类文件占比\n");
            for (String c : catNames) if (catCount.get(c) > 0)
                sb.append("· ").append(c).append("：").append(catCount.get(c)).append(" 个，")
                  .append(fmtSize(catSize.get(c)))
                  .append(total > 0 ? "（" + (catSize.get(c) * 100 / total) + "%）" : "").append("\n");
            sb.append("\n最大的文件\n");
            for (int k = 0; k < Math.min(10, sorted.size()); k++)
                sb.append(k + 1).append(". ").append(sorted.get(k).getName())
                  .append(" — ").append(fmtSize(sorted.get(k).length())).append("\n");
            sb.append("\n体检建议\n");
            sb.append("· 空文件夹：").append(emptyDirs.size()).append(" 个")
              .append(emptyDirs.isEmpty() ? "\n" : "，可以清理\n");
            sb.append("· 疑似重复文件：").append(dupGroups).append(" 组，约可释放 ")
              .append(fmtSize(dupWaste)).append("（按大小和文件头抽样判断，删除前请确认）\n");
            if (!sorted.isEmpty() && sorted.get(0).length() > 500L * 1024 * 1024)
                sb.append("· 有超过 500 MB 的大文件，不用时可考虑备份后删除\n");
            sb.append("· 删除文件默认先进入暂存箱，可还原");
            String msg = sb.toString();
            List<File> empties = new ArrayList<>(emptyDirs);
            ui.post(() -> {
                TextView tv2 = tv(msg, 13, false, textColor());
                tv2.setPadding(dp(16), dp(8), dp(16), dp(8));
                ScrollView sv = new ScrollView(this); sv.addView(tv2);
                AlertDialog.Builder b = dlg().setTitle("文件体检").setView(sv)
                    .setPositiveButton("知道了", null);
                if (!empties.isEmpty())
                    b.setNeutralButton("清理空文件夹", (d, w) ->
                        dlg().setTitle("清理空文件夹")
                            .setMessage("删除 " + empties.size() + " 个空文件夹？只删空的，不删文件。")
                            .setPositiveButton("清理", (d2, w2) -> runTask("正在清理…", () -> {
                                int ok = 0;
                                for (File f : empties) {
                                    File[] kids = f.listFiles();
                                    if (kids != null && kids.length == 0 && f.delete()) ok++;
                                }
                                return "已清理 " + ok + " 个空文件夹";
                            })).setNegativeButton("取消", null).show());
                b.show();
            });
            return "体检完成";
        });
    }
    void showTimeline() {
        runTask("正在整理时光机…", () -> {
            List<File> files = new ArrayList<>(), empty = new ArrayList<>();
            String[] roots = {ap().dir.getAbsolutePath(), storageRoot()+"/Download",
                storageRoot()+"/DCIM", storageRoot()+"/Pictures", storageRoot()+"/Documents"};
            Set<String> seen = new HashSet<>();
            for (String r : roots) {
                File d = new File(r);
                if (d.isDirectory() && seen.add(d.getAbsolutePath()))
                    collectFiles(d, files, empty, 0, new int[]{0});
            }
            Collections.sort(files, (a,b) -> Long.compare(b.lastModified(), a.lastModified()));
            if (files.size() > 100) files = new ArrayList<>(files.subList(0, 100));
            Calendar cal = Calendar.getInstance();
            cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0);
            cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0);
            long today = cal.getTimeInMillis();
            long yesterday = today - 86400000L, week = today - 6 * 86400000L;
            List<File> shown = files;
            List<String> labels = new ArrayList<>();
            String lastGroup = "";
            for (File f : shown) {
                long t = f.lastModified();
                String g = t >= today ? "—— 今天 ——" : t >= yesterday ? "—— 昨天 ——"
                         : t >= week ? "—— 本周 ——" : "—— 更早 ——";
                if (!g.equals(lastGroup)) { labels.add(g); lastGroup = g; }
                labels.add(iconFor(f) + " " + f.getName() + "\n" + fmtTime(t) + " · "
                    + fmtSize(f.length()) + "\n" + f.getParent());
            }
            ui.post(() -> {
                if (shown.isEmpty()) { toast("还没有可显示的文件"); return; }
                ListView lv = themedList();
                lv.setAdapter(textAdapter(labels));
                AlertDialog dlgRef = dlg().setTitle("时光机（最近修改）").setView(lv)
                    .setNegativeButton("关闭", null).create();
                lv.setOnItemClickListener((parent, view, pos, id) -> {
                    String label = labels.get(pos);
                    if (label.startsWith("——")) return;
                    int idx = -1, seenLabels = -1;
                    for (int k = 0; k <= pos; k++) if (!labels.get(k).startsWith("——")) idx = ++seenLabels;
                    if (idx >= 0 && idx < shown.size()) { dlgRef.dismiss(); locateInPane(ap(), shown.get(idx)); }
                });
                dlgRef.show();
            });
            return "时光机整理完成";
        });
    }
    void showSpaceMap() {
        runTask("正在绘制空间地图…", () -> {
            File base = new File(storageRoot());
            File[] arr = base.listFiles();
            List<File> kids = new ArrayList<>();
            if (arr != null) for (File f : arr) if (!f.getName().startsWith(".")) kids.add(f);
            Map<File,Long> sizes = new HashMap<>();
            long total = 0, max = 1;
            for (File k : kids) {
                long sz = dirSize(k, 0);
                sizes.put(k, sz); total += sz; if (sz > max) max = sz;
            }
            Collections.sort(kids, (a,b) -> Long.compare(sizes.get(b), sizes.get(a)));
            List<File> shown = kids;
            long totalF = total, maxF = max;
            ui.post(() -> {
                if (shown.isEmpty()) { toast("没有可统计的目录"); return; }
                ListView lv = themedList();
                lv.setAdapter(new BaseAdapter() {
                    public int getCount() { return shown.size(); }
                    public Object getItem(int i) { return shown.get(i); }
                    public long getItemId(int i) { return i; }
                    public View getView(int pos, View convert, ViewGroup parent) {
                        File k = shown.get(pos);
                        LinearLayout row = new LinearLayout(MainActivity.this);
                        row.setOrientation(LinearLayout.VERTICAL);
                        row.setPadding(dp(14), dp(8), dp(14), dp(8));
                        LinearLayout top = new LinearLayout(MainActivity.this);
                        top.setOrientation(LinearLayout.HORIZONTAL);
                        top.setGravity(Gravity.CENTER_VERTICAL);
                        ImageView ic = new ImageView(MainActivity.this);
                        ic.setImageDrawable(Icons.file(iconFor(k), dp(28), dark));
                        top.addView(ic, new LinearLayout.LayoutParams(dp(34), dp(34)));
                        TextView nm = tv(k.getName(), 15, true, textColor());
                        nm.setSingleLine(true);
                        nm.setEllipsize(android.text.TextUtils.TruncateAt.END);
                        top.addView(nm, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        top.addView(tv(fmtSize(sizes.get(k))
                            + (totalF > 0 ? "  " + (sizes.get(k) * 100 / totalF) + "%" : ""),
                            12, false, subColor()));
                        row.addView(top);
                        ProgressBar bar = new ProgressBar(MainActivity.this, null,
                            android.R.attr.progressBarStyleHorizontal);
                        bar.setMax(1000);
                        bar.setProgress((int) Math.max(8, sizes.get(k) * 1000 / maxF));
                        bar.setProgressTintList(ColorStateList.valueOf(accentText()));
                        bar.setProgressBackgroundTintList(ColorStateList.valueOf(
                            dark ? Color.rgb(51,65,85) : Color.rgb(203,213,225)));
                        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, dp(8));
                        blp.setMargins(dp(38), dp(4), dp(2), dp(2));
                        row.addView(bar, blp);
                        return row;
                    }
                });
                AlertDialog dlgRef = dlg().setTitle("空间地图（点一项进入）").setView(lv)
                    .setNegativeButton("关闭", null).create();
                lv.setOnItemClickListener((parent, view, pos, id) -> {
                    dlgRef.dismiss();
                    File f = shown.get(pos);
                    if (f.isDirectory()) navigate(ap(), f); else locateInPane(ap(), f);
                });
                dlgRef.show();
            });
            return "空间地图绘制完成";
        });
    }
    void showClipboardInbox() {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        String text = "";
        try {
            if (cm != null && cm.hasPrimaryClip() && cm.getPrimaryClip().getItemCount() > 0) {
                CharSequence cs = cm.getPrimaryClip().getItemAt(0).coerceToText(this);
                if (cs != null) text = cs.toString();
            }
        } catch (Exception ignored) {}
        List<String> history = getListPref("clipHistory");
        StringBuilder sb = new StringBuilder();
        sb.append(text.isEmpty() ? "剪贴板现在是空的。\n复制一段文字或链接后，再来这里保存。"
                                 : "剪贴板内容：\n" + (text.length() > 800 ? text.substring(0, 800) + "…" : text));
        if (!history.isEmpty()) {
            sb.append("\n\n收件历史（最近 ").append(history.size()).append(" 条）");
            for (String h : history) sb.append("\n· ").append(h);
        }
        String clipText = text;
        AlertDialog.Builder b = dlg().setTitle("剪贴板收件箱").setMessage(sb.toString())
            .setNegativeButton("关闭", null);
        if (!clipText.isEmpty())
            b.setPositiveButton("保存为文本文件", (d, w) -> runTask("正在保存…", () -> {
                File dir = new File(storageRoot(), "Download/Setter收件箱");
                if (!dir.exists()) dir.mkdirs();
                String stamp = new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.CHINA).format(new Date());
                File out = uniqueDest(new File(dir, "收件-" + stamp + ".txt"));
                try (BufferedWriter bw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(out), "UTF-8"))) {
                    bw.write(clipText);
                }
                List<String> hist = getListPref("clipHistory");
                String first = clipText.split("\n")[0];
                if (first.length() > 60) first = first.substring(0, 60) + "…";
                hist.remove(first); hist.add(0, first);
                while (hist.size() > 20) hist.remove(hist.size() - 1);
                putListPref("clipHistory", hist);
                return "已保存到 " + out.getAbsolutePath();
            }));
        if (!history.isEmpty())
            b.setNeutralButton("清空历史", (d, w) -> { putListPref("clipHistory", new ArrayList<>()); toast("历史已清空"); });
        b.show();
    }

    View paletteRow(boolean light) {
        HorizontalScrollView hsv = new HorizontalScrollView(this);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        String[] names = light ? LIGHT_PALETTE_NAMES : DARK_PALETTE_NAMES;
        int[][] pals = light ? LIGHT_PALETTES : DARK_PALETTES;
        int current = light ? lightPalette : darkPalette;
        // 纯白 / 纯黑置于首位，醒目好找；其余保持原顺序
        int[] order = new int[names.length];
        order[0] = names.length - 1;
        for (int k = 1; k < names.length; k++) order[k] = k - 1;
        for (int oi = 0; oi < names.length; oi++) {
            final int i = order[oi];
            final int idx = i;
            Button chip = new Button(this);
            chip.setText(tr(names[i]));
            if (i == current) chip.setCompoundDrawablesWithIntrinsicBounds(
                Icons.make("check", Color.rgb(2,132,199), dp(16)), null, null, null);
            chip.setCompoundDrawablePadding(dp(6));
            chip.setTextSize(13 * fontScale);
            chip.setTextColor(light ? Color.rgb(40,48,64) : Color.WHITE);
            chip.setAllCaps(false);
            int[] q = pals[i];
            GradientDrawable g = new GradientDrawable();
            g.setCornerRadius(dp(18));
            boolean mono = i == names.length - 1; // 纯白 / 纯黑
            if (mono && light) {
                g.setColor(Color.WHITE);
                g.setStroke(dp(i == current ? 3 : 1), i == current ? Color.rgb(2,132,199) : Color.rgb(147,197,253));
            } else if (mono) {
                g.setColor(Color.BLACK);
                g.setStroke(dp(i == current ? 3 : 1), i == current ? Color.rgb(226,232,240) : Color.rgb(82,82,91));
            } else {
                // 渐变只到强调色的淡色版，保证色卡文字（浅色深字/深色白字）对比度足够
                int end = light ? blend(Color.rgb(q[3],q[4],q[5]), Color.rgb(q[0],q[1],q[2]), 0.38f)
                                : blend(Color.rgb(q[3],q[4],q[5]), Color.rgb(q[0],q[1],q[2]), 0.42f);
                g.setColors(new int[]{Color.rgb(q[3],q[4],q[5]), end});
                g.setOrientation(GradientDrawable.Orientation.TL_BR);
                g.setStroke(dp(i == current ? 3 : 1), Color.rgb(q[0],q[1],q[2]));
            }
            chip.setBackground(g); noShadow(chip);
            chip.setPadding(dp(14), dp(8), dp(14), dp(8));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(48));
            lp.setMargins(dp(4), dp(4), dp(4), dp(4));
            chip.setLayoutParams(lp);
            chip.setOnClickListener(v -> {
                if (light) { lightPalette = idx; themeMode = 1; dark = false; }
                else { darkPalette = idx; themeMode = 2; dark = true; }
                savePrefs(); rebuildUi(); reopenSettings();
                toast("配色：" + names[idx]);
            });
            row.addView(chip);
        }
        // 配色行末尾加渐变入口：浅色/深色配色里都能选渐变，颜色在下面背景颜色里挑
        Button gradChip = new Button(this);
        gradChip.setText(tr("渐变色"));
        gradChip.setTextSize(13 * fontScale); gradChip.setAllCaps(false);
        gradChip.setTextColor(Color.WHITE);
        GradientDrawable gg = new GradientDrawable();
        gg.setCornerRadius(dp(18)); gg.setColors(gradColors());
        gg.setOrientation(GradientDrawable.Orientation.TL_BR);
        if (bgMode == 1) gg.setStroke(dp(3), Color.rgb(2,132,199));
        gradChip.setBackground(gg); noShadow(gradChip);
        gradChip.setPadding(dp(14), dp(8), dp(14), dp(8));
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, dp(48));
        glp.setMargins(dp(4), dp(4), dp(4), dp(4));
        gradChip.setLayoutParams(glp);
        gradChip.setOnClickListener(v -> { bgMode = 1; savePrefs(); rebuildUi(); reopenSettings(); toast("已选渐变色，去设置背景颜色挑颜色"); });
        row.addView(gradChip);
        hsv.setHorizontalScrollBarEnabled(false);
        hsv.addView(row);
        return hsv;
    }
    // 设置里单选互斥：选了新的，旧的选中态必须立刻消失。
    // 主界面重建不会刷新已打开的设置弹窗，所以选择后重开设置并恢复滚动位置。
    void reopenSettings() {
        if (settingsSv != null) settingsScrollY = settingsSv.getScrollY();
        if (settingsDlg != null) { try { settingsDlg.dismiss(); } catch (Exception ignored) {} settingsDlg = null; }
        ui.post(() -> showSettings());
    }
    void showSettings() {
        ScrollView sv = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(10), dp(18), dp(10));
        box.addView(tv("语言 / Language", 16, true, textColor()));
        String[] langNames = {"简体中文", "English", "跟随系统"};
        int[] langVals = {1, 2, 0};
        RadioGroup lrg = new RadioGroup(this);
        for (int i = 0; i < 3; i++) {
            RadioButton rb = new RadioButton(this); rb.setId(View.generateViewId());
            rb.setText(langNames[i]);
            rb.setTextSize(14 * fontScale); rb.setTextColor(textColor());
            rb.setButtonTintList(ColorStateList.valueOf(accentText()));
            rb.setChecked(langMode == langVals[i]);
            final int lv = langVals[i];
            rb.setOnClickListener(v -> { langMode = lv; en = computeEnglish(); savePrefs(); rebuildUi(); reopenSettings(); });
            lrg.addView(rb);
        }
        box.addView(lrg);
        box.addView(tv("\n玻璃效果（切换立即生效）", 16, true, textColor()));
        String[] glassNames = {
            "无玻璃 — 纯色界面，性能优先，最流畅",
            "柔光 — 轻量半透明与柔和渐变，兼顾效果与流畅度",
            "液态玻璃 — 极光背景透出毛玻璃面板，穹顶高光与边缘折射（默认）"};
        RadioGroup rg = new RadioGroup(this);
        for (int i = 0; i < 3; i++) {
            RadioButton rb = new RadioButton(this); rb.setId(View.generateViewId());
            rb.setText(tr(glassNames[i]));
            rb.setTextSize(14 * fontScale); rb.setTextColor(textColor());
            rb.setButtonTintList(ColorStateList.valueOf(accentText()));
            rb.setChecked(glassMode == i);
            final int mode = i;
            rb.setOnClickListener(v -> { glassMode = mode; savePrefs(); rebuildUi(); reopenSettings(); toast("已切换：" + glassNames[mode].split(" —")[0]); });
            rg.addView(rb);
        }
        box.addView(rg);
        // 玻璃效果预览条：三档并排小样，点选档位后重建即刷新
        LinearLayout glassPreview = new LinearLayout(this);
        glassPreview.setOrientation(LinearLayout.HORIZONTAL);
        String[] gpNames = {"无玻璃", "柔光", "液态玻璃"};
        for (int i = 0; i < 3; i++) {
            TextView chip = tv(gpNames[i], 13, glassMode == i, textColor());
            chip.setGravity(Gravity.CENTER);
            int savedMode = glassMode; glassMode = i;
            chip.setBackground(glassBg(16, i == 2));
            glassMode = savedMode;
            chip.setPadding(dp(8), dp(14), dp(8), dp(14));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            clp.setMargins(dp(4), dp(6), dp(4), dp(2));
            glassPreview.addView(chip, clp);
        }
        box.addView(glassPreview);
        box.addView(tv("\n外观（默认跟随系统）", 16, true, textColor()));
        String[] themeNames = {"跟随系统（默认）","浅色模式","深色模式"};
        RadioGroup trg = new RadioGroup(this);
        for (int i = 0; i < 3; i++) {
            RadioButton rb = new RadioButton(this); rb.setId(View.generateViewId());
            rb.setText(tr(themeNames[i])); rb.setTextSize(14 * fontScale);
            rb.setTextColor(textColor());
            rb.setButtonTintList(ColorStateList.valueOf(accentText()));
            rb.setChecked(themeMode == i);
            final int m = i;
            rb.setOnClickListener(v -> {
                themeMode = m;
                dark = m == 0 ? ((getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES) : m == 2;
                savePrefs(); rebuildUi(); reopenSettings(); toast("已切换：" + themeNames[m]);
            });
            trg.addView(rb);
        }
        box.addView(trg);
        box.addView(tv("\n浅色配色（点选后切换到浅色并立即生效）", 15, true, textColor()));
        box.addView(paletteRow(true));
        box.addView(tv("\n深色配色（点选后切换到深色并立即生效）", 15, true, textColor()));
        box.addView(paletteRow(false));
        box.addView(tv("\n布局风格", 15, true, textColor()));
        String[] layoutNames = {"原生安卓（默认）", "简洁侧边导航", "底部导航 + 卡片"};
        RadioGroup lrg2 = new RadioGroup(this);
        for (int i = 0; i < 3; i++) {
            RadioButton rb = new RadioButton(this); rb.setId(View.generateViewId());
            rb.setText(tr(layoutNames[i]));
            rb.setTextSize(14 * fontScale); rb.setTextColor(textColor());
            rb.setButtonTintList(ColorStateList.valueOf(accentText()));
            rb.setChecked(layoutStyle == i);
            final int ls = i;
            rb.setOnClickListener(v -> { layoutStyle = ls; savePrefs(); rebuildUi(); reopenSettings(); toast("布局：" + layoutNames[ls]); });
            lrg2.addView(rb);
        }
        box.addView(lrg2);
        box.addView(tv("\n背景颜色", 15, true, textColor()));
        box.addView(tv("跟随配色就是配色本身的样子，纯白是纯白、纯黑是纯黑。想用渐变就选渐变色，颜色自己挑。", 12, false, subColor()));
        LinearLayout bgRow = new LinearLayout(this);
        bgRow.setOrientation(LinearLayout.HORIZONTAL);
        String[] bgNames = {"跟随配色", "渐变色"};
        for (int i = 0; i < 2; i++) {
            final int m = i;
            Button bb = btn(bgNames[i], v -> { bgMode = m; savePrefs(); rebuildUi(); reopenSettings(); });
            if (bgMode == i) bb.setTextColor(accentText());
            bgRow.addView(bb);
        }
        box.addView(bgRow);
        if (bgMode == 1) {
            LinearLayout presetRow = new LinearLayout(this);
            presetRow.setOrientation(LinearLayout.HORIZONTAL);
            for (int i = 0; i < GRAD_PRESET_NAMES.length; i++) {
                final int pi = i;
                Button pb = new Button(this);
                pb.setText(tr(GRAD_PRESET_NAMES[i]));
                pb.setTextSize(13 * fontScale); pb.setAllCaps(false);
                pb.setTextColor(dark ? Color.WHITE : Color.rgb(40,48,64));
                GradientDrawable pg = new GradientDrawable();
                pg.setCornerRadius(dp(20));
                if (pi < GRAD_PRESETS.length) {
                    pg.setColors(GRAD_PRESETS[pi]);
                    pg.setOrientation(GradientDrawable.Orientation.TL_BR);
                } else pg.setColor(dark ? Color.rgb(51,65,85) : Color.rgb(226,232,240));
                if (gradPreset == pi) pg.setStroke(dp(3), accentText());
                pb.setBackground(pg);
                pb.setPadding(dp(14), dp(8), dp(14), dp(8));
                LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(48));
                plp.setMargins(dp(4), dp(4), dp(4), dp(4));
                pb.setLayoutParams(plp);
                pb.setOnClickListener(v -> { gradPreset = pi; savePrefs(); rebuildUi(); reopenSettings(); });
                presetRow.addView(pb);
            }
            HorizontalScrollView phsv = new HorizontalScrollView(this);
            phsv.addView(presetRow);
            box.addView(phsv);
            if (gradPreset >= GRAD_PRESETS.length) {
                LinearLayout cntRow = new LinearLayout(this);
                cntRow.setOrientation(LinearLayout.HORIZONTAL);
                for (int n = 2; n <= 3; n++) {
                    final int nn = n;
                    Button cb = btn(n + " 色", v -> { gradCount = nn; if (gradSlot >= nn) gradSlot = 0; savePrefs(); rebuildUi(); reopenSettings(); });
                    if (gradCount == n) cb.setTextColor(accentText());
                    cntRow.addView(cb);
                }
                box.addView(cntRow);
                LinearLayout slotRow = new LinearLayout(this);
                slotRow.setOrientation(LinearLayout.HORIZONTAL);
                for (int i = 0; i < gradCount; i++) {
                    final int si = i;
                    Button sb = new Button(this);
                    sb.setText(tr("颜色 " + (i + 1)));
                    sb.setTextSize(13 * fontScale); sb.setAllCaps(false);
                    sb.setTextColor(Color.WHITE);
                    GradientDrawable sg = new GradientDrawable();
                    sg.setCornerRadius(dp(20)); sg.setColor(gradCustom[i]);
                    if (gradSlot == i) sg.setStroke(dp(3), accentText());
                    sb.setBackground(sg);
                    sb.setPadding(dp(14), dp(8), dp(14), dp(8));
                    LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, dp(48));
                    slp.setMargins(dp(4), dp(4), dp(4), dp(4));
                    sb.setLayoutParams(slp);
                    sb.setOnClickListener(v -> { gradSlot = si; reopenSettings(); });
                    slotRow.addView(sb);
                }
                box.addView(slotRow);
                int[] swatches = {0xFF38BDF8,0xFF3B82F6,0xFF6366F1,0xFFA78BFA,0xFFF472B6,0xFFF97316,
                    0xFFFBBF24,0xFFA3E635,0xFF34D399,0xFF2DD4BF,0xFFF8FAFC,0xFF1E293B};
                LinearLayout swRow = new LinearLayout(this);
                swRow.setOrientation(LinearLayout.HORIZONTAL);
                for (int col : swatches) {
                    final int cc = col;
                    Button wb = new Button(this);
                    wb.setText("");
                    GradientDrawable wg = new GradientDrawable();
                    wg.setShape(GradientDrawable.OVAL); wg.setColor(cc);
                    wg.setStroke(dp(1), dark ? Color.rgb(100,116,139) : Color.rgb(203,213,225));
                    wb.setBackground(wg);
                    LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(dp(40), dp(40));
                    wlp.setMargins(dp(4), dp(4), dp(4), dp(4));
                    wb.setLayoutParams(wlp);
                    wb.setOnClickListener(v -> { gradCustom[gradSlot] = cc; savePrefs(); rebuildUi(); reopenSettings(); });
                    swRow.addView(wb);
                }
                HorizontalScrollView whsv = new HorizontalScrollView(this);
                whsv.addView(swRow);
                box.addView(whsv);
            }
        }
        CheckBox sideCb = new CheckBox(this);
        sideCb.setText(tr("平板横屏常驻左侧工具栏（手机/竖屏用左上角菜单按钮抽屉打开）"));
        sideCb.setTextColor(textColor());
            sideCb.setButtonTintList(ColorStateList.valueOf(accentText()));
        sideCb.setChecked(sidebarVisible);
        sideCb.setOnCheckedChangeListener((b, checked) -> {
            if ("tabletLandscape".equals(layoutMode) && !sidebarAnimating) {
                if (checked) expandResidentSidebar(); else collapseResidentSidebar();
            } else { sidebarVisible = checked; savePrefs(); rebuildUi(); reopenSettings(); }
        });
        box.addView(sideCb);
        CheckBox trashCb = new CheckBox(this);
        trashCb.setText(tr("删除默认移入暂存箱（关掉则默认直接删除）"));
        trashCb.setTextColor(textColor());
            trashCb.setButtonTintList(ColorStateList.valueOf(accentText()));
        trashCb.setChecked(trashDefault);
        trashCb.setOnCheckedChangeListener((b, checked) -> { trashDefault = checked; savePrefs(); });
        box.addView(trashCb);
        CheckBox hiddenCb = new CheckBox(this);
        hiddenCb.setText(tr("显示隐藏文件（以 . 开头）")); hiddenCb.setTextColor(textColor());
            hiddenCb.setButtonTintList(ColorStateList.valueOf(accentText()));
        hiddenCb.setChecked(showHidden);
        hiddenCb.setOnCheckedChangeListener((b, checked) -> { showHidden = checked; savePrefs(); refreshBoth(); });
        box.addView(hiddenCb);
        CheckBox splashCb = new CheckBox(this);
        splashCb.setText(tr("启动动画（炫彩水滴变图标，点按可跳过）"));
        splashCb.setTextColor(textColor());
        splashCb.setButtonTintList(ColorStateList.valueOf(accentText()));
        splashCb.setChecked(splashEnabled);
        splashCb.setOnCheckedChangeListener((b, checked) -> { splashEnabled = checked; savePrefs(); });
        box.addView(splashCb);
        box.addView(tv("\n字号", 16, true, textColor()));
        String[] sizes = {"小","标准","大","特大"};
        float[] scales = {0.9f, 1.0f, 1.15f, 1.3f};
        LinearLayout sizeRow = new LinearLayout(this);
        sizeRow.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < sizes.length; i++) {
            final float sc = scales[i];
            sizeRow.addView(btn(sizes[i], v -> { fontScale = sc; savePrefs(); rebuildUi(); reopenSettings(); }));
        }
        box.addView(sizeRow);
        box.addView(tv("\n默认排序", 16, true, textColor()));
        LinearLayout sortRow = new LinearLayout(this);
        sortRow.setOrientation(LinearLayout.HORIZONTAL);
        String[] sortNames = {"名称","大小","时间"};
        for (int i = 0; i < 3; i++) {
            final int m = i;
            sortRow.addView(btn(sortNames[i], v -> { sortMode = m; savePrefs(); refreshBoth(); toast("排序：" + sortNames[m]); }));
        }
        box.addView(sortRow);
        box.addView(tv("\n文件访问权限", 16, true, textColor()));
        box.addView(btnIcon("key", hasStoragePermission() ? "全部文件访问：已授权" : "授予全部文件访问权限",
            v -> checkPermission(true)));
        box.addView(btnIcon("folder", "授权并浏览 Android/data", v -> openRestrictedEntry("data")));
        box.addView(btnIcon("folder", "授权并浏览 Android/obb", v -> openRestrictedEntry("obb")));
        box.addView(btnIcon("lock", "Root 只读浏览", v -> openRootBrowser()));
        box.addView(tv("\n反馈", 16, true, textColor()));
        box.addView(btnIcon("share", "反馈给开发者", v -> showFeedback()));
        sv.addView(box);
        settingsSv = sv;
        settingsDlg = dlg().setTitle("设置").setView(sv)
            .setPositiveButton("完成", null).create();
        settingsDlg.show();
        if (settingsScrollY > 0) sv.post(() -> sv.scrollTo(0, settingsScrollY));
    }
    // 启动动画：炫彩液态玻璃水滴旋转 -> 形变展开 -> 变成新桌面图标 + 字样淡入 -> 进入主界面
    // 纯 Canvas 绘制，固定约 1.5 秒，点按跳过；设置中可关闭（默认开启）。
    void showSplash(Runnable onDone) {
        final SplashView sv = new SplashView();
        splashView = sv;
        splashFinish = () -> {
            if (splashView == null) return;
            splashView = null; splashFinish = null;
            if (sv.getParent() instanceof ViewGroup) ((ViewGroup) sv.getParent()).removeView(sv);
            String mode = computeLayoutMode();
            if (!mode.equals(layoutMode)) rebuildUi();
            if (onDone != null) onDone.run();
        };
        sv.setOnClickListener(v -> { if (splashFinish != null) splashFinish.run(); });
        root.addView(sv, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        ui.postDelayed(() -> { if (splashFinish != null) splashFinish.run(); }, 1400);
    }
    class SplashView extends View {
        final long start = System.currentTimeMillis();
        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        Bitmap iconBmp;
        SplashView() {
            super(MainActivity.this);
            setClickable(true);
            try { iconBmp = BitmapFactory.decodeResource(getResources(), R.drawable.ic_launcher); }
            catch (Exception ignored) {}
        }
        float clamp01(float v) { return Math.max(0f, Math.min(1f, v)); }
        float ease(float t) { return 1f - (1f - t) * (1f - t) * (1f - t); }
        @Override protected void onDraw(android.graphics.Canvas c) {
            super.onDraw(c);
            // 新开屏（约 1.4 秒）：图标从下方轻轻浮上来，周围一圈玻璃光环扩散，
            // 名字随后淡入，最后整体淡出。点按跳过，设置里可关。
            float t = clamp01((System.currentTimeMillis() - start) / 1400f);
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            float cx = w / 2f, cy = h * 0.42f;
            paint.setShader(null);
            paint.setColor(isPureWhite() ? Color.WHITE : isPureBlack() ? Color.BLACK
                : dark ? Color.rgb(10,14,24) : Color.rgb(246,248,251));
            paint.setAlpha(255);
            c.drawRect(0, 0, w, h, paint);
            float rise = ease(clamp01(t / 0.45f));
            float iconSize = Math.min(w, h) * 0.34f;
            float iy = cy + (1f - rise) * dp(36);
            // 玻璃光环：两圈描边向外扩散并变淡
            for (int i = 0; i < 2; i++) {
                float rt = clamp01((t - i * 0.18f) / 0.7f);
                if (rt <= 0f) continue;
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(dp(1.5f));
                paint.setColor(accent());
                paint.setAlpha((int) (110 * (1f - rt)));
                float rr = iconSize * (0.62f + rt * 0.55f);
                c.drawCircle(cx, iy, rr, paint);
            }
            paint.setStyle(Paint.Style.FILL);
            if (iconBmp != null) {
                float sc = 0.86f + 0.14f * rise;
                float half = iconSize / 2f * sc;
                paint.setAlpha((int) (255 * clamp01(t / 0.3f)));
                c.drawBitmap(iconBmp, null,
                    new RectF(cx - half, iy - half, cx + half, iy + half), paint);
            }
            float nameA = clamp01((t - 0.35f) / 0.35f);
            if (nameA > 0f) {
                paint.setTextAlign(Paint.Align.CENTER);
                paint.setTypeface(Typeface.DEFAULT_BOLD);
                paint.setTextSize(dp(26));
                paint.setColor(textColor());
                paint.setAlpha((int) (255 * nameA));
                c.drawText(tr("Setter管理器"), cx, iy + iconSize * 0.72f, paint);
                paint.setTypeface(Typeface.DEFAULT);
                paint.setTextSize(dp(14));
                paint.setColor(subColor());
                paint.setAlpha((int) (200 * nameA));
                c.drawText(tr("双栏文件空间"), cx, iy + iconSize * 0.72f + dp(28), paint);
            }
            if (t > 0.88f) {
                paint.setColor(dark ? Color.BLACK : Color.WHITE);
                paint.setAlpha((int) (255 * clamp01((t - 0.88f) / 0.12f)));
                c.drawRect(0, 0, w, h, paint);
            }
            paint.setAlpha(255);
            if (t < 1f) postInvalidateOnAnimation();
            else if (splashFinish != null) ui.post(splashFinish);
        }
    }
    void showFeedback() {
        String info = "Setter管理器 v1.5.5\n机型：" + Build.MANUFACTURER + " " + Build.MODEL
            + "\n安卓：" + Build.VERSION.RELEASE + "（API " + Build.VERSION.SDK_INT + "）"
            + "\n布局：" + layoutStyle + " 玻璃：" + glassMode + " 背景：" + bgMode;
        List<MenuItem> items = new ArrayList<>();
        items.add(new MenuItem("share", "去 GitHub Issues 反馈", () -> {
            try {
                String repo = isFfmpegEdition() ? "SetterManager-FFmpeg" : "SetterManager";
                String url = "https://github.com/Yuyu-Eric/" + repo + "/issues/new?title="
                    + Uri.encode("反馈：") + "&body=" + Uri.encode(info + "\n\n问题：");
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
            } catch (Exception e) { toast("打开 GitHub 失败"); }
        }));
        items.add(new MenuItem("share", "发邮件反馈（备选）", () -> {
            try {
                Intent it = new Intent(Intent.ACTION_SENDTO,
                    Uri.parse("mailto:19055350973@163.com"));
                it.putExtra(Intent.EXTRA_SUBJECT, "Setter管理器反馈");
                it.putExtra(Intent.EXTRA_TEXT, info + "\n\n问题：");
                showOwnShare(it, "发邮件反馈");
            } catch (Exception e) { toast("没找到邮箱应用，邮箱是 19055350973@163.com"); }
        }));
        items.add(new MenuItem("copy", "复制 QQ：3953430260", () -> {
            android.content.ClipboardManager cm = (android.content.ClipboardManager)
                getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(android.content.ClipData.newPlainText("qq", "3953430260"));
            toast("QQ 已复制");
        }));
        items.add(new MenuItem("share", "分享反馈文本（可发到反馈收集）", () -> {
            Intent it = new Intent(Intent.ACTION_SEND);
            it.setType("text/plain");
            it.putExtra(Intent.EXTRA_SUBJECT, "Setter管理器反馈");
            it.putExtra(Intent.EXTRA_TEXT, info + "\n\n问题：");
            showOwnShare(it, "反馈给开发者");
        }));
        showGlassMenu("反馈给开发者", "首选 GitHub Issues，备选 QQ：3953430260 / QQ邮箱：3953430260@qq.com / 邮箱：19055350973@163.com\n" + info, items);
    }
    void showLicenses() {
        String msg = "Setter管理器本体\nMIT License，原文见项目仓库 LICENSE 文件。\n"
            + "\n液态玻璃边缘折射/色散画法参考\nAndroidLiquidGlass（Kyant0）Apache License 2.0\n源码：https://github.com/Kyant0/AndroidLiquidGlass\n"
            + "\nLiquid-Glass-Android（QWEA0）MIT License\n源码：https://github.com/QWEA0/Liquid-Glass-Android\n";
        if (isFfmpegEdition()) {
            msg += "\nFFmpeg\nLGPL-2.1-or-later（本构建未启用 GPL / nonfree 组件，如 x264）\n源码：https://ffmpeg.org/download.html\n"
                + "\nLAME 3.100（MP3 编码）\nLGPL-2.0\n源码：https://lame.sourceforge.io\n"
                + "\nlibogg 1.3.6 / libvorbis 1.3.7（OGG 编码）\nBSD-3-Clause\n源码：https://xiph.org\n"
                + "\nApache Commons Compress 1.28.0 / Commons IO 2.20.0 / Commons Lang 3.18.0\nApache License 2.0\n源码：https://commons.apache.org\n"
                + "\nXZ for Java 1.13\nBSD Zero Clause License (0BSD)\n源码：https://tukaani.org/xz/java.html\n"
                + "\nJunrar 8.1.2（RAR 解压）\nUnRar License（仅解压用途，不得用于开发 RAR 压缩）\n源码：https://github.com/junrar/junrar\n"
                + "\n以上许可证原文与版权声明见项目仓库 LICENSES 文件夹。";
        } else {
            msg += "\n以上许可证原文见项目仓库 LICENSES 文件夹。";
        }
        dlg().setTitle("开源许可证").setMessage(msg)
            .setPositiveButton("关闭", null).show();
    }
    void showAbout() {
        DisplayMetrics dm = getResources().getDisplayMetrics();
        Configuration c = getResources().getConfiguration();
        String glass = glassMode == 0 ? "无玻璃" : glassMode == 1 ? "柔光" : "液态玻璃";
        String msg = (isFfmpegEdition() ? "Setter管理器 FFmpeg版\n" : "Setter管理器\n")
            + "版本 1.5.5（versionCode 29）\n"
            + "包名 " + getPackageName() + "\n\n"
            + (isFfmpegEdition()
                ? "本版本内置 FFmpeg 7.1.5（LGPL-2.1-or-later，未启用 GPL/nonfree 组件）、LAME（LGPL-2.0）与 libogg/libvorbis（BSD-3-Clause）进行音频/视频格式转换：点开音频/视频文件即可转换，长按菜单与工具箱也有入口。FFmpeg 源码：https://ffmpeg.org/download.html ，LAME 源码：https://lame.sourceforge.io 。\n\n"
                : "")
            + "一款为平板与手机设计的双栏文件管理器，支持左右双栏独立浏览与文件互传操作。\n\n"
            + "功能概览\n"
            + "· 双栏浏览、拖动分隔、多选与批量操作\n"
            + "· 复制、移动、重命名、暂存箱与还原\n"
            + "· ZIP 压缩与解压、文本编辑、图片预览\n"
            + "· 文件搜索、收藏夹、最近足迹、详情与校验\n"
            + "· 应用速览管理、终端、局域网远程浏览\n"
            + "· 浅色 / 深色模式，玻璃效果三档可选\n\n"
            + "设备信息\n"
            + "屏幕：" + dm.widthPixels + " × " + dm.heightPixels + " 像素\n"
            + "密度：" + dm.densityDpi + " dpi（density " + dm.density + "）\n"
            + "最小宽度：" + c.smallestScreenWidthDp + " dp\n"
            + "方向：" + (c.orientation == Configuration.ORIENTATION_LANDSCAPE ? "横屏" : "竖屏") + "\n"
            + "外观：" + glass + " · " + (dark ? "深色" : "浅色") + "\n\n"
            + "权限说明\n"
            + "全部文件访问：" + (hasStoragePermission() ? "已授权" : "未授权")
            + "。该权限用于浏览与管理设备存储中的文件；网络权限用于局域网共享与局域网共享；"
            + "查询应用列表权限用于应用速览。所有数据均保存在本机。\n\n"
            + "开发者\n"
            + "Yuyu-Eric\n"
            + "QQ：3953430260\nQQ邮箱：3953430260@qq.com\n邮箱：19055350973@163.com\n\n"
            + "项目仓库\n"
            + (isFfmpegEdition()
                ? "https://github.com/Yuyu-Eric/SetterManager-FFmpeg\n"
                  + "普通版仓库：https://github.com/Yuyu-Eric/SetterManager\n\n"
                : "https://github.com/Yuyu-Eric/SetterManager\n"
                  + "FFmpeg版仓库：https://github.com/Yuyu-Eric/SetterManager-FFmpeg\n\n")
            + "开源与许可证\n"
            + "Setter管理器本体以 MIT 许可证开源。第三方组件许可证与源码链接见「更多功能 - 开源许可证」，许可证原文见项目仓库 LICENSES 文件夹。\n\n"
            + "反馈\n"
            + "有问题去仓库 Issues 说一声就行，最好带上机型和怎么复现的，我好找。\n\n"
            + "就我一个人慢慢改，更新不一定快，但会一直修。";
        dlg().setTitle("关于").setMessage(msg)
            .setNeutralButton("更新日志", (d, w) -> showChangelog())
            .setNegativeButton("项目仓库", (d, w) -> {
                try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(isFfmpegEdition()
                    ? "https://github.com/Yuyu-Eric/SetterManager-FFmpeg"
                    : "https://github.com/Yuyu-Eric/SetterManager"))); }
                catch (Exception e) { toast("无法打开链接"); }
            })
            .setPositiveButton("关闭", null).show();
    }
    void showChangelog() {
        String msg = "v1.5.5（2026-12-15）\n"
            + "· 液态玻璃能拖了：长按玻璃按钮左右拖，玻璃跟手拉伸、高光跟着走，松手弹回来，没有框。\n"
            + "· 边缘折射：文件夹滚到上下边缘、玻璃拖到边缘时，边缘泛黄，越近越浓，离开就淡掉。\n"
            + "· 圆角外那圈方形大黑边去掉了，按钮和弹窗都按圆角裁剪。面板框还在，是液态玻璃折射边框，不是灰框；浅色模式玻璃也看得见了。\n"
            + "· 中间分栏线长按5秒锁定防误触，再长按3秒解锁，锁定时手柄上方有个小锁。\n"
            + "· 刷新按钮修好了，箭头和圆弧对齐了，点一下还会转一圈。\n· 布局收回舒服的比例，按钮全套透明玻璃边框；设置里单选选了新的旧的立刻取消，不再两个一起选。\n\n"
            + "v1.5.4（2026-12-15）\n"
            + "· 灰框边全删了：面板不再描边、不加投影，内容按圆角裁剪，不切边。\n"
            + "· 纯白就是纯白，按钮不再白到雾粉渐变；浅色/深色配色里加了渐变色入口，颜色自己选 2~3 个，整个界面一张渐变。\n"
            + "· 功能页里面也重做了，不只换表面；滑动的大灰条去掉了。\n"
            + "· 液态玻璃加了拖动高光，上下雾化真做出来了；改字号不会再把配色变回去。\n"
            + "· 文件夹图标换回最早那种立体的。\n\n"
            + "· 把左右栏外面那圈框去掉了。之前点哪栏哪栏就多一圈粗边，看着累；现在正在用的那栏只在「左栏/右栏」前面多一个小圆点，底色稍微亮一点，两根手指同时用两栏时两边都带圆点。底部那行状态没动。\n"
            + "· 单栏切换按钮和多选选中的文件也不再描边了，选中就是底色变深加勾选框，够看了。\n"
            + "· 背景的彩色光晕调淡了一些。上一版有点花，看久了眼睛累，这版收着点，玻璃还在。\n"
            + "· 选了纯白还给渐变色是我不对，这版改了：纯白就是纯白、纯黑就是纯黑，不偷偷上色。想要渐变去设置「背景颜色」里自己选，有几组预设，也能自己挑 2~3 个颜色。\n"
            + "· 玻璃边缘加了折射色散和镜面高光，画法参考了开源项目 AndroidLiquidGlass 和 Liquid-Glass-Android，许可证在仓库 LICENSES 里。\n"
            + "· 布局按谷歌原生安卓的规范重排了：顶栏、导航抽屉条目、胶囊按钮、圆形图标按钮、列表行高和间距都照 Material 的尺寸来，玻璃只留在面板质感上。\n"
            + "· 竖屏单独收拾了一遍：顶栏不再塞满图标，抽屉宽度、底栏切换、列表间距按手机的尺寸走。\n"
            + "· 桌面图标换回 1.3.0 那个透明图标，原图没动，不加底板不高光。开屏动画重新做了一个，大概一秒半，点一下能跳过，设置里也能关。\n"
            + "· 侧边栏改简洁了：顶部一个搜索栏，列表就是图标加文字，设置挪到底部；内容上下边缘加了雾化渐变，滚动时慢慢消失不硬切。\n"
            + "· 布局能选了，设置里三种：原生安卓（默认）、简洁侧边导航、底部导航加卡片，选哪个记哪个。\n"
            + "· 权限补了几个用得上的：安装应用、通知、媒体读取、Wi-Fi 状态、使用情况访问，权限中心都写了用途，用到再申请，不一打开全弹。跟文件管理没关系的通讯录短信定位没加。\n"
            + "· 设置最底下加了反馈给开发者，QQ 和邮箱都在，点一下带上机型版本发过去。\n"
            + "· 应用速览默认不显示系统应用了，太难找；想看点右上角三个点打开。顶部搜索框搜应用名或包名。\n\n"
            + "v1.5.2（2026-12-15）\n"
            + "· 液态玻璃大改版：极光彩色背景透出半透明毛玻璃面板，穹顶高光、斜向反光、边缘折射亮线与底部彩色折射，侧边栏/顶栏/双栏/底栏/贴底弹窗全部玻璃化并浮动投影\n"
            + "· 默认档位改为液态玻璃（升级自动切换一次，设置里可改回柔光/无玻璃，三档差异明显并新增预览条）；纯白/纯黑配色下也保留极光底色，玻璃一眼可见\n"
            + "· 按钮按下态玻璃加深描边点亮；输入框、栏目标签、选中行、分隔把手同步玻璃化；修复弹窗双层背景与投影矩形问题\n"
            + "· 性能：静态玻璃绘制无逐帧模糊，列表行不套玻璃，滚动不掉帧\n\n"
            + "v1.4.13（2026-12-14）\n"
            + "· FFmpeg 版转换入口更醒目：点开音频/视频文件，播放页就有带图标的「转换格式 / 转换 / 提取音频」按钮；长按菜单与工具箱顶部同样有转换入口，不用再到处找\n"
            + "· ncm 文件如实提示：ncm 是网易云音乐加密格式，FFmpeg 不能直接解码，点开会说明需先解密为 mp3/flac 才能转换，并可查看详情、分享或用其他应用打开，不再假装能转\n"
            + "· 转换页三步说明（选格式、选码率、开始转换）；转换完成弹窗可直接播放或打开所在文件夹；转换成品在列表显示正确音频/视频图标\n\n"
            + "v1.4.12（2026-12-14）\n"
            + "· 紧急修复 FFmpeg 版打开即停止运行：双装包名下启动 Activity 与 Provider 改为完整类名\n"
            + "· 移除无用授权模块：不再弹授权，受限目录改用全部文件权限、SAF 单独授权与 Root 只读浏览\n"
            + "· 启动防崩：可选功能初始化失败时自动降级，不影响文件浏览\n\n"
            + "v1.4.11（2026-12-14）\n"
            + "· 修复 XML 文件打不开：点击 XML 进入应用内文本查看/编辑，支持语法高亮、格式化、复制全文、分享与用其他应用打开；UTF-8、GBK/GB18030、UTF-16 编码自动识别，保存保持原编码\n"
            + "· Android 二进制 XML（如 APK 内的 AndroidManifest.xml）自动解析还原为可读 XML 只读显示，解析失败时十六进制预览兜底\n"
            + "· JSON、TXT、MD、LOG、INI、CFG、PROPERTIES、YAML、HTML、CSS、JS、Java、Kotlin、Python、Shell、CSV、USTX 等文本格式统一应用内打开；未知扩展名按文件内容嗅探，超大文本截断只读预览\n"
            + "· 文件详情新增权限编辑：可读/可写/可执行（所有者）开关，保存后 chmod 生效并刷新；系统/受限目录需 Root 或 ADB 授权且二次确认，无权限时提示\n"
            + "· 视频全屏控制层完善：顶部标题栏（文件名）、清晰度/分辨率显示（如 1920×1080 · 1080P）、画面比例适应/填充/拉伸、倍速按钮全屏可见可调；默认隐藏全部栏目沉浸观看，点一下屏幕显示、再点隐藏，3 秒自动隐藏\n"
            + "· 新增「开源许可证」页：列明各第三方组件真实许可证与源码链接，许可证原文见仓库 LICENSES 文件夹\n"
            + "· 贴底面板与输入法平滑联动：搜索、重命名、新建、路径输入、随手记、命令台等面板随键盘弹起平滑上移贴键盘顶部，键盘收起平滑落回底部，不再直接掉落\n\n"
            + "v1.4.10（2026-12-14）\n"
            + "· 竖屏抽屉侧栏新增滑入/滑出动画与遮罩淡入淡出，支持左边缘右滑打开、拖拽跟手与松手吸附；平板横屏常驻侧栏展开/折叠同样平滑动画\n"
            + "· 双栏分隔条改细线加中央胶囊手柄，颜色跟随主题，拖动时高亮，触摸热区不变\n"
            + "· 新增文件访问权限中心：全部文件访问状态与一键授予、授权后自动刷新；Android/data 与 Android/obb 支持单独目录授权（SAF）\n"
            + "· Root 只读浏览（检测 su）\n\n"
            + "v1.4.9（2026-12-14）\n"
            + "· 关于页面与文档文案精简：只介绍 Setter管理器自身信息\n\n"
            + "v1.4.8（2026-12-14）\n"
            + "· 双指同时操作双栏：两指分别落在左右栏时两栏同时显示活动边框，底部状态显示「双栏（同时操作）」与两栏路径；抬起一指恢复单栏，快速交替点击不误判\n\n"
            + "v1.4.7（2026-12-14）\n"
            + "· 修复活动栏错位：触摸、滚动、点击或长按任意一栏即切换为活动栏，选中边框与底部状态同步显示该栏\n"
            + "· 全新桌面图标：炫彩液态玻璃水滴（原创设计）；新增启动动画，水滴旋转形变成为图标，点按跳过，设置中可关闭\n\n"
            + "v1.4.6（2026-12-14）\n"
            + "· 视频播放新增全屏：沉浸式横屏播放，进度拖动、倍速、双击快退/快进与亮度/音量手势，退出全屏进度不中断\n\n"
            + "v1.4.5（2026-12-14）\n"
            + "· 修复工具箱与右上角更多菜单仍从中间往下掉的问题：长菜单在显示前先定高，直接从底部滑入贴底\n"
            + "· 全部弹窗（含文件详情、搜索结果、随手记、空间地图）统一底部贴底，无一绕过\n\n"
            + "v1.4.4（2026-12-14）\n"
            + "· 上级导航可进入 /storage/emulated、/storage 与系统根目录，更多菜单新增根目录与内部存储入口\n"
            + "· 全部弹窗统一从底部滑入并贴合屏幕底部：更多菜单、设置、收藏夹、最近足迹、工具箱及其子功能不再居中或从中间掉落\n"
            + "· 浅色默认配色改为纯白、深色默认配色改为纯黑，手动选过的配色保留\n\n"
            + "v1.4.3（2026-12-14）\n"
            + "· 文件查看与长按菜单改为贴合屏幕底部的面板（顶部圆角、底部贴边），设置与关于等弹窗严格居中\n"
            + "· 校准全部线条图标的中心与大小，图标与文字对齐更整齐\n\n"
            + "v1.4.2（2026-12-14）\n"
            + "· 点击文件改为应用内查看：APK 查看页（图标、包名、版本、权限、签名、安装与卸载）、图片预览、音视频播放、压缩包内容列表与文件详情页\n"
            + "· 分享与用其他应用打开才调用系统界面，长按菜单功能更丰富\n"
            + "· 重做栏头与顶栏自适应布局，任意分栏比例下不挤压变形\n\n"
            + "v1.4.1（2026-12-14）\n"
            + "· 界面图标全面换新：侧边栏、顶栏、菜单与文件列表改用统一的自绘线条图标\n"
            + "· 文件类型图标按类型配色（图片、视频、音频、压缩包、安装包、文档等）\n"
            + "· 修复上级导航越过内部存储根目录后列表为空的问题\n\n"
            + "v1.4.0（2026-12-14）\n"
            + "· 新增英文语言支持，设置中可选简体中文 / English / 跟随系统，默认简体中文\n"
            + "· 关于页面新增开发者联系方式与项目仓库链接\n\n"
            + "v1.3.3（2026-12-14）\n"
            + "· 关于页面新增开发者与项目仓库链接\n"
            + "· 项目正式开源，源码与更新日志同步至项目仓库\n\n"
            + "v1.3.2（2026-12-14）\n"
            + "· 修复浅色模式下部分功能页面文字对比度不足的问题\n"
            + "· 列表、下拉框与弹窗文字颜色随深浅色外观自适应\n\n"
            + "v1.3.1（2026-12-14）\n"
            + "· 新增「纯白」浅色配色：纯白背景、浅灰分层与中性灰选中态\n"
            + "· 新增「纯黑」深色配色，与纯白对应\n"
            + "· 纯白 / 纯黑在设置配色中置于首位，点选立即生效\n\n"
            + "v1.3.0（2026-12-14）\n"
            + "· 侧边栏功能重新设计：文件体检、时光机、空间地图、收藏夹、剪贴板收件箱与暂存箱\n"
            + "· 搜索升级：顶栏常驻入口，可搜全部内部存储，支持类型筛选、取消与结果定位\n"
            + "· 默认外观改为跟随系统；新增浅色与深色主题配色选择\n"
            + "· 修复部分工具打开异常的问题\n\n"
            + "v1.2.2（2026-12-14）\n"
            + "· 重写「关于」页面，补充功能概览、权限说明与许可证信息\n"
            + "· 新增「更新日志」入口\n"
            + "· 统一应用内文案与文档表述\n\n"
            + "v1.2.1（2026-12-14）\n"
            + "· 应用更名为 Setter管理器\n"
            + "· 包名变更为 com.settermanager.poli\n\n"
            + "v1.2.0（2026-12-14）\n"
            + "· 加宽平板横屏侧边栏，标题与工具文字完整显示\n"
            + "· 精简双栏上方工具栏，扩大文件列表区域\n"
            + "· 长按菜单改为底部玻璃面板，分享时调用系统分享\n"
            + "· 全局圆角设计\n"
            + "· 新增手机与竖屏响应式布局（抽屉侧栏、单栏切换）\n\n"
            + "v1.1.0（2026-12-14）\n"
            + "· 新增侧边栏工具区与浅色 / 深色模式\n"
            + "· 删除默认移入暂存箱，支持还原与彻底删除\n\n"
            + "v1.0.0（2026-12-14）\n"
            + "· 首个版本：左右双栏独立浏览\n"
            + "· 玻璃效果三档（无玻璃 / 柔光 / 液态玻璃）\n"
            + "· 复制、移动、ZIP 压缩解压、搜索、收藏与文件校验\n"
            + "· 自动检测分辨率、密度与最小宽度，适配不同平板";
        dlg().setTitle("更新日志").setMessage(msg)
            .setPositiveButton("关闭", null).show();
    }

}
