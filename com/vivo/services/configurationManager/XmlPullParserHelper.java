package com.vivo.services.configurationManager;

import android.app.ActivityManager;
import android.content.ContentValues;
import android.content.Context;
import android.os.Binder;
import android.os.RemoteException;
import android.text.TextUtils;
import com.android.server.display.common.config.LcmContext;
import com.vivo.common.utils.VLog;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;
import vivo.app.configuration.ContentValuesList;
import vivo.app.configuration.IConfigReportCallback;
import vivo.app.configuration.StringList;
import vivo.app.configuration.Switch;

/* loaded from: classes.dex */
public class XmlPullParserHelper {
    static final int[] EVENT_CODE = {0, 1, 2, 3, 4, 5};
    private static final String TAG = "ConfigurationManager";

    static void report(String filePath, int eventCode) {
        synchronized (ConfigurationManagerImpl.mReportCallbacks) {
            if (ConfigurationManagerImpl.mReportCallbacks.size() < 1) {
                return;
            }
            int callingPid = Binder.getCallingPid();
            String callerPackage = "default-package";
            try {
                callerPackage = ActivityManager.getService().getPkgNameByPid(callingPid);
            } catch (RemoteException e) {
                e.printStackTrace();
                VLog.e(TAG, "find who Error");
            }
            List<Integer> invalidPids = new ArrayList<>();
            for (Map.Entry<Integer, IConfigReportCallback> entry : ConfigurationManagerImpl.mReportCallbacks.entrySet()) {
                int pid = entry.getKey().intValue();
                IConfigReportCallback callback = entry.getValue();
                try {
                    callback.onConfigReport(filePath, eventCode, callerPackage);
                } catch (RemoteException e2) {
                    invalidPids.add(Integer.valueOf(pid));
                    VLog.e(TAG, "remote find dead object during report. pid " + pid);
                } catch (Exception e3) {
                    e3.printStackTrace();
                    VLog.e(TAG, "other fails occured during report");
                }
            }
            for (Integer pid2 : invalidPids) {
                ConfigurationManagerImpl.mReportCallbacks.remove(pid2);
                VLog.d(TAG, "removed callback for pid " + pid2);
            }
        }
    }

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

    private static ContentValues addItemForContentValuesList(XmlPullParser parser, ContentValuesList cl) throws XmlPullParserException, IOException {
        ContentValues cv = new ContentValues();
        String itemKey = null;
        String nameString = null;
        try {
            if (parser.getEventType() == 2) {
                int count = parser.getAttributeCount();
                for (int i = 0; i < count; i++) {
                    String key = parser.getAttributeName(i);
                    String value = parser.getAttributeValue(i);
                    if ("name".equals(key)) {
                        itemKey = value;
                        nameString = value;
                    } else if (LcmContext.LCM_JSON_VALUE_OBJ.equals(key) && nameString != null) {
                        cv.put(nameString, value);
                    } else {
                        cv.put(key, value);
                    }
                }
                String nextString = parser.nextText();
                if (nextString != null && !TextUtils.isEmpty(nextString) && nameString != null) {
                    cv.put(nameString, nextString);
                }
                if (itemKey != null) {
                    cl.addItem(itemKey, cv);
                } else {
                    VLog.e(TAG, "Illegal item format: " + cv + ", name identifier must be included!");
                }
            }
        } catch (XmlPullParserException e) {
            e.printStackTrace();
        } catch (Exception e1) {
            e1.printStackTrace();
        }
        return cv;
    }

    private static boolean isSpecialTag(XmlPullParser parser, String[] tags, ContentValues cv) {
        for (String tag : tags) {
            if (!cv.containsKey(tag)) {
                return false;
            }
        }
        return true;
    }

    public static List<Switch> getSwitchListFromFile(String path, Context context) throws IOException {
        File file = new File(path);
        if (file.exists() && file.isFile() && file.canRead()) {
            String fileContent = null;
            if (file.length() > 512000) {
                VLog.e(TAG, "dec switch config file failed,more than 500kb");
                report(path, EVENT_CODE[2]);
                return null;
            }
            try {
                if (DecryptUtils.isAbeSupportDecryptV2()) {
                    fileContent = DecryptUtils.decryptFile(path, context);
                } else {
                    fileContent = Utils.decryptFile(path);
                }
            } catch (Exception e) {
                e.printStackTrace();
                VLog.e(TAG, "dec switch config file failed");
                report(path, EVENT_CODE[3]);
            }
            if (TextUtils.isEmpty(fileContent)) {
                report(path, EVENT_CODE[4]);
                return null;
            }
            try {
                ByteArrayInputStream fis = new ByteArrayInputStream(fileContent.getBytes());
                try {
                    List<Switch> result = parseSwitchListFromInputStream(fis, path);
                    report(path, EVENT_CODE[0]);
                    fis.close();
                    return result;
                } finally {
                }
            } catch (Exception e2) {
                e2.printStackTrace();
                report(path, EVENT_CODE[5]);
                return null;
            }
        }
        report(path, EVENT_CODE[1]);
        return null;
    }

