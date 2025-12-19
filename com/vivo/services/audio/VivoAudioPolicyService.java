package com.vivo.services.audio;

import android.content.Context;
import android.os.IBinder;
import com.vivo.common.utils.VLog;
import com.vivo.vivoaudiopolicy.IVivoAudioPolicyService;
import com.vivo.vivoaudiopolicy.IVivoAudioPolicyServiceListener;
import com.vivo.vivoaudiopolicy.IVivoFeaturePropertyListener;
import com.vivo.vivoaudiopolicy.audio.VivoAudioPolicyServiceImp;
import java.util.ArrayList;
import java.util.List;

/* loaded from: classes.dex */
public class VivoAudioPolicyService extends IVivoAudioPolicyService.Stub {
    private static final String TAG = VivoAudioPolicyService.class.getSimpleName();
    private static VivoAudioPolicyServiceImp mVivoAudioPolicyServiceImp = null;
    private boolean DEBUGLOG = false;
    private Context mContext;

    public VivoAudioPolicyService(Context context) {
        this.mContext = context;
        mVivoAudioPolicyServiceImp = VivoAudioPolicyServiceImp.getInstance(this.mContext);
    }

    public void testVivoAudioPolicyServiceNative() {
        logIf(this.DEBUGLOG, TAG, "hello testVivoAudioPolicyServiceNative");
    }

    public void testVivoAudioPolicyServiceNative2() {
        logIf(this.DEBUGLOG, TAG, "hello testVivoAudioPolicyServiceNative2");
    }

    public void serverPlayEvent(int outputid, int sessionId, int trackUid, int trackPid, int streamType, int state, String keyValus) {
        if (mVivoAudioPolicyServiceImp != null) {
            mVivoAudioPolicyServiceImp.serverPlayEvent(outputid, sessionId, trackUid, trackPid, streamType, state, keyValus);
        }
    }

    public int requestAudioFocusEvent(int focusGain, String clientId, int uid, int pid, String pkgName, boolean forceDuck, IBinder cb) {
        if (mVivoAudioPolicyServiceImp == null) {
            return 0;
        }
        int ret = mVivoAudioPolicyServiceImp.requestAudioFocusEvent(focusGain, clientId, uid, pid, pkgName, forceDuck, cb);
        return ret;
    }

    public int abandonAudioFocusEvent(String clientId, int uid, int pid, String pkgName) {
        if (mVivoAudioPolicyServiceImp == null) {
            return 0;
        }
        int ret = mVivoAudioPolicyServiceImp.abandonAudioFocusEvent(clientId, uid, pid, pkgName);
        return ret;
    }

    public int getPolicyForPlayback(int outputid, int sessionId, String keyValues) {
        if (mVivoAudioPolicyServiceImp == null) {
            return -1;
        }
        int ret = mVivoAudioPolicyServiceImp.getPolicyForPlayback(outputid, sessionId, keyValues);
        return ret;
    }

    public int getPolicyForVoip(int pid, int uid, int sessionId, int inputSource) {
        if (mVivoAudioPolicyServiceImp == null) {
            return inputSource;
        }
        int ret = mVivoAudioPolicyServiceImp.getPolicyForVoip(pid, uid, sessionId, inputSource);
        return ret;
    }

    public void serverRecordEvent(int inputSource, int sessionId, int trackUid, int trackPid, int deviceType, int state, String keyValuePairs) {
        if (mVivoAudioPolicyServiceImp != null) {
            mVivoAudioPolicyServiceImp.serverRecordEvent(inputSource, sessionId, trackUid, trackPid, deviceType, state, keyValuePairs);
        }
    }

    public void testVivoAudioPolicyServiceJava() {
    }

    public void recordActivityEvent(int pid, int uid, boolean fg, String pkgName) {
    }

    public void recordForegroundServicesEvent(int pid, int uid, int st, String pkgName) {
    }

    public void recordProcessDiedEvent(int pid, int uid, String pkgName) {
    }

    public void recordWindowsShownEvent(String pkgName, int uid, int pid, boolean shownWin) {
        if (mVivoAudioPolicyServiceImp != null) {
            mVivoAudioPolicyServiceImp.recordWindowsShownEvent(pkgName, uid, pid, shownWin);
        }
    }

    public void notifyWindowsEvent(String pkgName, int wsHashV, int pid, int uid, boolean shown) {
        if (mVivoAudioPolicyServiceImp != null) {
            mVivoAudioPolicyServiceImp.notifyWindowsEvent(pkgName, wsHashV, pid, uid, shown);
        }
    }

