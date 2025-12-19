package com.android.server.wm;

import android.content.Context;
import com.vivo.services.gfxdisp.VivoGfxDisplayService;
import java.io.Closeable;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/* loaded from: classes.dex */
public class VivoWmsConfigLoader {
    private static final String TAG = "WmsConfigLoader";
    private static final String XML_TAG_CLIST = "clist";
    private static final String XML_TAG_CUSTOMLISTS = "customlists";
    private static final String XML_TAG_DENSITY = "density";
    private static final String XML_TAG_DISPLAYID = "displayId";
    private static final String XML_TAG_ITEM = "item";
    private static final String XML_TAG_LIST = "list";
    private static final String XML_TAG_LISTS = "lists";
    private static final String XML_TAG_NAME = "name";
    private static final String XML_TAG_SWITCH = "switch";
    private static final String XML_TAG_SWITCHES = "switches";
    private static final String XML_TAG_VALUE = "value";
    private Context mContext;
    private List<String> mLocalFoldableRotationAppList = new ArrayList();
    private List<String> mLocalFoldStateChangeSkipRelaunchList = new ArrayList();
    private List<String> mLocalCameraNotRotateList = new ArrayList();
    private List<String> mLocalFlipRotationAppList = new ArrayList();
    private List<String> mLocalPadRotationAppList = new ArrayList();
    private List<String> mLocalFoldRotateRelaunchAppList = new ArrayList();
    private List<String> mLocalFoldRotateNotRelaunchAppList = new ArrayList();
    private List<String> mLocalFoldRebootList = new ArrayList();
    private List<String> mLocalFoldAdaptiveScreenList = new ArrayList();
    private List<String> mAdaptiveAppNotInLabList = new ArrayList();
    private HashMap<String, VivoGfxDisplayService.UidCot> mLocalFoldAdaptiveAppInfoList = new HashMap<>();
    private List<String> mLocalPadRotationChangeSkipRelaunchList = new ArrayList();
    private List<String> mLocalPadRotationForcePortList = new ArrayList();
    private List<String> mLocalFoldStateChangeSkipActivityRelaunchList = new ArrayList();
    private List<String> mLocalPadCameraNotRotateList = new ArrayList();
    private List<String> mLocalLandFullAppList = new ArrayList();

    public VivoWmsConfigLoader(Context context) {
        this.mContext = context;
    }

    private String getLocalConfigDir() {
        return "/system/etc";
    }

    private String getOnlineConfigDir() {
        return "/data/bbkcore/";
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:72:0x0198  */
    /* JADX WARN: Removed duplicated region for block: B:95:0x0264  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void loadLocalConfig() throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 880
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoWmsConfigLoader.loadLocalConfig():void");
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:29:0x0060  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public java.util.List<java.lang.String> getLocalFunctionList(java.lang.String r2) {
        /*
            r1 = this;
            int r0 = r2.hashCode()
            switch(r0) {
                case -1209646859: goto L55;
                case -1128145389: goto L4a;
                case -129120165: goto L3f;
                case 252864621: goto L34;
                case 401456945: goto L29;
                case 832041413: goto L1e;
                case 918206810: goto L13;
                case 948559075: goto L8;
                default: goto L7;
            }
        L7:
            goto L60
        L8:
            java.lang.String r0 = "fold_camera_not_rotate"
            boolean r0 = r2.equals(r0)
            if (r0 == 0) goto L7
            r0 = 2
            goto L61
        L13:
            java.lang.String r0 = "fold_state_change_skip_relaunch_list"
            boolean r0 = r2.equals(r0)
            if (r0 == 0) goto L7
            r0 = 1
            goto L61
        L1e:
            java.lang.String r0 = "fold_rotate_not_relaunch_list"
            boolean r0 = r2.equals(r0)
            if (r0 == 0) goto L7
            r0 = 6
            goto L61
        L29:
            java.lang.String r0 = "fold_rotate_relaunch_list"
            boolean r0 = r2.equals(r0)
            if (r0 == 0) goto L7
            r0 = 5
            goto L61
        L34:
            java.lang.String r0 = "flip_rotation_list"
            boolean r0 = r2.equals(r0)
            if (r0 == 0) goto L7
            r0 = 3
            goto L61
        L3f:
            java.lang.String r0 = "foldable_rotation_list"
            boolean r0 = r2.equals(r0)
            if (r0 == 0) goto L7
            r0 = 0
            goto L61
        L4a:
            java.lang.String r0 = "pad_rotation_list"
            boolean r0 = r2.equals(r0)
            if (r0 == 0) goto L7
            r0 = 4
            goto L61
        L55:
            java.lang.String r0 = "pad_camera_not_rotate"
            boolean r0 = r2.equals(r0)
            if (r0 == 0) goto L7
            r0 = 7
            goto L61
        L60:
            r0 = -1
        L61:
            switch(r0) {
                case 0: goto L7e;
                case 1: goto L7b;
                case 2: goto L78;
                case 3: goto L75;
                case 4: goto L72;
                case 5: goto L6f;
                case 6: goto L6c;
                case 7: goto L69;
                default: goto L64;
            }
        L64:
            java.util.List r0 = java.util.Collections.emptyList()
            return r0
        L69:
            java.util.List<java.lang.String> r0 = r1.mLocalPadCameraNotRotateList
            return r0
        L6c:
            java.util.List<java.lang.String> r0 = r1.mLocalFoldRotateNotRelaunchAppList
            return r0
        L6f:
            java.util.List<java.lang.String> r0 = r1.mLocalFoldRotateRelaunchAppList
            return r0
        L72:
            java.util.List<java.lang.String> r0 = r1.mLocalPadRotationAppList
            return r0
        L75:
            java.util.List<java.lang.String> r0 = r1.mLocalFlipRotationAppList
            return r0
        L78:
            java.util.List<java.lang.String> r0 = r1.mLocalCameraNotRotateList
            return r0
        L7b:
            java.util.List<java.lang.String> r0 = r1.mLocalFoldStateChangeSkipRelaunchList
            return r0
        L7e:
            java.util.List<java.lang.String> r0 = r1.mLocalFoldableRotationAppList
            return r0
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoWmsConfigLoader.getLocalFunctionList(java.lang.String):java.util.List");
    }

    private void closeStream(Closeable stream) throws IOException {
        if (stream != null) {
            try {
                stream.close();
            } catch (IOException e) {
            }
        }
    }

    public List<String> getLocalFoldRebootList() {
        return this.mLocalFoldRebootList;
    }

    public List<String> getLocalFoldAdaptiveScreenList() {
        return this.mLocalFoldAdaptiveScreenList;
    }

    public List<String> getLocalAdaptiveAppNotInLabList() {
        return this.mAdaptiveAppNotInLabList;
    }

    public HashMap<String, VivoGfxDisplayService.UidCot> getLocalFoldAdaptiveAppInfoList() {
        return this.mLocalFoldAdaptiveAppInfoList;
    }

    public List<String> getLandFullAppList() {
        return this.mLocalLandFullAppList;
    }

    public List<String> getLocalPadRotationChangeSkipRelaunchList() {
        return this.mLocalPadRotationChangeSkipRelaunchList;
    }

    public List<String> getLocalPadRotationForcePortList() {
        return this.mLocalPadRotationForcePortList;
    }

    public List<String> getLocalFoldStateChangeSkipActivityRelaunchList() {
        return this.mLocalFoldStateChangeSkipActivityRelaunchList;
    }
}
