package com.android.server.wm;

import android.content.Context;
import android.database.ContentObserver;
import android.graphics.Rect;
import android.provider.Settings;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.android.server.display.color.displayenhance.HawkeyeDisplayEnhanceController;
import com.android.server.multilandswin.config.VivoMultiLandsAppConfig;
import com.android.server.wm.VivoSplitCompatMode;
import com.vivo.services.rms.ProcessList;

/* loaded from: classes.dex */
public class VivoSplitCompatDebugger {
    private static final String URI_DEBUG = "vivo.splitscreen.split_compat_debug";
    private VivoSplitCompatMode mCompatMode;
    private LinearLayout mContent;
    private boolean mEnableDebug;
    private TextView mText;

    public VivoSplitCompatDebugger(VivoSplitCompatMode compatMode) {
        this.mCompatMode = compatMode;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public Context getContext() {
        return this.mCompatMode.getContext();
    }

    void onSystemReady() {
        this.mCompatMode.mSplitService.getBackgroundHandler().post(new Runnable() { // from class: com.android.server.wm.VivoSplitCompatDebugger$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$onSystemReady$0();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onSystemReady$0() {
        this.mEnableDebug = Settings.System.getInt(getContext().getContentResolver(), URI_DEBUG, 0) == 1;
        getContext().getContentResolver().registerContentObserver(Settings.System.getUriFor(URI_DEBUG), true, new ContentObserver(null) { // from class: com.android.server.wm.VivoSplitCompatDebugger.1
            @Override // android.database.ContentObserver
            public void onChange(boolean b) {
                VivoSplitCompatDebugger.this.mEnableDebug = Settings.System.getInt(VivoSplitCompatDebugger.this.getContext().getContentResolver(), VivoSplitCompatDebugger.URI_DEBUG, 0) == 1;
                if (VivoSplitCompatDebugger.this.mEnableDebug) {
                    VivoSplitCompatDebugger.this.updateDebugInfo(true);
                } else {
                    VivoSplitCompatDebugger.this.updateDebugInfo(false);
                }
            }
        });
    }

    boolean isEnableDebug() {
        return this.mEnableDebug;
    }

    private void initView() {
        if (!this.mEnableDebug) {
            return;
        }
        if (this.mContent == null) {
            this.mContent = new LinearLayout(getContext());
        }
        if (this.mText == null) {
            this.mText = new TextView(getContext());
        }
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams();
        lp.y = 150;
        lp.gravity = 53;
        lp.alpha = 0.7f;
        lp.width = 1000;
        lp.height = ProcessList.CACHED_APP_MIN_ADJ;
        lp.type = 2038;
        lp.flags = HawkeyeDisplayEnhanceController.VIVO_COLOR_MODE_GAME_GAMUT_SRGB_D72;
        lp.privateFlags |= 536870976;
        lp.setTitle("split compat info");
        WindowManager windowManager = (WindowManager) getContext().getSystemService(WindowManager.class);
        windowManager.addView(this.mContent, lp);
        this.mContent.setBackgroundColor(-1);
        this.mText.setText("refresh");
        this.mText.setTextColor(VivoMultiLandsAppConfig.DEFAULT_SPLIT_BAR_COLOR);
        this.mText.setTextSize(10.0f);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-2, -2);
        params.gravity = 17;
        this.mContent.addView(this.mText, params);
    }

    private void removeView() {
        if (this.mContent != null) {
            WindowManager windowManager = (WindowManager) getContext().getSystemService(WindowManager.class);
            windowManager.removeView(this.mContent);
            this.mText = null;
            this.mContent = null;
        }
    }

    void updateDebugInfo(final boolean show) {
        this.mCompatMode.mSplitService.mAtmService.mH.post(new Runnable() { // from class: com.android.server.wm.VivoSplitCompatDebugger$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$updateDebugInfo$1(show);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$updateDebugInfo$1(boolean show) {
        if (show) {
            StringBuilder builder = new StringBuilder();
            WindowManagerGlobalLock windowManagerGlobalLock = this.mCompatMode.mSplitService.mAtmService.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    if (!this.mCompatMode.mSplitService.mAtmService.isSplitScreenModeActivated()) {
                        updateText(null, false);
                        WindowManagerService.resetPriorityAfterLockedSection();
                        return;
                    }
                    ActivityRecord topActivity1 = this.mCompatMode.mSplitService.getMainStageTask().getTopNonFinishingActivity();
                    if (topActivity1 != null) {
                        buildCompatModeDebugInfoForTask(topActivity1, this.mCompatMode.getSplitCompatInfo(topActivity1.packageName), "MainStage", builder);
                    }
                    ActivityRecord topActivity2 = this.mCompatMode.mSplitService.getSideStageTask().getTopNonFinishingActivity();
                    if (topActivity2 != null) {
                        buildCompatModeDebugInfoForTask(topActivity2, this.mCompatMode.getSplitCompatInfo(topActivity2.packageName), "SideStage", builder);
                    }
                    WindowManagerService.resetPriorityAfterLockedSection();
                    updateText(builder.toString(), true);
                    return;
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
        }
        updateText(null, false);
    }

    private void updateText(final String text, final boolean show) {
        if (this.mCompatMode.mSplitService.mAtmService.mUiHandler != null) {
            this.mCompatMode.mSplitService.mAtmService.mUiHandler.post(new Runnable() { // from class: com.android.server.wm.VivoSplitCompatDebugger$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$updateText$2(show, text);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$updateText$2(boolean show, String text) {
        if (show) {
            if (this.mContent == null) {
                initView();
            }
            if (this.mContent == null || this.mText == null) {
                return;
            }
            this.mText.setText(text);
            this.mContent.setVisibility(0);
            return;
        }
        removeView();
    }

    void buildCompatModeDebugInfoForTask(ActivityRecord ar, VivoSplitCompatMode.SplitCompatInfo info, String name, StringBuilder builder) {
        if (ar != null) {
            if (info == null) {
                builder.append(name + " no app in split compatMode");
                builder.append("\n");
                return;
            }
            Rect arBounds = ar.getBounds();
            Rect taskBounds = ar.getTask().getBounds();
            builder.append("\n");
            builder.append(name + " packageName: " + ar.packageName);
            builder.append("\n");
            builder.append("Mode: " + (info.mCompatMode == 1 ? "BOUNDS_SCALE_" : "NORMAL_"));
            builder.append(info.mScaleBoundsType);
            builder.append("\n");
            builder.append("CurrentMode: " + (ar.inSplitScreenCompatMode() ? "BOUNDS_SCALE" : "NORMAL"));
            builder.append("\n");
            builder.append("Task Bounds: " + taskBounds);
            builder.append("\n");
            builder.append("Task Ratio: " + (taskBounds.width() / taskBounds.height()));
            builder.append("\n");
            builder.append("Activity Bounds: " + arBounds);
            builder.append("\n");
            builder.append("Activity WH [" + arBounds.width() + ", " + arBounds.height() + "]");
            builder.append("\n");
            builder.append("Activity Ratio: " + (arBounds.width() / arBounds.height()));
            builder.append("\n");
            builder.append("Range Ratio [" + info.mMinRatio + " - " + info.mMaxRatio + "]");
            builder.append("\n");
            builder.append("AppBounds=" + ar.getConfiguration().windowConfiguration.getAppBounds());
            builder.append("\n");
            builder.append("MaxBounds=" + ar.getConfiguration().windowConfiguration.getMaxBounds());
            builder.append("\n");
            builder.append("overrideOrientation=" + ar.getOverrideOrientation());
            builder.append("\n");
            WindowState mainWindow = ar.findMainWindow();
            if (mainWindow != null) {
                builder.append("scaleRatio=" + ar.getSplitScreenCompatScale());
                builder.append("\n");
                return;
            }
            return;
        }
        builder.append("\n");
        builder.append(name + " NULL");
    }
}
