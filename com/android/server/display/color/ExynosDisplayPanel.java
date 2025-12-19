package com.android.server.display.color;

import android.os.Build;
import com.android.server.display.common.utils.VivoLcmUtils;
import java.io.File;
import java.io.IOException;
import vivo.util.VSlog;

/* loaded from: classes.dex */
class ExynosDisplayPanel {
    private static final String TAG = "ExynosDisplayPanel";
    private final boolean DEBUG = "eng".equals(Build.TYPE);
    private String PANEL_CABC_MODE_PATH = "/sys/class/panel/panel/cabc_mode";
    private String PANEL0_CABC_MODE_PATH = "/sys/devices/platform/panel_0/cabc_mode";
    private String CABC_MODE_VALUE = null;
    private String PANEL0_HBM_MODE_PATH = "/sys/devices/platform/panel_0/hbm_mode";
    private String HBM_MODE_VALUE = null;

    private boolean existPanelFile(String file_path) {
        File file = new File(file_path);
        return file.exists() && file.isFile();
    }

    public void setCABCMode(int value) throws IOException {
        String cabc_path = null;
        try {
            if (existPanelFile(this.PANEL_CABC_MODE_PATH)) {
                this.CABC_MODE_VALUE = ExynosDisplayUtils.getStringFromFile(this.PANEL_CABC_MODE_PATH);
                cabc_path = this.PANEL_CABC_MODE_PATH;
            } else if (existPanelFile(this.PANEL0_CABC_MODE_PATH)) {
                this.CABC_MODE_VALUE = ExynosDisplayUtils.getStringFromFile(this.PANEL0_CABC_MODE_PATH);
                cabc_path = this.PANEL0_CABC_MODE_PATH;
            }
        } catch (Exception e) {
            VivoLcmUtils.printStackTrace(e);
        }
        if (this.CABC_MODE_VALUE != null && !this.CABC_MODE_VALUE.equals("0")) {
            VSlog.d(TAG, "setCABCMode(): value = " + value);
            ExynosDisplayUtils.sysfsWrite(cabc_path, value);
        }
    }

    public void setHBMMode(int value) throws IOException {
        try {
            this.HBM_MODE_VALUE = ExynosDisplayUtils.getStringFromFile(this.PANEL0_HBM_MODE_PATH);
        } catch (Exception e) {
            VivoLcmUtils.printStackTrace(e);
        }
        if (this.HBM_MODE_VALUE != null && !this.HBM_MODE_VALUE.equals("0")) {
            VSlog.d(TAG, "setHBMMode(): value = " + value);
            ExynosDisplayUtils.sysfsWrite(this.PANEL0_HBM_MODE_PATH, value);
        }
    }
}
