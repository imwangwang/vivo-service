package com.vivo.services.vpivot;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.IntentFilter;
import com.vivo.services.vpivot.utils.PivotConstant;

/* loaded from: classes.dex */
public class PivotBroadcastReceiver extends BroadcastReceiver {
    private static final String ACTION_BOOT_COMPLETED_5 = "vivo.intent.action.BOOT_COMPLETED_5";
    private static final String ACTION_CLOSE_CAMERA = "com.android.camera.ACTION_CLOSE_CAMERA";
    private static final String ACTION_OPEN_CAMERA = "com.android.camera.ACTION_OPEN_CAMERA";
    private static final String ACTION_PACKAGE_FREEZE = "vivo.intent.action.PACKAGE_FREEZE";
    private static final String ACTION_PACKAGE_UNFREEZE = "vivo.intent.action.PACKAGE_UNFREEZE";
    private static final String ACTION_START_PREVIEW = "com.android.camera.ACTION_START_PREVIEW";
    private static final String ACTION_SUPER_POWER_STATUS = "intent.action.super_power_save_send";
    private static final String TAG = "VP_BR";
    private IntentFilter mCameraFilter;
    private IntentFilter mCommonFilter;
    private Context mContext;
    private Boolean mFirstScreenONFlag = true;
    private IntentFilter mPackageFilter;

    public PivotBroadcastReceiver(Context context) {
        this.mContext = context;
        createCommonFilter();
        createPackageFilter();
        createCameraFilter();
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:41:0x008b  */
    @Override // android.content.BroadcastReceiver
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void onReceive(android.content.Context r12, android.content.Intent r13) {
        /*
            Method dump skipped, instructions count: 696
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.vpivot.PivotBroadcastReceiver.onReceive(android.content.Context, android.content.Intent):void");
    }

    private void createCommonFilter() {
        this.mCommonFilter = new IntentFilter();
        this.mCommonFilter.addAction("android.intent.action.SCREEN_ON");
        this.mCommonFilter.addAction("android.intent.action.SCREEN_OFF");
        this.mCommonFilter.addAction("android.intent.action.USER_PRESENT");
        this.mCommonFilter.addAction("android.intent.action.ACTION_POWER_CONNECTED");
        this.mCommonFilter.addAction("android.intent.action.ACTION_POWER_DISCONNECTED");
        this.mCommonFilter.addAction("intent.action.super_power_save_send");
        this.mCommonFilter.addAction(ACTION_PACKAGE_FREEZE);
        this.mCommonFilter.addAction(ACTION_BOOT_COMPLETED_5);
        this.mCommonFilter.addAction("android.intent.action.BATTERY_CHANGED");
    }

    private void createCameraFilter() {
        this.mCameraFilter = new IntentFilter();
        if (PivotConstant.mUseVmet == 1 || PivotConstant.isSupportZcacheV2()) {
            this.mCameraFilter.addAction("android.intent.action.CAMERA_BUTTON");
            this.mCameraFilter.addAction("com.android.camera.ACTION_OPEN_CAMERA");
            this.mCameraFilter.addAction("com.android.camera.ACTION_CLOSE_CAMERA");
            this.mCameraFilter.addAction(ACTION_START_PREVIEW);
        }
    }

    private void createPackageFilter() {
        this.mPackageFilter = new IntentFilter();
        this.mPackageFilter.addAction("android.intent.action.PACKAGE_ADDED");
        this.mPackageFilter.addAction("android.intent.action.PACKAGE_REMOVED");
        this.mPackageFilter.addDataScheme("package");
    }

    public IntentFilter getCommonFilter() {
        return this.mCommonFilter;
    }

    public IntentFilter getPackageFilter() {
        return this.mPackageFilter;
    }

    public IntentFilter getCameraFilter() {
        return this.mCameraFilter;
    }
}
