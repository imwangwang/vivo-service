package com.vivo.services.scenerecognize;

import android.app.ActivityManagerNative;
import android.app.IVivoProcessObserver;
import android.content.ComponentName;
import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Binder;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import android.os.RemoteCallbackList;
import android.os.SystemProperties;
import android.os.UEventObserver;
import com.android.internal.util.DumpUtils;
import com.android.server.net.watchlist.vivonetevolve.netsched.NetSchedConfigurator;
import com.vivo.common.utils.VLog;
import com.vivo.framework.scenerecognize.ICallback;
import com.vivo.framework.scenerecognize.ISceneRecognize;
import com.vivo.framework.scenerecognize.SceneEvent;
import com.vivo.framework.scenerecognize.SceneParams;
import com.vivo.sensor.brightness.info.AutoList;
import com.vivo.sensor.implement.VivoSensorImpl;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import java.io.File;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;

/* loaded from: classes.dex */
public class SceneSensorService extends ISceneRecognize.Stub {
    private static final int MSG_FIRST_NONWAKEUP_DATA = 4;
    private static final int MSG_FIRST_WAKEUP_DATA = 3;
    private static final int MSG_GET_SCENE_LIST = 2;
    private static final int MSG_REGISTER_SCENE_ACTIVITY = 1;
    private static final String SENSOR_SUB_UEVENT_FIRMWARE = "FIRMWARE=";
    private static final String SENSOR_SUB_UEVENT_MATCH = "DEVPATH=/devices/virtual/sensorhub/monitor";
    private static final String TAG = "SceneSensorService";
    private HashMap<String, HashMap<String, SceneParams>> mAllSceneParams;
    private HashMap<String, HashMap<ICallback, HashSet<String>>> mCallbacks;
    private Context mContext;
    private SceneHandler mHandler;
    private SensorEventListener mNonWakeupListener;
    private int[] mNonWakeupSceneList;
    private IVivoProcessObserver mProcessObserver;
    private HashMap<String, HashMap<String, SceneEvent>> mRecentData;
    private HashMap<String, RemoteCallbackList<ICallback>> mRemoteCallbacks;
    private HashMap<String, Sensor> mSensor;
    private UEventObserver mSensorHubObserver;
    private SensorManager mSensorManager;
    private HashMap<String, HashMap<String, SceneParams>> mSetSceneParams;
    private VivoSensorImpl mVivoSensorImpl;
    private SensorEventListener mWakeupListener;
    private int[] mWakeupSceneList;
    private static int mGetListCount = 0;
    private static final boolean QCOMPLAT = SystemProperties.get(ISystemPropKey.PRODUCT_SOLUTION, "unkown").toLowerCase().equals(NetSchedConfigurator.SOLUTION_QCOM);
    private static boolean isSlpi = false;
    private static boolean isAdspDtbExist = false;

    private static native int[] nativeGetSceneList(boolean z);

    private static native boolean nativeSetSceneParams(int i, int i2, SceneParams sceneParams);

    public SceneSensorService() {
        this.mContext = null;
        this.mVivoSensorImpl = null;
        this.mHandler = null;
        this.mSensorManager = null;
        this.mSensor = new HashMap<>();
        this.mCallbacks = new HashMap<>();
        this.mRemoteCallbacks = new HashMap<>();
        this.mSetSceneParams = new HashMap<>();
        this.mAllSceneParams = new HashMap<>();
        this.mRecentData = new HashMap<>();
        this.mWakeupSceneList = null;
        this.mNonWakeupSceneList = null;
        this.mProcessObserver = new IVivoProcessObserver.Stub() { // from class: com.vivo.services.scenerecognize.SceneSensorService.1
            public void onForegroundActivitiesChanged(int pid, int uid, boolean foregroundActivities, String packageName, String processName, ComponentName cpn) {
            }

            public void onForegroundServicesChanged(int pid, int uid, int serviceTypes, String packageName, String processName) {
            }

            public void onProcessDied(int pid, int uid, String packageName, String processName) throws Throwable {
                SceneSensorService.this.handleProcessDied(pid, uid, packageName, processName);
            }

            public void onProcessCreated(int pid, int uid, String packageName, String processName) {
            }
        };
        this.mWakeupListener = new SensorEventListener() { // from class: com.vivo.services.scenerecognize.SceneSensorService.2
            @Override // android.hardware.SensorEventListener
            public void onSensorChanged(SensorEvent event) throws Throwable {
                if (event.sensor.getType() == 66601) {
                    SceneSensorService.this.handleSceneSensorChanged(event, true);
                }
            }

            @Override // android.hardware.SensorEventListener
            public void onAccuracyChanged(Sensor sensor, int accuracy) {
                if (sensor.getType() == 66601) {
                    SceneSensorService.this.handleAccuracyChanged(accuracy, true);
                }
            }
        };
        this.mNonWakeupListener = new SensorEventListener() { // from class: com.vivo.services.scenerecognize.SceneSensorService.3
            @Override // android.hardware.SensorEventListener
            public void onSensorChanged(SensorEvent event) throws Throwable {
                if (event.sensor.getType() == 66601) {
                    SceneSensorService.this.handleSceneSensorChanged(event, false);
                }
            }

            @Override // android.hardware.SensorEventListener
            public void onAccuracyChanged(Sensor sensor, int accuracy) {
                if (sensor.getType() == 66601) {
                    SceneSensorService.this.handleAccuracyChanged(accuracy, false);
                }
            }
        };
        this.mSensorHubObserver = new UEventObserver() { // from class: com.vivo.services.scenerecognize.SceneSensorService.4
            public void onUEvent(UEventObserver.UEvent event) {
                try {
                    String state = event.get("SENSOR_HUB_STATE");
                    String firmware = event.get("FIRMWARE");
                    String action = event.get("ACTION");
                    if ("on".equals(state) || "ready".equals(state)) {
                        SceneSensorService.this.sendParamsForSensorhubReboot();
                    } else if ("add".equals(action)) {
                        if ("slpi.mdt".equals(firmware) && SceneSensorService.isSlpi) {
                            SceneSensorService.this.sendParamsForSensorhubReboot();
                        } else if ("adsp_dtb.mdt".equals(firmware) && SceneSensorService.isAdspDtbExist) {
                            SceneSensorService.this.sendParamsForSensorhubReboot();
                        } else if ("adsp.mdt".equals(firmware) && !SceneSensorService.isAdspDtbExist) {
                            SceneSensorService.this.sendParamsForSensorhubReboot();
                        }
                    }
                } catch (Exception e) {
                    VLog.e(SceneSensorService.TAG, "onUEvent e:" + e);
                }
            }
        };
    }

