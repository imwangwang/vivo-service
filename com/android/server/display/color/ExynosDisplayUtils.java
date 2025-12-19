package com.android.server.display.color;

import android.os.IBinder;
import android.os.Parcel;
import android.os.RemoteException;
import android.os.ServiceManager;
import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.utils.VivoLcmUtils;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;
import org.xmlpull.v1.XmlPullParserFactory;
import vivo.util.VSlog;

/* loaded from: classes.dex */
final class ExynosDisplayUtils {
    private static final String TAG = "ExynosDisplayUtils";

    private ExynosDisplayUtils() {
    }

    static String getStringFromFile(String fileName) throws IOException {
        File file = new File(fileName);
        if (!file.exists()) {
            VSlog.e(TAG, fileName + " File not found");
            return null;
        }
        if (!file.isFile()) {
            VSlog.e(TAG, fileName + " is not File");
            return null;
        }
        InputStream in = null;
        byte[] buffer = new byte[1024];
        int length = 0;
        for (int i = 0; i < 1024; i++) {
            buffer[i] = 0;
        }
        try {
            try {
                if (fileName != null) {
                    try {
                        in = new FileInputStream(new File(fileName));
                    } catch (Exception e) {
                        VSlog.e(TAG, "Exception : " + e + " , in : " + in + " , value : " + value + " , length : " + length);
                        if (in != null) {
                            in.close();
                        }
                    }
                }
                if (in != null) {
                    length = in.read(buffer);
                    value = length > 0 ? new String(buffer, 0, length - 1, StandardCharsets.UTF_8) : null;
                    in.close();
                }
                if (in != null) {
                    in.close();
                }
            } catch (Exception e2) {
                VSlog.e(TAG, "File Close error");
            }
            return value;
        } catch (Throwable th) {
            if (in != null) {
                try {
                    in.close();
                } catch (Exception e3) {
                    VSlog.e(TAG, "File Close error");
                }
            }
            throw th;
        }
    }

    static boolean sysfsWrite(String sysfs, int value) throws IOException {
        FileOutputStream out = null;
        File myfile = new File(sysfs);
        try {
            if (!myfile.exists()) {
                return false;
            }
            try {
                try {
                    FileOutputStream out2 = new FileOutputStream(myfile);
                    out2.write(Integer.toString(value).getBytes());
                    try {
                        out2.close();
                        return true;
                    } catch (Exception err) {
                        VivoLcmUtils.printStackTrace(err);
                        return true;
                    }
                } catch (IOException e) {
                    VivoLcmUtils.printStackTrace(e);
                    if (0 != 0) {
                        try {
                            out.close();
                        } catch (Exception err2) {
                            VivoLcmUtils.printStackTrace(err2);
                        }
                    }
                    return false;
                }
            } catch (FileNotFoundException e2) {
                VivoLcmUtils.printStackTrace(e2);
                if (0 != 0) {
                    try {
                        out.close();
                    } catch (Exception err3) {
                        VivoLcmUtils.printStackTrace(err3);
                    }
                }
                return false;
            }
        } catch (Throwable th) {
            if (0 != 0) {
                try {
                    out.close();
                } catch (Exception err4) {
                    VivoLcmUtils.printStackTrace(err4);
                }
            }
            throw th;
        }
    }

    static boolean sysfsWriteSting(String sysfs, String value) throws IOException {
        FileOutputStream out = null;
        File myfile = new File(sysfs);
        try {
            try {
                if (!myfile.exists()) {
                    return false;
                }
                try {
                    FileOutputStream out2 = new FileOutputStream(myfile);
                    out2.write(value.getBytes());
                    try {
                        out2.close();
                        return true;
                    } catch (Exception err) {
                        VivoLcmUtils.printStackTrace(err);
                        return true;
                    }
                } catch (FileNotFoundException e) {
                    VivoLcmUtils.printStackTrace(e);
                    if (0 != 0) {
                        try {
                            out.close();
                        } catch (Exception err2) {
                            VivoLcmUtils.printStackTrace(err2);
                        }
                    }
                    return false;
                }
            } catch (IOException e2) {
                VivoLcmUtils.printStackTrace(e2);
                if (0 != 0) {
                    try {
                        out.close();
                    } catch (Exception err3) {
                        VivoLcmUtils.printStackTrace(err3);
                    }
                }
                return false;
            }
        } catch (Throwable th) {
            if (0 != 0) {
                try {
                    out.close();
                } catch (Exception err4) {
                    VivoLcmUtils.printStackTrace(err4);
                }
            }
            throw th;
        }
    }

    static boolean existFile(String file_path) {
        File file = new File(file_path);
        if (!file.exists()) {
            VSlog.e(TAG, file_path + " File not found");
            return false;
        }
        if (!file.isFile()) {
            VSlog.e(TAG, file_path + " is not File");
            return false;
        }
        return true;
    }

