package com.vivo.services.security.server;

import com.vivo.services.qos.QoSConstants;
import com.vivo.services.qos.scene.list.InputMethodScene;
import java.util.ArrayList;

/* loaded from: classes.dex */
public class VivoPermissionWhitelist {
    public static final ArrayList<String> mClipboardWhitePkgs = new ArrayList<>();
    public static final ArrayList<String> mInstallWhitePkgs;
    public static final ArrayList<String> mNewBlankWhitePkgs;
    public static final ArrayList<String> mPermissionRecordWhitePkgs;
    public static final ArrayList<String> mSensorSystemBlackPkgs;

    static {
        mClipboardWhitePkgs.add("com.android.dialer");
        mClipboardWhitePkgs.add("com.vivo.browser");
        mClipboardWhitePkgs.add("com.android.settings");
        mClipboardWhitePkgs.add("com.android.filemanager");
        mClipboardWhitePkgs.add("com.android.camera");
        mClipboardWhitePkgs.add("com.android.contacts");
        mClipboardWhitePkgs.add("com.android.mms");
        mClipboardWhitePkgs.add("com.bbk.appstore");
        mPermissionRecordWhitePkgs = new ArrayList<>();
        mPermissionRecordWhitePkgs.add("com.android.dialer");
        mPermissionRecordWhitePkgs.add("com.vivo.browser");
        mPermissionRecordWhitePkgs.add("com.android.settings");
        mPermissionRecordWhitePkgs.add("com.android.filemanager");
        mPermissionRecordWhitePkgs.add("com.android.camera");
        mPermissionRecordWhitePkgs.add("com.android.contacts");
        mPermissionRecordWhitePkgs.add("com.android.mms");
        mPermissionRecordWhitePkgs.add("com.bbk.appstore");
        mInstallWhitePkgs = new ArrayList<>();
        mInstallWhitePkgs.add("com.android.dialer");
        mInstallWhitePkgs.add("com.vivo.browser");
        mInstallWhitePkgs.add("com.android.settings");
        mInstallWhitePkgs.add("com.android.filemanager");
        mInstallWhitePkgs.add("com.android.camera");
        mInstallWhitePkgs.add("com.android.contacts");
        mInstallWhitePkgs.add("com.android.mms");
        mInstallWhitePkgs.add("com.bbk.appstore");
        mInstallWhitePkgs.add("com.vivo.familycare.local");
        mNewBlankWhitePkgs = new ArrayList<>();
        mNewBlankWhitePkgs.add("com.bbk.cloud");
        mNewBlankWhitePkgs.add("com.android.mms");
        mNewBlankWhitePkgs.add("com.android.dialer");
        mNewBlankWhitePkgs.add("com.android.contacts");
        mNewBlankWhitePkgs.add("com.bbk.calendar");
        mNewBlankWhitePkgs.add("com.vivo.email");
        mNewBlankWhitePkgs.add("com.vivo.sos");
        mNewBlankWhitePkgs.add("com.vivo.findphone");
        mNewBlankWhitePkgs.add("com.vivo.easyshare");
        mNewBlankWhitePkgs.add("com.vivo.gallery");
        mNewBlankWhitePkgs.add("com.iqoo.secure");
        mNewBlankWhitePkgs.add(QoSConstants.PKG_NAME_GLOBAL_SEARCH);
        mNewBlankWhitePkgs.add("com.android.BBKClock");
        mNewBlankWhitePkgs.add(QoSConstants.PKG_AGENT);
        mNewBlankWhitePkgs.add(InputMethodScene.PKG_JOVI);
        mNewBlankWhitePkgs.add(InputMethodScene.PKG_JOVI_PRO);
        mNewBlankWhitePkgs.add("com.vivo.ai.ime.pad");
        mNewBlankWhitePkgs.add(InputMethodScene.PKG_BAIDU_VIVO);
        mNewBlankWhitePkgs.add(InputMethodScene.PKG_SOGOU_VIVO);
        mNewBlankWhitePkgs.add("com.vivo.health");
        mSensorSystemBlackPkgs = new ArrayList<>();
        mSensorSystemBlackPkgs.add("com.vivo.wallet");
        mSensorSystemBlackPkgs.add("com.chaozh.iReader");
        mSensorSystemBlackPkgs.add("com.android.bbkmusic");
        mSensorSystemBlackPkgs.add("com.bbk.theme");
        mSensorSystemBlackPkgs.add("com.android.VideoPlayer");
        mSensorSystemBlackPkgs.add("com.kaixinkan.ugc.video");
        mSensorSystemBlackPkgs.add("com.vivo.browser");
    }
}
