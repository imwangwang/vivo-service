package com.vivo.services.vgc.cbs;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.PackageManagerInternal;
import android.os.Binder;
import android.os.Bundle;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.telephony.SubscriptionManager;
import android.telephony.TelephonyManager;
import android.text.TextUtils;
import android.util.ArrayMap;
import com.android.internal.telephony.ITelephony;
import com.android.server.LocalServices;
import com.vivo.framework.vgc.VivoCbsManager;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.Map;
import vendor.mediatek.hardware.gpuserv.ICodeEnum;
import vivo.app.vgc.IVgcCallback;
import vivo.util.VSlog;

/* loaded from: classes.dex */
class MiscHelper {
    public static final String COTA_MAP_KEY = "map_key";
    public static final String DEFAULT_MAPKEY = "0";
    public static final String EXTRA_DEFAULT_DATA_SUBSCRIPTION = "default_data_subscription";
    private static final String TAG = CbsUtils.TAG;
    private final String ACTION_START_COTA = "com.vivo.cota.START_COTA_SERVICE";
    private final String PACKAGE_NAME_COTA = "com.vivo.cota";
    private final VivoCbsServiceImpl mCbsService;
    private Context mContext;
    private IVgcCallback mCotaInstallCallback;
    private int mCotaInstallPkgTotalNum;
    private ArrayMap<String, Bundle> mCotaInstallResult;
    private boolean mCotaInstallWithReplace;
    private int mCotaInstalledPkgNum;
    private boolean mCotaWithReboot;
    private boolean mPMSInstalling;
    private int mStartCotaCount;
    private int mStartCotaPhoneId;

    MiscHelper(Context context, VivoCbsServiceImpl cbsService) {
        this.mContext = context;
        this.mCbsService = cbsService;
        if (this.mCbsService.getCurrentState() == 4) {
            this.mCbsService.setCurrentState(1);
        } else if (this.mCbsService.getCurrentState() == 6) {
            this.mCbsService.setCurrentState(7);
        }
        this.mCotaInstallPkgTotalNum = 0;
        this.mCotaInstallWithReplace = false;
        this.mPMSInstalling = false;
    }

    private Intent getCotaIntent() {
        Intent intent = new Intent();
        intent.setAction("com.vivo.cota.START_COTA_SERVICE");
        intent.setPackage("com.vivo.cota");
        return intent;
    }

    public void startCotaService() {
        int defDataSubId = SubscriptionManager.getDefaultDataSubscriptionId();
        this.mStartCotaCount = 1;
        this.mStartCotaPhoneId = SubscriptionManager.getPhoneId(defDataSubId);
        startCotaServiceImpl();
    }

    private void startCotaServiceByNextPhoneIdOrNot() {
        this.mStartCotaCount++;
        this.mStartCotaPhoneId = CbsUtils.getNextPhoneId(this.mStartCotaPhoneId);
        int subId = getSubId(this.mContext, this.mStartCotaPhoneId);
        boolean start = SubscriptionManager.isValidSubscriptionId(subId) && this.mStartCotaCount <= TelephonyManager.getDefault().getSimCount();
        if (start) {
            startCotaServiceImpl();
        }
    }

