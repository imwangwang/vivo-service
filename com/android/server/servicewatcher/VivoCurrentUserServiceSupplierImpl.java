package com.android.server.servicewatcher;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.telephony.TelephonyManager;
import com.android.internal.content.PackageMonitor;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.location.VivoLocThread;
import com.android.server.servicewatcher.IVivoCurrentUserServiceSupplier;
import com.vivo.common.utils.VLog;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;

/* loaded from: classes.dex */
public class VivoCurrentUserServiceSupplierImpl implements IVivoCurrentUserServiceSupplier {
    private static final String AOSP_FUSD_NAME = "com.android.location.fused";
    private static final String DEMESTIC_NLP_NAME = "com.vivo.multinlp";
    private static final String FUSED_LOCATION_SERVICE_ACTION = "com.android.location.service.FusedLocationProvider";
    private static final String GMS_NLP_NAME = "com.google.android.gms";
    public static final String TAG = "VivoServiceWatcher";
    Handler mHandler;
    private boolean isOversea = "yes".equals(SystemProperties.get(ISystemPropKey.VERSION_OVERSEA, LcmProperty.DEFAULT_SYS_LOG_CTRL));
    private boolean mIsCurrentProductIsDPD = false;
    int mFakeMcc = -1;
    boolean mShouldBindGms = false;
    boolean mCurrentBindGms = false;
    IVivoCurrentUserServiceSupplier.Callback mCallback = null;
    Context mContext = null;
    String mOriginalPackageName = null;
    boolean mOriginalPackageNameInited = false;
    private volatile boolean mBroadcastRegistered = false;
    private boolean mGTSTest = false;
    private PackageMonitor mPackageMonitor = new AnonymousClass1();
    final BroadcastReceiver mVivoBroadcastReceiver = new AnonymousClass2();
    final IntentFilter mVivoIntentFilter = new IntentFilter();

    /* renamed from: com.android.server.servicewatcher.VivoCurrentUserServiceSupplierImpl$1, reason: invalid class name */
    class AnonymousClass1 extends PackageMonitor {
        AnonymousClass1() {
        }

        public boolean onPackageChanged(String packageName, int uid, String[] components) {
            return super.onPackageChanged(packageName, uid, components);
        }

        public void onPackageRemoved(String packageName, int uid) {
            super.onPackageRemoved(packageName, uid);
        }

        public void onPackageAdded(String packageName, int uid) {
            if (VivoCurrentUserServiceSupplierImpl.this.isOversea && packageName != null && (packageName.equals("com.android.preconditions.gts") || packageName.equals("com.google.android.permission.gts"))) {
                VLog.d("VivoServiceWatcher", "GTS pkg name:" + packageName);
                VivoCurrentUserServiceSupplierImpl.this.mGTSTest = true;
                if (VivoCurrentUserServiceSupplierImpl.this.mCallback != null && VivoCurrentUserServiceSupplierImpl.this.mHandler != null) {
                    VivoCurrentUserServiceSupplierImpl.this.mHandler.post(new Runnable() { // from class: com.android.server.servicewatcher.VivoCurrentUserServiceSupplierImpl$1$$ExternalSyntheticLambda0
                        @Override // java.lang.Runnable
                        public final void run() {
                            this.f$0.lambda$onPackageAdded$0();
                        }
                    });
                }
            }
            super.onPackageAdded(packageName, uid);
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onPackageAdded$0() {
            VivoCurrentUserServiceSupplierImpl.this.mCallback.onMccChanged();
        }
    }

    public VivoCurrentUserServiceSupplierImpl() {
        this.mHandler = null;
        this.mHandler = new Handler(VivoLocThread.getInstance().getLocationServiceLooper());
        this.mVivoIntentFilter.addAction("vivo.intent.action.USER_COUNTRY_CHANGE");
        this.mVivoIntentFilter.addAction("vivo.intent.action.VSNS_COUNTRY_CHANGE_DEBUG");
        this.mVivoIntentFilter.addAction("com.vivo.VSNS_SIM_CHANGED_DEBUG");
        this.mVivoIntentFilter.addAction("android.intent.action.SIM_STATE_CHANGED");
        this.mVivoIntentFilter.addAction("android.intent.action.ACTION_DEFAULT_DATA_SUBSCRIPTION_CHANGED");
    }