    public SceneSensorService(Context context) {
        this.mContext = null;
        this.mVivoSensorImpl = null;
        this.mHandler = null;
        this.mSensorManager = null;
        this.mSensor = new HashMap<>();
        this.mCallbacks = new HashMap<>();
        this.mRemoteCallbacks = new HashMap<>();
        this.mSetSceneParams = new HashMap<>();
        this.mAllSceneParams = new HashMap<>();
        this.mRecentData = new HashMap<>();
        this.mWakeupSceneList = null;
        this.mNonWakeupSceneList = null;
        this.mProcessObserver = new IVivoProcessObserver.Stub() { // from class: com.vivo.services.scenerecognize.SceneSensorService.1
            public void onForegroundActivitiesChanged(int pid, int uid, boolean foregroundActivities, String packageName, String processName, ComponentName cpn) {
            }

            public void onForegroundServicesChanged(int pid, int uid, int serviceTypes, String packageName, String processName) {
            }

            public void onProcessDied(int pid, int uid, String packageName, String processName) throws Throwable {
                SceneSensorService.this.handleProcessDied(pid, uid, packageName, processName);
            }

            public void onProcessCreated(int pid, int uid, String packageName, String processName) {
            }
        };
        this.mWakeupListener = new SensorEventListener() { // from class: com.vivo.services.scenerecognize.SceneSensorService.2
            @Override // android.hardware.SensorEventListener
            public void onSensorChanged(SensorEvent event) throws Throwable {
                if (event.sensor.getType() == 66601) {
                    SceneSensorService.this.handleSceneSensorChanged(event, true);
                }
            }

            @Override // android.hardware.SensorEventListener
            public void onAccuracyChanged(Sensor sensor, int accuracy) {
                if (sensor.getType() == 66601) {
                    SceneSensorService.this.handleAccuracyChanged(accuracy, true);
                }
            }
        };
        this.mNonWakeupListener = new SensorEventListener() { // from class: com.vivo.services.scenerecognize.SceneSensorService.3
            @Override // android.hardware.SensorEventListener
            public void onSensorChanged(SensorEvent event) throws Throwable {
                if (event.sensor.getType() == 66601) {
                    SceneSensorService.this.handleSceneSensorChanged(event, false);
                }
            }

            @Override // android.hardware.SensorEventListener
            public void onAccuracyChanged(Sensor sensor, int accuracy) {
                if (sensor.getType() == 66601) {
                    SceneSensorService.this.handleAccuracyChanged(accuracy, false);
                }
            }
        };
        this.mSensorHubObserver = new UEventObserver() { // from class: com.vivo.services.scenerecognize.SceneSensorService.4
            public void onUEvent(UEventObserver.UEvent event) {
                try {
                    String state = event.get("SENSOR_HUB_STATE");
                    String firmware = event.get("FIRMWARE");
                    String action = event.get("ACTION");
                    if ("on".equals(state) || "ready".equals(state)) {
                        SceneSensorService.this.sendParamsForSensorhubReboot();
                    } else if ("add".equals(action)) {
                        if ("slpi.mdt".equals(firmware) && SceneSensorService.isSlpi) {
                            SceneSensorService.this.sendParamsForSensorhubReboot();
                        } else if ("adsp_dtb.mdt".equals(firmware) && SceneSensorService.isAdspDtbExist) {
                            SceneSensorService.this.sendParamsForSensorhubReboot();
                        } else if ("adsp.mdt".equals(firmware) && !SceneSensorService.isAdspDtbExist) {
                            SceneSensorService.this.sendParamsForSensorhubReboot();
                        }
                    }
                } catch (Exception e) {
                    VLog.e(SceneSensorService.TAG, "onUEvent e:" + e);
                }
            }
        };
        this.mContext = context;
        this.mSensorManager = (SensorManager) this.mContext.getSystemService("sensor");
        try {
            ActivityManagerNative.getDefault().registerVivoProcessObserver(this.mProcessObserver, 4);
        } catch (Exception e) {
            VLog.d(TAG, "registerVivoProcessObserver fail = " + e);
        }
        this.mVivoSensorImpl = VivoSensorImpl.getInstance(context);
        startHandler();
    }