    private void startCotaServiceImpl() {
        VSlog.d(TAG, "startCotaServiceImpl mStartCotaCount=" + this.mStartCotaCount + ", mStartCotaPhoneId=" + this.mStartCotaPhoneId);
        CbsSimInfo mapSimInfo = new CbsSimInfo();
        if (this.mCbsService.getCurrentState() >= 5 || this.mStartCotaCount > TelephonyManager.getDefault().getSimCount()) {
            return;
        }
        int i = this.mStartCotaCount;
        while (true) {
            if (i > TelephonyManager.getDefault().getSimCount()) {
                break;
            }
            int subId = getSubId(this.mContext, this.mStartCotaPhoneId);
            CbsSimInfo currSimInfo = getCbsSimInfo(this.mContext, subId, 1);
            mapSimInfo = this.mCbsService.getMapSimInfo(currSimInfo);
            if (CbsUtils.DEBUG) {
                VSlog.d(TAG, "mStartCotaCount=" + this.mStartCotaCount + ", mStartCotaPhoneId=" + this.mStartCotaPhoneId + ", subId=" + subId + ", mapkey=" + mapSimInfo.getMapKey());
            }
            if (mapSimInfo != null && !TextUtils.isEmpty(mapSimInfo.getMapKey())) {
                break;
            }
            this.mStartCotaPhoneId = CbsUtils.getNextPhoneId(this.mStartCotaPhoneId);
            this.mStartCotaCount++;
            i++;
        }
        String mapkey = TextUtils.isEmpty(mapSimInfo.getMapKey()) ? "0" : mapSimInfo.getMapKey();
        Intent intent = getCotaIntent();
        intent.putExtra("map_key", mapkey);
        intent.putExtra(EXTRA_DEFAULT_DATA_SUBSCRIPTION, this.mStartCotaCount == 1);
        this.mCbsService.updateSimInfo(mapSimInfo);
        this.mCbsService.setCurrentState(4);
        if (CbsUtils.DEBUG) {
            VSlog.d(TAG, "startCotaService with mapkey=" + mapkey);
        }
        try {
            this.mContext.startServiceAsUser(intent, UserHandle.OWNER);
        } catch (Throwable e) {
            if (CbsUtils.DEBUG) {
                VSlog.e(TAG, "startServiceAsUser fail");
            }
            e.printStackTrace();
        }
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    public synchronized void handleCotaSetParam(Bundle bundle) {
        char c;
        String invokerPkg = this.mContext.getPackageManager().getNameForUid(Binder.getCallingUid());
        if (bundle != null && bundle.containsKey("COTA_STATE") && "com.vivo.cota".equals(invokerPkg)) {
            int defDataSubId = SubscriptionManager.getDefaultDataSubscriptionId();
            SubscriptionManager.getPhoneId(defDataSubId);
            String cotaState = bundle.getString("COTA_STATE", "COTA_STATE_NO_RESOURCE");
            switch (cotaState.hashCode()) {
                case -732460184:
                    if (cotaState.equals("COTA_STATE_DOWNLOAD_COMPLETED")) {
                        c = 2;
                        break;
                    }
                    c = 65535;
                    break;
                case -691500185:
                    if (cotaState.equals("COTA_STATE_HAS_RESOURCE")) {
                        c = 0;
                        break;
                    }
                    c = 65535;
                    break;
                case 1617689368:
                    if (!cotaState.equals("COTA_STATE_NO_RESOURCE")) {
                        c = 65535;
                        break;
                    } else {
                        c = 1;
                        break;
                    }
                default:
                    c = 65535;
                    break;
            }
            switch (c) {
                case 0:
                    this.mCbsService.writeUpdatedSettings(false);
                    this.mCbsService.setCurrentState(5);
                    return;
                case 1:
                    startCotaServiceByNextPhoneIdOrNot();
                    this.mPMSInstalling = false;
                    return;
                case 2:
                    if (this.mPMSInstalling) {
                        VSlog.w(TAG, "PMS installing ignore this operate");
                        return;
                    }
                    this.mCbsService.setCurrentState(7);
                    this.mCbsService.writeUpdatedSettings(true);
                    this.mCbsService.vgcUpdate();
                    this.mCotaWithReboot = bundle.getBoolean("reboot", false);
                    this.mCotaInstallWithReplace = bundle.getBoolean("replace", false);
                    this.mCotaInstallPkgTotalNum = bundle.getInt("pkg_number", 0);
                    this.mCotaInstallCallback = IVgcCallback.Stub.asInterface(bundle.getBinder("callback_obj"));
                    this.mCotaInstallResult = new ArrayMap<>();
                    if (CbsUtils.DEBUG) {
                        VSlog.d(TAG, "mCotaWithReboot=" + this.mCotaWithReboot + ",mCotaInstallWithReplace=" + this.mCotaInstallWithReplace + ",mCotaInstallPkgTotalNum=" + this.mCotaInstallPkgTotalNum);
                    }
                    if (this.mCotaInstallPkgTotalNum == 0) {
                        this.mCbsService.saveImmediately();
                        if (!this.mCotaWithReboot) {
                            this.mCbsService.sendCBSBroadcast();
                        }
                    } else {
                        this.mPMSInstalling = true;
                        PackageManagerInternal packageManagerInt = (PackageManagerInternal) LocalServices.getService(PackageManagerInternal.class);
                        try {
                            Method installVgcCotaApp = PackageManagerInternal.class.getDeclaredMethod("installVgcCotaApp", Boolean.TYPE, Runnable.class);
                            installVgcCotaApp.setAccessible(true);
                            installVgcCotaApp.invoke(packageManagerInt, false, new Runnable() { // from class: com.vivo.services.vgc.cbs.MiscHelper.1
                                @Override // java.lang.Runnable
                                public void run() {
                                    MiscHelper.this.handleCotaInstallFinish(true);
                                }
                            });
                        } catch (Exception e) {
                            if (CbsUtils.DEBUG) {
                                VSlog.d(TAG, "reflect invoke installVgcCotaApp exception");
                                e.printStackTrace();
                            }
                        }
                    }
                    return;
                default:
                    return;
            }
        }
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:15:0x0054  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public synchronized android.os.Bundle handleCotaGetParam(android.os.Bundle r9) {
        /*
            r8 = this;
            monitor-enter(r8)
            boolean r0 = com.vivo.services.vgc.cbs.CbsUtils.DEBUG     // Catch: java.lang.Throwable -> Laa
            if (r0 == 0) goto L1e
            java.lang.String r0 = com.vivo.services.vgc.cbs.MiscHelper.TAG     // Catch: java.lang.Throwable -> Laa
            java.lang.StringBuilder r1 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> Laa
            r1.<init>()     // Catch: java.lang.Throwable -> Laa
            java.lang.String r2 = "handleCotaGetParam bundle="
            java.lang.StringBuilder r1 = r1.append(r2)     // Catch: java.lang.Throwable -> Laa
            java.lang.StringBuilder r1 = r1.append(r9)     // Catch: java.lang.Throwable -> Laa
            java.lang.String r1 = r1.toString()     // Catch: java.lang.Throwable -> Laa
            vivo.util.VSlog.d(r0, r1)     // Catch: java.lang.Throwable -> Laa
        L1e:
            android.os.Bundle r0 = new android.os.Bundle     // Catch: java.lang.Throwable -> Laa
            r0.<init>()     // Catch: java.lang.Throwable -> Laa
            android.content.Context r1 = r8.mContext     // Catch: java.lang.Throwable -> Laa
            android.content.pm.PackageManager r1 = r1.getPackageManager()     // Catch: java.lang.Throwable -> Laa
            int r2 = android.os.Binder.getCallingUid()     // Catch: java.lang.Throwable -> Laa
            java.lang.String r1 = r1.getNameForUid(r2)     // Catch: java.lang.Throwable -> Laa
            if (r9 == 0) goto La8
            java.lang.String r2 = "key"
            boolean r2 = r9.containsKey(r2)     // Catch: java.lang.Throwable -> Laa
            if (r2 == 0) goto La8
            java.lang.String r2 = "com.vivo.cota"
            boolean r2 = r2.equals(r1)     // Catch: java.lang.Throwable -> Laa
            if (r2 != 0) goto L45
            goto La8
        L45:
            java.lang.String r2 = "key"
            java.lang.String r2 = r9.getString(r2)     // Catch: java.lang.Throwable -> Laa
            int r3 = r2.hashCode()     // Catch: java.lang.Throwable -> Laa
            r4 = 1
            switch(r3) {
                case -134402520: goto L60;
                case 1179789685: goto L55;
                default: goto L54;
            }     // Catch: java.lang.Throwable -> Laa
        L54:
            goto L6b
        L55:
            java.lang.String r3 = "trigger_map_key"
            boolean r3 = r2.equals(r3)     // Catch: java.lang.Throwable -> Laa
            if (r3 == 0) goto L54
            r3 = r4
            goto L6c
        L60:
            java.lang.String r3 = "defaultdata_map_key"
            boolean r3 = r2.equals(r3)     // Catch: java.lang.Throwable -> Laa
            if (r3 == 0) goto L54
            r3 = 0
            goto L6c
        L6b:
            r3 = -1
        L6c:
            switch(r3) {
                case 0: goto L7f;
                case 1: goto L70;
                default: goto L6f;
            }     // Catch: java.lang.Throwable -> Laa
        L6f:
            goto La6
        L70:
            com.vivo.services.vgc.cbs.VivoCbsServiceImpl r3 = r8.mCbsService     // Catch: java.lang.Throwable -> Laa
            java.lang.String r4 = "map_key"
            java.lang.String r5 = "NA"
            java.lang.String r3 = r3.getSettingPropValue(r4, r5)     // Catch: java.lang.Throwable -> Laa
            r0.putString(r2, r3)     // Catch: java.lang.Throwable -> Laa
            goto La6
        L7f:
            java.lang.String r3 = "NA"
            int r5 = android.telephony.SubscriptionManager.getDefaultDataSubscriptionId()     // Catch: java.lang.Throwable -> Laa
            android.content.Context r6 = r8.mContext     // Catch: java.lang.Throwable -> Laa
            com.vivo.services.vgc.cbs.CbsSimInfo r4 = getCbsSimInfo(r6, r5, r4)     // Catch: java.lang.Throwable -> Laa
            com.vivo.services.vgc.cbs.VivoCbsServiceImpl r6 = r8.mCbsService     // Catch: java.lang.Throwable -> Laa
            com.vivo.services.vgc.cbs.CbsSimInfo r6 = r6.getMapSimInfo(r4)     // Catch: java.lang.Throwable -> Laa
            if (r6 == 0) goto La2
            java.lang.String r7 = r6.getMapKey()     // Catch: java.lang.Throwable -> Laa
            boolean r7 = android.text.TextUtils.isEmpty(r7)     // Catch: java.lang.Throwable -> Laa
            if (r7 != 0) goto La2
            java.lang.String r7 = r6.getMapKey()     // Catch: java.lang.Throwable -> Laa
            r3 = r7
        La2:
            r0.putString(r2, r3)     // Catch: java.lang.Throwable -> Laa
        La6:
            monitor-exit(r8)
            return r0
        La8:
            monitor-exit(r8)
            return r0
        Laa:
            r9 = move-exception
            monitor-exit(r8)
            throw r9
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.vgc.cbs.MiscHelper.handleCotaGetParam(android.os.Bundle):android.os.Bundle");
    }

    public synchronized void handlePMSSetParam(Bundle bundle) {
        if (CbsUtils.DEBUG) {
            VSlog.d(TAG, "handlePMSSetParam bundle=" + bundle);
        }
        if (Binder.getCallingUid() == 1000 && this.mCotaInstallResult != null && bundle != null && bundle.containsKey("result") && bundle.containsKey("path") && bundle.containsKey("pkg")) {
            this.mCotaInstallResult.put(bundle.getString("path"), bundle);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Removed duplicated region for block: B:29:0x00bc A[Catch: all -> 0x00cb, TryCatch #1 {, blocks: (B:3:0x0001, B:5:0x0005, B:6:0x001e, B:9:0x0024, B:13:0x002e, B:15:0x0032, B:24:0x0098, B:26:0x009c, B:27:0x00b8, B:29:0x00bc, B:30:0x00c1, B:17:0x0044, B:18:0x004e, B:20:0x0054, B:21:0x007f), top: B:38:0x0001, inners: #0 }] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public synchronized void handleCotaInstallFinish(boolean r11) {
        /*
            r10 = this;
            monitor-enter(r10)
            boolean r0 = com.vivo.services.vgc.cbs.CbsUtils.DEBUG     // Catch: java.lang.Throwable -> Lcb
            if (r0 == 0) goto L1e
            java.lang.String r0 = com.vivo.services.vgc.cbs.MiscHelper.TAG     // Catch: java.lang.Throwable -> Lcb
            java.lang.StringBuilder r1 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> Lcb
            r1.<init>()     // Catch: java.lang.Throwable -> Lcb
            java.lang.String r2 = "handleCotaInstallFinish reInstall="
            java.lang.StringBuilder r1 = r1.append(r2)     // Catch: java.lang.Throwable -> Lcb
            java.lang.StringBuilder r1 = r1.append(r11)     // Catch: java.lang.Throwable -> Lcb
            java.lang.String r1 = r1.toString()     // Catch: java.lang.Throwable -> Lcb
            vivo.util.VSlog.d(r0, r1)     // Catch: java.lang.Throwable -> Lcb
        L1e:
            boolean r0 = r10.mCotaInstallWithReplace     // Catch: java.lang.Throwable -> Lcb
            if (r0 == 0) goto L2e
            if (r11 == 0) goto L2e
            android.util.ArrayMap<java.lang.String, android.os.Bundle> r0 = r10.mCotaInstallResult     // Catch: java.lang.Throwable -> Lcb
            boolean r0 = r10.reInstallOrNot(r0)     // Catch: java.lang.Throwable -> Lcb
            if (r0 == 0) goto L2e
            monitor-exit(r10)
            return
        L2e:
            vivo.app.vgc.IVgcCallback r0 = r10.mCotaInstallCallback     // Catch: java.lang.Throwable -> Lcb
            if (r0 == 0) goto Lb8
            android.os.Bundle r0 = new android.os.Bundle     // Catch: java.lang.Throwable -> Lcb
            r0.<init>()     // Catch: java.lang.Throwable -> Lcb
            android.util.ArrayMap<java.lang.String, android.os.Bundle> r1 = r10.mCotaInstallResult     // Catch: java.lang.Throwable -> Lcb
            int r1 = r1.size()     // Catch: java.lang.Throwable -> Lcb
            java.lang.String[] r2 = new java.lang.String[r1]     // Catch: java.lang.Throwable -> Lcb
            java.lang.String[] r3 = new java.lang.String[r1]     // Catch: java.lang.Throwable -> Lcb
            int[] r4 = new int[r1]     // Catch: java.lang.Throwable -> Lcb
            r5 = 0
            android.util.ArrayMap<java.lang.String, android.os.Bundle> r6 = r10.mCotaInstallResult     // Catch: java.lang.Throwable -> L97
            java.util.Set r6 = r6.entrySet()     // Catch: java.lang.Throwable -> L97
            java.util.Iterator r6 = r6.iterator()     // Catch: java.lang.Throwable -> L97
        L4e:
            boolean r7 = r6.hasNext()     // Catch: java.lang.Throwable -> L97
            if (r7 == 0) goto L7f
            java.lang.Object r7 = r6.next()     // Catch: java.lang.Throwable -> L97
            java.util.Map$Entry r7 = (java.util.Map.Entry) r7     // Catch: java.lang.Throwable -> L97
            java.lang.Object r7 = r7.getValue()     // Catch: java.lang.Throwable -> L97
            android.os.Bundle r7 = (android.os.Bundle) r7     // Catch: java.lang.Throwable -> L97
            java.lang.String r8 = "pkg"
            java.lang.String r8 = r7.getString(r8)     // Catch: java.lang.Throwable -> L97
            r2[r5] = r8     // Catch: java.lang.Throwable -> L97
            java.lang.String r8 = "path"
            java.lang.String r8 = r7.getString(r8)     // Catch: java.lang.Throwable -> L97
            r3[r5] = r8     // Catch: java.lang.Throwable -> L97
            java.lang.String r8 = "result"
            int r8 = r7.getInt(r8)     // Catch: java.lang.Throwable -> L97
            r4[r5] = r8     // Catch: java.lang.Throwable -> L97
            int r5 = r5 + 1
            goto L4e
        L7f:
            java.lang.String r6 = "map_name_set"
            r0.putStringArray(r6, r3)     // Catch: java.lang.Throwable -> L97
            java.lang.String r6 = "map_value_set"
            r0.putIntArray(r6, r4)     // Catch: java.lang.Throwable -> L97
            java.lang.String r6 = "pkg"
            r0.putStringArray(r6, r2)     // Catch: java.lang.Throwable -> L97
            vivo.app.vgc.IVgcCallback r6 = r10.mCotaInstallCallback     // Catch: java.lang.Throwable -> L97
            r6.onCallback(r0)     // Catch: java.lang.Throwable -> L97
            goto Lb8
        L97:
            r6 = move-exception
            boolean r7 = com.vivo.services.vgc.cbs.CbsUtils.DEBUG     // Catch: java.lang.Throwable -> Lcb
            if (r7 == 0) goto Lb8
            java.lang.String r7 = com.vivo.services.vgc.cbs.MiscHelper.TAG     // Catch: java.lang.Throwable -> Lcb
            java.lang.StringBuilder r8 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> Lcb
            r8.<init>()     // Catch: java.lang.Throwable -> Lcb
            java.lang.String r9 = "handleCotaInstallFinish error, reply="
            java.lang.StringBuilder r8 = r8.append(r9)     // Catch: java.lang.Throwable -> Lcb
            java.lang.StringBuilder r8 = r8.append(r0)     // Catch: java.lang.Throwable -> Lcb
            java.lang.String r8 = r8.toString()     // Catch: java.lang.Throwable -> Lcb
            vivo.util.VSlog.e(r7, r8)     // Catch: java.lang.Throwable -> Lcb
            r6.printStackTrace()     // Catch: java.lang.Throwable -> Lcb
        Lb8:
            boolean r0 = r10.mCotaWithReboot     // Catch: java.lang.Throwable -> Lcb
            if (r0 != 0) goto Lc1
            com.vivo.services.vgc.cbs.VivoCbsServiceImpl r0 = r10.mCbsService     // Catch: java.lang.Throwable -> Lcb
            r0.sendCBSBroadcast()     // Catch: java.lang.Throwable -> Lcb
        Lc1:
            android.util.ArrayMap<java.lang.String, android.os.Bundle> r0 = r10.mCotaInstallResult     // Catch: java.lang.Throwable -> Lcb
            r0.clear()     // Catch: java.lang.Throwable -> Lcb
            r0 = 0
            r10.mPMSInstalling = r0     // Catch: java.lang.Throwable -> Lcb
            monitor-exit(r10)
            return
        Lcb:
            r11 = move-exception
            monitor-exit(r10)
            throw r11
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.vgc.cbs.MiscHelper.handleCotaInstallFinish(boolean):void");
    }

    private boolean reInstallOrNot(ArrayMap<String, Bundle> list) throws IllegalAccessException, NoSuchMethodException, SecurityException, IllegalArgumentException, InvocationTargetException {
        ArrayList<String> reInstallList = new ArrayList<>();
        PackageManagerInternal packageManagerInt = (PackageManagerInternal) LocalServices.getService(PackageManagerInternal.class);
        PackageManager packageManager = this.mContext.getPackageManager();
        Iterator<Map.Entry<String, Bundle>> it = list.entrySet().iterator();
        while (it.hasNext()) {
            Bundle b = it.next().getValue();
            int installResult = b.getInt("result", 0);
            if (installResult <= -100 && installResult >= -109) {
                installResult = -100;
            }
            switch (installResult) {
                case -100:
                case -28:
                case -20:
                case -19:
                case -18:
                case -17:
                case -16:
                case -15:
                case -14:
                case -13:
                case -12:
                case -11:
                case ICodeEnum.ERROR_LICENSE_OUTDATED /* -10 */:
                case ICodeEnum.ERROR_LICENSE_VERIFY /* -9 */:
                case ICodeEnum.ERROR_UNINITIALIZED /* -6 */:
                case ICodeEnum.ERROR_OUT_OF_MEMORY /* -4 */:
                case -2:
                case -1:
                case 1:
                    break;
                case -27:
                case -26:
                case -25:
                case -24:
                case -23:
                case -22:
                case -21:
                case ICodeEnum.ERROR_SERVICE_NA /* -8 */:
                case ICodeEnum.ERROR_NOT_SUPPORT /* -7 */:
                case ICodeEnum.ERROR_LACK_OF_DATA /* -5 */:
                    try {
                        packageManager.deletePackageAsUser(b.getString("pkg"), null, 0, UserHandle.myUserId());
                        reInstallList.add(b.getString("path"));
                        break;
                    } catch (Throwable e) {
                        reInstallList.remove(b.getString("path"));
                        if (!CbsUtils.DEBUG) {
                            break;
                        } else {
                            e.printStackTrace();
                            break;
                        }
                    }
                default:
                    if (CbsUtils.DEBUG) {
                        VSlog.d(TAG, "reInstallOrNot unkown result=" + installResult);
                    }
                    reInstallList.add(b.getString("path"));
                    break;
            }
        }
        if (CbsUtils.DEBUG) {
            VSlog.d(TAG, "reInstallOrNot reInstallList.size()=" + reInstallList.size());
        }
        if (reInstallList.size() > 0) {
            try {
                Method reInstallCotaApps = PackageManagerInternal.class.getDeclaredMethod("reInstallCotaApps", ArrayList.class, Runnable.class);
                reInstallCotaApps.setAccessible(true);
                reInstallCotaApps.invoke(packageManagerInt, reInstallList, new Runnable() { // from class: com.vivo.services.vgc.cbs.MiscHelper.2
                    @Override // java.lang.Runnable
                    public void run() {
                        MiscHelper.this.handleCotaInstallFinish(false);
                    }
                });
            } catch (Exception e2) {
                if (CbsUtils.DEBUG) {
                    VSlog.d(TAG, "reflect invoke reInstallCotaApps exception");
                    e2.printStackTrace();
                }
            }
        }
        return reInstallList.size() > 0;
    }