    public static List<StringList> getStringListFromFile(String path, Context context) throws IOException {
        File file = new File(path);
        if (file.exists() && file.isFile() && file.canRead()) {
            String fileContent = null;
            if (file.length() > 512000) {
                VLog.e(TAG, "dec stringlist config file failed,more than 500kb");
                report(path, EVENT_CODE[2]);
                return null;
            }
            try {
                if (DecryptUtils.isAbeSupportDecryptV2()) {
                    fileContent = DecryptUtils.decryptFile(path, context);
                } else {
                    fileContent = Utils.decryptFile(path);
                }
            } catch (Exception e) {
                e.printStackTrace();
                VLog.e(TAG, "dec stringlist config file failed");
                report(path, EVENT_CODE[3]);
            }
            if (TextUtils.isEmpty(fileContent)) {
                report(path, EVENT_CODE[4]);
                return null;
            }
            try {
                ByteArrayInputStream fis = new ByteArrayInputStream(fileContent.getBytes());
                try {
                    List<StringList> result = parseStringListFromInputString(fis, path);
                    report(path, EVENT_CODE[0]);
                    fis.close();
                    return result;
                } finally {
                }
            } catch (Exception e2) {
                e2.printStackTrace();
                report(path, EVENT_CODE[5]);
                return null;
            }
        }
        report(path, EVENT_CODE[1]);
        return null;
    }

