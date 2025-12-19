package com.vivo.services.aod;

import android.content.Context;
import android.graphics.Bitmap;
import android.os.Binder;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Message;
import android.os.Parcel;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.os.SystemProperties;
import android.os.UEventObserver;
import android.text.TextUtils;
import android.util.FtFeature;
import android.util.Log;
import com.android.internal.util.DumpUtils;
import com.android.server.SystemService;
import com.android.server.SystemServiceManager;
import com.vivo.aod.IAodListener;
import com.vivo.aod.IAodManager;
import com.vivo.services.aod.Constants;
import com.vivo.services.aod.DebugConfig;
import com.vivo.services.aod.device.LogicalStorage;
import com.vivo.services.aod.graphics.Metadata;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.List;
import java.util.function.BiConsumer;
import org.json.JSONException;
import org.json.JSONObject;

/* loaded from: classes.dex */
public class AodManagerService extends IAodManager.Stub implements Handler.Callback {
    private static final String ISURFACECOMPOSER = "android.ui.ISurfaceComposer";
    private static final int MSG_AOD_READY = 3;
    private static final int MSG_AOD_STATE = 4;
    private static final int MSG_SET_BRIGHTNESS = 2;
    private static final int MSG_SET_CONFIG = 1;
    private static final String SURFACEFLINGER = "SurfaceFlinger";
    private static final String TAG = "AOD#Service";
    private static final int TRANSACTION_ADSP_WAKEUP = 120055;
    private static final Object mGlobalLock = new Object();
    private boolean mBootFinished;
    private int mBootPhase;
    private final Context mContext;
    private boolean mEnabled;
    private IBinder mSFlinger = null;
    private final UEventObserver mAodObserver = new AnonymousClass1();
    private final Handler mHandler = new Handler(this);

    public static final class Lifecycle extends SystemService {
        private final AodManagerService mService;

        public Lifecycle(Context context) {
            super(context);
            this.mService = new AodManagerService(context);
        }

        public static void startService(SystemServiceManager ssm) {
            if (FtFeature.isFeatureSupport("vivo.software.adspAod")) {
                ssm.startService(Lifecycle.class);
            } else {
                Log.w(AodManagerService.TAG, "adsp not unsupported");
            }
        }

        public void onStart() {
            publishBinderService("adsp_aod", this.mService);
            this.mService.start();
        }

        public void onBootPhase(int phase) {
            this.mService.mBootPhase = phase;
            if (phase == 1000) {
                this.mService.onSystemReady();
            }
            if (DebugConfig.LOGGABLE) {
                Log.d(AodManagerService.TAG, "current boot phase " + this.mService.mBootPhase);
            }
        }

