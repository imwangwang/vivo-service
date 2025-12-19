package com.vivo.services.vgc;

import android.content.ContentValues;
import android.os.SystemProperties;
import android.util.ArrayMap;
import android.util.Log;
import com.vivo.common.utils.VLog;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;
import org.xmlpull.v1.XmlPullParserFactory;

/* loaded from: classes.dex */
public class VgcXmlParserHelper {
    private static final String BOOL_TAG = "bool";
    private static final String CUST_LIST_TAG = "custlist";
    private static final String INT_TAG = "int";
    private static final String ITEM_TAG = "item";
    private static final String LIST_TAG = "list";
    private static final String NAME_TAG = "name";
    private static final String PATH_TAG = "path";
    private static final String ROOT_TAG = "config";
    private static final String STRING_TAG = "string";
    private static final String TAG = "VGC";
    private static final String VALUE_TAG = "value";
    private static final String VIVO_PATH = VgcUtils.VGC_VIVO_ROOT;
    private static final String REGION_PATH = VgcUtils.VGC_REGION_ROOT;
    private static final String CARRIER_PATH = VgcUtils.VGC_CARRIER_ROOT;
    private static final ArrayMap<String, ContentValues> mCustListMap = new ArrayMap<>();
    private static final ArrayMap<String, ArrayList<String>> mListMap = new ArrayMap<>();
    private static final Map<String, String> mBoolMap = new HashMap();
    private static final Map<String, String> mStringMap = new HashMap();
    private static final Map<String, String> mIntMap = new HashMap();
    private static final Map<String, String> mFilePathMap = new HashMap();
    private static final Object sCustListMapLock = new Object();
    private static final Object sListMapLock = new Object();
    private static final Object sBoolMapLock = new Object();
    private static final Object sStringMapLock = new Object();
    private static final Object sIntMapLock = new Object();
    private static final Object sFilePathMapLock = new Object();

    private static ContentValues getTagAttributesAndValues(XmlPullParser parser) {
        ContentValues cv = new ContentValues();
        try {
            if (parser.getEventType() == 2) {
                int count = parser.getAttributeCount();
                for (int i = 0; i < count; i++) {
                    cv.put(parser.getAttributeName(i), parser.getAttributeValue(i));
                }
            }
        } catch (XmlPullParserException e) {
            e.printStackTrace();
        }
        return cv;
    }

    private static boolean isSpecialTag(XmlPullParser parser, String[] tags, ContentValues cv) {
        for (String tag : tags) {
            if (!cv.containsKey(tag)) {
                VLog.d("VGC", "isSpecialTag tag: " + tag + " error ! ");
                return false;
            }
        }
        return true;
    }

    public static String getString(String name, String defaultStr) {
        synchronized (sStringMapLock) {
            if (mStringMap != null && name != null && mStringMap.containsKey(name)) {
                if (VgcUtils.DEBUG) {
                    VLog.d("VGC", "getString name: " + name + " value: " + mStringMap.get(name));
                }
                return mStringMap.get(name);
            }
            if (VgcUtils.DEBUG) {
                VLog.d("VGC", "getString name: " + name + " defaultStr: " + defaultStr);
            }
            return defaultStr;
        }
    }

    public static boolean getBool(String name, boolean defaultBool) {
        synchronized (sBoolMapLock) {
            if (mBoolMap != null && name != null && mBoolMap.containsKey(name)) {
                if (mBoolMap.get(name).equalsIgnoreCase("true")) {
                    if (VgcUtils.DEBUG) {
                        VLog.d("VGC", "getBool name: " + name + " value: true");
                    }
                    return true;
                }
                if (VgcUtils.DEBUG) {
                    VLog.d("VGC", "getBool name: " + name + " value:  false");
                }
                return false;
            }
            if (VgcUtils.DEBUG) {
                VLog.d("VGC", "getBool name: " + name + " defaultBool: " + defaultBool);
            }
            return defaultBool;
        }
    }