    /* renamed from: com.android.server.servicewatcher.VivoCurrentUserServiceSupplierImpl$2, reason: invalid class name */
    class AnonymousClass2 extends BroadcastReceiver {
        AnonymousClass2() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            try {
                String action = intent.getAction();
                VLog.d("VivoServiceWatcher", "received action:" + action);
                boolean needUpdateNlp = false;
                if ("vivo.intent.action.USER_COUNTRY_CHANGE".equals(action)) {
                    needUpdateNlp = true;
                } else if ("vivo.intent.action.VSNS_COUNTRY_CHANGE_DEBUG".equals(action)) {
                    boolean isInChina = intent.getBooleanExtra("isInChina", true);
                    boolean isFW = intent.getBooleanExtra("isFW", false);
                    VLog.d("VivoServiceWatcher", "VSNS_COUNTRY_CHANGE_DEBUG isInChina:" + isInChina + "  isFw:" + isFW);
                    if (isFW) {
                        if (isInChina) {
                            VivoCurrentUserServiceSupplierImpl.this.mFakeMcc = 1;
                        } else {
                            VivoCurrentUserServiceSupplierImpl.this.mFakeMcc = 0;
                        }
                        needUpdateNlp = true;
                    }
                } else if ("android.intent.action.SIM_STATE_CHANGED".equals(action) || "android.intent.action.ACTION_DEFAULT_DATA_SUBSCRIPTION_CHANGED".equals(action)) {
                    boolean oldShouldBindGms = VivoCurrentUserServiceSupplierImpl.this.mShouldBindGms;
                    VivoCurrentUserServiceSupplierImpl.this.checkShouldBindGms();
                    if (oldShouldBindGms != VivoCurrentUserServiceSupplierImpl.this.mShouldBindGms) {
                        needUpdateNlp = true;
                    }
                }
                if (needUpdateNlp && VivoCurrentUserServiceSupplierImpl.this.mCallback != null && VivoCurrentUserServiceSupplierImpl.this.mHandler != null) {
                    VivoCurrentUserServiceSupplierImpl.this.mHandler.post(new Runnable() { // from class: com.android.server.servicewatcher.VivoCurrentUserServiceSupplierImpl$2$$ExternalSyntheticLambda0
                        @Override // java.lang.Runnable
                        public final void run() {
                            this.f$0.lambda$onReceive$0();
                        }
                    });
                }
            } catch (Exception e) {
                VLog.e("VivoServiceWatcher", e.toString());
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onReceive$0() {
            VivoCurrentUserServiceSupplierImpl.this.mCallback.onMccChanged();
        }
    }

    public void registerMccChangedListener(IVivoCurrentUserServiceSupplier.Callback callback, Context context) {
        this.mCallback = callback;
        this.mContext = context;
        setupVivoReceiver();
    }

    public void updateNlpIntent(Intent intent) {
        String packageName = intent.getPackage();
        if (!this.mOriginalPackageNameInited) {
            this.mOriginalPackageName = packageName;
            String product = SystemProperties.get("ro.vivo.product.model", LcmProperty.DEFAULT_SYS_LOG_CTRL);
            this.mIsCurrentProductIsDPD = product.equals("DPD2221") || product.equals("DPD2106") || product.equals("DPD2307") || product.equals("DPD2305") || product.equals("DPD2329") || product.equals("DPD2350") || product.equals("DPD2345") || product.equals("DPD2429");
            this.mOriginalPackageNameInited = true;
        }
        checkShouldBindGms();
        if (this.mShouldBindGms && checkPackageExists(GMS_NLP_NAME)) {
            intent.setPackage(GMS_NLP_NAME);
            return;
        }
        if (!this.mShouldBindGms && FUSED_LOCATION_SERVICE_ACTION.equals(intent.getAction())) {
            intent.setPackage(AOSP_FUSD_NAME);
        } else if (!this.mShouldBindGms && checkPackageExists(DEMESTIC_NLP_NAME)) {
            intent.setPackage(DEMESTIC_NLP_NAME);
        } else {
            intent.setPackage(this.mOriginalPackageName);
        }
    }

    public Handler getVivoHandler() {
        return this.mHandler;
    }