        public AodManagerService getService() {
            return this.mService;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void tryWakeupFromAdsp() {
        if (this.mSFlinger == null) {
            this.mSFlinger = ServiceManager.getService("SurfaceFlinger");
        }
        Parcel data = Parcel.obtain();
        try {
            try {
                data.writeInterfaceToken(ISURFACECOMPOSER);
                this.mSFlinger.transact(TRANSACTION_ADSP_WAKEUP, data, null, 0);
            } catch (RemoteException e) {
                Log.e(TAG, "failed to notify sf jump aod layer", e);
            }
        } finally {
            data.recycle();
        }
    }

    /* renamed from: com.vivo.services.aod.AodManagerService$1, reason: invalid class name */
    class AnonymousClass1 extends UEventObserver {
        AnonymousClass1() {
        }

        public void onUEvent(UEventObserver.UEvent event) throws JSONException, NoSuchFieldException {
            if (DebugConfig.LOGGABLE) {
                Log.d(AodManagerService.TAG, "Received UEvent:" + event.toString());
            }
            try {
                Field mMapField = event.getClass().getDeclaredField("mMap");
                mMapField.setAccessible(true);
                HashMap<String, String> mMap = (HashMap) mMapField.get(event);
                final JSONObject data = new JSONObject();
                mMap.forEach(new BiConsumer() { // from class: com.vivo.services.aod.AodManagerService$1$$ExternalSyntheticLambda0
                    @Override // java.util.function.BiConsumer
                    public final void accept(Object obj, Object obj2) throws JSONException {
                        this.f$0.lambda$onUEvent$0(data, (String) obj, (String) obj2);
                    }
                });
                if (data.length() > 0) {
                    data.put("reason", "update state");
                    Message.obtain(AodManagerService.this.mHandler, 4, data.toString()).sendToTarget();
                } else {
                    Log.w(AodManagerService.TAG, "Received Empty UEvent");
                }
            } catch (IllegalAccessException | NoSuchFieldException | JSONException e) {
                e.printStackTrace();
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onUEvent$0(JSONObject data, String k, String v) throws JSONException {
            if (!"SUBSYSTEM".equals(k) && !"SEQNUM".equals(k) && !"ACTION".equals(k) && !"DEVPATH".equals(k)) {
                try {
                    data.put(k, v);
                    if ("aodState".equals(k) && "2".equals(v)) {
                        AodManagerService.this.tryWakeupFromAdsp();
                    }
                } catch (JSONException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    public AodManagerService(Context context) {
        this.mContext = context;
    }

    public void start() {
        if (DebugConfig.LOGGABLE) {
            Log.d(TAG, "aod service start success");
        }
        this.mEnabled = SystemProperties.getBoolean(Constants.Property.ENABLED, true);
        if (this.mEnabled) {
            this.mAodObserver.startObserving(Constants.AOD.STATE_MATCH);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onSystemReady() {
        if (DebugConfig.LOGGABLE) {
            Log.d(TAG, "aod service ready");
        }
        this.mBootFinished = true;
        LogicalStorage.getInstance().setEnabled(this.mEnabled);
    }

    public int setConfigs(Bundle configs) throws RemoteException {
        if (!this.mBootFinished || !this.mEnabled) {
            return 0;
        }
        this.mHandler.obtainMessage(1, configs).sendToTarget();
        return 12;
    }

    public int setBitmap(Bundle head, Bitmap bitmap) throws RemoteException {
        return setBitmapInternal(head, bitmap, false);
    }

    public int setUdBitmap(Bundle head, Bitmap bitmap) throws RemoteException {
        return setBitmapInternal(head, bitmap, true);
    }

    public int clearConfigs() throws RemoteException {
        LogicalStorage.getInstance().clearConfigs();
        return 1;
    }

    public int clearBitmaps() throws RemoteException {
        LogicalStorage.getInstance().clearBitmaps();
        return 1;
    }

    public int registerListener(IBinder listener) throws RemoteException {
        synchronized (mGlobalLock) {
            ListenerMonitor.register(listener, "listener#" + DebugConfig.getCallingProcessName(this.mContext));
        }
        return 1;
    }

    public int unregisterListener(IBinder listener) throws RemoteException {
        synchronized (mGlobalLock) {
            ListenerMonitor.unregister(listener);
        }
        return 1;
    }

    public String getValue(String key) throws RemoteException {
        if (TextUtils.equals(key, Constants.Metadata.ENABLED)) {
            return String.valueOf(this.mEnabled);
        }
        if (!this.mBootFinished || !this.mEnabled) {
            Log.w(TAG, "aod has been disabled");
            return null;
        }
        if (TextUtils.equals(key, "version")) {
            return LogicalStorage.getInstance().readNode(Constants.AOD.VERSION_NODE);
        }
        if (TextUtils.equals(key, Constants.Metadata.CRASH_NODE)) {
            return LogicalStorage.getInstance().readNode(Constants.AOD.CRASH_NODE);
        }
        if (TextUtils.equals(key, "duration")) {
            return LogicalStorage.getInstance().readNode(Constants.AOD.DURATION_NODE);
        }
        Log.w(TAG, "unsupported key:" + key);
        return null;
    }

    public int setValue(String key, String value) throws RemoteException {
        if (TextUtils.equals(key, Constants.Metadata.ENABLED)) {
            synchronized (mGlobalLock) {
                if (DebugConfig.LOGGABLE) {
                    Log.d(TAG, "setEnabled:" + value);
                }
                boolean enabled = Boolean.parseBoolean(value);
                if (this.mEnabled != enabled) {
                    if (enabled) {
                        this.mAodObserver.startObserving(Constants.AOD.STATE_MATCH);
                    } else {
                        this.mAodObserver.stopObserving();
                    }
                    LogicalStorage.getInstance().setEnabled(enabled);
                    this.mEnabled = enabled;
                }
            }
            return 1;
        }
        if (!this.mBootFinished || !this.mEnabled) {
            Log.w(TAG, "aod has been disabled");
            return 0;
        }
        if (TextUtils.equals(key, "version")) {
            return LogicalStorage.getInstance().writeNode(Constants.AOD.VERSION_NODE, value) ? 1 : -1;
        }
        if (TextUtils.equals(key, Constants.Metadata.CRASH_NODE)) {
            return LogicalStorage.getInstance().writeNode(Constants.AOD.CRASH_NODE, value) ? 1 : -1;
        }
        if (TextUtils.equals(key, "duration")) {
            return LogicalStorage.getInstance().writeNode(Constants.AOD.DURATION_NODE, value) ? 1 : -1;
        }
        Log.w(TAG, "unsupported key:" + key);
        return 1;
    }

    private int setBitmapInternal(Bundle head, Bitmap bitmap, boolean forUD) {
        if (!this.mBootFinished || !this.mEnabled) {
            return 0;
        }
        Metadata metadata = Metadata.create(head, bitmap);
        if (metadata == null) {
            return 23;
        }
        List<Integer> brightness = LogicalStorage.getInstance().getValue("brightness_alpha");
        if (!brightness.isEmpty()) {
            metadata.setBrightness(brightness.get(0).intValue() / 255.0f);
        }
        return forUD ? LogicalStorage.getInstance().setUdBitmap(metadata, bitmap) : LogicalStorage.getInstance().updateBitmap(metadata, bitmap);
    }

    private void handleSetConfigs(final Bundle configs) {
        new DebugConfig.Tracer(TAG, "handleSetConfigs", new Runnable() { // from class: com.vivo.services.aod.AodManagerService$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$handleSetConfigs$0(configs);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$handleSetConfigs$0(Bundle configs) {
        for (String key : configs.keySet()) {
            Object obj = configs.get(key);
            if (obj != null) {
                if (TextUtils.equals(key, "brightness_alpha")) {
                    this.mHandler.obtainMessage(2, obj).sendToTarget();
                }
                if (obj instanceof Integer) {
                    LogicalStorage.getInstance().updateConfig(key, new int[]{((Integer) obj).intValue()});
                } else if (obj instanceof int[]) {
                    LogicalStorage.getInstance().updateConfig(key, (int[]) obj);
                } else {
                    Log.v(TAG, String.format("unsupported key-value type, key:%s, class:%S.", key, obj.getClass().getSimpleName()));
                }
            }
        }
    }

    private void handleSetBrightness(float brightness) {
        LogicalStorage.getInstance().updateBrightness(brightness);
    }

    @Override // android.os.Handler.Callback
    public boolean handleMessage(Message message) {
        switch (message.what) {
            case 1:
                handleSetConfigs((Bundle) message.obj);
                break;
            case 2:
                if (message.obj instanceof Integer) {
                    int brightnessInt = ((Integer) message.obj).intValue();
                    if (brightnessInt < 1 || brightnessInt > 255) {
                        Log.w(TAG, "error brightness " + brightnessInt);
                        break;
                    } else {
                        float brightness = brightnessInt / 255.0f;
                        handleSetBrightness(brightness);
                        break;
                    }
                }
                break;
            case 3:
                ListenerMonitor.notify(IAodListener.class, 1, "{\"reason\":\"aod ready\"}");
                break;
            case 4:
                ListenerMonitor.notify(IAodListener.class, 2, message.obj);
                if (DebugConfig.LOGGABLE) {
                    Log.d(TAG, "handle MSG_AOD_STATE:" + message.obj);
                    break;
                }
                break;
        }
        return true;
    }

    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        if (DumpUtils.checkDumpPermission(this.mContext, TAG, pw)) {
            long identity = Binder.clearCallingIdentity();
            try {
                dumpInternal(fd, pw, args);
            } finally {
                Binder.restoreCallingIdentity(identity);
            }
        }
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:51:0x00b9  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private void dumpInternal(java.io.FileDescriptor r6, java.io.PrintWriter r7, java.lang.String[] r8) {
        /*
            r5 = this;
            boolean r0 = r5.mBootFinished
            if (r0 != 0) goto La
            java.lang.String r0 = "booting, dump later please!"
            r7.println(r0)
            return
        La:
            java.lang.StringBuilder r0 = new java.lang.StringBuilder
            r0.<init>()
            java.lang.String r1 = "\nenabled: "
            java.lang.StringBuilder r0 = r0.append(r1)
            boolean r1 = r5.mEnabled
            java.lang.StringBuilder r0 = r0.append(r1)
            java.lang.String r0 = r0.toString()
            r7.println(r0)
            r0 = 0
            int r1 = r8.length
            r2 = 0
            if (r1 == 0) goto L29
            r0 = r8[r2]
        L29:
            if (r0 == 0) goto L39
            int r1 = r0.length()
            if (r1 <= 0) goto L39
            char r1 = r0.charAt(r2)
            r3 = 45
            if (r1 == r3) goto L3b
        L39:
            java.lang.String r0 = "-a"
        L3b:
            java.lang.String r0 = r0.toLowerCase()
            r1 = 0
            java.lang.String r3 = "--cache_bitmap"
            boolean r3 = r0.equals(r3)
            if (r3 == 0) goto L4b
            java.lang.String r0 = "-a"
            r1 = 1
        L4b:
            int r3 = r0.hashCode()
            java.lang.String r4 = "-a"
            switch(r3) {
                case -730324833: goto Laf;
                case -180412604: goto La5;
                case 1492: goto L9c;
                case 1493: goto L92;
                case 1494: goto L89;
                case 1497: goto L7f;
                case 1503: goto L75;
                case 42995713: goto L6a;
                case 1011236559: goto L60;
                case 1045221602: goto L56;
                default: goto L54;
            }
        L54:
            goto Lb9
        L56:
            java.lang.String r2 = "--config"
            boolean r2 = r0.equals(r2)
            if (r2 == 0) goto L54
            r2 = 1
            goto Lba
        L60:
            java.lang.String r2 = "--bitmap"
            boolean r2 = r0.equals(r2)
            if (r2 == 0) goto L54
            r2 = 3
            goto Lba
        L6a:
            java.lang.String r2 = "--all"
            boolean r2 = r0.equals(r2)
            if (r2 == 0) goto L54
            r2 = 9
            goto Lba
        L75:
            java.lang.String r2 = "-l"
            boolean r2 = r0.equals(r2)
            if (r2 == 0) goto L54
            r2 = 6
            goto Lba
        L7f:
            java.lang.String r2 = "-f"
            boolean r2 = r0.equals(r2)
            if (r2 == 0) goto L54
            r2 = 4
            goto Lba
        L89:
            java.lang.String r3 = "-c"
            boolean r3 = r0.equals(r3)
            if (r3 == 0) goto L54
            goto Lba
        L92:
            java.lang.String r2 = "-b"
            boolean r2 = r0.equals(r2)
            if (r2 == 0) goto L54
            r2 = 2
            goto Lba
        L9c:
            boolean r2 = r0.equals(r4)
            if (r2 == 0) goto L54
            r2 = 8
            goto Lba
        La5:
            java.lang.String r2 = "--fingerprint"
            boolean r2 = r0.equals(r2)
            if (r2 == 0) goto L54
            r2 = 5
            goto Lba
        Laf:
            java.lang.String r2 = "--listeners"
            boolean r2 = r0.equals(r2)
            if (r2 == 0) goto L54
            r2 = 7
            goto Lba
        Lb9:
            r2 = -1
        Lba:
            switch(r2) {
                case 0: goto Ld4;
                case 1: goto Ld4;
                case 2: goto Ld4;
                case 3: goto Ld4;
                case 4: goto Ld4;
                case 5: goto Ld4;
                case 6: goto Ld0;
                case 7: goto Ld0;
                case 8: goto Lc1;
                case 9: goto Lc1;
                default: goto Lbd;
            }
        Lbd:
            r5.dumpHelp(r7)
            goto Ldc
        Lc1:
            com.vivo.services.aod.device.LogicalStorage r2 = com.vivo.services.aod.device.LogicalStorage.getInstance()
            java.lang.String[] r3 = new java.lang.String[]{r4}
            r2.dump(r7, r3, r1)
            com.vivo.services.aod.ListenerMonitor.dump(r7)
            goto Ldc
        Ld0:
            com.vivo.services.aod.ListenerMonitor.dump(r7)
            goto Ldc
        Ld4:
            com.vivo.services.aod.device.LogicalStorage r2 = com.vivo.services.aod.device.LogicalStorage.getInstance()
            r2.dump(r7, r8)
        Ldc:
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.aod.AodManagerService.dumpInternal(java.io.FileDescriptor, java.io.PrintWriter, java.lang.String[]):void");
    }

    private void dumpHelp(PrintWriter pw) {
        pw.println("COMMAND: ");
        pw.println("    dumpsys adsp_aod [OPTIONS...] \n");
        pw.println("OPTIONS: ");
        pw.println("    [-h|--help] \n    [-c|--config] \"config block\" \n    [-b|--bitmap] \"bitmap block\" \n    [-f|--fingerprint] \"fingerprint block\" \n    [-l|--listeners] \"registered listeners\"  \n    [--cache_bitmap] \"dump all and cache bitmaps\"  \n    [-a|--all]");
        pw.println();
    }
}
