package com.android.server.usb;

import android.content.Context;
import android.hardware.usb.UsbManager;
import android.hardware.usb.VivoUsbUtils;
import android.os.SystemProperties;
import android.text.TextUtils;
import com.android.server.usb.UsbDeviceManager;
import com.android.server.wm.VivoWmsFoldUiUtil;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoUsbHandlerLegacyImpl implements IVivoUsbHandlerLegacy {
    static final String SOC_ID = getSocId();
    static final String TAG = "VivoUsbDeviceManager";
    private Context mContext;
    public UsbDeviceManager.UsbHandlerLegacy mUsbHandlerLegacy;
    public IVivoUsbHandler mVivoUsbHandler;

    public VivoUsbHandlerLegacyImpl(UsbDeviceManager.UsbHandlerLegacy usbHandlerLegacy, Context context) {
        this.mContext = context;
        this.mUsbHandlerLegacy = usbHandlerLegacy;
        this.mVivoUsbHandler = usbHandlerLegacy.mVivoUsbHandler;
        setCurrentConfigFromProperty();
        this.mVivoUsbHandler.setVivoUsbHandlerLegacy(this);
    }

    private void setCurrentConfigFromProperty() {
        String configProperty = getSystemProperty("sys.usb.config", "none");
        String stateProperty = getSystemProperty("sys.usb.state", "none");
        VSlog.d(TAG, "getCurrentConfigFromProperty, sys.usb.config:" + configProperty + ", sys.usb.state:" + stateProperty);
        boolean applied = configProperty.equals(stateProperty);
        this.mUsbHandlerLegacy.mCurrentFunctions = getCurrentFunctionsFromProperty(stateProperty, this.mUsbHandlerLegacy.mCurrentFunctions);
        this.mUsbHandlerLegacy.mCurrentFunctionsApplied = applied;
        this.mUsbHandlerLegacy.mCurrentFunctionsStr = stateProperty;
        this.mUsbHandlerLegacy.mCurrentOemFunctions = this.mUsbHandlerLegacy.applyOemOverrideFunction(this.mUsbHandlerLegacy.mCurrentFunctionsStr);
    }

    private String getSystemProperty(String prop, String def) {
        return SystemProperties.get(prop, def);
    }

    private long getCurrentFunctionsFromProperty(String state, long currentFunctions) {
        if (VivoUsbUtils.isDebugPortFunctions(state)) {
            return "mtp,adb,acm".equals(state) ? 4L : 0L;
        }
        if (VivoUsbUtils.isCtccFunctions(state)) {
            return state.contains("rndis") ? 32L : 0L;
        }
        try {
            return UsbManager.usbFunctionsFromString(state) & (-2);
        } catch (IllegalArgumentException e) {
            if (!TextUtils.isEmpty(state) && state.contains("mtp")) {
                return 4L;
            }
            if (TextUtils.isEmpty(state) || !state.contains("ptp")) {
                return (TextUtils.isEmpty(state) || !state.contains("rndis")) ? 0L : 32L;
            }
            return 16L;
        }
    }

    private String applyVivoAdbFunction(String functions) {
        if (VivoUsbUtils.IS_EM_AUTHORIZED || VivoUsbUtils.isFastbootAdb()) {
            if ("charging".equals(functions) || "ptp".equals(functions) || "mtp".equals(functions)) {
                functions = functions + ",vusbd";
            }
            if ("charging,adb".equals(functions) || "ptp,adb".equals(functions) || "mtp,adb".equals(functions)) {
                functions = functions.replace("adb", "vusbd");
            }
        } else if (VivoUsbUtils.IS_CTS_TEST) {
            if ("charging".equals(functions)) {
                functions = "vusbd";
            } else if ("charging,adb".equals(functions)) {
                functions = "adb";
            }
        } else if (!this.mVivoUsbHandler.isAdbAllowed() && functions.contains("adb")) {
            functions = removeFunction(functions, "adb");
        }
        if (functions.contains("car") && functions.contains("adb")) {
            functions = removeFunction(functions, "adb");
        }
        if (!"charging,adb".equals(functions)) {
            return functions;
        }
        if (VivoUsbUtils.IS_USERDEBUG || "adb".equals(getSystemProperty("sys.usb.state", ""))) {
            return "adb";
        }
        return functions;
    }

    public void handleMessageUpdateState(boolean connected, boolean configured) {
        VSlog.d(TAG, "handleMessageUpdateState, connected:" + connected + ", configured:" + configured);
        if (connected) {
            setCurrentConfigFromProperty();
        }
        if (configured) {
            VSlog.d(TAG, "handleMessageUpdateState done, mCurrentFunctions:" + this.mUsbHandlerLegacy.mCurrentFunctions + "mCurrentFunctionsStr:" + this.mUsbHandlerLegacy.mCurrentFunctionsStr);
        }
    }

    private String removeFunction(String functions, String function) {
        String[] split = functions.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        for (int i = 0; i < split.length; i++) {
            if (function.equals(split[i])) {
                split[i] = null;
            }
        }
        int i2 = split.length;
        if (i2 == 1 && split[0] == null) {
            return "none";
        }
        StringBuilder builder = new StringBuilder();
        for (String s : split) {
            if (s != null) {
                if (builder.length() > 0) {
                    builder.append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                }
                builder.append(s);
            }
        }
        return builder.toString();
    }

    public String trySetVivoEnabledFunctions(String functions) {
        return trySetVivoCtccFunctions(applyVivoAdbFunction(functions));
    }

    private String trySetVivoCtccFunctions(String functions) {
        if (!VivoUsbUtils.IS_CTCC_TEST || VivoUsbUtils.IS_MTK) {
            return functions;
        }
        if ("1".equals(VivoUsbUtils.CTCC_TEST_MODE)) {
            if ("msm8996".equals(VivoUsbUtils.PLATFORM)) {
                functions = "rndis,serial_cdev,diag,adb";
            } else if ("msm8917".equals(VivoUsbUtils.PLATFORM) || "sdm450".equals(VivoUsbUtils.PLATFORM) || "msm8953".equals(VivoUsbUtils.PLATFORM) || "msm8937".equals(VivoUsbUtils.PLATFORM)) {
                functions = "rndis,serial_smd,diag,adb";
            } else if ("sdm660".equals(VivoUsbUtils.PLATFORM) || "sdm670".equals(VivoUsbUtils.PLATFORM) || "sdm845".equals(VivoUsbUtils.PLATFORM) || "sdm710".equals(VivoUsbUtils.PLATFORM)) {
                functions = "rndis,serial_cdev,diag,adb";
            } else if ("kona".equals(VivoUsbUtils.PLATFORM) || "lito".equals(VivoUsbUtils.PLATFORM)) {
                functions = "rndis,diag,diag_mdm,qdss,qdss_mdm,serial_cdev,dpl,adb";
            } else {
                functions = "rndis,serial_cdev,diag,adb";
            }
        } else if ("2".equals(VivoUsbUtils.CTCC_TEST_MODE)) {
            if ("msm8996".equals(VivoUsbUtils.PLATFORM)) {
                functions = "diag,serial_cdev,serial_tty,rmnet_ipa,mass_storage,adb";
            } else if ("msm8953".equals(VivoUsbUtils.PLATFORM) || "sdm450".equals(VivoUsbUtils.PLATFORM)) {
                functions = "diag,serial_smd,rmnet_ipa,adb";
            } else if ("sdm660".equals(VivoUsbUtils.PLATFORM) || "sdm670".equals(VivoUsbUtils.PLATFORM) || "sdm845".equals(VivoUsbUtils.PLATFORM) || "sdm710".equals(VivoUsbUtils.PLATFORM)) {
                functions = "diag,serial_cdev,rmnet,adb";
            } else if ("msm8937".equals(VivoUsbUtils.PLATFORM)) {
                if ("313".equals(SOC_ID) || "320".equals(SOC_ID)) {
                    functions = "diag,serial_smd,rmnet_ipa,adb";
                } else {
                    functions = "diag,serial_smd,rmnet_qti_bam,adb";
                }
            } else if ("msm8917".equals(VivoUsbUtils.PLATFORM)) {
                if ("313".equals(SOC_ID) || "320".equals(SOC_ID)) {
                    functions = "diag,serial_smd,rmnet_ipa,adb";
                } else {
                    functions = "diag,serial_smd,rmnet_qti_bam,adb";
                }
            } else {
                functions = "diag,serial_cdev,rmnet,adb";
            }
        }
        VSlog.d(TAG, "trySetVivoCtccFunctions, functions:" + functions);
        return functions;
    }

    private static String getSocId() throws IOException {
        File file = new File("/sys/devices/soc0/soc_id");
        String socId = "";
        try {
            if (file.exists()) {
                socId = readFileFirstLine("/sys/devices/soc0/soc_id");
            } else {
                socId = readFileFirstLine("/sys/devices/system/soc/soc0/id");
            }
        } catch (Exception e) {
        }
        VSlog.d(TAG, "getSocId socId:" + socId);
        return socId;
    }

    /* JADX WARN: Unsupported multi-entry loop pattern (BACK_EDGE: B:11:0x002a -> B:26:0x003a). Please report as a decompilation issue!!! */
    private static String readFileFirstLine(String path) throws IOException {
        File file = new File(path);
        if (!file.exists()) {
            return "";
        }
        String line = "";
        BufferedReader br = null;
        try {
            try {
                try {
                    br = new BufferedReader(new FileReader(file));
                    line = br.readLine();
                    br.close();
                    br.close();
                } catch (Throwable th) {
                    if (br != null) {
                        try {
                            br.close();
                        } catch (IOException e) {
                            e.printStackTrace();
                        }
                    }
                    throw th;
                }
            } catch (IOException e2) {
                e2.printStackTrace();
                if (br != null) {
                    br.close();
                }
            }
        } catch (IOException e3) {
            e3.printStackTrace();
        }
        return line;
    }

    public void dummy() {
    }
}
