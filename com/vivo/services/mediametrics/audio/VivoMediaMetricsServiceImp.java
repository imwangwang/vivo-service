package com.vivo.services.mediametrics.audio;

import android.content.Context;
import android.os.Binder;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.IHwBinder;
import android.os.Looper;
import android.os.Message;
import android.os.RemoteCallbackList;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.os.SystemProperties;
import android.text.TextUtils;
import com.vivo.common.utils.VLog;
import com.vivo.mediametrics.IVivoAudioFeatureListener;
import com.vivo.services.mediametrics.audio.adspcmd.VivoAdspCmdAnchor;
import com.vivo.services.mediametrics.audio.buscc.VivoBusCcAnchor;
import com.vivo.services.mediametrics.audio.epm.VivoEPMAnchor;
import com.vivo.services.mediametrics.audio.hardware.VivoHardwareAnchor;
import com.vivo.services.mediametrics.audio.register.VivoRegisterAnchor;
import com.vivo.services.mediametrics.audio.subsystemcc.VivoSubsystemCcAnchor;
import com.vivo.services.mediametrics.audio.subsystemcrash.VivoSubsystemCrashAnchor;
import com.vivo.services.mediametrics.audio.subsystempcm.VivoSubsystemPcmAnchor;
import com.vivo.services.mediametrics.audio.threadexp.VivoRecordThreadExpAnchor;
import com.vivo.services.mediametrics.audio.underrun.VivoUnderrunAnchor;
import com.vivo.vivoaudiopolicy.VivoAudioPolicyManager;
import java.util.HashMap;
import java.util.LinkedList;
import vendor.vivo.hardware.vmediametrics.IVMediaMetrics;
import vendor.vivo.hardware.vmediametrics.IVMediaMetricsCallBack;
import vendor.vivo.hardware.vmediametrics.V1_0.IVMediaMetricsTransfer;

/* loaded from: classes.dex */
public class VivoMediaMetricsServiceImp {
    private static final String AIDL_HAL_SERVICE_NAME = "vendor.vivo.hardware.vmediametrics.IVMediaMetrics/default";
    public static final String AUDIOHAL_CALLBACK_TAG = "audio_hal_callback:";
    private static final String AUDIO_VAPC_AUTO_AUDIO_TEST_FSWITCH = "persist.vivo.audio.feature.audio_automated_test.enable";
    private static final int CONNECT_HAL_SERVICE_TIME = 5000;
    public static final String PASSTHROUGH_UPLOAD = "vivo.audio.passthrough.upload";
    public static final String VIVO_AUDIO_MM_VCODE_PR = "N271|";
    private static final int VIVO_MEDIAMETRICS_EPM_EXTYPE = 20000;
    private static final int VIVO_MEDIAMETRICS_PASSTHROUGH_EXTYPE_BEGIN = 1000;
    private static final int VIVO_MEDIAMETRICS_PASSTHROUGH_EXTYPE_END = 3000;
    public static final String VIVO_MEDIA_METRICS_NAME = "VivoMediaMetricsService";
    private static final long VMEDIAMETRICS_HAL_DEATH_COOKIE = 11128280;
    private Context mContext;
    private static final String TAG = VivoMediaMetricsServiceImp.class.getSimpleName();
    private static IVMediaMetrics mAidlProxy = null;
    private static vendor.vivo.hardware.vmediametrics.V1_0.IVMediaMetrics mHidlProxy = null;
    private static volatile VivoMediaMetricsServiceImp mVivoMediaMetricsServiceImp = null;
    private static VivoMmSiHandler mVivoMmSiHandler = null;
    private static HandlerThread mVivoMmSiThread = null;
    private static VivoMediaMetricsUtils mVivoMediaMetricsUtils = null;
    private static final Object mLock = new Object();
    private static VMediaMetricsAIDLReceiver mAIDLReceiver = null;
    private static VMediaMetricsHIDLReceiver mHIDLReceiver = null;
    private static int mConnectHalCount = 0;
    private static VivoEPMAnchor mVivoEpmAnchor = new VivoEPMAnchor("00099|012", 20000);
    private final RemoteCallbackList<IVivoAudioFeatureListener> mVAudioFeatureListeners = new RemoteCallbackList<>();
    private final LinkedList<VivoMediaMetricsBaseHWContent> mMmHwEvents = new LinkedList<>();
    public final HashMap<Integer, VivoMediaMetricsPassThroughDataUpload> mPassThroughHashMap = new HashMap<>();

