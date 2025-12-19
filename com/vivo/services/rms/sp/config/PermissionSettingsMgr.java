package com.vivo.services.rms.sp.config;

import android.content.ContentResolver;
import android.content.Context;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.SystemProperties;
import android.provider.Settings;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.rms.Platform;
import java.util.concurrent.atomic.AtomicBoolean;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class PermissionSettingsMgr {
    public static final int PERMISSION_CONFIG_REASON_SPS_STATUS = 1;
    public static final String SETTING_SPS_PERMISSION_STATUS = "setupwizard_sps_status";
    public static final String SPS_PERMISSION_KEY = "persist.debug.sps.permission";
    public static final String TAG = "SpManager";
    private PermissionConfigCallback mConfigChangedCallback;
    private Context mContext;
    private PermissionSettingsHandler mHandler;
    private SettingsObserver mSpsStatusObserver;
    private static AtomicBoolean CONFIG_SPS_ALLOWED = new AtomicBoolean(false);
    private static boolean isRegistered = false;
    private static int retries = 5;

    public interface PermissionConfigCallback {
        void callback(int i);
    }

    private static class Instance {
        private static final PermissionSettingsMgr INSTANCE = new PermissionSettingsMgr();

        private Instance() {
        }
    }

    public static PermissionSettingsMgr getInstance() {
        return Instance.INSTANCE;
    }

    private PermissionSettingsMgr() {
        this.mContext = null;
        this.mHandler = null;
        this.mSpsStatusObserver = null;
        this.mConfigChangedCallback = null;
    }

    public void initialize(Context context) {
        this.mContext = context;
        startLoadingThreadIfNeeded();
        setConfigSpsAllowed();
        registerObserver(context);
    }

    public void setConfigSpsAllowed() {
        CONFIG_SPS_ALLOWED.set(SystemProperties.getBoolean(SPS_PERMISSION_KEY, Platform.isOverSeas()));
    }

    public boolean getConfigSpsAllowed() {
        return CONFIG_SPS_ALLOWED.get();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void registerObserver(final Context context) {
        if (ContentResolver.getContentService() != null) {
            try {
                Uri spsStatusUri = Settings.Global.getUriFor(SETTING_SPS_PERMISSION_STATUS);
                int status = Settings.Global.getInt(this.mContext.getContentResolver(), SETTING_SPS_PERMISSION_STATUS, -1);
                if (status != -1) {
                    boolean condition = status == 1;
                    SystemProperties.set(SPS_PERMISSION_KEY, String.valueOf(condition));
                }
                context.getContentResolver().registerContentObserver(spsStatusUri, true, this.mSpsStatusObserver);
                isRegistered = true;
            } catch (RuntimeException e) {
                VSlog.e("SpManager", "Settings.Global.getUriFor failed. exception:" + e);
            }
        }
        if (!isRegistered && retries > 0 && this.mHandler != null) {
            this.mHandler.postDelayed(new Runnable() { // from class: com.vivo.services.rms.sp.config.PermissionSettingsMgr.1
                @Override // java.lang.Runnable
                public void run() {
                    PermissionSettingsMgr.this.registerObserver(context);
                    PermissionSettingsMgr.retries--;
                }
            }, VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
        }
    }

    private void startLoadingThreadIfNeeded() {
        if (this.mHandler != null || this.mSpsStatusObserver != null) {
            return;
        }
        synchronized (PermissionSettingsMgr.class) {
            HandlerThread handlerThread = new HandlerThread("sp_permission_config");
            handlerThread.start();
            this.mHandler = new PermissionSettingsHandler(handlerThread.getLooper());
            this.mSpsStatusObserver = new SettingsObserver(this.mHandler);
        }
    }

    public void setConfigChangedCallback(PermissionConfigCallback callback) {
        this.mConfigChangedCallback = callback;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handlePermissionConfigChanged(int reason) {
        if (this.mConfigChangedCallback != null) {
            this.mConfigChangedCallback.callback(reason);
        }
    }

    private class SettingsObserver extends ContentObserver {
        public SettingsObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            try {
                boolean status = Settings.Global.getInt(PermissionSettingsMgr.this.mContext.getContentResolver(), PermissionSettingsMgr.SETTING_SPS_PERMISSION_STATUS, 0) == 1;
                if (status != PermissionSettingsMgr.CONFIG_SPS_ALLOWED.get()) {
                    PermissionSettingsMgr.CONFIG_SPS_ALLOWED.set(status);
                    SystemProperties.set(PermissionSettingsMgr.SPS_PERMISSION_KEY, String.valueOf(status));
                    PermissionSettingsMgr.this.handlePermissionConfigChanged(1);
                    VSlog.i("SpManager", "Settings onChanged, " + status);
                }
            } catch (RuntimeException e) {
                VSlog.e("SpManager", "get settings failed!");
            }
        }
    }

    private static class PermissionSettingsHandler extends Handler {
        private PermissionSettingsHandler(Looper looper) {
            super(looper);
        }
    }
}