    /* JADX WARN: Removed duplicated region for block: B:123:0x022e A[Catch: Exception -> 0x0232, TRY_ENTER, TRY_LEAVE, TryCatch #5 {Exception -> 0x0232, blocks: (B:123:0x022e, B:131:0x0243), top: B:148:0x0068 }] */
    /* JADX WARN: Removed duplicated region for block: B:131:0x0243 A[Catch: Exception -> 0x0232, TRY_ENTER, TRY_LEAVE, TryCatch #5 {Exception -> 0x0232, blocks: (B:123:0x022e, B:131:0x0243), top: B:148:0x0068 }] */
    /* JADX WARN: Removed duplicated region for block: B:150:0x024d A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:171:? A[SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:173:? A[RETURN, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:174:? A[RETURN, SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    static java.lang.String[] parserXML(java.lang.String r26, java.lang.String r27, java.lang.String r28) throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 600
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.display.color.ExynosDisplayUtils.parserXML(java.lang.String, java.lang.String, java.lang.String):java.lang.String[]");
    }

    /* JADX WARN: Removed duplicated region for block: B:128:0x025c A[Catch: Exception -> 0x0260, TRY_ENTER, TRY_LEAVE, TryCatch #6 {Exception -> 0x0260, blocks: (B:128:0x025c, B:136:0x0271), top: B:151:0x0038 }] */
    /* JADX WARN: Removed duplicated region for block: B:136:0x0271 A[Catch: Exception -> 0x0260, TRY_ENTER, TRY_LEAVE, TryCatch #6 {Exception -> 0x0260, blocks: (B:128:0x025c, B:136:0x0271), top: B:151:0x0038 }] */
    /* JADX WARN: Removed duplicated region for block: B:153:0x027b A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:166:? A[SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:168:? A[RETURN, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:169:? A[RETURN, SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    static java.lang.String[] parserTuneXML(java.lang.String r28, java.lang.String r29, java.lang.String r30) throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 646
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.display.color.ExynosDisplayUtils.parserTuneXML(java.lang.String, java.lang.String, java.lang.String):java.lang.String[]");
    }

    /* JADX WARN: Removed duplicated region for block: B:78:0x010a A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:92:? A[SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    static java.lang.String[] parserXMLAttribute(java.lang.String r18, java.lang.String r19, java.lang.String r20) throws java.io.IOException {
        /*
            Method dump skipped, instructions count: 277
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.display.color.ExynosDisplayUtils.parserXMLAttribute(java.lang.String, java.lang.String, java.lang.String):java.lang.String[]");
    }

    /* JADX WARN: Removed duplicated region for block: B:114:0x0190 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:135:? A[SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:137:? A[RETURN, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:138:? A[RETURN, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:89:0x0171 A[Catch: Exception -> 0x0175, TRY_ENTER, TRY_LEAVE, TryCatch #4 {Exception -> 0x0175, blocks: (B:89:0x0171, B:97:0x0186), top: B:112:0x0036 }] */
    /* JADX WARN: Removed duplicated region for block: B:97:0x0186 A[Catch: Exception -> 0x0175, TRY_ENTER, TRY_LEAVE, TryCatch #4 {Exception -> 0x0175, blocks: (B:89:0x0171, B:97:0x0186), top: B:112:0x0036 }] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    static java.lang.String[] parserXMLALText(java.lang.String r23, java.lang.String r24, int r25, java.lang.String r26) throws java.io.IOException {
        /*
            Method dump skipped, instructions count: 411
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.display.color.ExynosDisplayUtils.parserXMLALText(java.lang.String, java.lang.String, int, java.lang.String):java.lang.String[]");
    }

    static String[] parserXMLNodeText(String xml_path, String node) throws IOException {
        FileInputStream fis = null;
        File file = new File(xml_path);
        if (!file.isFile()) {
            VSlog.e(TAG, xml_path + " File not found");
            return null;
        }
        try {
            try {
                try {
                    try {
                        fis = new FileInputStream(xml_path);
                        XmlPullParserFactory factory = XmlPullParserFactory.newInstance();
                        XmlPullParser xpp = factory.newPullParser();
                        xpp.setInput(fis, null);
                        int eventType = xpp.getEventType();
                        List<String> input = new ArrayList<>();
                        int eventType2 = 0;
                        for (int eventType3 = eventType; eventType3 != 1; eventType3 = xpp.next()) {
                            if (eventType3 != 0 && eventType3 != 1) {
                                if (eventType3 == 2) {
                                    String startTag = xpp.getName();
                                    if (startTag.equals(node)) {
                                        eventType2 = 1;
                                    }
                                } else if (eventType3 == 3) {
                                    String endTag = xpp.getName();
                                    if (endTag.equals(node)) {
                                        eventType2 = 0;
                                    }
                                } else if (eventType3 == 4) {
                                    if (eventType2 == 1) {
                                        input.add(xpp.getText());
                                    }
                                }
                            }
                        }
                        if (input.size() == 0) {
                            try {
                                fis.close();
                            } catch (Exception e) {
                                VSlog.e(TAG, "File Close error");
                            }
                            return null;
                        }
                        String[] return_array = new String[input.size()];
                        for (int i = 0; i < input.size(); i++) {
                            return_array[i] = input.get(i);
                            return_array[i] = return_array[i].trim();
                        }
                        try {
                            fis.close();
                        } catch (Exception e2) {
                            VSlog.e(TAG, "File Close error");
                        }
                        return return_array;
                    } finally {
                    }
                } catch (IOException e3) {
                    VivoLcmUtils.printStackTrace(e3);
                    if (fis == null) {
                        return null;
                    }
                    fis.close();
                    return null;
                }
            } catch (XmlPullParserException e4) {
                VivoLcmUtils.printStackTrace(e4);
                if (fis == null) {
                    return null;
                }
                fis.close();
                return null;
            }
        } catch (Exception e5) {
            VSlog.e(TAG, "File Close error");
            return null;
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:118:0x01c4 A[Catch: Exception -> 0x01c8, TRY_ENTER, TRY_LEAVE, TryCatch #15 {Exception -> 0x01c8, blocks: (B:118:0x01c4, B:126:0x01d9), top: B:145:0x0038 }] */
    /* JADX WARN: Removed duplicated region for block: B:126:0x01d9 A[Catch: Exception -> 0x01c8, TRY_ENTER, TRY_LEAVE, TryCatch #15 {Exception -> 0x01c8, blocks: (B:118:0x01c4, B:126:0x01d9), top: B:145:0x0038 }] */
    /* JADX WARN: Removed duplicated region for block: B:147:0x01e3 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:167:? A[SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:169:? A[RETURN, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:170:? A[RETURN, SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    static java.lang.String[] parserFactoryXMLALText(java.lang.String r26, java.lang.String r27, java.lang.String r28, int r29, java.lang.String r30) throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 494
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.display.color.ExynosDisplayUtils.parserFactoryXMLALText(java.lang.String, java.lang.String, java.lang.String, int, java.lang.String):java.lang.String[]");
    }

    /* JADX WARN: Removed duplicated region for block: B:107:0x019d A[Catch: Exception -> 0x018e, TRY_ENTER, TRY_LEAVE, TryCatch #2 {Exception -> 0x018e, blocks: (B:99:0x018a, B:107:0x019d), top: B:120:0x0035 }] */
    /* JADX WARN: Removed duplicated region for block: B:123:0x01a7 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:139:? A[SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:141:? A[RETURN, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:142:? A[RETURN, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:52:0x00f0  */
    /* JADX WARN: Removed duplicated region for block: B:99:0x018a A[Catch: Exception -> 0x018e, TRY_ENTER, TRY_LEAVE, TryCatch #2 {Exception -> 0x018e, blocks: (B:99:0x018a, B:107:0x019d), top: B:120:0x0035 }] */
    /* JADX WARN: Unreachable blocks removed: 2, instructions: 3 */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    static java.lang.String[] parserFactoryXMLAttribute(java.lang.String r22, java.lang.String r23, java.lang.String r24, java.lang.String r25) throws java.io.IOException {
        /*
            Method dump skipped, instructions count: 434
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.display.color.ExynosDisplayUtils.parserFactoryXMLAttribute(java.lang.String, java.lang.String, java.lang.String, java.lang.String):java.lang.String[]");
    }

    /* JADX WARN: Removed duplicated region for block: B:133:0x0216 A[Catch: Exception -> 0x021a, TRY_ENTER, TRY_LEAVE, TryCatch #8 {Exception -> 0x021a, blocks: (B:133:0x0216, B:141:0x0229), top: B:163:0x0037 }] */
    /* JADX WARN: Removed duplicated region for block: B:141:0x0229 A[Catch: Exception -> 0x021a, TRY_ENTER, TRY_LEAVE, TryCatch #8 {Exception -> 0x021a, blocks: (B:133:0x0216, B:141:0x0229), top: B:163:0x0037 }] */
    /* JADX WARN: Removed duplicated region for block: B:157:0x0233 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:175:? A[SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:177:? A[RETURN, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:178:? A[RETURN, SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    static java.lang.String[] parserFactoryXMLText(java.lang.String r26, java.lang.String r27, java.lang.String r28, int r29, int r30) throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 574
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.display.color.ExynosDisplayUtils.parserFactoryXMLText(java.lang.String, java.lang.String, java.lang.String, int, int):java.lang.String[]");
    }

    static void sendEmptyUpdate() throws RemoteException {
        if (ExynosDisplayATC.TUNE_MODE) {
            VSlog.d(TAG, "sendEmptyUpdate");
        }
        try {
            IBinder flinger = ServiceManager.getService(LcmContext.SURFACE_FLINGER);
            if (flinger != null) {
                Parcel data = Parcel.obtain();
                data.writeInterfaceToken("android.ui.ISurfaceComposer");
                data.writeInt(0);
                flinger.transact(1004, data, null, 0);
                data.recycle();
            }
        } catch (RemoteException e) {
            VSlog.d(TAG, "failed to sendEmptyUpdate");
        }
    }
}