    public static final class MSG {
        public static final int MAG_ON_REPORT_ANCHOR = 7;
        public static final int MSG_ON_AUDIO_ANCHOR_CBK_CONNECT_HAL_SERVICE = 3;
        public static final int MSG_ON_AUDIO_ANCHOR_CBK_EVENT_CACHE = 0;
        public static final int MSG_ON_AUDIO_ANCHOR_CBK_EVENT_IREPORT = 1;
        public static final int MSG_ON_AUDIO_ANCHOR_CBK_EVENT_NREPORT = 2;
        public static final int MSG_ON_AUDIO_ANCHOR_START_EVENT = 8;
        public static final int MSG_ON_CACHE_REPROT_EVENT = 5;
        public static final int MSG_ON_IREPORT_EVENT = 4;
        public static final int MSG_ON_PARSE_REPORT_ANCHOR = 6;
    }

    public static class VivoPassThoughInfo {
        public String mAnchorInfo;
        public int mExtype;

        public VivoPassThoughInfo(int extype, String anchorInfo) {
            this.mExtype = extype;
            this.mAnchorInfo = anchorInfo;
        }
    }

    private VivoMediaMetricsServiceImp(Context context) {
        VLog.d(TAG, "VivoMediaMetricsServiceImp()");
        this.mContext = context;
        mVivoMmSiThread = new HandlerThread(VIVO_MEDIA_METRICS_NAME);
        mVivoMmSiThread.start();
        mVivoMmSiHandler = new VivoMmSiHandler(mVivoMmSiThread.getLooper());
        mVivoMediaMetricsUtils = VivoMediaMetricsUtils.getInstance(context);
        mAIDLReceiver = new VMediaMetricsAIDLReceiver();
        mHIDLReceiver = new VMediaMetricsHIDLReceiver();
        registerMediaMetricsCallback();
        scheduleReportAnchorEvent(8, null, 0);
    }

    public static VivoMediaMetricsServiceImp getInstance(Context context) {
        VLog.d(TAG, "VivoMediaMetricsServiceImp getInstance()");
        if (mVivoMediaMetricsServiceImp == null) {
            synchronized (VivoMediaMetricsServiceImp.class) {
                if (mVivoMediaMetricsServiceImp == null) {
                    mVivoMediaMetricsServiceImp = new VivoMediaMetricsServiceImp(context);
                }
            }
        }
        return mVivoMediaMetricsServiceImp;
    }

    public void startVivoMediaMetricsServiceAnchor() {
        VivoMediaMetricsBaseHWContent mVivoAdspCmdAnchor = new VivoAdspCmdAnchor("00099|012", VivoAdspCmdAnchor.VIVO_AUDIO_MM_EVENTTYPE);
        addMmHwEvent(mVivoAdspCmdAnchor);
        VivoMediaMetricsBaseHWContent mVivoBusCcAnchor = new VivoBusCcAnchor("00099|012", VivoBusCcAnchor.VIVO_AUDIO_MM_EVENTTYPE);
        addMmHwEvent(mVivoBusCcAnchor);
        VivoMediaMetricsBaseHWContent mVivoHardwareAnchor = new VivoHardwareAnchor("00099|012", VivoHardwareAnchor.VIVO_AUDIO_MM_EVENTTYPE);
        addMmHwEvent(mVivoHardwareAnchor);
        VivoMediaMetricsBaseHWContent mVivoRegisterAnchor = new VivoRegisterAnchor("00099|012", 2001);
        addMmHwEvent(mVivoRegisterAnchor);
        VivoMediaMetricsBaseHWContent mVivoSubsystemCcAnchor = new VivoSubsystemCcAnchor("00099|012", VivoSubsystemCcAnchor.VIVO_AUDIO_MM_EVENTTYPE);
        addMmHwEvent(mVivoSubsystemCcAnchor);
        VivoMediaMetricsBaseHWContent mVivoSubsystemCrashAnchor = new VivoSubsystemCrashAnchor("00099|012", VivoSubsystemCrashAnchor.VIVO_AUDIO_MM_EVENTTYPE);
        addMmHwEvent(mVivoSubsystemCrashAnchor);
        VivoSubsystemPcmAnchor mVivoSubsystemPcmAnchor = new VivoSubsystemPcmAnchor("00099|012", VivoSubsystemPcmAnchor.VIVO_AUDIO_MM_EVENTTYPE);
        mVivoSubsystemPcmAnchor.setContextAndInit(this.mContext);
        addMmHwEvent(mVivoSubsystemPcmAnchor);
        VivoMediaMetricsBaseHWContent mVivoUnderrunAnchor = new VivoUnderrunAnchor("00099|012", VivoUnderrunAnchor.VIVO_AUDIO_MM_EVENTTYPE);
        addMmHwEvent(mVivoUnderrunAnchor);
        VivoMediaMetricsBaseHWContent mVivoRecordThreadExpAnchor = new VivoRecordThreadExpAnchor("00099|012", VivoRecordThreadExpAnchor.VIVO_AUDIO_MM_EVENTTYPE);
        addMmHwEvent(mVivoRecordThreadExpAnchor);
    }