    public static int getInt(String name, int defaultValue) {
        synchronized (sIntMapLock) {
            if (mIntMap != null && name != null && mIntMap.containsKey(name)) {
                int tempValue = -1000;
                try {
                    tempValue = Integer.parseInt(mIntMap.get(name));
                    if (VgcUtils.DEBUG) {
                        VLog.d("VGC", "getInt name: " + name + " value: " + tempValue);
                    }
                } catch (NumberFormatException e) {
                    e.printStackTrace();
                }
                return tempValue;
            }
            if (VgcUtils.DEBUG) {
                VLog.d("VGC", "getInt name: " + name + " defaultValue: " + defaultValue);
            }
            return defaultValue;
        }
    }

    public static List<String> getStringList(String name, List<String> defaultList) {
        synchronized (sListMapLock) {
            if (!mListMap.isEmpty() && name != null) {
                Set<Map.Entry<String, ArrayList<String>>> set = mListMap.entrySet();
                for (Map.Entry<String, ArrayList<String>> entry : set) {
                    if (name.equalsIgnoreCase(entry.getKey())) {
                        if (VgcUtils.DEBUG) {
                            VLog.d("VGC", "getStringList name: " + name + " List: " + entry.getValue());
                        }
                        return entry.getValue();
                    }
                }
            }
            if (VgcUtils.DEBUG) {
                VLog.d("VGC", "getStringList name: " + name + " defaultList: " + defaultList);
            }
            return defaultList;
        }
    }

    public static ContentValues getContentValues(String name, ContentValues mContentValues) {
        synchronized (sCustListMapLock) {
            if (!mCustListMap.isEmpty() && name != null) {
                Set<Map.Entry<String, ContentValues>> set = mCustListMap.entrySet();
                for (Map.Entry<String, ContentValues> entry : set) {
                    if (name.equalsIgnoreCase(entry.getKey())) {
                        if (VgcUtils.DEBUG) {
                            VLog.d("VGC", "getContentValues exit name: " + name);
                        }
                        return entry.getValue();
                    }
                }
            }
            if (VgcUtils.DEBUG) {
                VLog.d("VGC", "getContentValues name: " + name);
            }
            return mContentValues;
        }
    }

    public static String getFile(String name, String defaultStr) {
        synchronized (sFilePathMapLock) {
            if (mFilePathMap != null && name != null && mFilePathMap.containsKey(name)) {
                String vivoPath = VIVO_PATH + mFilePathMap.get(name);
                String regionPath = REGION_PATH + mFilePathMap.get(name);
                String CARRIER_DIR = SystemProperties.get("ro.vgc.config.carrierdir", "");
                String CARRIER = SystemProperties.get("persist.product.carrier.name", "");
                String VGC_CARRIER_ROOT = CARRIER_DIR + CARRIER + "/";
                String carrierPath = VGC_CARRIER_ROOT + mFilePathMap.get(name);
                File vivoFile = new File(vivoPath);
                File regionFile = new File(regionPath);
                File carrierFile = new File(carrierPath);
                if (carrierFile.exists()) {
                    if (VgcUtils.DEBUG) {
                        Log.d("VGC", "getVgcFilePath name: " + name + " path: " + carrierPath);
                    }
                    return carrierPath;
                }
                if (regionFile.exists()) {
                    if (VgcUtils.DEBUG) {
                        Log.d("VGC", "getVgcFilePath name: " + name + " path: " + regionPath);
                    }
                    return regionPath;
                }
                if (vivoFile.exists()) {
                    if (VgcUtils.DEBUG) {
                        Log.d("VGC", "getVgcFilePath name: " + name + " path: " + vivoPath);
                    }
                    return vivoPath;
                }
            }
            if (VgcUtils.DEBUG) {
                Log.d("VGC", "getVgcFilePath name: " + name + " defaultStr path: " + defaultStr);
            }
            return defaultStr;
        }
    }

    public static void parseStringListOverlay(String configName, String carrier_path) throws XmlPullParserException {
        parseStringListFromFile(VIVO_PATH + configName);
        parseStringListFromFile(REGION_PATH + configName);
        if (carrier_path == null || carrier_path.isEmpty()) {
            parseStringListFromFile(CARRIER_PATH + configName);
        } else {
            parseStringListFromFile(carrier_path + configName);
        }
    }

