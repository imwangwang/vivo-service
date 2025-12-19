package com.vivo.services.autorecover;

import android.app.IActivityController;
import android.view.KeyEvent;
import com.android.internal.policy.KeyInterceptionInfo;
import com.android.server.wm.ActivityRecord;
import com.android.server.wm.WindowState;
import com.vivo.services.nps.statistics.FwNpsMetricsInfo;
import com.vivo.services.nps.statistics.FwNpsStatsInfo;
import java.util.ArrayList;

/* loaded from: classes.dex */
public abstract class SystemAutoRecoverManagerInternal {
    public abstract void cancelReboot(String str);

    public abstract boolean forceStopFreezingEnabled();

    public abstract String[] getCheckedThreads(String str);

    public abstract boolean needToCheckHomeActivity();

    public abstract void notifyAppDied(String str, int i, int i2, String str2, int i3);

    public abstract void notifyLockscreenState(boolean z, int i);

    public abstract void notifyPasswordMode(boolean z);

    public abstract void notifyShutDown();

    public abstract void onKeyguardStateChanged(boolean z);

    public abstract void onScreenTurnOff();

    public abstract void postRebootDelayed(long j, boolean z);

    public abstract void reportActivityBgstart(String str, String str2, String str3, String str4, String str5, boolean z, boolean z2, String str6);

    public abstract void reportAppStartDelay(int i, String str);

    public abstract void reportBackKeyTimeout(String str, String str2);

    public abstract void reportHomeActivityVisibleAndOnTop(ActivityRecord activityRecord);

    public abstract void reportImportantKey(KeyEvent keyEvent, KeyInterceptionInfo keyInterceptionInfo);

    public abstract void scheduleFwNpsInfo(FwNpsStatsInfo fwNpsStatsInfo);

    public abstract void scheduleFwNpsMetrics(ArrayList<FwNpsMetricsInfo> arrayList);

    public abstract void setActivityController(IActivityController iActivityController, boolean z);

    public abstract void setFocusedApps(int i, ActivityRecord activityRecord, ActivityRecord activityRecord2);

    public abstract void setFocusedDisplay(int i);

    public abstract void setFocusedWindow(int i, WindowState windowState, WindowState windowState2);

    public abstract void setRebootStatus(int i);

    public abstract void setUserIsMonkey(boolean z);

    public abstract boolean shouldDisablePilferPointers(String str);

    public abstract void showToast(String str);
}
