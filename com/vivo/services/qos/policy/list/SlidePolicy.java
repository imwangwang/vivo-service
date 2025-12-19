package com.vivo.services.qos.policy.list;

import android.app.IApplicationThread;
import android.content.Context;
import android.os.Bundle;
import android.os.IBinder;
import android.os.Parcel;
import android.os.SystemProperties;
import android.os.Trace;
import android.text.TextUtils;
import android.util.ArrayMap;
import com.vivo.services.qos.event.VBoostEventConstants;
import com.vivo.services.qos.policy.BasePolicy;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.VspaConfigs;
import com.vivo.services.rms.appmng.AppManager;
import com.vivo.services.rms.util.JniTool;
import java.io.File;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Iterator;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class SlidePolicy extends BasePolicy {
    public static final int BINDER_CODE_SET_CONFIGS = 20240605;
    private static final String BUNDLE_KEY_SETTINGS_DEBUG = "debug";
    private static final String BUNDLE_KEY_SETTINGS_POLICY_SWITCH_ACTIVITY_NAME = "policySwitchActivity";
    private static final String BUNDLE_KEY_SETTINGS_POLICY_SWITCH_DEFAULT = "policySwitch";
    private static final int CONFIG_TYPE_CHECK_POINT = 1;
    private static final int CONFIG_TYPE_INTER_U_CLAMP = 3;
    private static final int CONFIG_TYPE_INTRA_U_CLAMP = 2;
    private static final int CONFIG_TYPE_POLICY_SWITCH = 0;
    private static final int DEFAULT_CHECK_POINT = 50;
    private static final int DEFAULT_INTER_U_CLAMP = 1024;
    private static final int DEFAULT_INTRA_U_CLAMP = 1024;
    private static final int POLICY_INDEX_ALL = 1;
    private static final int POLICY_INDEX_BUFFER_OPT = 4;
    private static final int POLICY_INDEX_LOAD_AWARE = 32;
    private static final int POLICY_INDEX_PRE_ANIMATION = 2;
    private static final int POLICY_INDEX_RENDER_OPT = 16;
    private static final int POLICY_INDEX_TOUCH_OPT = 8;
    private static final int SCENE_ID_KERNEL_SLIDE = 0;
    private static final int SCENE_ID_MULTI_WINDOW_VIDEO = 1;
    private static final int SLIDE_ID_END = 2;
    private static final int SLIDE_ID_START = 1;
    public static final boolean SUPPORT_SCENE_NOTIFY = new File("/proc/fas/scene").exists();
    private static final ArrayMap<String, Integer> sActivityPolicy = new ArrayMap<>();
    private static final ArrayMap<String, Integer> sActivityCheckPoint = new ArrayMap<>();
    private static final ArrayMap<String, Integer> sActivityIntraUClamp = new ArrayMap<>();
    private static final ArrayMap<String, Integer> sActivityInterUClamp = new ArrayMap<>();
    private static final ArrayList<Integer> sSlidePidList = new ArrayList<>();
    private static int DEFAULT_POLICY_SWITCH = SystemProperties.getInt(ISystemPropKey.QOS_SLIDE_POLICY, 29);

    public SlidePolicy(int policyId, String policyName, Context context) {
        super(policyId, policyName, context);
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void active() {
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void inactive() {
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) throws NumberFormatException {
        if (pw == null) {
            return;
        }
        if (args != null) {
            try {
                if (args.length >= 2) {
                    if ("--debug".equals(args[0])) {
                        if (args.length == 2) {
                            SystemProperties.set(ISystemPropKey.QOS_SLIDE_DEBUG_APP, args[1]);
                            return;
                        }
                        if (args.length == 3) {
                            int pid = Integer.parseInt(args[1]);
                            ProcessInfo processInfo = AppManager.getInstance().getProcessInfo(pid);
                            if (processInfo != null) {
                                Bundle bundle = new Bundle();
                                bundle.putBoolean("debug", Boolean.parseBoolean(args[2]));
                                sendSettingsToProcess(processInfo, bundle);
                                return;
                            }
                        }
                    } else {
                        if ("--policy".equals(args[0])) {
                            if (args.length == 2) {
                                SystemProperties.set(ISystemPropKey.QOS_SLIDE_POLICY, args[1]);
                                DEFAULT_POLICY_SWITCH = Integer.parseInt(args[1]);
                                return;
                            } else {
                                if (args.length == 3) {
                                    int pid2 = Integer.parseInt(args[1]);
                                    ProcessInfo processInfo2 = AppManager.getInstance().getProcessInfo(pid2);
                                    if (processInfo2 != null) {
                                        Bundle bundle2 = new Bundle();
                                        bundle2.putInt("policySwitch", Integer.parseInt(args[2]));
                                        sActivityCheckPoint.put(processInfo2.mPkgName, Integer.valueOf(Integer.parseInt(args[2])));
                                        sendSettingsToProcess(processInfo2, bundle2);
                                        return;
                                    }
                                    return;
                                }
                                return;
                            }
                        }
                        if ("--policy_activity".equals(args[0]) && args.length == 4) {
                            int pid3 = Integer.parseInt(args[1]);
                            ProcessInfo processInfo3 = AppManager.getInstance().getProcessInfo(pid3);
                            if (processInfo3 != null) {
                                Bundle params = new Bundle();
                                params.putInt(args[2], Integer.parseInt(args[3]));
                                new Bundle().putBundle(BUNDLE_KEY_SETTINGS_POLICY_SWITCH_ACTIVITY_NAME, params);
                                sActivityCheckPoint.put(processInfo3.mPkgName + "-" + args[2], Integer.valueOf(Integer.parseInt(args[2])));
                                sendSettingsToProcess(processInfo3, params);
                                return;
                            }
                        }
                    }
                }
            } catch (Exception e) {
            }
        }
        pw.println("---------------------SlidePolicy commands---------------------");
        pw.println("qos p 22 --debug true/false                      mean: open or close all app slide debug switch");
        pw.println("qos p 22 --debug pid true/false                  mean: open or close the pid slide debug switch");
        pw.println("qos p 22 --policy xxx                            mean: set persist.vivo.qos.slide_policy value");
        pw.println("qos p 22 --policy pid xxx                        mean: set the pid default policy switch");
        pw.println("qos p 22 --policy_activity pid activityName xxx  mean: set the pid activity policy switch");
    }

    public boolean isInputBoostEnable(int uid, int pid, String packageName, String className) {
        return getPolicySwitch(8, getConfig(0, packageName, className));
    }

    public Bundle notifyAppSlide(int uid, final int pid, final String packageName, String processName, final String activityName, String viewRootTitle, String viewName, boolean start, final boolean hardwareAccelerated, final int renderThreadTid) {
        int policySwitch;
        VSlog.d(this.TAG, "notifyAppSlide uid:" + uid + " pid:" + pid + " packageName:" + packageName + " processName:" + processName + " activityName:" + activityName + " viewRootTitle:" + viewRootTitle + " viewName:" + viewName + " start:" + start + " hardwareAccelerated:" + hardwareAccelerated + " renderThreadTid:" + renderThreadTid);
        final int policySwitch2 = getConfig(0, packageName, activityName);
        if (!SUPPORT_SCENE_NOTIFY || !getPolicySwitch(policySwitch2, 1)) {
            policySwitch = policySwitch2;
        } else {
            final int begin = start ? 1 : 2;
            policySwitch = policySwitch2;
            this.mScheduler.post(new Runnable() { // from class: com.vivo.services.qos.policy.list.SlidePolicy$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() throws Throwable {
                    this.f$0.lambda$notifyAppSlide$0(pid, begin, policySwitch2, packageName, activityName, hardwareAccelerated, renderThreadTid);
                }
            });
        }
        Bundle bundle = new Bundle();
        bundle.putInt("policySwitch", policySwitch);
        bundle.putInt(VBoostEventConstants.BUNDLE_KEY_DEADLINE, getConfig(1, packageName, activityName));
        return bundle;
    }

    public void initConfig(Bundle bundle) {
        Bundle configMap = bundle.getBundle(VspaConfigs.KEY_FRAME_RATE_AWARENESS);
        if (configMap != null) {
            for (String name : configMap.keySet()) {
                ArrayList<Integer> valueConfig = configMap.getIntegerArrayList(name);
                if (valueConfig != null) {
                    int checkPoint = getValueOrDefault(valueConfig, 0, 50);
                    int intraUClamp = getValueOrDefault(valueConfig, 1, 1024);
                    int interUClamp = getValueOrDefault(valueConfig, 2, 1024);
                    Integer currentSwitch = sActivityPolicy.getOrDefault(name, Integer.valueOf(DEFAULT_POLICY_SWITCH));
                    int policySwitch = currentSwitch != null ? currentSwitch.intValue() : DEFAULT_POLICY_SWITCH;
                    sActivityPolicy.put(name, Integer.valueOf(policySwitch | 32));
                    sActivityCheckPoint.put(name, Integer.valueOf(checkPoint));
                    sActivityInterUClamp.put(name, Integer.valueOf(interUClamp));
                    sActivityIntraUClamp.put(name, Integer.valueOf(intraUClamp));
                }
            }
        }
        ArrayList<String> disableInputBoostList = bundle.getStringArrayList(VspaConfigs.KEY_DISABLE_TOUCH_OPT);
        if (disableInputBoostList != null) {
            Iterator<String> it = disableInputBoostList.iterator();
            while (it.hasNext()) {
                String list = it.next();
                if (!TextUtils.isEmpty(list)) {
                    sActivityPolicy.put(list, 0);
                }
            }
        }
    }

    private int getConfig(int type, String packageName, String activityName) {
        ArrayMap<String, Integer> configMap;
        if (!TextUtils.isEmpty(packageName)) {
            switch (type) {
                case 0:
                    configMap = sActivityPolicy;
                    break;
                case 1:
                    configMap = sActivityCheckPoint;
                    break;
                case 2:
                    configMap = sActivityIntraUClamp;
                    break;
                case 3:
                    configMap = sActivityInterUClamp;
                    break;
                default:
                    configMap = null;
                    break;
            }
            if (configMap != null) {
                Integer config = null;
                if (!TextUtils.isEmpty(activityName)) {
                    Integer config2 = configMap.get(packageName + "-" + activityName);
                    config = config2;
                }
                if (config == null) {
                    Integer config3 = configMap.get(packageName);
                    config = config3;
                }
                if (config != null) {
                    return config.intValue();
                }
                if (configMap == sActivityPolicy) {
                    return DEFAULT_POLICY_SWITCH;
                }
                if (configMap == sActivityCheckPoint) {
                    return 50;
                }
                return 1024;
            }
            return -1;
        }
        return -1;
    }

    private boolean getPolicySwitch(int policyValue, int policyIndex) {
        return policyValue >= 0 && policyIndex >= 0 && (policyValue & policyIndex) != 0;
    }

    private int getValueOrDefault(ArrayList<Integer> configValues, int index, int defaultVal) {
        return (configValues.size() <= index || configValues.get(index).intValue() <= 0) ? defaultVal : configValues.get(index).intValue();
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: notifySlideToKernel, reason: merged with bridge method [inline-methods] */
    public void lambda$notifyAppSlide$0(int pid, int start, int policySwitch, String packageName, String activityName, boolean hardwareAccelerated, int renderThreadTid) throws Throwable {
        long j;
        int checkPoint;
        int intraUClamp;
        int interUClamp;
        if (start == 1) {
            if (sSlidePidList.contains(Integer.valueOf(pid))) {
                return;
            } else {
                sSlidePidList.add(Integer.valueOf(pid));
            }
        } else if (!sSlidePidList.contains(Integer.valueOf(pid))) {
            return;
        } else {
            sSlidePidList.remove(Integer.valueOf(pid));
        }
        try {
            checkPoint = getConfig(1, packageName, activityName);
            intraUClamp = getConfig(2, packageName, activityName);
            interUClamp = getConfig(3, packageName, activityName);
            String msg = "notifyScene sceneId:0 pid:" + pid + " start:" + start + " policySwitch:" + policySwitch + " checkPoint:" + checkPoint + " intraUClamp:" + intraUClamp + " interUClamp:" + interUClamp + " hardwareAccelerated:" + (hardwareAccelerated ? 1 : 0) + " renderThreadTid:" + renderThreadTid + " activityName:" + activityName;
            VSlog.d(this.TAG, msg);
            Trace.traceBegin(64L, msg);
            j = 64;
        } catch (Exception e) {
            e = e;
            j = 64;
        } catch (Throwable th) {
            th = th;
            j = 64;
            Trace.traceEnd(j);
            throw th;
        }
        try {
            try {
                JniTool.notifyScene(0, pid, renderThreadTid, start, policySwitch, checkPoint, intraUClamp, interUClamp, hardwareAccelerated ? 1 : 0, -1L, -1);
            } catch (Throwable th2) {
                th = th2;
                Trace.traceEnd(j);
                throw th;
            }
        } catch (Exception e2) {
            e = e2;
            VSlog.e(this.TAG, "notifySceneToKernel failed!!!", e);
            Trace.traceEnd(j);
        }
        Trace.traceEnd(j);
    }

    private void sendSettingsToProcess(ProcessInfo pi, Bundle settings) {
        IApplicationThread thread;
        IBinder remote;
        if (pi != null && settings != null && (thread = pi.mParent.mThread) != null && (remote = thread.asBinder()) != null) {
            Parcel data = Parcel.obtain();
            try {
                data.writeBundle(settings);
                remote.transact(20240605, data, null, 1);
            } catch (Exception e) {
            } catch (Throwable th) {
                data.recycle();
                throw th;
            }
            data.recycle();
        }
    }
}