    public static CbsSimInfo getCbsSimInfo(Context context, int subId, int mode) {
        int mainCard = 1;
        String imsi = "";
        String iccid = "";
        if (mode == 1) {
            if (subId == -1) {
                return new CbsSimInfo("", "", "", "", "", "");
            }
            TelephonyManager telephonyManager = (TelephonyManager) context.getSystemService("phone");
            mainCard = SubscriptionManager.getPhoneId(subId) + 1;
            String iccid2 = telephonyManager.getSimSerialNumber(subId);
            String imsi2 = telephonyManager.getSubscriberId(subId);
            iccid = iccid2 == null ? "" : iccid2;
            imsi = imsi2 != null ? imsi2 : "";
        } else if (mode == 0) {
            mainCard = 1;
            iccid = SystemProperties.get("persist.radio.sim1.iccid", "");
            imsi = SystemProperties.get("persist.radio.sim1.imsi", "");
        }
        String spn = VivoCbsManager.getSpnFromProperty(mode, mainCard);
        String mccmnc = VivoCbsManager.getMccMncFromProperty(mode, mainCard);
        String gid1 = VivoCbsManager.getGid1FromProperty(mode, mainCard);
        CbsSimInfo info = new CbsSimInfo(mccmnc, gid1, "", spn, iccid, imsi);
        return info;
    }

