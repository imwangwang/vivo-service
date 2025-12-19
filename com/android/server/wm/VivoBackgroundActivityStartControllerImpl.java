package com.android.server.wm;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.ComponentInfo;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoBackgroundActivityStartControllerImpl implements IVivoBackgroundActivityStartController {
    static final String TAG = "VivoBackgroundActivityStartControllerImpl";
    public static final int TYPE_MOVE_TASK = -2;
    private final Context mContext;
    private final ActivityTaskManagerService mVivoService;
    private final ActivityTaskSupervisor mVivoSupervisor;
    private final BackgroundActivityStartController mbasc;

    public VivoBackgroundActivityStartControllerImpl(BackgroundActivityStartController basc, ActivityTaskManagerService service, ActivityTaskSupervisor supervisor, Context ctx) {
        if (basc == null) {
            VSlog.i(TAG, "container is " + basc);
        }
        this.mContext = ctx;
        this.mbasc = basc;
        this.mVivoService = service;
        this.mVivoSupervisor = supervisor;
    }

    public boolean shouldPreventBlackActivityStart(WindowProcessController callerProcessController, String callerPackage, ComponentName cpn, int callerPid, int callerUid, int realCallingUid) {
        ComponentInfo bringupSide = new ComponentInfo();
        if (cpn != null) {
            bringupSide.packageName = cpn.getPackageName();
            bringupSide.name = cpn.getClassName();
        }
        hasLaunchingActivity(callerProcessController);
        return false;
    }

    private boolean hasLaunchingActivity(WindowProcessController callerApp) {
        if (callerApp != null) {
            return callerApp.isInterestingToUser();
        }
        return false;
    }
}