    private void startHandler() {
        HandlerThread thread = new HandlerThread(TAG);
        thread.start();
        this.mHandler = new SceneHandler(thread.getLooper());
        this.mHandler.sendEmptyMessage(1);
        this.mHandler.sendEmptyMessageDelayed(2, 1000L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleProcessDied(int pid, int uid, String packageName, String processName) throws Throwable {
        try {
            try {
                synchronized (this.mCallbacks) {
                    try {
                        Iterator<Map.Entry<String, HashMap<ICallback, HashSet<String>>>> iter = this.mCallbacks.entrySet().iterator();
                        boolean remove = false;
                        while (iter.hasNext()) {
                            String wakeup = iter.next().getKey();
                            HashMap<ICallback, HashSet<String>> local = this.mCallbacks.get(wakeup);
                            int beforesize = local.size();
                            Iterator<Map.Entry<ICallback, HashSet<String>>> iterator = local.entrySet().iterator();
                            while (iterator.hasNext()) {
                                Map.Entry<ICallback, HashSet<String>> entry = iterator.next();
                                ICallback callback = entry.getKey();
                                Iterator<String> it = entry.getValue().iterator();
                                while (true) {
                                    if (!it.hasNext()) {
                                        break;
                                    }
                                    String value = it.next();
                                    if (pid == Integer.parseInt(value.split(":_")[3]) && packageName.equals(value.split(":_")[1])) {
                                        VLog.d(TAG, "onProcessDied wakeup = " + wakeup + " pkg = " + packageName + " process = " + processName + " activity = " + value.split(":_")[2] + " hash = " + entry.getKey().asBinder().hashCode() + " pid = " + pid);
                                        iterator.remove();
                                        remove = true;
                                        break;
                                    }
                                    remove = remove;
                                }
                                HashSet<String> set = getSet(callback, "true".equals(wakeup));
                                if (set == null || set.isEmpty()) {
                                    this.mRemoteCallbacks.get(wakeup).unregister(getCallback(callback, "true".equals(wakeup)));
                                }
                            }
                            boolean remove2 = remove;
                            if (beforesize > 0 && local.size() == 0) {
                                iter.remove();
                            }
                            remove = remove2;
                        }
                        if (remove) {
                            removeSceneParamsDied(packageName, pid);
                        }
                        return;
                    } catch (Throwable th) {
                        th = th;
                    }
                }
            } catch (Throwable th2) {
                th = th2;
            }
            try {
                throw th;
            } catch (Exception e) {
                e = e;
                VLog.e(TAG, "onProcessDied exception = " + e);
            }
        } catch (Exception e2) {
            e = e2;
        }
    }

    public boolean registerSceneListener(ICallback callback, SceneParams paras, boolean wakeUp, String pkg, String className, int pid) throws Throwable {
        VLog.d(TAG, "registerSceneListener type = " + paras.getSceneType() + " wakeUp = " + wakeUp + " sample = " + paras.getSamplingPeriodUs() + " max = " + paras.getMaxReportLatencyUs() + " by pkg = " + pkg + " class name = " + className + " hash = " + callback.asBinder().hashCode() + " pid = " + pid);
        synchronized (this.mCallbacks) {
            try {
            } catch (Throwable th) {
                th = th;
            }
            try {
                String wakeupStr = String.valueOf(wakeUp);
                HashMap<ICallback, HashSet<String>> local = this.mCallbacks.get(wakeupStr);
                boolean addParams = addSceneParams(paras, wakeUp, pkg, className, pid);
                VLog.d(TAG, "registerSceneListener addParams = " + addParams);
                if (!addParams) {
                    return false;
                }
                addCallback(callback, wakeUp, paras.getSceneType(), pkg, className, pid);
                if (local != null) {
                    for (HashSet<String> set : local.values()) {
                        Iterator<String> it = set.iterator();
                        while (it.hasNext()) {
                            String string = it.next();
                            if (String.valueOf(paras.getSceneType()).equals(string.split(":_")[0])) {
                                handleFirstData(callback, wakeUp, paras.getSceneType());
                                return true;
                            }
                        }
                    }
                }
                return true;
            } catch (Throwable th2) {
                th = th2;
                throw th;
            }
        }
    }

    private void addCallback(ICallback callback, boolean wakeUp, int sceneType, String pkg, String className, int pid) {
        String wakeupStr = String.valueOf(wakeUp);
        HashMap<ICallback, HashSet<String>> local = this.mCallbacks.get(wakeupStr);
        HashSet<String> set = getSet(callback, wakeUp);
        if (set == null) {
            set = new HashSet<>();
        }
        set.add(sceneType + ":_" + pkg + ":_" + className + ":_" + pid);
        if (local == null) {
            local = new HashMap<>();
        }
        local.put(getCallback(callback, wakeUp), set);
        this.mCallbacks.put(wakeupStr, local);
        if (getCallback(callback, wakeUp) == callback) {
            RemoteCallbackList<ICallback> remote = this.mRemoteCallbacks.get(wakeupStr);
            if (remote == null) {
                remote = new RemoteCallbackList<>();
            }
            remote.register(callback);
            this.mRemoteCallbacks.put(wakeupStr, remote);
        }
    }

    private void handleFirstData(ICallback iCallback, boolean z, int i) {
        Message messageObtainMessage = this.mHandler.obtainMessage(z ? 3 : 4, getCallback(iCallback, z));
        if (messageObtainMessage.arg1 != i) {
            messageObtainMessage.arg1 = i;
            messageObtainMessage.arg2 = z ? 1 : 0;
            messageObtainMessage.obj = getCallback(iCallback, z);
            this.mHandler.sendMessageDelayed(messageObtainMessage, 100L);
        }
    }

    public void unregisterSceneListener(ICallback callback, int sceneType, boolean wakeUp, String pkg, String className, int pid) {
        HashMap<ICallback, HashSet<String>> local;
        HashMap<ICallback, HashSet<String>> local2;
        HashMap<ICallback, HashSet<String>> local3;
        HashSet<String> set;
        VLog.d(TAG, "unregisterSceneListener wakeUp = " + wakeUp + " type = " + sceneType + " by pkg = " + pkg + " class name = " + className + " hash = " + callback.asBinder().hashCode() + " pid = " + pid);
        synchronized (this.mCallbacks) {
            String wakeupStr = String.valueOf(wakeUp);
            HashMap<ICallback, HashSet<String>> local4 = this.mCallbacks.get(wakeupStr);
            local4.size();
            HashSet<String> set2 = getSet(callback, wakeUp);
            if (set2 == null) {
                local = local4;
            } else if (sceneType == 0) {
                this.mRemoteCallbacks.get(wakeupStr).unregister(getCallback(callback, wakeUp));
                local4.remove(getCallback(callback, wakeUp));
                Iterator<String> it = set2.iterator();
                while (it.hasNext()) {
                    String value = it.next();
                    int scene = Integer.parseInt(value.split(":_")[0]);
                    String dest = scene + ":_" + pkg + ":_" + className + ":_" + pid;
                    if (dest.equals(value)) {
                        local3 = local4;
                        set = set2;
                        removeSceneParams(scene, wakeupStr, pkg, className, pid);
                    } else {
                        local3 = local4;
                        set = set2;
                    }
                    set2 = set;
                    local4 = local3;
                }
                local = local4;
            } else {
                set2.remove(sceneType + ":_" + pkg + ":_" + className + ":_" + pid);
                if (set2.isEmpty()) {
                    this.mRemoteCallbacks.get(wakeupStr).unregister(getCallback(callback, wakeUp));
                    local2 = local4;
                    local2.remove(getCallback(callback, wakeUp));
                } else {
                    local2 = local4;
                    local2.put(getCallback(callback, wakeUp), set2);
                }
                local = local2;
                removeSceneParams(sceneType, wakeupStr, pkg, className, pid);
            }
            if (local.size() == 0) {
                this.mCallbacks.remove(wakeupStr);
            } else {
                this.mCallbacks.put(wakeupStr, local);
            }
        }
    }

    private boolean addSceneParams(SceneParams paras, boolean wakeUp, String pkg, String className, int pid) {
        boolean result;
        synchronized (this.mAllSceneParams) {
            result = true;
            String wakeupStr = String.valueOf(wakeUp);
            paras.setSamplingPeriodUs(SceneUtils.getDelay(paras.getSamplingPeriodUs()));
            int scene = paras.getSceneType();
            HashMap<String, SceneParams> local = this.mSetSceneParams.get(wakeupStr);
            if (local == null || local.get(String.valueOf(scene)) == null) {
                result = enableScene(paras, wakeUp);
                if (result) {
                    if (local == null) {
                        local = new HashMap<>();
                    }
                    local.put(String.valueOf(scene), paras);
                    this.mSetSceneParams.put(wakeupStr, local);
                }
            } else {
                SceneParams setParam = local.get(String.valueOf(scene));
                int samplingPeriodUs = paras.getSamplingPeriodUs() < setParam.getSamplingPeriodUs() ? paras.getSamplingPeriodUs() : setParam.getSamplingPeriodUs();
                int maxReportLatencyUs = paras.getMaxReportLatencyUs() < setParam.getMaxReportLatencyUs() ? paras.getMaxReportLatencyUs() : setParam.getMaxReportLatencyUs();
                SceneParams optimalParas = new SceneParams(scene, samplingPeriodUs, maxReportLatencyUs);
                if (!setParam.equals(optimalParas) && (result = updateSceneParams(optimalParas, String.valueOf(wakeUp)))) {
                    local.put(String.valueOf(scene), optimalParas);
                    this.mSetSceneParams.put(wakeupStr, local);
                }
            }
            if (result) {
                String key = String.valueOf(scene + ":_" + pkg + ":_" + className + ":_" + pid);
                HashMap<String, SceneParams> all = this.mAllSceneParams.get(wakeupStr);
                if (all == null) {
                    all = new HashMap<>();
                }
                all.put(key, paras);
                this.mAllSceneParams.put(wakeupStr, all);
            }
        }
        return result;
    }

    private void removeSceneParams(int sceneType, String wakeup, String pkg, String className, int pid) {
        try {
            synchronized (this.mAllSceneParams) {
                this.mAllSceneParams.get(wakeup).remove(sceneType + ":_" + pkg + ":_" + className + ":_" + pid);
                SceneParams optimalParas = this.mSetSceneParams.get(wakeup).get(String.valueOf(sceneType));
                SceneParams newoptimalParas = null;
                if (optimalParas == null) {
                    return;
                }
                for (Map.Entry<String, SceneParams> entry : this.mAllSceneParams.get(wakeup).entrySet()) {
                    if (String.valueOf(sceneType).equals(entry.getKey().split(":_")[0])) {
                        newoptimalParas = getOptimalParas(entry.getValue(), newoptimalParas);
                    }
                }
                if (newoptimalParas == null) {
                    this.mSetSceneParams.get(wakeup).remove(String.valueOf(sceneType));
                    HashMap<String, SceneEvent> data = this.mRecentData.get(wakeup);
                    if (data != null) {
                        data.remove(String.valueOf(sceneType));
                    }
                    if (this.mSensor.get(wakeup) != null) {
                        nativeSetSceneParams(this.mSensor.get(wakeup).getHandle(), 1, optimalParas);
                        this.mVivoSensorImpl.notifySceneStatus(sceneType, -1.0f);
                    }
                } else if (!optimalParas.equals(newoptimalParas)) {
                    this.mSetSceneParams.get(wakeup).put(String.valueOf(sceneType), newoptimalParas);
                    updateSceneParams(newoptimalParas, wakeup);
                }
            }
        } catch (Exception e) {
            VLog.e(TAG, "removeSceneParams exception = " + e);
        }
    }

    private void removeSceneParamsDied(String pkg, int pid) {
        synchronized (this.mAllSceneParams) {
            Iterator<Map.Entry<String, HashMap<String, SceneParams>>> iter = this.mAllSceneParams.entrySet().iterator();
            while (iter.hasNext()) {
                boolean remove = false;
                String wakeup = iter.next().getKey();
                Iterator<Map.Entry<String, SceneParams>> iterator = this.mAllSceneParams.get(wakeup).entrySet().iterator();
                while (iterator.hasNext()) {
                    String key = iterator.next().getKey();
                    if (pkg.equals(key.split(":_")[1]) && pid == Integer.parseInt(key.split(":_")[3])) {
                        iterator.remove();
                        remove = true;
                    }
                }
                if (remove) {
                    updateSceneParamsDied(wakeup);
                    if (this.mAllSceneParams.get(wakeup) == null) {
                        iter.remove();
                    }
                }
            }
        }
    }

    private void updateSceneParamsDied(String wakeup) {
        try {
            HashMap<String, SceneParams> newSceneParams = new HashMap<>();
            for (Map.Entry<String, SceneParams> entry : this.mAllSceneParams.get(wakeup).entrySet()) {
                String scene = entry.getKey().split(":_")[0];
                newSceneParams.put(scene, getOptimalParas(entry.getValue(), newSceneParams.get(scene)));
            }
            Iterator<Map.Entry<String, SceneParams>> iter = this.mSetSceneParams.get(wakeup).entrySet().iterator();
            while (iter.hasNext()) {
                Map.Entry<String, SceneParams> entry2 = iter.next();
                SceneParams param = entry2.getValue();
                SceneParams optimalParas = newSceneParams.get(entry2.getKey());
                if (optimalParas == null) {
                    if (this.mSensor.get(wakeup) != null) {
                        nativeSetSceneParams(this.mSensor.get(wakeup).getHandle(), 1, param);
                        this.mVivoSensorImpl.notifySceneStatus(param.getSceneType(), -1.0f);
                    }
                    HashMap<String, SceneEvent> data = this.mRecentData.get(wakeup);
                    if (data != null) {
                        data.remove(entry2.getKey());
                    }
                    iter.remove();
                } else if (!param.equals(optimalParas)) {
                    this.mSetSceneParams.get(wakeup).put(entry2.getKey(), optimalParas);
                    updateSceneParams(optimalParas, wakeup);
                }
            }
        } catch (Exception e) {
            VLog.e(TAG, "updateSceneParamsDied wakeup = " + wakeup + " exception = " + e);
        }
    }

    private HashSet<String> getSet(ICallback callback, boolean wakeup) {
        HashMap<ICallback, HashSet<String>> local = this.mCallbacks.get(String.valueOf(wakeup));
        if (local == null) {
            return null;
        }
        for (ICallback value : local.keySet()) {
            if (value.asBinder() == callback.asBinder()) {
                HashSet<String> set = local.get(value);
                return set;
            }
        }
        return null;
    }

    private ICallback getCallback(ICallback callback, boolean wakeup) {
        HashMap<ICallback, HashSet<String>> local = this.mCallbacks.get(String.valueOf(wakeup));
        if (local == null) {
            return callback;
        }
        for (ICallback value : local.keySet()) {
            if (value.asBinder() == callback.asBinder()) {
                return value;
            }
        }
        return callback;
    }

    private boolean enableScene(SceneParams param, boolean wakeUp) {
        Sensor sensor = this.mSensor.get(String.valueOf(wakeUp));
        if (sensor == null) {
            return false;
        }
        return nativeSetSceneParams(sensor.getHandle(), 2, param);
    }

    private boolean updateSceneParams(SceneParams param, String wakeUp) {
        Sensor sensor = this.mSensor.get(wakeUp);
        if (sensor == null) {
            return false;
        }
        return nativeSetSceneParams(sensor.getHandle(), 4, param);
    }

    private SceneParams getOptimalParas(SceneParams src, SceneParams dest) {
        if (dest == null) {
            return src;
        }
        dest.setSamplingPeriodUs(dest.getSamplingPeriodUs() < src.getSamplingPeriodUs() ? dest.getSamplingPeriodUs() : src.getSamplingPeriodUs());
        dest.setMaxReportLatencyUs(dest.getMaxReportLatencyUs() < src.getMaxReportLatencyUs() ? dest.getMaxReportLatencyUs() : src.getMaxReportLatencyUs());
        return dest;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleSceneSensorChanged(SensorEvent event, boolean wakeup) throws Throwable {
        int sceneType;
        float[] values;
        int sceneType2;
        float[] values2;
        SensorEvent sensorEvent = event;
        synchronized (this.mCallbacks) {
            try {
            } catch (Throwable th) {
                th = th;
            }
            try {
                RemoteCallbackList<ICallback> local = this.mRemoteCallbacks.get(String.valueOf(wakeup));
                try {
                    if (local == null) {
                        return;
                    }
                    try {
                        char c = 0;
                        int sceneType3 = ((int) sensorEvent.values[0]) / 100;
                        float[] values3 = SceneUtils.convertArrayValues(event);
                        int i = local.beginBroadcast();
                        ArrayList<String> classNames = new ArrayList<>();
                        while (true) {
                            int i2 = i - 1;
                            if (i <= 0) {
                                break;
                            }
                            ICallback listener = local.getBroadcastItem(i2);
                            if (listener == null) {
                                sceneType = sceneType3;
                                values = values3;
                            } else {
                                HashSet<String> sets = this.mCallbacks.get(String.valueOf(wakeup)).get(listener);
                                if (sets == null) {
                                    sceneType = sceneType3;
                                    values = values3;
                                } else {
                                    Iterator<String> it = sets.iterator();
                                    while (it.hasNext()) {
                                        String value = it.next();
                                        String[] status = value.split(":_");
                                        if (!String.valueOf(sceneType3).equals(status[c])) {
                                            sceneType2 = sceneType3;
                                            values2 = values3;
                                        } else if (classNames.contains(status[2])) {
                                            sceneType2 = sceneType3;
                                            values2 = values3;
                                        } else {
                                            int i3 = sensorEvent.accuracy;
                                            long j = sensorEvent.timestamp;
                                            values2 = values3;
                                            SceneEvent sceneEvent = new SceneEvent(values2, i3, j);
                                            listener.onSceneStatusChanged(sceneType3, sceneEvent);
                                            this.mVivoSensorImpl.notifySceneStatus(sceneType3, sceneEvent.values[0]);
                                            try {
                                                VLog.e(TAG, "onSceneStatusChanged i = " + i2 + " scene = " + sceneType3 + " wakeup = " + wakeup);
                                                HashMap<String, SceneEvent> data = this.mRecentData.get(String.valueOf(wakeup));
                                                if (data == null) {
                                                    data = new HashMap<>();
                                                }
                                                data.put(String.valueOf(sceneType3), sceneEvent);
                                                sceneType2 = sceneType3;
                                                this.mRecentData.put(String.valueOf(wakeup), data);
                                                classNames.add(status[2]);
                                            } catch (Exception e) {
                                                e = e;
                                                VLog.e(TAG, "handleSceneSensorChanged exception = " + e);
                                                local.finishBroadcast();
                                            }
                                        }
                                        values3 = values2;
                                        sceneType3 = sceneType2;
                                        c = 0;
                                        sensorEvent = event;
                                    }
                                    sceneType = sceneType3;
                                    values = values3;
                                }
                            }
                            values3 = values;
                            i = i2;
                            sceneType3 = sceneType;
                            c = 0;
                            sensorEvent = event;
                        }
                        local.finishBroadcast();
                    } catch (Exception e2) {
                        e = e2;
                    } catch (Throwable th2) {
                        th = th2;
                        local.finishBroadcast();
                        throw th;
                    }
                } catch (Throwable th3) {
                    th = th3;
                }
            } catch (Throwable th4) {
                th = th4;
                throw th;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleAccuracyChanged(int accuracy, boolean wakeup) {
        HashSet<String> sets;
        synchronized (this.mCallbacks) {
            RemoteCallbackList<ICallback> local = this.mRemoteCallbacks.get(String.valueOf(wakeup));
            try {
                if (local == null) {
                    return;
                }
                try {
                    int i = local.beginBroadcast();
                    ArrayList<String> classNames = new ArrayList<>();
                    while (true) {
                        int i2 = i - 1;
                        if (i <= 0) {
                            break;
                        }
                        ICallback listener = local.getBroadcastItem(i2);
                        if (listener != null && (sets = this.mCallbacks.get(String.valueOf(wakeup)).get(listener)) != null) {
                            Iterator<String> it = sets.iterator();
                            while (it.hasNext()) {
                                String value = it.next();
                                String[] status = value.split(":_");
                                if (!classNames.contains(status[2])) {
                                    listener.onAccuracyChanged(Integer.parseInt(status[0]), accuracy);
                                    classNames.add(status[2]);
                                }
                            }
                        }
                        i = i2;
                    }
                } catch (Exception e) {
                    VLog.e(TAG, "handleAccuracyChanged exception = " + e);
                    local.finishBroadcast();
                }
            } finally {
                local.finishBroadcast();
            }
        }
    }

    private class SceneHandler extends Handler {
        public SceneHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    SceneSensorService.this.registerSceneActivity();
                    break;
                case 2:
                    SceneSensorService.this.getSceneList();
                    break;
                case 3:
                    SceneSensorService.this.reportFirstData(msg.arg1, msg.arg2, (ICallback) msg.obj);
                    break;
                case 4:
                    SceneSensorService.this.reportFirstData(msg.arg1, msg.arg2, (ICallback) msg.obj);
                    break;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void registerSceneActivity() {
        if (this.mSensorManager != null) {
            Sensor sensor = this.mSensorManager.getDefaultSensor(66601, true);
            if (sensor != null) {
                boolean register = this.mSensorManager.registerListener(this.mWakeupListener, sensor, 0, this.mHandler);
                VLog.d(TAG, "registerSceneActivity wakeup register = " + register);
                if (register) {
                    this.mSensor.put(String.valueOf(true), sensor);
                }
            }
            Sensor sensor2 = this.mSensorManager.getDefaultSensor(66601, false);
            if (sensor2 != null) {
                boolean register2 = this.mSensorManager.registerListener(this.mNonWakeupListener, sensor2, 0, this.mHandler);
                VLog.d(TAG, "registerSceneActivity nonwakeup register = " + register2);
                if (register2) {
                    this.mSensor.put(String.valueOf(false), sensor2);
                }
            }
        }
        if (!QCOMPLAT) {
            this.mSensorHubObserver.startObserving(SENSOR_SUB_UEVENT_MATCH);
            return;
        }
        this.mSensorHubObserver.startObserving(SENSOR_SUB_UEVENT_FIRMWARE);
        File file = new File("vendor/firmware_mnt/image/slpi.mdt");
        isSlpi = file.exists();
        File file2 = new File("vendor/firmware_mnt/image/adsp_dtb.mdt");
        isAdspDtbExist = file2.exists();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void getSceneList() {
        mGetListCount++;
        this.mWakeupSceneList = nativeGetSceneList(true);
        this.mNonWakeupSceneList = nativeGetSceneList(false);
        if (this.mWakeupSceneList != null) {
            VLog.d(TAG, "getSceneList wakeup type = " + Arrays.toString(this.mWakeupSceneList));
        } else {
            VLog.d(TAG, "getSceneList wakeup list null");
        }
        if (this.mNonWakeupSceneList != null) {
            VLog.d(TAG, "getSceneList non wakeup type = " + Arrays.toString(this.mNonWakeupSceneList));
        } else {
            VLog.d(TAG, "getSceneList non wakeup list null");
        }
        if (this.mWakeupSceneList != null || this.mNonWakeupSceneList != null) {
            if (mGetListCount > 0) {
                this.mHandler.sendEmptyMessageDelayed(2, 1000L);
            }
            mGetListCount = -1;
        } else if (mGetListCount < 20) {
            this.mHandler.sendEmptyMessageDelayed(2, 1000L);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void reportFirstData(int sceneType, int wakeup, ICallback callback) {
        try {
            HashMap<String, HashMap<String, SceneEvent>> map = this.mRecentData;
            boolean z = true;
            if (wakeup != 1) {
                z = false;
            }
            HashMap<String, SceneEvent> data = map.get(String.valueOf(z));
            SceneEvent sceneEvent = data.get(String.valueOf(sceneType));
            if (sceneEvent != null) {
                callback.onSceneStatusChanged(sceneType, sceneEvent);
                this.mVivoSensorImpl.notifySceneStatus(sceneType, sceneEvent.values[0]);
            }
        } catch (Exception e) {
            VLog.e(TAG, "reportFirstData exception = " + e);
        }
    }

    public boolean isPkgInWhiteList(String pkg, int type) {
        return AutoList.getInstance().isSceneWhiteList(pkg, type);
    }

    public boolean checkSceneExist(int scene, boolean wakeUp) {
        if (wakeUp) {
            if (this.mWakeupSceneList != null) {
                for (int value : this.mWakeupSceneList) {
                    if (value == scene) {
                        return true;
                    }
                }
            }
            return false;
        }
        if (this.mNonWakeupSceneList != null) {
            for (int value2 : this.mNonWakeupSceneList) {
                if (value2 == scene) {
                    return true;
                }
            }
        }
        return false;
    }

    public int[] getSceneList(boolean wakeUp) {
        if (wakeUp) {
            return this.mWakeupSceneList;
        }
        return this.mNonWakeupSceneList;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendParamsForSensorhubReboot() {
        synchronized (this.mAllSceneParams) {
            Iterator<Map.Entry<String, HashMap<String, SceneParams>>> iter = this.mSetSceneParams.entrySet().iterator();
            while (iter.hasNext()) {
                String wakeup = iter.next().getKey();
                Iterator<Map.Entry<String, SceneParams>> iterator = this.mSetSceneParams.get(wakeup).entrySet().iterator();
                while (iterator.hasNext()) {
                    SceneParams param = iterator.next().getValue();
                    Sensor sensor = this.mSensor.get(wakeup);
                    if (sensor != null) {
                        nativeSetSceneParams(sensor.getHandle(), 2, param);
                    }
                }
            }
        }
    }

    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        SceneSensorService sceneSensorService = this;
        if (DumpUtils.checkDumpPermission(sceneSensorService.mContext, TAG, pw)) {
            long ident = Binder.clearCallingIdentity();
            try {
                try {
                    synchronized (sceneSensorService.mCallbacks) {
                        pw.println("SCENE RECOGNIZE MANAGER (dumpsys vivo_scene_recognize)\n");
                        int i = 0;
                        for (String wakeup : sceneSensorService.mCallbacks.keySet()) {
                            HashMap<String, Integer> array = new HashMap<>();
                            for (ICallback callback : sceneSensorService.mCallbacks.get(wakeup).keySet()) {
                                Iterator<String> it = sceneSensorService.mCallbacks.get(wakeup).get(callback).iterator();
                                while (it.hasNext()) {
                                    String value = it.next();
                                    String[] status = value.split(":_");
                                    int count = 1;
                                    if (array.get(status[0]) != null) {
                                        count = 1 + array.get(status[0]).intValue();
                                    }
                                    array.put(status[0], Integer.valueOf(count));
                                    i++;
                                    pw.println("Connection Number: " + i);
                                    pw.println("hashcode " + callback.asBinder().hashCode() + " | scene " + SceneUtils.getSceneStr(Integer.parseInt(status[0])) + " | wakeup " + wakeup + " | pkg " + status[1] + " | class " + status[2] + "\n");
                                }
                                sceneSensorService = this;
                            }
                            pw.println("wakeup " + wakeup + " Active scenes:");
                            for (String type : array.keySet()) {
                                pw.println(SceneUtils.getSceneStr(Integer.parseInt(type)) + "  connections=(" + array.get(type) + ")");
                            }
                            sceneSensorService = this;
                        }
                    }
                } catch (Exception e) {
                    VLog.e(TAG, "dump exception = " + e);
                }
            } finally {
                Binder.restoreCallingIdentity(ident);
            }
        }
    }
}