    public void notifyNotificationEvent(int pid, boolean enque, boolean post, int uid, String pkgName, boolean hasNoti) {
        if (mVivoAudioPolicyServiceImp != null) {
            mVivoAudioPolicyServiceImp.notifyNotificationEvent(pid, enque, post, uid, pkgName, hasNoti);
        }
    }

    public void recordBluetoothScoEvent(int pid, int uid, IBinder cb, int scoAudioMode, boolean Onoff, boolean scoStatus) {
        if (mVivoAudioPolicyServiceImp != null) {
            mVivoAudioPolicyServiceImp.recordBluetoothScoEvent(pid, uid, cb, scoAudioMode, Onoff, scoStatus);
        }
    }

    public void getStartBluetoothScoClient(List<IBinder> appList) {
        if (mVivoAudioPolicyServiceImp != null) {
            mVivoAudioPolicyServiceImp.getStartBluetoothScoClient(appList);
        }
    }

    public void notifyAudioServerDiedEvent() {
        if (mVivoAudioPolicyServiceImp != null) {
            mVivoAudioPolicyServiceImp.notifyAudioServerDiedEvent();
        }
    }

    public boolean checkChangeVolumeEventForApp(int streamType, int currentVloume, int value, int flags, String callingPackage, int uid, int pid, boolean isDirection) {
        if (mVivoAudioPolicyServiceImp == null) {
            return true;
        }
        boolean ret = mVivoAudioPolicyServiceImp.checkChangeVolumeEventForApp(streamType, currentVloume, value, flags, callingPackage, uid, pid, isDirection);
        return ret;
    }

    public boolean checkSetSpeakerphoneOnAllow(IBinder cb, int pid, int uid, String callingPackage, int currMode, boolean on) {
        if (mVivoAudioPolicyServiceImp == null) {
            return true;
        }
        boolean ret = mVivoAudioPolicyServiceImp.checkSetSpeakerphoneOnAllow(cb, pid, uid, callingPackage, currMode, on);
        return ret;
    }

    public void recordMediaKeyEvent(int keyCode, int keyAction, String fromPkg, String toPkg) {
        if (mVivoAudioPolicyServiceImp != null) {
            mVivoAudioPolicyServiceImp.recordMediaKeyEvent(keyCode, keyAction, fromPkg, toPkg);
        }
    }

    public void recordBtDeviceConnectEvent(int state, String address) {
        if (mVivoAudioPolicyServiceImp != null) {
            mVivoAudioPolicyServiceImp.recordBtDeviceConnectEvent(state, address);
        }
    }

    public void recordSetModeEvent(int mode, int pid, int uid, IBinder cb) {
        if (mVivoAudioPolicyServiceImp != null) {
            mVivoAudioPolicyServiceImp.recordSetModeEvent(mode, pid, uid, cb);
        }
    }

    public void recordPomAudioModeChanged(int mode, int pid, IBinder cb) {
        if (mVivoAudioPolicyServiceImp != null) {
            mVivoAudioPolicyServiceImp.recordPomAudioModeChanged(mode, pid, cb);
        }
    }

    public void setVivoAudioPolicyParameters(String keysValue) {
        if (mVivoAudioPolicyServiceImp != null) {
            mVivoAudioPolicyServiceImp.setVivoAudioPolicyParameters(keysValue);
        }
    }

    public String getVivoAudioPolicyParameters(String keys) {
        if (mVivoAudioPolicyServiceImp == null) {
            return "";
        }
        String result = mVivoAudioPolicyServiceImp.getVivoAudioPolicyParameters(keys);
        return result;
    }

    public String getPolicyParameters(String keys) {
        if (mVivoAudioPolicyServiceImp == null) {
            return "";
        }
        String result = mVivoAudioPolicyServiceImp.getPolicyParameters(keys);
        return result;
    }

    public void setPolicyParameters(String keysValue) {
        if (mVivoAudioPolicyServiceImp != null) {
            mVivoAudioPolicyServiceImp.setPolicyParameters(keysValue);
        }
    }

    public void registFeatureConfigListener(String feature, IVivoFeaturePropertyListener listener) {
        addFeaturePropertyListener(feature, listener);
    }

    public void unregistFeatureConfigListener(String feature, IVivoFeaturePropertyListener listener) {
        removeFeaturePropertyListener(feature, listener);
    }

    public void registerVivoAudioPolicyServiceListener(IVivoAudioPolicyServiceListener listener) {
        if (mVivoAudioPolicyServiceImp != null) {
            mVivoAudioPolicyServiceImp.registerVivoAudioPolicyServiceListener(listener);
        }
    }

    public void unregisterVivoAudioPolicyServiceListener(IVivoAudioPolicyServiceListener listener) {
        if (mVivoAudioPolicyServiceImp != null) {
            mVivoAudioPolicyServiceImp.unregisterVivoAudioPolicyServiceListener(listener);
        }
    }

