package com.vivo.services.rms.display.idletime;

import android.content.ContentResolver;
import android.content.Context;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.SystemProperties;
import android.provider.Settings;
import com.android.server.display.color.displayenhance.DisplayEnhanceListener;
import com.android.server.display.color.displayenhance.VivoDisplayEnhanceManagerService;
import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.utils.VivoLcmUtils;
import com.vivo.server.adapter.ServiceAdapterFactory;
import com.vivo.server.adapter.lcm.AbsVivoIdleTimeControlImpl;
import java.io.PrintWriter;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class IdleTimeControl implements DisplayEnhanceListener {
    private static final String PROPERTY_FACTORY_AUTHORIZED = "ro.factory.authorized";
    private static final String PROPERTY_VIDEO_AOD = "persist.vendor.vivo.phone.video_aod";
    private static final String TAG = "IdleTimeControl";
    private static final String VIVO_TEST_IDLE_TIME_OUT = "vivo_test_idle_time_out";
    private ContentObserver mContentObserver;
    private Context mContext;
    private AbsVivoIdleTimeControlImpl mVivoIdleTimeControlImpl;
    private ServiceAdapterFactory serviceAdapter;

    private static class Instance {
        private static volatile IdleTimeControl INSTANCE = new IdleTimeControl();

        private Instance() {
        }
    }

    public static IdleTimeControl getInstance() {
        return Instance.INSTANCE;
    }

    private IdleTimeControl() {
        this.mVivoIdleTimeControlImpl = null;
        this.mContentObserver = null;
        VivoDisplayEnhanceManagerService.registerDisplayEnhanceListener(this);
    }

    public void initialize(Context context) {
        this.mContext = context.getApplicationContext();
        if (LcmContext.mIsQcom) {
            this.serviceAdapter = ServiceAdapterFactory.getServiceAdapterFactory();
            if (this.serviceAdapter != null) {
                this.mVivoIdleTimeControlImpl = this.serviceAdapter.getVivoIdleTimeControlImpl();
                if (this.mVivoIdleTimeControlImpl != null) {
                    registerContentObserver();
                    applyIdleTimeByScene();
                }
            }
        }
    }

    private boolean isFactoryAuthorized() {
        int value = SystemProperties.getInt(PROPERTY_FACTORY_AUTHORIZED, 0);
        VSlog.i(TAG, "isFactoryAuthorized " + value);
        return value == 1;
    }

    private boolean isVideoAodProject() {
        int value = SystemProperties.getInt(PROPERTY_VIDEO_AOD, 0);
        VSlog.i(TAG, "isVideoAodProject = " + value);
        return value == 1;
    }

    private boolean isVideoPanel() {
        String panelName = VivoLcmUtils.getLcmPanelName();
        if (panelName != null) {
            if (panelName.contains("_video") || panelName.contains("_vid") || panelName.contains("_vdo")) {
                return true;
            }
            return false;
        }
        return false;
    }

    private void applyIdleTimeByScene() {
        if (isVideoPanel()) {
            if (isFactoryAuthorized() || isVideoAodProject()) {
                this.mVivoIdleTimeControlImpl.setIdleTimeOut(0);
            }
        }
    }

    private void registerContentObserver() {
        if (this.mContentObserver == null) {
            this.mContentObserver = new ContentObserver(null) { // from class: com.vivo.services.rms.display.idletime.IdleTimeControl.1
                @Override // android.database.ContentObserver
                public void onChange(boolean selfChange, Uri uri) {
                    char c;
                    super.onChange(selfChange, uri);
                    String setting = uri == null ? null : uri.getLastPathSegment();
                    if (setting != null) {
                        switch (setting.hashCode()) {
                            case 1110230125:
                                if (setting.equals(IdleTimeControl.VIVO_TEST_IDLE_TIME_OUT)) {
                                    c = 0;
                                    break;
                                }
                            default:
                                c = 65535;
                                break;
                        }
                        switch (c) {
                            case 0:
                                IdleTimeControl.this.sendIdleTime();
                                break;
                        }
                    }
                }
            };
        }
        ContentResolver cr = this.mContext.getContentResolver();
        cr.registerContentObserver(Settings.System.getUriFor(VIVO_TEST_IDLE_TIME_OUT), false, this.mContentObserver);
    }

    private void unregisterContentObserver() {
        if (this.mContentObserver != null) {
            ContentResolver cr = this.mContext.getContentResolver();
            cr.unregisterContentObserver(this.mContentObserver);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendIdleTime() {
        int idletime = Settings.System.getInt(this.mContext.getContentResolver(), VIVO_TEST_IDLE_TIME_OUT, 0);
        VSlog.d(TAG, "sendIdleTime  time=" + idletime);
        this.mVivoIdleTimeControlImpl.setIdleTimeOut(idletime);
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceListener
    public void onForegroundPackageChanged(String name) {
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceListener
    public void onScreenStateChanged(int state) {
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceListener
    public void onForegroundActivityChanged(String name, int state) {
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceListener
    public void dump(PrintWriter pw) {
    }
}