    private void setupVivoReceiver() {
        if (this.mHandler != null && this.mContext != null) {
            this.mHandler.post(new Runnable() { // from class: com.android.server.servicewatcher.VivoCurrentUserServiceSupplierImpl$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$setupVivoReceiver$0();
                }
            });
            this.mPackageMonitor.register(this.mContext, this.mHandler.getLooper(), UserHandle.ALL, true);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setupVivoReceiver$0() {
        VLog.d("VivoServiceWatcher", "mBroadcastRegistered register " + (!this.mBroadcastRegistered) + " " + this);
        if (!this.mBroadcastRegistered) {
            this.mContext.registerReceiver(this.mVivoBroadcastReceiver, this.mVivoIntentFilter, 2);
            this.mBroadcastRegistered = true;
        }
    }

    public void unregisterMccChangedListener() {
        removeVivoReceiver();
    }

    private void removeVivoReceiver() {
        if (this.mPackageMonitor != null) {
            this.mPackageMonitor.unregister();
        }
        if (this.mContext != null && this.mVivoBroadcastReceiver != null && this.mHandler != null) {
            this.mHandler.post(new Runnable() { // from class: com.android.server.servicewatcher.VivoCurrentUserServiceSupplierImpl$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$removeVivoReceiver$1();
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$removeVivoReceiver$1() {
        VLog.d("VivoServiceWatcher", "mBroadcastRegistered unregister " + this.mBroadcastRegistered + " " + this);
        if (this.mBroadcastRegistered) {
            this.mContext.unregisterReceiver(this.mVivoBroadcastReceiver);
            this.mBroadcastRegistered = false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void checkShouldBindGms() {
        String mcc = SystemProperties.get("persist.radio.vivo.mcc", "");
        VLog.d("VivoServiceWatcher", "checkShouldBindGms-1 mcc:" + mcc + ", mFakeMcc:" + this.mFakeMcc + ", isOversea:" + this.isOversea);
        if (this.mFakeMcc == 0) {
            mcc = "560";
        } else if (this.mFakeMcc == 1) {
            mcc = "460";
        }
        if (this.isOversea) {
            if (isChineseMcc(mcc) && hasSimCard()) {
                this.mShouldBindGms = false;
            } else {
                this.mShouldBindGms = true;
            }
        } else {
            this.mShouldBindGms = false;
        }
        if (this.mGTSTest) {
            this.mShouldBindGms = true;
        }
        boolean existGms = checkPackageExists(GMS_NLP_NAME);
        boolean existVsns = checkPackageExists(DEMESTIC_NLP_NAME);
        if (this.mShouldBindGms && !existGms && existVsns) {
            this.mShouldBindGms = false;
        }
        if (!this.mShouldBindGms && existGms && !existVsns) {
            if (this.mIsCurrentProductIsDPD && this.mOriginalPackageName != null) {
                this.mShouldBindGms = false;
            } else {
                this.mShouldBindGms = true;
            }
        }
        VLog.d("VivoServiceWatcher", "checkShouldBindGms-2 mcc:" + mcc + ", mFakeMcc:" + this.mFakeMcc + ", isOversea:" + this.isOversea + ", mShouldBindGms:" + this.mShouldBindGms);
    }

    private boolean isChineseMcc(String mcc) {
        if (mcc == null || mcc.isEmpty()) {
            return true;
        }
        boolean is460 = mcc.startsWith("460");
        boolean is461 = mcc.startsWith("461");
        if (is460 || is461) {
            return true;
        }
        return false;
    }

    private boolean hasSimCard() {
        TelephonyManager tm = (TelephonyManager) this.mContext.getSystemService("phone");
        boolean res = true;
        if (tm != null) {
            try {
                int simState = tm.getSimState();
                if (simState == 1 || simState == 0) {
                    res = false;
                }
            } catch (Exception e) {
                VLog.e("VivoServiceWatcher", "Failed to get SIM State");
            }
        } else {
            res = false;
        }
        VLog.d("VivoServiceWatcher", "hasSimCard: " + res);
        return res;
    }

    /* JADX WARN: Removed duplicated region for block: B:14:0x0024  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private boolean checkPackageExists(java.lang.String r6) {
        /*
            r5 = this;
            r0 = 1
            r1 = 0
            if (r6 == 0) goto Lc
            boolean r2 = r6.isEmpty()
            if (r2 != 0) goto Lc
            r2 = r0
            goto Ld
        Lc:
            r2 = r1
        Ld:
            if (r2 == 0) goto L29
            android.content.Context r3 = r5.mContext     // Catch: java.lang.Exception -> L27
            android.content.pm.PackageManager r3 = r3.getPackageManager()     // Catch: java.lang.Exception -> L27
            android.content.pm.PackageInfo r3 = r3.getPackageInfo(r6, r1)     // Catch: java.lang.Exception -> L27
            java.lang.String r3 = r3.versionName     // Catch: java.lang.Exception -> L27
            if (r3 == 0) goto L24
            boolean r4 = r3.isEmpty()     // Catch: java.lang.Exception -> L27
            if (r4 != 0) goto L24
            goto L25
        L24:
            r0 = r1
        L25:
            r2 = r0
            goto L29
        L27:
            r0 = move-exception
            r2 = 0
        L29:
            java.lang.StringBuilder r0 = new java.lang.StringBuilder
            r0.<init>()
            java.lang.String r1 = "checkPackageExists "
            java.lang.StringBuilder r0 = r0.append(r1)
            java.lang.StringBuilder r0 = r0.append(r6)
            java.lang.String r1 = " "
            java.lang.StringBuilder r0 = r0.append(r1)
            java.lang.StringBuilder r0 = r0.append(r2)
            java.lang.String r0 = r0.toString()
            java.lang.String r1 = "VivoServiceWatcher"
            com.vivo.common.utils.VLog.d(r1, r0)
            return r2
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.servicewatcher.VivoCurrentUserServiceSupplierImpl.checkPackageExists(java.lang.String):boolean");
    }
}