    /* JADX WARN: Code restructure failed: missing block: B:15:0x0048, code lost:
    
        com.vivo.common.utils.VLog.e(com.vivo.services.configurationManager.XmlPullParserHelper.TAG, "list " + r14 + "'s root tag is invalid");
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public static java.util.List<vivo.app.configuration.StringList> parseStringListFromInputString(java.io.InputStream r13, java.lang.String r14) throws org.xmlpull.v1.XmlPullParserException, java.io.IOException {
        /*
            Method dump skipped, instructions count: 288
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.configurationManager.XmlPullParserHelper.parseStringListFromInputString(java.io.InputStream, java.lang.String):java.util.List");
    }

    public static List<ContentValuesList> getContentValuesListFromFile(String path, Context context) throws IOException {
        File file = new File(path);
        if (file.exists() && file.isFile() && file.canRead()) {
            String fileContent = null;
            if (file.length() > 512000) {
                VLog.e(TAG, "dec contentvalue config file failed,more than 500kb");
                report(path, EVENT_CODE[2]);
                return null;
            }
            try {
                if (DecryptUtils.isAbeSupportDecryptV2()) {
                    fileContent = DecryptUtils.decryptFile(path, context);
                } else {
                    fileContent = Utils.decryptFile(path);
                }
            } catch (Exception e) {
                e.printStackTrace();
                VLog.e(TAG, "dec cvlist config file failed");
                report(path, EVENT_CODE[3]);
            }
            if (TextUtils.isEmpty(fileContent)) {
                report(path, EVENT_CODE[4]);
                return null;
            }
            try {
                ByteArrayInputStream fis = new ByteArrayInputStream(fileContent.getBytes());
                try {
                    List<ContentValuesList> result = parseContentValuesListFromInputString(fis, path);
                    report(path, EVENT_CODE[0]);
                    fis.close();
                    return result;
                } finally {
                }
            } catch (Exception e2) {
                e2.printStackTrace();
                report(path, EVENT_CODE[5]);
                return null;
            }
        }
        report(path, EVENT_CODE[1]);
        return null;
    }

    /* JADX WARN: Code restructure failed: missing block: B:15:0x0041, code lost:
    
        com.vivo.common.utils.VLog.e(com.vivo.services.configurationManager.XmlPullParserHelper.TAG, "customlist " + r12 + "'s root tag is invalid");
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public static java.util.List<vivo.app.configuration.ContentValuesList> parseContentValuesListFromInputString(java.io.InputStream r11, java.lang.String r12) throws org.xmlpull.v1.XmlPullParserException, java.io.IOException {
        /*
            Method dump skipped, instructions count: 268
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.configurationManager.XmlPullParserHelper.parseContentValuesListFromInputString(java.io.InputStream, java.lang.String):java.util.List");
    }

    /* JADX WARN: Code restructure failed: missing block: B:16:0x0041, code lost:
    
        com.vivo.common.utils.VLog.e(com.vivo.services.configurationManager.XmlPullParserHelper.TAG, "switch config file " + r14 + "'s root tag is invalid");
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public static java.util.List<vivo.app.configuration.Switch> parseSwitchListFromInputStream(java.io.InputStream r13, java.lang.String r14) throws org.xmlpull.v1.XmlPullParserException, java.io.IOException {
        /*
            java.lang.String r0 = "value"
            java.lang.String r1 = "name"
            java.util.ArrayList r2 = new java.util.ArrayList
            r2.<init>()
            r3 = 0
            org.xmlpull.v1.XmlPullParserFactory r4 = org.xmlpull.v1.XmlPullParserFactory.newInstance()     // Catch: java.lang.Exception -> Le8
            org.xmlpull.v1.XmlPullParser r5 = r4.newPullParser()     // Catch: java.lang.Exception -> Le8
            r3 = r5
            r4 = 0
            java.io.InputStreamReader r5 = new java.io.InputStreamReader     // Catch: java.lang.Throwable -> Ld1 java.lang.Exception -> Ld3
            r5.<init>(r13)     // Catch: java.lang.Throwable -> Ld1 java.lang.Exception -> Ld3
            r4 = r5
            r3.setInput(r4)     // Catch: java.lang.Throwable -> Ld1 java.lang.Exception -> Ld3
            r5 = 0
        L21:
            int r6 = r3.getEventType()     // Catch: java.lang.Throwable -> Ld1 java.lang.Exception -> Ld3
            r7 = 1
            if (r6 == r7) goto Lc9
            int r6 = r3.getEventType()     // Catch: java.lang.Throwable -> Ld1 java.lang.Exception -> Ld3
            r7 = 2
            if (r6 != r7) goto Lc4
            java.lang.String r6 = "ConfigurationManager"
            if (r5 != 0) goto L5f
            r5 = 1
            java.lang.String r7 = "switches"
            java.lang.String r8 = r3.getName()     // Catch: java.lang.Throwable -> Ld1 java.lang.Exception -> Ld3
            boolean r7 = r7.equalsIgnoreCase(r8)     // Catch: java.lang.Throwable -> Ld1 java.lang.Exception -> Ld3
            if (r7 != 0) goto L5f
            java.lang.StringBuilder r0 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> Ld1 java.lang.Exception -> Ld3
            r0.<init>()     // Catch: java.lang.Throwable -> Ld1 java.lang.Exception -> Ld3
            java.lang.String r1 = "switch config file "
            java.lang.StringBuilder r0 = r0.append(r1)     // Catch: java.lang.Throwable -> Ld1 java.lang.Exception -> Ld3
            java.lang.StringBuilder r0 = r0.append(r14)     // Catch: java.lang.Throwable -> Ld1 java.lang.Exception -> Ld3
            java.lang.String r1 = "'s root tag is invalid"
            java.lang.StringBuilder r0 = r0.append(r1)     // Catch: java.lang.Throwable -> Ld1 java.lang.Exception -> Ld3
            java.lang.String r0 = r0.toString()     // Catch: java.lang.Throwable -> Ld1 java.lang.Exception -> Ld3
            com.vivo.common.utils.VLog.e(r6, r0)     // Catch: java.lang.Throwable -> Ld1 java.lang.Exception -> Ld3
            goto Lc9
        L5f:
            java.lang.String r7 = "switch"
            java.lang.String r8 = r3.getName()     // Catch: java.lang.Throwable -> Ld1 java.lang.Exception -> Ld3
            boolean r7 = r7.equalsIgnoreCase(r8)     // Catch: java.lang.Throwable -> Ld1 java.lang.Exception -> Ld3
            if (r7 == 0) goto Lc4
            android.content.ContentValues r7 = getTagAttributesAndValues(r3)     // Catch: java.lang.Throwable -> Ld1 java.lang.Exception -> Ld3
            java.lang.String[] r8 = new java.lang.String[]{r1, r0}     // Catch: java.lang.Throwable -> Ld1 java.lang.Exception -> Ld3
            boolean r8 = isSpecialTag(r3, r8, r7)     // Catch: java.lang.Throwable -> Ld1 java.lang.Exception -> Ld3
            if (r8 == 0) goto Lc4
            java.lang.String r8 = r7.getAsString(r1)     // Catch: java.lang.Throwable -> Ld1 java.lang.Exception -> Ld3
            java.lang.String r9 = r7.getAsString(r0)     // Catch: java.lang.Throwable -> Ld1 java.lang.Exception -> Ld3
            vivo.app.configuration.Switch r10 = new vivo.app.configuration.Switch     // Catch: java.lang.Throwable -> Ld1 java.lang.Exception -> Ld3
            java.lang.String r11 = "on"
            boolean r11 = r11.equalsIgnoreCase(r9)     // Catch: java.lang.Throwable -> Ld1 java.lang.Exception -> Ld3
            r12 = 0
            r10.<init>(r8, r11, r14, r12)     // Catch: java.lang.Throwable -> Ld1 java.lang.Exception -> Ld3
            boolean r11 = com.vivo.services.configurationManager.ListConvertHelper.isSwitchRepeated(r2, r10)     // Catch: java.lang.Throwable -> Ld1 java.lang.Exception -> Ld3
            if (r11 == 0) goto Lc1
            java.lang.StringBuilder r11 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> Ld1 java.lang.Exception -> Ld3
            r11.<init>()     // Catch: java.lang.Throwable -> Ld1 java.lang.Exception -> Ld3
            java.lang.String r12 = "switch "
            java.lang.StringBuilder r11 = r11.append(r12)     // Catch: java.lang.Throwable -> Ld1 java.lang.Exception -> Ld3
            java.lang.String r12 = r10.getName()     // Catch: java.lang.Throwable -> Ld1 java.lang.Exception -> Ld3
            java.lang.StringBuilder r11 = r11.append(r12)     // Catch: java.lang.Throwable -> Ld1 java.lang.Exception -> Ld3
            java.lang.String r12 = " is repeated in "
            java.lang.StringBuilder r11 = r11.append(r12)     // Catch: java.lang.Throwable -> Ld1 java.lang.Exception -> Ld3
            java.lang.StringBuilder r11 = r11.append(r14)     // Catch: java.lang.Throwable -> Ld1 java.lang.Exception -> Ld3
            java.lang.String r12 = ", your switch is ignored!!!!!!"
            java.lang.StringBuilder r11 = r11.append(r12)     // Catch: java.lang.Throwable -> Ld1 java.lang.Exception -> Ld3
            java.lang.String r11 = r11.toString()     // Catch: java.lang.Throwable -> Ld1 java.lang.Exception -> Ld3
            com.vivo.common.utils.VLog.e(r6, r11)     // Catch: java.lang.Throwable -> Ld1 java.lang.Exception -> Ld3
            goto Lc4
        Lc1:
            r2.add(r10)     // Catch: java.lang.Throwable -> Ld1 java.lang.Exception -> Ld3
        Lc4:
            r3.next()     // Catch: java.lang.Throwable -> Ld1 java.lang.Exception -> Ld3
            goto L21
        Lc9:
            r4.close()     // Catch: java.io.IOException -> Lce
        Lcd:
            goto Ld0
        Lce:
            r0 = move-exception
            goto Lcd
        Ld0:
            return r2
        Ld1:
            r0 = move-exception
            goto Le0
        Ld3:
            r0 = move-exception
            r0.printStackTrace()     // Catch: java.lang.Throwable -> Ld1
            if (r4 == 0) goto Ldf
            r4.close()     // Catch: java.io.IOException -> Lde
            goto Ldf
        Lde:
            r1 = move-exception
        Ldf:
            return r2
        Le0:
            if (r4 == 0) goto Le7
            r4.close()     // Catch: java.io.IOException -> Le6
            goto Le7
        Le6:
            r1 = move-exception
        Le7:
            throw r0
        Le8:
            r0 = move-exception
            r0.printStackTrace()
            return r2
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.configurationManager.XmlPullParserHelper.parseSwitchListFromInputStream(java.io.InputStream, java.lang.String):java.util.List");
    }

    public static String safeNextText(XmlPullParser parser) throws XmlPullParserException, IOException {
        String result = null;
        try {
            result = parser.nextText();
            if (parser.getEventType() != 3) {
                parser.nextTag();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return result;
    }
}
