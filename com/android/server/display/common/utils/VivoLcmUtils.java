package com.android.server.display.common.utils;

import android.animation.TypeEvaluator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Binder;
import android.os.Build;
import android.os.IBinder;
import android.os.IHwBinder;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.util.MathUtils;
import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.config.LcmFeature;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.wm.VivoMultiWindowConfig;
import com.vivo.common.utils.VLog;
import com.vivo.services.rms.util.JniTool;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import vendor.vivo.hardware.lcmctl.ILcmCtl;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoLcmUtils {
    private static final int BACK_DISPLAY = 1;
    public static final int LCM_FAILED = -1;
    public static final int LCM_SUCCESS = 0;
    public static final int LCM_UNSUPPORT = -2;
    private static final int MAIN_DISPLAY = 0;
    public static final String ODM_CONFIG_PATH = "/odm/etc/LcmConfig/";
    private static final String TAG = "VivoLcmUtils";
    private static final boolean DEBUG = LcmProperty.getBoolean(LcmProperty.LCMUTILS_DEBUG, false);
    private static final String mProductModel = LcmProperty.getString("ro.vivo.product.model");
    private static final String mLowerProductModel = mProductModel.toLowerCase();
    private static String[] mPanelName = {null, null};
    private static String[] mLcmConfigPath = {"/vendor/etc/LcmConfig/", "/system/etc/LcmConfig/"};
    private static Supplier<ILcmCtl> mAidlLcmCtl = null;
    private static ILcmCtl mAidlLcmCtlService = null;
    private static Supplier<vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl> mHidlLcmCtl = null;
    private static vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl mHidlLcmCtlService = null;
    private static final String mVivoNovaDisplayVer = LcmProperty.getString(LcmProperty.VIVO_NOVA_DISPLAY_VER);
    private static final Map<String, Object> mLocks = new HashMap();

    public static ILcmCtl getAidlLcmCtl() {
        return null;
    }

    public static vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl getHidlLcmCtl() {
        return null;
    }

    private static class VintAidlHalCache implements Supplier<ILcmCtl>, IBinder.DeathRecipient {
        private ILcmCtl mInstance = null;
        private IBinder mBinder = null;

        private VintAidlHalCache() {
        }

        @Override // java.util.function.Supplier
        public synchronized ILcmCtl get() {
            if (this.mInstance == null) {
                VSlog.d(VivoLcmUtils.TAG, "descriptor=" + ILcmCtl.DESCRIPTOR);
                this.mBinder = Binder.allowBlocking(ServiceManager.getService(ILcmCtl.DESCRIPTOR + "/default"));
                if (this.mBinder != null) {
                    this.mInstance = ILcmCtl.Stub.asInterface(this.mBinder);
                    try {
                        this.mBinder.linkToDeath(this, 0);
                    } catch (RemoteException e) {
                        VSlog.e(VivoLcmUtils.TAG, "Unable to register DeathRecipient for " + this.mInstance);
                    }
                } else {
                    VSlog.d(VivoLcmUtils.TAG, "Failed to get aidl ILcmCtl service, binder is null");
                }
            }
            return this.mInstance;
        }

        @Override // android.os.IBinder.DeathRecipient
        public synchronized void binderDied() {
            VSlog.d(VivoLcmUtils.TAG, "aidl ILcmCtl binder died");
            this.mInstance = null;
            if (this.mBinder != null) {
                this.mBinder.unlinkToDeath(this, 0);
            }
        }
    }

    private static class VintHidlHalCache implements Supplier<vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl>, IHwBinder.DeathRecipient {
        private vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl mInstance = null;

        private VintHidlHalCache() {
        }

        @Override // java.util.function.Supplier
        public synchronized vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl get() {
            if (this.mInstance == null) {
                try {
                    this.mInstance = vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl.getService(false);
                    VSlog.i(VivoLcmUtils.TAG, "get vivo hidl lcmctl hal: mInstance = " + this.mInstance);
                    if (this.mInstance != null) {
                        this.mInstance.asBinder().linkToDeath(this, 0L);
                    } else {
                        VSlog.d(VivoLcmUtils.TAG, "Failed to get hidl ILcmCtl service, binder is null");
                    }
                } catch (RemoteException e) {
                    VSlog.e(VivoLcmUtils.TAG, "hidl ILcmCtl Failed to getService" + e);
                }
            }
            return this.mInstance;
        }

        public synchronized void serviceDied(long cookie) {
            this.mInstance = null;
            VSlog.d(VivoLcmUtils.TAG, "hidl ILcmCtl binder died serviceDied cookie=" + cookie);
        }
    }

    public static void printStackTrace(Exception e) {
        VSlog.d(TAG, VLog.getStackTraceString(e));
    }

    public static void printStackTrace() {
        printStackTrace(new Exception());
    }

    public static String readKernelNode(String fileName) {
        String tempString = JniTool.readFile(fileName);
        if (tempString != null) {
            tempString = tempString.replace("\n", "").replace("\r", "");
        }
        if (DEBUG) {
            VSlog.d(TAG, "readKernelNode fileName=" + fileName + " context=" + tempString);
        }
        return tempString;
    }

    public static boolean peekKernelNode(String fileName) {
        String readString = readKernelNode(fileName);
        VSlog.d(TAG, "PeekKernelNode = " + readString);
        if (readString != null) {
            return true;
        }
        return false;
    }

    public static int writeKernelNode(String file_patch, String value) {
        String str;
        String str2;
        int iRet = 0;
        BufferedWriter bufWriter = null;
        Object lock = mLocks.get(file_patch);
        if (lock == null) {
            lock = new Object();
            mLocks.put(file_patch, lock);
        }
        VSlog.d(TAG, "writeKernelNode file_patch=" + file_patch + " value=" + value);
        synchronized (lock) {
            try {
                try {
                    bufWriter = new BufferedWriter(new FileWriter(file_patch));
                    bufWriter.write(value);
                    bufWriter.flush();
                    try {
                        bufWriter.close();
                    } catch (IOException e1) {
                        str = TAG;
                        str2 = "the writeKernelNode is:" + e1.getMessage();
                        VSlog.e(str, str2);
                        return iRet;
                    }
                } finally {
                }
            } catch (IOException e) {
                VSlog.e(TAG, "can't write the " + file_patch);
                iRet = -1;
                if (bufWriter != null) {
                    try {
                        bufWriter.close();
                    } catch (IOException e12) {
                        str = TAG;
                        str2 = "the writeKernelNode is:" + e12.getMessage();
                        VSlog.e(str, str2);
                        return iRet;
                    }
                }
            }
        }
        return iRet;
    }

    public static int getKernelNodeInteger(String filePatch) throws NumberFormatException {
        String strNode = readKernelNode(filePatch);
        if (strNode != null) {
            try {
                int value = Integer.parseInt(strNode);
                return value;
            } catch (Exception e) {
                printStackTrace(e);
                return -1;
            }
        }
        VSlog.e(TAG, "Failed to read " + filePatch);
        return -1;
    }

    public static int getMaxVlaue(int first, int second) {
        return first > second ? first : second;
    }

    public static int getMinVlaue(int first, int second) {
        return first > second ? second : first;
    }

    public static boolean isFileExist(String path) {
        File file = new File(path);
        if (!file.exists()) {
            VSlog.e(TAG, "Can't find file:" + path);
            return false;
        }
        return true;
    }

    public static JSONObject getLcmConfigObject(String file_path, boolean bUsePanel) throws JSONException {
        String JsonData = readJson(file_path);
        JSONObject obj = parseLcmConfigJson(JsonData, true, false, bUsePanel);
        if (obj != null) {
            return obj;
        }
        JSONObject obj2 = parseLcmConfigJson(JsonData, false, false, bUsePanel);
        if (obj2 != null) {
            return obj2;
        }
        JSONObject obj3 = parseLcmConfigJson(JsonData, false, true, bUsePanel);
        if (obj3 != null) {
            return obj3;
        }
        return null;
    }

    public static JSONArray getLcmConfigTable(String file_path, String title, boolean bUsePanel) throws JSONException {
        JSONArray outputTable;
        JSONArray outputTable2;
        String JsonData = readJson(file_path);
        JSONObject obj = parseLcmConfigJson(JsonData, true, false, bUsePanel);
        if (obj != null) {
            try {
                if (obj.has(title) && (outputTable = obj.getJSONArray(title)) != null) {
                    return outputTable;
                }
            } catch (JSONException e) {
                VSlog.e(TAG, "getLcmConfigTable: Failed to getJSONArray,got exception:" + e);
                return null;
            }
        }
        JSONObject obj2 = parseLcmConfigJson(JsonData, false, false, bUsePanel);
        if (obj2 != null && obj2.has(title) && (outputTable2 = obj2.getJSONArray(title)) != null) {
            return outputTable2;
        }
        JSONObject obj3 = parseLcmConfigJson(JsonData, false, true, bUsePanel);
        if (obj3 == null || !obj3.has(title)) {
            return null;
        }
        JSONArray outputTable3 = obj3.getJSONArray(title);
        if (outputTable3 != null) {
            return outputTable3;
        }
        return null;
    }

    public static JSONArray getLcmConfigTable(String file_path, String title) throws JSONException {
        JSONArray outputTable;
        JSONArray outputTable2;
        String JsonData = readJson(file_path);
        JSONObject obj = parseLcmConfigJson(JsonData, true, false, false);
        if (obj != null) {
            try {
                if (obj.has(title) && (outputTable = obj.getJSONArray(title)) != null) {
                    return outputTable;
                }
            } catch (JSONException e) {
                VSlog.e(TAG, "getLcmConfigTable: Failed to getJSONArray,got exception:" + e);
                return null;
            }
        }
        JSONObject obj2 = parseLcmConfigJson(JsonData, false, false, false);
        if (obj2 != null && obj2.has(title) && (outputTable2 = obj2.getJSONArray(title)) != null) {
            return outputTable2;
        }
        JSONObject obj3 = parseLcmConfigJson(JsonData, false, true, false);
        if (obj3 == null || !obj3.has(title)) {
            return null;
        }
        JSONArray outputTable3 = obj3.getJSONArray(title);
        if (outputTable3 != null) {
            return outputTable3;
        }
        return null;
    }

    private static JSONObject parseLcmConfigJson(String JsonData, boolean exactMatch, boolean bUseDefault, boolean bUsePanel) throws JSONException {
        VSlog.d(TAG, "parseLcmConfigJson exactMatch=" + exactMatch);
        if (JsonData == null) {
            VSlog.e(TAG, "parseLcmConfigJson conf null, use default hard code conf.");
            return null;
        }
        try {
            JSONArray confList = new JSONArray(JsonData);
            VSlog.d(TAG, "configlist length = " + confList.length());
            for (int i = 0; i < confList.length(); i++) {
                JSONObject obj = confList.getJSONObject(i);
                if (obj == null) {
                    VSlog.e(TAG, "parseLcmConfigJson found empty object index=" + i);
                } else if (!obj.has("project")) {
                    VSlog.e(TAG, "parseLcmConfigJson missing project");
                } else {
                    JSONArray objProjs = obj.getJSONArray("project");
                    if (objProjs == null || objProjs.length() < 1) {
                        VSlog.e(TAG, "parseLcmConfigJson found null/empty project");
                    } else {
                        for (int j = 0; j < objProjs.length(); j++) {
                            if (!bUseDefault) {
                                if ((exactMatch && mProductModel.equals(objProjs.getString(j))) || (!exactMatch && mLowerProductModel.startsWith(objProjs.getString(j)))) {
                                    if (bUsePanel) {
                                        return getJsonPanelObject(obj);
                                    }
                                    return obj;
                                }
                            } else if (VivoMultiWindowConfig.KEY_DEFAULT.equals(objProjs.getString(j))) {
                                if (bUsePanel) {
                                    return getJsonPanelObject(obj);
                                }
                                return obj;
                            }
                        }
                    }
                }
            }
            return null;
        } catch (JSONException e) {
            VSlog.e(TAG, "Failed to parse conf file,got exception:" + e);
            return null;
        }
    }

    public static JSONObject getRawObjectByFile(String file) {
        String JsonData = readJson(ODM_CONFIG_PATH + file);
        if (JsonData == null) {
            VSlog.e(TAG, "getLcmConfigItem conf null");
            return null;
        }
        try {
            JSONObject obj = new JSONObject(JsonData);
            return obj;
        } catch (JSONException e) {
            VSlog.e(TAG, "Failed to parse conf file,got exception:" + e);
            return null;
        }
    }

    public static boolean setObjectByFile(String file, JSONObject jsonObject) {
        return writeJson(ODM_CONFIG_PATH + file, jsonObject);
    }

    public static JSONObject getObjectByFile(String file) {
        return getObjectByFile(file, false);
    }

    public static JSONObject getObjectByFile(String file, boolean bUsePanel) {
        String JsonData = readJsonByLcmCtl(ODM_CONFIG_PATH + file);
        if (JsonData == null) {
            VSlog.e(TAG, "getLcmConfigItem conf null");
            return null;
        }
        try {
            JSONObject obj = new JSONObject(JsonData);
            if (obj.has(LcmContext.LCM_JSON_PANEL_OBJ) && bUsePanel) {
                return getJsonPanelObject(obj);
            }
            return obj;
        } catch (JSONException e) {
            VSlog.e(TAG, "Failed to parse conf file,got exception:" + e);
            return null;
        }
    }

    public static boolean isOdmSupport(String file) {
        ILcmCtl aidlService = getAidlLcmCtl();
        if (aidlService != null) {
            try {
                return aidlService.isFileExist(ODM_CONFIG_PATH + file);
            } catch (RemoteException e) {
                VSlog.e(TAG, "Failed to call isFileExist", e);
                return false;
            }
        }
        vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl hidlService = getHidlLcmCtl();
        if (hidlService != null) {
            try {
                return hidlService.isFileExist(ODM_CONFIG_PATH + file);
            } catch (RemoteException e2) {
                VSlog.e(TAG, "Failed to call isFileExist", e2);
                return false;
            }
        }
        return false;
    }

    public static boolean getBooleanByFile(String file, String title) {
        if (isFileExist(ODM_CONFIG_PATH + file)) {
            try {
                JSONObject obj = getObjectByFile(file, true);
                if (obj != null && obj.has(title)) {
                    return obj.getBoolean(title);
                }
                return false;
            } catch (JSONException e) {
                VSlog.e(TAG, "getBooleanByFile: Failed to getBoolean, got exception:" + e);
                return false;
            }
        }
        return false;
    }

    public static int getIntByFile(String file, String title) {
        if (isFileExist(ODM_CONFIG_PATH + file)) {
            try {
                JSONObject obj = getObjectByFile(file, true);
                if (obj != null && obj.has(title)) {
                    return obj.getInt(title);
                }
                return -1;
            } catch (JSONException e) {
                VSlog.e(TAG, "getIntByFile: Failed to getInt32, got exception:" + e);
                return -1;
            }
        }
        return -1;
    }

    public static double getDoubleByFile(String file, String title) {
        if (isFileExist(ODM_CONFIG_PATH + file)) {
            try {
                JSONObject obj = getObjectByFile(file, true);
                if (obj != null && obj.has(title)) {
                    return obj.getDouble(title);
                }
                return -1.0d;
            } catch (JSONException e) {
                VSlog.e(TAG, "getDoubleByFile: Failed to getFloat, got exception:" + e);
                return -1.0d;
            }
        }
        return -1.0d;
    }

    public static String getStringByFile(String file, String title) {
        if (isFileExist(ODM_CONFIG_PATH + file)) {
            try {
                JSONObject obj = getObjectByFile(file, true);
                if (obj != null && obj.has(title)) {
                    return obj.getString(title);
                }
                return null;
            } catch (JSONException e) {
                VSlog.e(TAG, "getStringByFile: Failed to getString, got exception:" + e);
                return null;
            }
        }
        return null;
    }

    public static JSONArray getArrayByFile(String file, String title) throws JSONException {
        JSONArray jArray = null;
        if (isFileExist(ODM_CONFIG_PATH + file)) {
            try {
                JSONObject obj = getObjectByFile(file, true);
                if (obj != null && obj.has(title)) {
                    JSONArray jSONArray = obj.getJSONArray(title);
                    jArray = jSONArray;
                    if (jSONArray != null) {
                        return jArray;
                    }
                }
            } catch (JSONException e) {
                VSlog.e(TAG, "getArrayByFile: Failed to getJSONArray, got exception:" + e);
            }
        }
        return jArray;
    }

    public static boolean getBooleanByObj(JSONObject obj, String title) {
        if (obj != null) {
            try {
                if (obj.has(title)) {
                    return obj.getBoolean(title);
                }
                return false;
            } catch (JSONException e) {
                VSlog.e(TAG, "getBooleanByObj: Failed to getBoolean, got exception:" + e);
                return false;
            }
        }
        return false;
    }

    public static int getIntByObj(JSONObject obj, String title) {
        if (obj != null) {
            try {
                if (obj.has(title)) {
                    return obj.getInt(title);
                }
                return -1;
            } catch (JSONException e) {
                VSlog.e(TAG, "getIntByObj: Failed to getInt32, got exception:" + e);
                return -1;
            }
        }
        return -1;
    }

    public static double getDoubleByObj(JSONObject obj, String title) {
        if (obj != null) {
            try {
                if (obj.has(title)) {
                    return obj.getDouble(title);
                }
                return -1.0d;
            } catch (JSONException e) {
                VSlog.e(TAG, "getDoubleByObj: Failed to getFloat, got exception:" + e);
                return -1.0d;
            }
        }
        return -1.0d;
    }

    public static String getStringByObj(JSONObject obj, String title) {
        if (obj != null) {
            try {
                if (obj.has(title)) {
                    return obj.getString(title);
                }
                return null;
            } catch (JSONException e) {
                VSlog.e(TAG, "getStringByObj: Failed to getString, got exception:" + e);
                return null;
            }
        }
        return null;
    }

    public static JSONArray getArrayByObj(JSONObject obj, String title) throws JSONException {
        JSONArray jArray = null;
        if (obj != null) {
            try {
                if (obj.has(title)) {
                    JSONArray jSONArray = obj.getJSONArray(title);
                    jArray = jSONArray;
                    if (jSONArray != null) {
                        return jArray;
                    }
                }
            } catch (JSONException e) {
                VSlog.e(TAG, "getArrayByObj: Failed to getJSONArray, got exception:" + e);
            }
        }
        return jArray;
    }

    private static List<Integer> toIntList(JSONArray jsonArray) throws JSONException {
        List<Integer> ret = new ArrayList<>();
        for (int i = 0; i < jsonArray.length(); i++) {
            ret.add(Integer.valueOf(jsonArray.getInt(i)));
        }
        return ret;
    }

    private static JSONArray fromIntList(List<Integer> list) {
        JSONArray jsonArray = new JSONArray();
        for (int i = 0; i < list.size(); i++) {
            jsonArray.put(list.get(i));
        }
        return jsonArray;
    }

    public static synchronized String readJsonByLcmCtl(String path) {
        String context;
        context = "";
        ILcmCtl aidlService = getAidlLcmCtl();
        if (aidlService != null) {
            try {
                context = aidlService.readStringFromFile(path);
                VSlog.d(TAG, "readStringFromFile=" + context);
            } catch (RemoteException e) {
                VSlog.e(TAG, "Failed to call readStringFromFile", e);
            }
        } else {
            vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl hidlService = getHidlLcmCtl();
            if (hidlService != null) {
                try {
                    context = hidlService.readStringFromFile(path);
                    VSlog.d(TAG, "readStringFromFile=" + context);
                } catch (RemoteException e2) {
                    VSlog.e(TAG, "Failed to call readStringFromFile", e2);
                }
            }
        }
        return context;
    }

    /* JADX WARN: Removed duplicated region for block: B:37:0x00d2 A[DONT_GENERATE] */
    /* JADX WARN: Removed duplicated region for block: B:39:0x00d4 A[Catch: all -> 0x00fc, TRY_ENTER, TRY_LEAVE, TryCatch #4 {, blocks: (B:4:0x0003, B:6:0x000f, B:9:0x0029, B:11:0x0031, B:19:0x0077, B:39:0x00d4, B:22:0x007c, B:23:0x0091, B:44:0x00de, B:48:0x00fb, B:47:0x00e3, B:31:0x00b5, B:34:0x00ba, B:15:0x004d, B:17:0x005d, B:29:0x009a), top: B:58:0x0003, inners: #0, #1, #2, #5 }] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public static synchronized java.lang.String readJson(java.lang.String r10) {
        /*
            Method dump skipped, instructions count: 255
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.display.common.utils.VivoLcmUtils.readJson(java.lang.String):java.lang.String");
    }

    public static String formatJson(String jsonStr) {
        if (jsonStr == null || "".equals(jsonStr)) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        char current = 0;
        int indent = 0;
        boolean isInQuotationMarks = false;
        for (int i = 0; i < jsonStr.length(); i++) {
            char last = current;
            current = jsonStr.charAt(i);
            switch (current) {
                case '\"':
                    if (last != '\\') {
                        isInQuotationMarks = !isInQuotationMarks;
                    }
                    sb.append(current);
                    break;
                case ',':
                    sb.append(current);
                    if (last != '\\' && !isInQuotationMarks) {
                        sb.append('\n');
                        addIndentBlank(sb, indent);
                        break;
                    } else {
                        break;
                    }
                    break;
                case '[':
                case '{':
                    sb.append(current);
                    if (isInQuotationMarks) {
                        break;
                    } else {
                        sb.append('\n');
                        indent++;
                        addIndentBlank(sb, indent);
                        break;
                    }
                case ']':
                case '}':
                    if (!isInQuotationMarks) {
                        sb.append('\n');
                        indent--;
                        addIndentBlank(sb, indent);
                    }
                    sb.append(current);
                    break;
                default:
                    sb.append(current);
                    break;
            }
        }
        return sb.toString();
    }

    private static void addIndentBlank(StringBuilder sb, int indent) {
        for (int i = 0; i < indent; i++) {
            sb.append('\t');
        }
    }

    public static synchronized boolean writeJson(String path, JSONObject jsonObject) {
        boolean bRet;
        bRet = false;
        String jsonString = jsonObject.toString();
        try {
            BufferedWriter bw = new BufferedWriter(new FileWriter(path));
            bw.write(formatJson(jsonString));
            bw.flush();
            bw.close();
            bRet = true;
        } catch (FileNotFoundException e) {
            printStackTrace(e);
        } catch (IOException e2) {
            printStackTrace(e2);
        }
        return bRet;
    }

    public static synchronized String getLcmPanelName() {
        return getLcmPanelName(0);
    }

    public static synchronized String getLcmPanelName(int displayId) {
        if (displayId < 0 || displayId > 1) {
            VSlog.d(TAG, "Invalid display ID " + displayId);
            return "unknown";
        }
        if (mPanelName[displayId] == null) {
            if (displayId == 0) {
                mPanelName[displayId] = readKernelNode(LcmContext.LCM_PANEL_NAME_PATH);
            } else {
                mPanelName[displayId] = readKernelNode(LcmContext.LCM_PANEL1_NAME_PATH);
            }
        }
        return mPanelName[displayId];
    }

    public static JSONObject getJsonPanelObject(JSONObject obj) {
        return getJsonPanelObject(obj, 0);
    }

    public static JSONObject getJsonPanelObject(JSONObject obj, int displayId) {
        PanelJsonInfo panelObject = new PanelJsonInfo(obj);
        return getJsonPanelObject(panelObject, displayId);
    }

    /* JADX WARN: Removed duplicated region for block: B:10:0x0021 A[Catch: Exception -> 0x00cc, TryCatch #0 {Exception -> 0x00cc, blocks: (B:4:0x000e, B:6:0x0014, B:8:0x001b, B:10:0x0021, B:12:0x0028, B:14:0x002c, B:15:0x0043, B:17:0x0049, B:20:0x0050, B:22:0x0056, B:24:0x005c, B:25:0x0063, B:28:0x006a, B:30:0x0070, B:31:0x0077, B:34:0x007e, B:36:0x0084, B:38:0x0088, B:39:0x00ad, B:41:0x00bb), top: B:49:0x000e }] */
    /* JADX WARN: Removed duplicated region for block: B:12:0x0028 A[Catch: Exception -> 0x00cc, TryCatch #0 {Exception -> 0x00cc, blocks: (B:4:0x000e, B:6:0x0014, B:8:0x001b, B:10:0x0021, B:12:0x0028, B:14:0x002c, B:15:0x0043, B:17:0x0049, B:20:0x0050, B:22:0x0056, B:24:0x005c, B:25:0x0063, B:28:0x006a, B:30:0x0070, B:31:0x0077, B:34:0x007e, B:36:0x0084, B:38:0x0088, B:39:0x00ad, B:41:0x00bb), top: B:49:0x000e }] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public static org.json.JSONObject getJsonPanelObject(com.android.server.display.common.utils.PanelJsonInfo r11, int r12) throws org.json.JSONException {
        /*
            java.lang.String r0 = "panel_name"
            org.json.JSONObject r1 = r11.getPanelObject()
            java.lang.String r2 = "panel"
            java.lang.String r3 = "VivoLcmUtils"
            if (r1 == 0) goto L1b
            boolean r4 = r1.has(r2)     // Catch: java.lang.Exception -> Lcc
            if (r4 != 0) goto L1b
            java.lang.String r0 = "obj is null or cann't find panel section"
            vivo.util.VSlog.e(r3, r0)     // Catch: java.lang.Exception -> Lcc
            return r1
        L1b:
            java.lang.String r4 = getLcmPanelName(r12)     // Catch: java.lang.Exception -> Lcc
            if (r4 != 0) goto L28
            java.lang.String r0 = "panel name is null"
            vivo.util.VSlog.e(r3, r0)     // Catch: java.lang.Exception -> Lcc
            return r1
        L28:
            boolean r5 = com.android.server.display.common.utils.VivoLcmUtils.DEBUG     // Catch: java.lang.Exception -> Lcc
            if (r5 == 0) goto L43
            java.lang.StringBuilder r5 = new java.lang.StringBuilder     // Catch: java.lang.Exception -> Lcc
            r5.<init>()     // Catch: java.lang.Exception -> Lcc
            java.lang.String r6 = "cur_panel_name="
            java.lang.StringBuilder r5 = r5.append(r6)     // Catch: java.lang.Exception -> Lcc
            java.lang.StringBuilder r5 = r5.append(r4)     // Catch: java.lang.Exception -> Lcc
            java.lang.String r5 = r5.toString()     // Catch: java.lang.Exception -> Lcc
            vivo.util.VSlog.d(r3, r5)     // Catch: java.lang.Exception -> Lcc
        L43:
            org.json.JSONArray r2 = r1.getJSONArray(r2)     // Catch: java.lang.Exception -> Lcc
            if (r2 == 0) goto Lcb
            int r5 = r2.length()     // Catch: java.lang.Exception -> Lcc
            if (r5 <= 0) goto Lcb
            r5 = 0
        L50:
            int r6 = r2.length()     // Catch: java.lang.Exception -> Lcc
            if (r5 >= r6) goto Lcb
            org.json.JSONObject r6 = r2.getJSONObject(r5)     // Catch: java.lang.Exception -> Lcc
            if (r6 != 0) goto L63
            java.lang.String r7 = "obj is null."
            vivo.util.VSlog.e(r3, r7)     // Catch: java.lang.Exception -> Lcc
            goto Lc8
        L63:
            boolean r7 = r6.has(r0)     // Catch: java.lang.Exception -> Lcc
            if (r7 != 0) goto L6a
            goto Lc8
        L6a:
            org.json.JSONArray r7 = r6.getJSONArray(r0)     // Catch: java.lang.Exception -> Lcc
            if (r7 != 0) goto L77
            java.lang.String r8 = "parse panel name failed"
            vivo.util.VSlog.e(r3, r8)     // Catch: java.lang.Exception -> Lcc
            goto Lc8
        L77:
            int r8 = r2.length()     // Catch: java.lang.Exception -> Lcc
            if (r8 <= 0) goto Lc8
            r8 = 0
        L7e:
            int r9 = r7.length()     // Catch: java.lang.Exception -> Lcc
            if (r8 >= r9) goto Lc8
            boolean r9 = com.android.server.display.common.utils.VivoLcmUtils.DEBUG     // Catch: java.lang.Exception -> Lcc
            if (r9 == 0) goto Lad
            java.lang.StringBuilder r9 = new java.lang.StringBuilder     // Catch: java.lang.Exception -> Lcc
            r9.<init>()     // Catch: java.lang.Exception -> Lcc
            java.lang.String r10 = "get j="
            java.lang.StringBuilder r9 = r9.append(r10)     // Catch: java.lang.Exception -> Lcc
            java.lang.StringBuilder r9 = r9.append(r8)     // Catch: java.lang.Exception -> Lcc
            java.lang.String r10 = " panel_name="
            java.lang.StringBuilder r9 = r9.append(r10)     // Catch: java.lang.Exception -> Lcc
            java.lang.String r10 = r7.getString(r8)     // Catch: java.lang.Exception -> Lcc
            java.lang.StringBuilder r9 = r9.append(r10)     // Catch: java.lang.Exception -> Lcc
            java.lang.String r9 = r9.toString()     // Catch: java.lang.Exception -> Lcc
            vivo.util.VSlog.d(r3, r9)     // Catch: java.lang.Exception -> Lcc
        Lad:
            java.lang.String r9 = r7.getString(r8)     // Catch: java.lang.Exception -> Lcc
            java.lang.String r9 = r9.trim()     // Catch: java.lang.Exception -> Lcc
            boolean r9 = r4.equals(r9)     // Catch: java.lang.Exception -> Lcc
            if (r9 == 0) goto Lc5
            r11.setPanelIndex(r8)     // Catch: java.lang.Exception -> Lcc
            r11.setPanelArrayObj(r2)     // Catch: java.lang.Exception -> Lcc
            r11.setPanelObject(r6)     // Catch: java.lang.Exception -> Lcc
            return r6
        Lc5:
            int r8 = r8 + 1
            goto L7e
        Lc8:
            int r5 = r5 + 1
            goto L50
        Lcb:
            goto Le3
        Lcc:
            r0 = move-exception
            java.lang.StringBuilder r2 = new java.lang.StringBuilder
            r2.<init>()
            java.lang.String r4 = "Failed to get panel, got exception:"
            java.lang.StringBuilder r2 = r2.append(r4)
            java.lang.StringBuilder r2 = r2.append(r0)
            java.lang.String r2 = r2.toString()
            vivo.util.VSlog.e(r3, r2)
        Le3:
            return r1
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.display.common.utils.VivoLcmUtils.getJsonPanelObject(com.android.server.display.common.utils.PanelJsonInfo, int):org.json.JSONObject");
    }

    public static boolean isNeedSetNovaWhiteBalance() {
        if (!LcmFeature.mSupportNovaMemc || mVivoNovaDisplayVer.contains(LcmProperty.NOVA_VER_V2) || mVivoNovaDisplayVer.contains(LcmProperty.NOVA_VER_335) || mVivoNovaDisplayVer.contains(LcmProperty.NOVA_VER_DPIC10) || mVivoNovaDisplayVer.contains(LcmProperty.NOVA_VER_327)) {
            return false;
        }
        return true;
    }

    public static class ColorDisplayEvaluator implements TypeEvaluator<float[]> {
        private final float[] mResultMatrix;

        public ColorDisplayEvaluator(float[] matrix) {
            this.mResultMatrix = matrix;
        }

        @Override // android.animation.TypeEvaluator
        public float[] evaluate(float fraction, float[] startValue, float[] endValue) {
            for (int i = 0; i < this.mResultMatrix.length; i++) {
                this.mResultMatrix[i] = MathUtils.lerp(startValue[i], endValue[i], fraction);
            }
            return this.mResultMatrix;
        }
    }

    public static class ColorDisplayValueAnimator extends ValueAnimator {
        private float[] max;
        private float[] min;

        public static ColorDisplayValueAnimator ofMatrix(ColorDisplayEvaluator evaluator, Object... values) {
            ColorDisplayValueAnimator anim = new ColorDisplayValueAnimator();
            anim.setObjectValues(values);
            anim.setEvaluator(evaluator);
            if (values == null || values.length == 0) {
                return null;
            }
            float[] m = (float[]) values[0];
            anim.min = new float[m.length];
            anim.max = new float[m.length];
            for (int i = 0; i < m.length; i++) {
                anim.min[i] = Float.MAX_VALUE;
                anim.max[i] = Float.MIN_VALUE;
            }
            return anim;
        }

        public void updateMinMaxComponents() {
            float[] value = (float[]) getAnimatedValue();
            if (value == null) {
                return;
            }
            for (int i = 0; i < value.length; i++) {
                this.min[i] = Math.min(this.min[i], value[i]);
                this.max[i] = Math.max(this.max[i], value[i]);
            }
        }

        public float[] getMin() {
            return this.min;
        }

        public float[] getMax() {
            return this.max;
        }
    }

    public static boolean checkPermissionUid(Context context, int uid) throws PackageManager.NameNotFoundException {
        if (1000 == uid || 2000 == uid || uid == 0) {
            return true;
        }
        if (context == null) {
            return false;
        }
        String callingPackage = null;
        PackageManager packageManager = context.getPackageManager();
        String[] packageNames = packageManager.getPackagesForUid(uid);
        if (packageNames != null && packageNames.length > 0) {
            callingPackage = packageNames[0];
        }
        boolean isSysApp = isSystemApp(context, callingPackage);
        if (!isSysApp) {
            VSlog.i(TAG, " uid = " + uid + " callingPackage = " + callingPackage + " permision = " + isSysApp);
        }
        return isSysApp;
    }

    public static boolean isSystemApp(Context context, String packageName) throws PackageManager.NameNotFoundException {
        PackageManager pm;
        if (packageName == null || context == null || !hasCrossUserPermission(context) || (pm = context.getPackageManager()) == null) {
            return false;
        }
        try {
            ApplicationInfo ai = pm.getApplicationInfo(packageName, 0);
            if (ai == null) {
                return false;
            }
            if (!ai.isSystemApp() && !ai.isUpdatedSystemApp()) {
                if (!ai.isSignedWithPlatformKey()) {
                    return false;
                }
            }
            return true;
        } catch (Exception e) {
            VSlog.w(TAG, "getApplicationInfo Exception");
            return false;
        }
    }

    public static boolean hasCrossUserPermission(Context context) {
        int i = Build.VERSION.SDK_INT;
        int interactPermission = context.checkCallingPermission("android.permission.INTERACT_ACROSS_USERS");
        int interactPermission2 = context.checkCallingPermission("android.permission.INTERACT_ACROSS_USERS_FULL");
        return interactPermission == 0 || interactPermission2 == 0;
    }
}
