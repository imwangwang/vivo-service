package com.android.server;

import android.app.ActivityThread;
import android.content.Context;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Binder;
import android.os.Handler;
import android.os.IBinder;
import android.os.Parcel;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.os.SystemProperties;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.inputmethod.EditorInfo;
import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.config.LcmProperty;
import com.vivo.services.autorecover.SystemAutoRecoverManagerInternal;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class SafeScreenUtil {
    private static final String DISABLE = "0";
    private static final String ENABLE = "1";
    private static final String SAFE_SCREEN_FEATURE = "safe_screen_feature";
    private static final int TRANSACTION_SYNC_PWD_MODE = 20500;
    private static final String VIVO_PWD_PROTECT_SCREEN = "vivo_pwd_protect_screen";
    private static final String TAG = SafeScreenUtil.class.getSimpleName();
    private static SafeScreenUtil sInstance = null;
    private boolean IS_VOS = SystemProperties.get(ISystemPropKey.VERSION_OVERSEA, LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
    private boolean mIsPasswordMode = true;
    private boolean mPwdProtectStatus = true;
    private Context mContext = ActivityThread.currentApplication();
    private Handler mHandler = UnifiedConfigThread.getHandler();

    public static SafeScreenUtil getInstance() {
        if (sInstance == null) {
            synchronized (SafeScreenUtil.class) {
                if (sInstance == null) {
                    sInstance = new SafeScreenUtil();
                }
            }
        }
        return sInstance;
    }

    public void updatePasswordMode(boolean pwdMode, EditorInfo editorInfo) throws RemoteException {
        String pkgName = editorInfo == null ? "" : editorInfo.packageName;
        if (pwdMode != this.mIsPasswordMode) {
            syncPasswordMode(pwdMode, pkgName);
        }
    }

    private SafeScreenUtil() {
        this.mHandler.post(new Runnable() { // from class: com.android.server.SafeScreenUtil.1
            @Override // java.lang.Runnable
            public void run() {
                SafeScreenUtil.this.registerObserver();
            }
        });
        long identity = Binder.clearCallingIdentity();
        try {
            initPwdProtectSetting();
        } finally {
            Binder.restoreCallingIdentity(identity);
        }
    }

    private void initPwdProtectSetting() {
        log("initPdProtectSetting");
        if (TextUtils.isEmpty(getSettings(SAFE_SCREEN_FEATURE))) {
            putSettings(SAFE_SCREEN_FEATURE, this.IS_VOS ? "1" : "0");
            putSettings(VIVO_PWD_PROTECT_SCREEN, this.IS_VOS ? "1" : "0");
        } else if (!this.IS_VOS && "1".equals(getSettings(SAFE_SCREEN_FEATURE))) {
            putSettings(SAFE_SCREEN_FEATURE, "0");
            putSettings(VIVO_PWD_PROTECT_SCREEN, "0");
        }
        this.mPwdProtectStatus = "1".equals(getSettings(VIVO_PWD_PROTECT_SCREEN));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void syncPasswordMode(boolean value, String pkgName) throws RemoteException {
        try {
            ((SystemAutoRecoverManagerInternal) LocalServices.getService(SystemAutoRecoverManagerInternal.class)).notifyPasswordMode(value);
        } catch (Exception e) {
            VSlog.d(TAG, "syncPasswordMode cause exception: " + e);
        }
        if (TextUtils.equals(pkgName, "id.go.imigrasi.paspor_online") || TextUtils.equals(pkgName, "com.android.systemui")) {
            return;
        }
        this.mIsPasswordMode = value;
        if (!this.mPwdProtectStatus || !this.IS_VOS) {
            return;
        }
        try {
            log("syncPdMode set value = " + value + ", pkg:" + pkgName);
            IBinder surfaceClient = ServiceManager.getService(LcmContext.SURFACE_FLINGER);
            Parcel data = Parcel.obtain();
            data.writeInterfaceToken("android.ui.ISurfaceComposer");
            data.writeInt(value ? 1 : 0);
            surfaceClient.transact(TRANSACTION_SYNC_PWD_MODE, data, null, 0);
            data.recycle();
            log("syncPdMode success, value: " + value);
        } catch (Exception e2) {
            e2.printStackTrace();
            log("ERROR sync pd mode e=" + e2);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void registerObserver() {
        if (!this.IS_VOS) {
            return;
        }
        this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor(VIVO_PWD_PROTECT_SCREEN), false, new SettingsDBObserver(null));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String getSettings(String key) {
        return Settings.Secure.getString(this.mContext.getContentResolver(), key);
    }

    private void putSettings(String key, String value) {
        Settings.Secure.putString(this.mContext.getContentResolver(), key, value);
    }

    class SettingsDBObserver extends ContentObserver {
        public SettingsDBObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) throws RemoteException {
            SafeScreenUtil.this.log("pd protect status onChange " + selfChange + " uri:" + uri);
            SafeScreenUtil.this.mPwdProtectStatus = "1".equals(SafeScreenUtil.this.getSettings(SafeScreenUtil.VIVO_PWD_PROTECT_SCREEN));
            if (!SafeScreenUtil.this.mPwdProtectStatus && SafeScreenUtil.this.mIsPasswordMode) {
                SafeScreenUtil.this.syncPasswordMode(false, "");
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void log(String content) {
        VSlog.d(TAG, content);
    }
}