    public boolean registerAudioFeaturePropertySwitch(String feature, boolean enable) {
        if (mVivoAudioPolicyServiceImp != null) {
            mVivoAudioPolicyServiceImp.registerAudioFeaturePropertySwitch(feature, enable);
        }
        return false;
    }

    public void registerAudioFeaturePkgBlackList(String feature_File, String feature_RootTag) {
        if (mVivoAudioPolicyServiceImp != null) {
            mVivoAudioPolicyServiceImp.registerAudioFeaturePkgBlackList(feature_File, feature_RootTag);
        }
    }

    public void registerAudioFeaturePkgWhiteList(String feature_File, String feature_RootTag) {
        if (mVivoAudioPolicyServiceImp != null) {
            mVivoAudioPolicyServiceImp.registerAudioFeaturePkgWhiteList(feature_File, feature_RootTag);
        }
    }

    public void getAudioFeatureWhiteList(String feature_RootTag, List<String> packageList) {
        if (mVivoAudioPolicyServiceImp != null) {
            mVivoAudioPolicyServiceImp.getAudioFeatureWhiteList(feature_RootTag, packageList);
        }
    }

    public void getAudioFeatureBlackList(String feature_RootTag, List<String> packageList) {
        if (mVivoAudioPolicyServiceImp != null) {
            mVivoAudioPolicyServiceImp.getAudioFeatureBlackList(feature_RootTag, packageList);
        }
    }

    public boolean isAppInAudioFeatureList(String featureTag, String pkgName, int pid, boolean white) {
        if (mVivoAudioPolicyServiceImp == null) {
            return false;
        }
        boolean ret = mVivoAudioPolicyServiceImp.isAppInAudioFeatureList(featureTag, pkgName, pid, white);
        return ret;
    }

    public long getAudioFeatureConfigValue(String feature_RootTag, String config) {
        if (mVivoAudioPolicyServiceImp == null) {
            return -1L;
        }
        long ret = VivoAudioPolicyServiceImp.getAudioFeatureConfigValue(feature_RootTag, config);
        return ret;
    }

    public String getAudioFeatureConfigStringValue(String feature_RootTag, String config) {
        if (mVivoAudioPolicyServiceImp == null) {
            return "-1";
        }
        String ret = VivoAudioPolicyServiceImp.getAudioFeatureConfigStringValue(feature_RootTag, config);
        return ret;
    }

    public String[] getFeatureBlackPkgList(String feature) {
        if (mVivoAudioPolicyServiceImp != null) {
            List<String> PkgList = new ArrayList<>();
            mVivoAudioPolicyServiceImp.getAudioFeatureBlackList(feature, PkgList);
            int size = PkgList.size();
            String[] retPkgList = new String[size];
            for (int i = 0; i < size; i++) {
                retPkgList[i] = PkgList.get(i).toString();
            }
            return retPkgList;
        }
        return new String[0];
    }

    public String[] getFeatureWhitePkgList(String feature) {
        if (mVivoAudioPolicyServiceImp != null) {
            List<String> PkgList = new ArrayList<>();
            mVivoAudioPolicyServiceImp.getAudioFeatureWhiteList(feature, PkgList);
            int size = PkgList.size();
            String[] retPkgList = new String[size];
            for (int i = 0; i < size; i++) {
                retPkgList[i] = PkgList.get(i).toString();
            }
            return retPkgList;
        }
        return new String[0];
    }

    public long getFeatureConfigValue(String featureTag, String config) {
        if (mVivoAudioPolicyServiceImp == null) {
            return -1L;
        }
        long ret = VivoAudioPolicyServiceImp.getAudioFeatureConfigValue(featureTag, config);
        return ret;
    }

    public String getFeatureConfigStringValue(String featureTag, String config) {
        if (mVivoAudioPolicyServiceImp == null) {
            return "-1";
        }
        String ret = VivoAudioPolicyServiceImp.getAudioFeatureConfigStringValue(featureTag, config);
        return ret;
    }

    public void addFeaturePropertyListener(String featureTag, IVivoFeaturePropertyListener listener) {
        if (mVivoAudioPolicyServiceImp != null) {
            mVivoAudioPolicyServiceImp.addFeaturePropertyListener(featureTag, listener);
        }
    }

    public void removeFeaturePropertyListener(String featureTag, IVivoFeaturePropertyListener listener) {
        if (mVivoAudioPolicyServiceImp != null) {
            mVivoAudioPolicyServiceImp.removeFeaturePropertyListener(featureTag, listener);
        }
    }

    private void logIf(boolean cond, String TAG2, String msg) {
        if (cond) {
            VLog.i(TAG2, msg);
        }
    }
}