    /* JADX WARN: Code restructure failed: missing block: B:23:0x0074, code lost:
    
        com.vivo.common.utils.VLog.e("VGC", "list " + r15 + "'s root tag is invalid: " + r7.getName());
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public static boolean parseStringListFromFile(java.lang.String r15) throws org.xmlpull.v1.XmlPullParserException {
        /*
            Method dump skipped, instructions count: 483
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.vgc.VgcXmlParserHelper.parseStringListFromFile(java.lang.String):boolean");
    }

    /* JADX WARN: Code restructure failed: missing block: B:23:0x0078, code lost:
    
        com.vivo.common.utils.VLog.e("VGC", "list " + r15 + "'s root tag is invalid: " + r7.getName());
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public static android.util.ArrayMap getStringListMapFromFile(java.lang.String r15) throws org.xmlpull.v1.XmlPullParserException {
        /*
            Method dump skipped, instructions count: 436
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.vgc.VgcXmlParserHelper.getStringListMapFromFile(java.lang.String):android.util.ArrayMap");
    }

    public static void parseContentValuesListOverlay(String configName, String carrier_path) throws XmlPullParserException {
        parseContentValuesListFromFile(VIVO_PATH + configName);
        parseContentValuesListFromFile(REGION_PATH + configName);
        if (carrier_path == null || carrier_path.isEmpty()) {
            parseContentValuesListFromFile(CARRIER_PATH + configName);
        } else {
            parseContentValuesListFromFile(carrier_path + configName);
        }
    }

    /* JADX WARN: Code restructure failed: missing block: B:23:0x0077, code lost:
    
        com.vivo.common.utils.VLog.e("VGC", "customlist " + r16 + "'s root tag is invalid: " + r8.getName());
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public static boolean parseContentValuesListFromFile(java.lang.String r16) throws org.xmlpull.v1.XmlPullParserException {
        /*
            Method dump skipped, instructions count: 489
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.vgc.VgcXmlParserHelper.parseContentValuesListFromFile(java.lang.String):boolean");
    }

    /* JADX WARN: Code restructure failed: missing block: B:23:0x007c, code lost:
    
        com.vivo.common.utils.VLog.e("VGC", "customlist " + r17 + "'s root tag is invalid: " + r8.getName());
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public static android.util.ArrayMap getContentValuesMapFromFile(java.lang.String r17) throws org.xmlpull.v1.XmlPullParserException {
        /*
            Method dump skipped, instructions count: 502
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.vgc.VgcXmlParserHelper.getContentValuesMapFromFile(java.lang.String):android.util.ArrayMap");
    }

    public static void parseConfigOverlay(String configName, String carrier_path) throws XmlPullParserException {
        parseConfigFromFile(VIVO_PATH + configName);
        parseConfigFromFile(REGION_PATH + configName);
        if (carrier_path == null || carrier_path.isEmpty()) {
            parseConfigFromFile(CARRIER_PATH + configName);
        } else {
            parseConfigFromFile(carrier_path + configName);
        }
    }

    /* JADX WARN: Code restructure failed: missing block: B:21:0x0069, code lost:
    
        com.vivo.common.utils.VLog.e("VGC", "Config config file " + r12 + "'s root tag is invalid: " + r5.getName());
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public static boolean parseConfigFromFile(java.lang.String r12) throws org.xmlpull.v1.XmlPullParserException {
        /*
            Method dump skipped, instructions count: 619
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.vgc.VgcXmlParserHelper.parseConfigFromFile(java.lang.String):boolean");
    }

    /* JADX WARN: Can't wrap try/catch for region: R(6:54|(3:120|56|(1:58))(1:(2:125|123))|105|63|(1:65)|66) */
    /* JADX WARN: Code restructure failed: missing block: B:21:0x006d, code lost:
    
        com.vivo.common.utils.VLog.e("VGC", "Config config file " + r14 + "'s root tag is invalid: " + r5.getName());
     */
    /* JADX WARN: Code restructure failed: missing block: B:70:0x0222, code lost:
    
        if (com.vivo.services.vgc.VgcUtils.DEBUG != false) goto L71;
     */
    /* JADX WARN: Code restructure failed: missing block: B:71:0x0224, code lost:
    
        com.vivo.common.utils.VLog.d("VGC", "parseInt name: " + r9 + " value: " + r10 + " fail, drop this config");
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public static android.util.ArrayMap getBaseConfigFromFile(java.lang.String r14) throws org.xmlpull.v1.XmlPullParserException {
        /*
            Method dump skipped, instructions count: 670
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.vgc.VgcXmlParserHelper.getBaseConfigFromFile(java.lang.String):android.util.ArrayMap");
    }

    public static boolean parseConfigPathFromFile(String path) throws XmlPullParserException {
        File configFile = new File(path);
        if (!configFile.exists() || 0 == configFile.length()) {
            VLog.e("VGC", "config path file " + path + "  not exit!! ");
            return false;
        }
        if (VgcUtils.DEBUG) {
            VLog.d("VGC", "parsePathFromFile:   " + path);
        }
        try {
            XmlPullParserFactory factory = XmlPullParserFactory.newInstance();
            XmlPullParser parser = factory.newPullParser();
            FileReader reader = null;
            try {
                try {
                    FileReader reader2 = new FileReader(path);
                    parser.setInput(reader2);
                    boolean firstFoundRootTag = false;
                    while (true) {
                        if (parser.getEventType() != 1) {
                            if (parser.getEventType() == 2) {
                                if (!firstFoundRootTag) {
                                    firstFoundRootTag = true;
                                    if (!"config".equalsIgnoreCase(parser.getName())) {
                                        VLog.e("VGC", "Config config file " + path + "'s root tag is invalid: " + parser.getName());
                                        break;
                                    }
                                }
                                if (PATH_TAG.equalsIgnoreCase(parser.getName())) {
                                    ContentValues cv = getTagAttributesAndValues(parser);
                                    if (isSpecialTag(parser, new String[]{"name"}, cv)) {
                                        String name = parser.getAttributeValue(null, "name");
                                        String value = parser.nextText();
                                        if (name != null && value != null) {
                                            synchronized (sFilePathMapLock) {
                                                if (VgcConfigOverlayHelper.isPathRepeated(mFilePathMap, name)) {
                                                    if (VgcUtils.DEBUG) {
                                                        VLog.d("VGC", "overlay path " + name + " in " + path);
                                                    }
                                                } else if (VgcUtils.DEBUG) {
                                                    VLog.d("VGC", "Add path name:  " + name + "  path: " + value);
                                                }
                                                mFilePathMap.put(name, value);
                                            }
                                        }
                                    } else {
                                        continue;
                                    }
                                } else {
                                    continue;
                                }
                            }
                            parser.next();
                        }
                    }
                    try {
                        reader2.close();
                    } catch (IOException e) {
                    }
                    if (VgcUtils.DEBUG) {
                        VLog.d("VGC", "parseConfigPathFromFile end ");
                    }
                    return true;
                } catch (Exception e2) {
                    e2.printStackTrace();
                    if (0 != 0) {
                        try {
                            reader.close();
                        } catch (IOException e3) {
                        }
                    }
                    return false;
                }
            } catch (Throwable th) {
                if (0 != 0) {
                    try {
                        reader.close();
                    } catch (IOException e4) {
                    }
                }
                throw th;
            }
        } catch (Exception e5) {
            e5.printStackTrace();
            return false;
        }
    }

    /* JADX WARN: Code restructure failed: missing block: B:21:0x0070, code lost:
    
        com.vivo.common.utils.VLog.e("VGC", "Config config file " + r12 + "'s root tag is invalid: " + r6.getName());
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public static android.util.ArrayMap getConfigPathFromFile(java.lang.String r12) throws org.xmlpull.v1.XmlPullParserException {
        /*
            Method dump skipped, instructions count: 354
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.vgc.VgcXmlParserHelper.getConfigPathFromFile(java.lang.String):android.util.ArrayMap");
    }
}
