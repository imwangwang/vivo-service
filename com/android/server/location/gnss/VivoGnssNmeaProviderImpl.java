package com.android.server.location.gnss;

import android.app.AppGlobals;
import android.content.pm.IPackageManager;
import android.os.RemoteException;
import com.android.server.location.VivoHighAccLocation;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.common.utils.VLog;

/* loaded from: classes.dex */
public class VivoGnssNmeaProviderImpl implements IVivoGnssNmeaProvider {
    private static final String TAG = "VivoGnssNmeaProviderImpl";
    private static VivoGnssNmeaProviderImpl sInstance = null;
    private static final String vGNSS = "cn.com.vivo.vgnss";
    private NmeaListener mDRListener = null;
    private boolean mIsNmeaReceived = false;
    private VivoFuzzyLocationStatus vivoFuzzyLocationStatus = VivoFuzzyLocationStatus.getInstance();
    private IPackageManager packageManager = AppGlobals.getPackageManager();

    public interface NmeaListener {
        void onNmeaReceived(long j, String str);
    }

    public static synchronized VivoGnssNmeaProviderImpl getInstance() {
        if (sInstance == null) {
            sInstance = new VivoGnssNmeaProviderImpl();
        }
        return sInstance;
    }

    private VivoGnssNmeaProviderImpl() {
    }

    public boolean getFuzzyStatus(String packageName) {
        return this.vivoFuzzyLocationStatus.getFuzzyLocStatus(packageName);
    }

    public void onReportNmea(long timestamp, String nmea) throws NumberFormatException {
        this.mIsNmeaReceived = true;
        if (this.mDRListener != null) {
            this.mDRListener.onNmeaReceived(timestamp, nmea);
        }
        if (VivoHighAccLocation.getInstance() != null) {
            VivoHighAccLocation.getInstance().onReportNmea(nmea);
        }
    }

    public void clearStatus() {
        this.mIsNmeaReceived = false;
    }

    public boolean isNmeaReceived() {
        return this.mDRListener == null || this.mIsNmeaReceived;
    }

    public boolean isNotLimited(int uid, String packageName) {
        if (!vGNSS.equals(packageName)) {
            return false;
        }
        try {
            boolean ret = this.packageManager.checkUidSignatures(uid, 1000) == 0;
            return ret;
        } catch (RemoteException e) {
            VLog.e(TAG, "RemoteException ", e);
            return false;
        } catch (Exception e2) {
            VLog.e(TAG, "Exception ", e2);
            return false;
        }
    }

    public String getLimited(String nmea) {
        String[] ggaSplit;
        if (nmea != null && nmea.contains("GGA") && (ggaSplit = nmea.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR, -1)) != null && ggaSplit.length == 15 && ggaSplit[2] != null && ggaSplit[4] != null) {
            int length = ggaSplit[2].length();
            if (length > 8) {
                ggaSplit[2] = ggaSplit[2].substring(0, 8);
                for (int i = 8; i < length; i++) {
                    ggaSplit[2] = ggaSplit[2] + "0";
                }
            }
            int length2 = ggaSplit[4].length();
            if (length2 > 9) {
                ggaSplit[4] = ggaSplit[4].substring(0, 9);
                for (int i2 = 9; i2 < length2; i2++) {
                    ggaSplit[4] = ggaSplit[4] + "0";
                }
            }
            if (ggaSplit[6] != null) {
                ggaSplit[6] = "1";
            }
            StringBuilder stringBuilder = new StringBuilder();
            for (int i3 = 0; i3 < ggaSplit.length; i3++) {
                if (i3 == ggaSplit.length - 1) {
                    stringBuilder.append(ggaSplit[i3]);
                } else {
                    stringBuilder.append(ggaSplit[i3] + VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                }
            }
            return stringBuilder.toString();
        }
        return nmea;
    }

    public void registerNmeaListenerForDr(NmeaListener listener) {
        this.mDRListener = listener;
    }
}
