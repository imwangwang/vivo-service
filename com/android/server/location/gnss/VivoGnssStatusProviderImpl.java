package com.android.server.location.gnss;

import android.location.GnssStatus;
import com.android.server.location.gnss.IVivoGnssStatusProvider;
import com.android.server.location.provider.VivoLocationProviderManagerImpl;
import java.lang.reflect.Field;

/* loaded from: classes.dex */
public class VivoGnssStatusProviderImpl implements IVivoGnssStatusProvider {
    public static boolean D = false;
    public static final String TAG = "VivoGnssStatusProviderImpl";
    private static VivoGnssStatusProviderImpl sInstance;
    private IVivoGnssStatusProvider.IntfReportStatus mGnssStatusCallback;
    private IVivoGnssStatusProvider.IntfReportFirstFix mTTFFCallback;
    private VivoFuzzyLocationStatus mVivoFuzzyLocationStatus = VivoFuzzyLocationStatus.getInstance();
    private VivoGnssLocationProviderImpl mVivoGnssLocationProviderImpl = VivoGnssLocationProviderImpl.getInstance();
    private VivoCachedLocation mVivoCachedLocation = VivoCachedLocation.getInstance();
    private VivoLocationProviderManagerImpl mVivoLocationProviderManagerImpl = VivoLocationProviderManagerImpl.getInstance(null);

    public static synchronized VivoGnssStatusProviderImpl getInstance() {
        if (sInstance == null) {
            sInstance = new VivoGnssStatusProviderImpl();
        }
        return sInstance;
    }

    private VivoGnssStatusProviderImpl() {
    }

    public boolean getFuzzyStatus(String packageName) {
        return this.mVivoFuzzyLocationStatus.getFuzzyLocStatus(packageName);
    }

    public void setReportFirstFixCallback(IVivoGnssStatusProvider.IntfReportFirstFix callback) {
        this.mTTFFCallback = callback;
    }

    public void setReportStatusCallback(IVivoGnssStatusProvider.IntfReportStatus callback) {
        this.mGnssStatusCallback = callback;
    }

    public void onReportSvStatus(GnssStatus status) throws IllegalAccessException, NoSuchFieldException, IllegalArgumentException {
        if (this.mVivoGnssLocationProviderImpl != null) {
            this.mVivoGnssLocationProviderImpl.onReportSvStatus(status);
        }
        int svCount = status.getSatelliteCount();
        float[] tempmCn0DbHzs = new float[svCount];
        float[] tempmBasebandCn0DbHzs = new float[svCount];
        try {
            Field fieldCno = GnssStatus.class.getDeclaredField("mCn0DbHzs");
            Field fieldBasebandCno = GnssStatus.class.getDeclaredField("mBasebandCn0DbHzs");
            for (int i = 0; i < svCount; i++) {
                float tempCn0 = status.getCn0DbHz(i);
                float tempBasebandCn0 = status.getBasebandCn0DbHz(i);
                tempmCn0DbHzs[i] = tempCn0;
                tempmBasebandCn0DbHzs[i] = tempBasebandCn0;
                if (tempCn0 > 15.0f && tempCn0 < 20.0f) {
                    tempmCn0DbHzs[i] = tempCn0 + 15.0f;
                    tempmBasebandCn0DbHzs[i] = 15.0f + tempBasebandCn0;
                }
                if (tempCn0 > 19.0f && tempCn0 < 25.0f) {
                    tempmCn0DbHzs[i] = tempCn0 + 10.0f;
                    tempmBasebandCn0DbHzs[i] = 10.0f + tempBasebandCn0;
                }
                if (tempCn0 > 24.0f && tempCn0 < 30.0f) {
                    tempmCn0DbHzs[i] = tempCn0 + 5.0f;
                    tempmBasebandCn0DbHzs[i] = 5.0f + tempBasebandCn0;
                }
            }
            fieldCno.setAccessible(true);
            fieldBasebandCno.setAccessible(true);
            fieldCno.set(status, tempmCn0DbHzs);
            fieldBasebandCno.set(status, tempmBasebandCn0DbHzs);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public boolean needUpdateStatus(boolean isNavigating) {
        if (isNavigating && !this.mVivoLocationProviderManagerImpl.isProviderStarted("gps")) {
            return false;
        }
        return true;
    }

    public boolean onReportFirstFix(int ttff) {
        return true;
    }

    public void reportStatus(boolean start) {
        if (this.mGnssStatusCallback != null) {
            this.mGnssStatusCallback.onReportStatus(start);
        }
    }

    public void reportTTFF(int ttff) {
        if (this.mTTFFCallback != null) {
            this.mTTFFCallback.onReportFirstFix(ttff);
        }
    }
}