    public static int getSubId(Context context, int phoneId) {
        int[] subIds;
        SubscriptionManager subscriptionManager = (SubscriptionManager) context.getSystemService("telephony_subscription_service");
        if (subscriptionManager == null || (subIds = subscriptionManager.getSubscriptionIds(phoneId)) == null || subIds.length == 0) {
            return -1;
        }
        return subIds[0];
    }

    public static int getSubscriptionCarrierId(Context context, int phoneId) {
        try {
            ITelephony service = ITelephony.Stub.asInterface(ServiceManager.getService("phone"));
            if (service != null) {
                return service.getSubscriptionCarrierId(getSubId(context, phoneId));
            }
            return -1;
        } catch (RemoteException e) {
            return -1;
        }
    }

    public static int getSubscriptionCarrierIdBySubId(Context context, int subId) {
        try {
            ITelephony service = ITelephony.Stub.asInterface(ServiceManager.getService("phone"));
            if (service != null) {
                return service.getSubscriptionCarrierId(subId);
            }
            return -1;
        } catch (RemoteException e) {
            return -1;
        }
    }

    public static int getSimSpecificCarrierId(Context context, int phoneId) {
        try {
            ITelephony service = ITelephony.Stub.asInterface(ServiceManager.getService("phone"));
            if (service != null) {
                return service.getSubscriptionSpecificCarrierId(getSubId(context, phoneId));
            }
            return -1;
        } catch (RemoteException e) {
            return -1;
        }
    }

    public String getSimCarrierIdName(Context context, int phoneId) {
        CharSequence name;
        try {
            ITelephony service = ITelephony.Stub.asInterface(ServiceManager.getService("phone"));
            if (service == null || (name = service.getSubscriptionCarrierName(getSubId(context, phoneId))) == null) {
                return null;
            }
            return name.toString();
        } catch (RemoteException e) {
        }
        return null;
    }
}