    public class VivoMmSiHandler extends Handler {
        public VivoMmSiHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            String anchorInfo = null;
            VivoPassThoughInfo passThoughInfo = null;
            if (msg.what >= 0 && msg.what <= 3) {
                anchorInfo = (String) msg.obj;
            } else if (msg.what >= 4 && msg.what <= 7 && (passThoughInfo = (VivoPassThoughInfo) msg.obj) == null) {
                return;
            }
            switch (msg.what) {
                case 0:
                    VivoMediaMetricsServiceImp.this.processCacheVivoMediaMetricsAnchorInfo(anchorInfo);
                    break;
                case 1:
                    VivoMediaMetricsServiceImp.this.reportVivoMediaMetricsAnchorInfo(anchorInfo);
                    break;
                case 3:
                    VivoMediaMetricsServiceImp.this.connectVMediaMetricsHalService();
                    break;
                case 4:
                    if (VivoMediaMetricsServiceImp.this.mPassThroughHashMap.get(Integer.valueOf(passThoughInfo.mExtype)) != null) {
                        VivoMediaMetricsServiceImp.this.mPassThroughHashMap.get(Integer.valueOf(passThoughInfo.mExtype)).reportPassThroughData(passThoughInfo.mAnchorInfo);
                        break;
                    }
                    break;
                case 5:
                    if (VivoMediaMetricsServiceImp.this.mPassThroughHashMap.get(Integer.valueOf(passThoughInfo.mExtype)) != null) {
                        VivoMediaMetricsServiceImp.this.mPassThroughHashMap.get(Integer.valueOf(passThoughInfo.mExtype)).processCachePassThroughData(passThoughInfo.mAnchorInfo);
                        break;
                    }
                    break;
                case 6:
                    if (VivoMediaMetricsServiceImp.this.mPassThroughHashMap.get(Integer.valueOf(passThoughInfo.mExtype)) != null) {
                        VivoMediaMetricsServiceImp.this.mPassThroughHashMap.get(Integer.valueOf(passThoughInfo.mExtype)).onParseReportAnchor(passThoughInfo.mAnchorInfo);
                        break;
                    }
                    break;
                case 7:
                    if (VivoMediaMetricsServiceImp.this.mPassThroughHashMap.get(Integer.valueOf(passThoughInfo.mExtype)) != null) {
                        VivoMediaMetricsServiceImp.this.mPassThroughHashMap.get(Integer.valueOf(passThoughInfo.mExtype)).onReportAnchor();
                        break;
                    }
                    break;
                case 8:
                    VivoMediaMetricsServiceImp.this.startVivoMediaMetricsServiceAnchor();
                    break;
            }
        }
    }

    public void scheduleReportAnchorEvent(int what, Object value, int delay) {
        if (mVivoMmSiHandler != null) {
            Message msg = mVivoMmSiHandler.obtainMessage(what);
            msg.obj = value;
            mVivoMmSiHandler.sendMessageDelayed(msg, delay);
        }
    }

    public void registerMediaMetricsCallback() {
        VLog.d(TAG, "registerMediaMetricsCallback()");
        scheduleReportAnchorEvent(3, null, 0);
    }

    public void unregisterMediaMetricsCallback() {
        VLog.d(TAG, "unregisterMediaMetricsCallback()");
        try {
            if (mAidlProxy != null) {
                mAidlProxy.unregisterCallBack(mAIDLReceiver);
                mAidlProxy = null;
            }
            if (mHidlProxy != null) {
                mHidlProxy.unregisterReceiver(mHIDLReceiver);
                mHidlProxy = null;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public synchronized void addMmHwEvent(VivoMediaMetricsBaseHWContent event) {
        if (event != null) {
            this.mMmHwEvents.add(event);
        }
    }

    public synchronized void removeMmHwEvent(VivoMediaMetricsBaseHWContent event) {
        if (event != null) {
            this.mMmHwEvents.remove(event);
        }
    }

    public void reportVivoMediaMetricsAnchorInfo(String anchorInfo) {
        if (!anchorInfo.contains(VivoMediaMetricsHWContent.EVENTLABEL) || anchorInfo.contains(VivoMediaMetricsHWContent.EVENTDATA)) {
            if (anchorInfo.contains(VivoMediaMetricsHWContent.EVENTLABEL) && anchorInfo.contains(VivoMediaMetricsHWContent.EVENTDATA) && anchorInfo.contains("extype")) {
                String eventLabel = VivoMediaMetricsUtils.getKeyValueString(anchorInfo, VivoMediaMetricsHWContent.EVENTLABEL);
                int extype = VivoMediaMetricsUtils.getKeyValueInt(anchorInfo, "extype");
                if (mVivoEpmAnchor != null && extype == 20000 && !TextUtils.isEmpty(eventLabel)) {
                    mVivoEpmAnchor.reportVivoMediaMetricsAnchorInfo(anchorInfo);
                    return;
                }
                if (this.mPassThroughHashMap != null && !TextUtils.isEmpty(eventLabel)) {
                    if (this.mPassThroughHashMap.containsKey(Integer.valueOf(extype))) {
                        scheduleReportAnchorEvent(4, new VivoPassThoughInfo(extype, anchorInfo), 0);
                        return;
                    } else {
                        if (extype > 1000 && extype < 3000) {
                            VivoMediaMetricsPassThroughDataUpload newElement = new VivoMediaMetricsPassThroughDataUpload(extype, PASSTHROUGH_UPLOAD, this);
                            this.mPassThroughHashMap.put(Integer.valueOf(extype), newElement);
                            scheduleReportAnchorEvent(4, new VivoPassThoughInfo(extype, anchorInfo), 0);
                            return;
                        }
                        return;
                    }
                }
                return;
            }
            if (anchorInfo.startsWith(AUDIOHAL_CALLBACK_TAG)) {
                OnVivoNotifyAudioFeatureChanged(anchorInfo);
                return;
            }
            return;
        }
        String eventLabel2 = VivoMediaMetricsUtils.getKeyValueString(anchorInfo, VivoMediaMetricsHWContent.EVENTLABEL);
        int extype2 = VivoMediaMetricsUtils.getKeyValueInt(anchorInfo, "extype");
        for (int i = 0; i < this.mMmHwEvents.size(); i++) {
            VivoMediaMetricsBaseHWContent mEvent = this.mMmHwEvents.get(i);
            if (!TextUtils.isEmpty(eventLabel2) && mEvent.getEventLabel().equals(eventLabel2) && mEvent.getEventType() == extype2) {
                mEvent.reportVivoMediaMetricsAnchorInfo(anchorInfo);
            } else if (!TextUtils.isEmpty(eventLabel2) && mEvent.getEventLabel().startsWith(VIVO_AUDIO_MM_VCODE_PR)) {
                mEvent.processCacheVivoMediaMetricsAnchorInfo(anchorInfo);
            }
        }
    }

    public void processCacheVivoMediaMetricsAnchorInfo(String anchorInfo) {
        if (!anchorInfo.contains(VivoMediaMetricsHWContent.EVENTLABEL) || anchorInfo.contains(VivoMediaMetricsHWContent.EVENTDATA)) {
            if (anchorInfo.contains(VivoMediaMetricsHWContent.EVENTLABEL) && anchorInfo.contains(VivoMediaMetricsHWContent.EVENTDATA) && anchorInfo.contains("extype")) {
                String eventLabel = VivoMediaMetricsUtils.getKeyValueString(anchorInfo, VivoMediaMetricsHWContent.EVENTLABEL);
                int extype = VivoMediaMetricsUtils.getKeyValueInt(anchorInfo, "extype");
                if (mVivoEpmAnchor != null && extype == 20000 && !TextUtils.isEmpty(eventLabel)) {
                    mVivoEpmAnchor.processCacheVivoMediaMetricsAnchorInfo(anchorInfo);
                    return;
                }
                if (this.mPassThroughHashMap != null && !TextUtils.isEmpty(eventLabel)) {
                    if (this.mPassThroughHashMap.containsKey(Integer.valueOf(extype))) {
                        scheduleReportAnchorEvent(5, new VivoPassThoughInfo(extype, anchorInfo), 0);
                        return;
                    } else {
                        if (extype > 1000 && extype < 3000) {
                            VivoMediaMetricsPassThroughDataUpload newElement = new VivoMediaMetricsPassThroughDataUpload(extype, PASSTHROUGH_UPLOAD, this);
                            this.mPassThroughHashMap.put(Integer.valueOf(extype), newElement);
                            scheduleReportAnchorEvent(5, new VivoPassThoughInfo(extype, anchorInfo), 0);
                            return;
                        }
                        return;
                    }
                }
                return;
            }
            if (anchorInfo.startsWith(AUDIOHAL_CALLBACK_TAG)) {
                OnVivoNotifyAudioFeatureChanged(anchorInfo);
                return;
            }
            return;
        }
        String eventLabel2 = VivoMediaMetricsUtils.getKeyValueString(anchorInfo, VivoMediaMetricsHWContent.EVENTLABEL);
        int extype2 = VivoMediaMetricsUtils.getKeyValueInt(anchorInfo, "extype");
        for (int i = 0; i < this.mMmHwEvents.size(); i++) {
            VivoMediaMetricsBaseHWContent mEvent = this.mMmHwEvents.get(i);
            if (!TextUtils.isEmpty(eventLabel2) && mEvent.getEventLabel().equals(eventLabel2) && mEvent.getEventType() == extype2) {
                mEvent.processCacheVivoMediaMetricsAnchorInfo(anchorInfo);
            } else if (!TextUtils.isEmpty(eventLabel2) && mEvent.getEventLabel().startsWith(VIVO_AUDIO_MM_VCODE_PR)) {
                mEvent.processCacheVivoMediaMetricsAnchorInfo(anchorInfo);
            }
        }
    }

    final class VMediaMetricsAIDLReceiver extends IVMediaMetricsCallBack.Stub {
        VMediaMetricsAIDLReceiver() {
        }

        @Override // vendor.vivo.hardware.vmediametrics.IVMediaMetricsCallBack
        public void trackMediaMetricsCallBack(int event_type, String params) throws RemoteException {
            VLog.d(VivoMediaMetricsServiceImp.TAG, "VMediaMetrics AIDL trackMediaMetricsInfo JAVA  report success:" + params);
            VivoMediaMetricsServiceImp.this.processHalServiceEvent(event_type, params);
        }

        @Override // vendor.vivo.hardware.vmediametrics.IVMediaMetricsCallBack
        public int getInterfaceVersion() {
            return 0;
        }

        @Override // vendor.vivo.hardware.vmediametrics.IVMediaMetricsCallBack
        public String getInterfaceHash() {
            return "";
        }
    }

    final class AIDLDeathRecipient implements IBinder.DeathRecipient {
        AIDLDeathRecipient() {
        }

        @Override // android.os.IBinder.DeathRecipient
        public synchronized void binderDied() {
            VLog.e(VivoMediaMetricsServiceImp.TAG, "serviceDied() VMediaMetrics AIDL Service Died");
            try {
                if (VivoMediaMetricsServiceImp.mAidlProxy != null) {
                    VivoMediaMetricsServiceImp.mAidlProxy.asBinder().unlinkToDeath(this, 0);
                    VivoMediaMetricsServiceImp.mAidlProxy = null;
                    VivoMediaMetricsServiceImp.mConnectHalCount = 0;
                    VivoMediaMetricsServiceImp.this.scheduleReportAnchorEvent(3, null, 5000);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    final class VMediaMetricsHIDLReceiver extends IVMediaMetricsTransfer.Stub {
        VMediaMetricsHIDLReceiver() {
        }

        @Override // vendor.vivo.hardware.vmediametrics.V1_0.IVMediaMetricsTransfer
        public void trackMediaMetricsInfo(int event_type, String params) {
            VLog.d(VivoMediaMetricsServiceImp.TAG, "VMediaMetrics HIDL trackMediaMetricsInfo JAVA  report success:" + params);
            VivoMediaMetricsServiceImp.this.processHalServiceEvent(event_type, params);
        }
    }

    final class HIDLDeathRecipient implements IHwBinder.DeathRecipient {
        HIDLDeathRecipient() {
        }

        public void serviceDied(long cookie) {
            if (cookie == VivoMediaMetricsServiceImp.VMEDIAMETRICS_HAL_DEATH_COOKIE) {
                synchronized (VivoMediaMetricsServiceImp.mLock) {
                    VLog.e(VivoMediaMetricsServiceImp.TAG, "serviceDied() VMediaMetrics HIDL Service Died cookie:" + cookie);
                    try {
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                    if (VivoMediaMetricsServiceImp.mHidlProxy != null) {
                        VivoMediaMetricsServiceImp.mHidlProxy.unlinkToDeath(this);
                        VivoMediaMetricsServiceImp.mHidlProxy = null;
                        VivoMediaMetricsServiceImp.mConnectHalCount = 0;
                        VivoMediaMetricsServiceImp.this.scheduleReportAnchorEvent(3, null, 5000);
                    }
                }
            }
        }
    }

    void processHalServiceEvent(int event_type, String params) {
        if (params.startsWith("AnchorAutomatedEvent") && SystemProperties.getBoolean(AUDIO_VAPC_AUTO_AUDIO_TEST_FSWITCH, false)) {
            VivoAudioPolicyManager.getInstance().setPolicyParameters(params);
            return;
        }
        switch (event_type) {
            case 0:
                scheduleReportAnchorEvent(event_type, params, 0);
                break;
            case 1:
                scheduleReportAnchorEvent(event_type, params, 0);
                break;
            case 2:
                VLog.d(TAG, "onPreproccessVivoMediaMetrics() Not Report Anchor Info:" + params);
                break;
            default:
                VLog.d(TAG, "onPreproccessVivoMediaMetrics() Unsupport event:" + event_type);
                break;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean connectVMediaMetricsHalService() {
        IBinder binder;
        synchronized (mLock) {
            if (mAidlProxy == null && mHidlProxy == null) {
                if (mConnectHalCount > 50) {
                    VLog.e(TAG, "connectVMediaMetricsHalService too many times");
                    return false;
                }
                mConnectHalCount++;
                if (mAidlProxy == null) {
                    try {
                        binder = Binder.allowBlocking(ServiceManager.getService(AIDL_HAL_SERVICE_NAME));
                        mAidlProxy = IVMediaMetrics.Stub.asInterface(binder);
                    } catch (Exception e) {
                        VLog.d(TAG, "get AIDL vmediametrics service failed");
                    }
                    if (mAidlProxy != null) {
                        VLog.d(TAG, "get AIDL vmediametrics service success");
                        binder.linkToDeath(new AIDLDeathRecipient(), 0);
                        if (mAIDLReceiver == null) {
                            VLog.w(TAG, "mAIDLReceiver is null, new again");
                            mAIDLReceiver = new VMediaMetricsAIDLReceiver();
                        }
                        mAidlProxy.registerCallBack(mAIDLReceiver);
                        return true;
                    }
                    if (mAidlProxy == null && mHidlProxy == null) {
                        try {
                            mHidlProxy = vendor.vivo.hardware.vmediametrics.V1_0.IVMediaMetrics.getService();
                            if (mHidlProxy != null) {
                                VLog.d(TAG, "get HIDL vmediametrics service success");
                                mHidlProxy.linkToDeath(new HIDLDeathRecipient(), VMEDIAMETRICS_HAL_DEATH_COOKIE);
                                if (mHIDLReceiver == null) {
                                    VLog.w(TAG, "mHIDLReceiver is null, new again");
                                    mHIDLReceiver = new VMediaMetricsHIDLReceiver();
                                }
                                mHidlProxy.registerReceiver(mHIDLReceiver);
                                return true;
                            }
                        } catch (Exception e2) {
                            VLog.d(TAG, "get HIDL vmediametrics service failed");
                        }
                    }
                }
                if (mAidlProxy == null && mHidlProxy == null) {
                    scheduleReportAnchorEvent(3, null, 5000);
                }
                return false;
            }
            return true;
        }
    }

    public void registerVivoAudioFeatureListener(IVivoAudioFeatureListener listener) {
        if (listener != null) {
            synchronized (this.mVAudioFeatureListeners) {
                this.mVAudioFeatureListeners.register(listener);
            }
        }
    }

    public void unregisterVivoAudioFeatureListener(IVivoAudioFeatureListener listener) {
        if (listener != null) {
            synchronized (this.mVAudioFeatureListeners) {
                this.mVAudioFeatureListeners.unregister(listener);
            }
        }
    }

    public void OnVivoNotifyAudioFeatureChanged(String keyValues) {
        try {
            try {
                synchronized (this.mVAudioFeatureListeners) {
                    int N = this.mVAudioFeatureListeners.beginBroadcast();
                    for (int i = 0; i < N; i++) {
                        this.mVAudioFeatureListeners.getBroadcastItem(i).notifyAudioFeatureChanged(keyValues);
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        } finally {
            this.mVAudioFeatureListeners.finishBroadcast();
        }
    }
}
