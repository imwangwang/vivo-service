package com.android.server.display.color;

import android.content.ContentResolver;
import android.content.Context;
import android.os.Build;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.Message;
import android.os.RemoteException;
import android.provider.Settings;
import com.android.server.display.common.utils.VivoLcmUtils;
import java.io.IOException;
import vivo.util.VSlog;

/* loaded from: classes.dex */
class ExynosDisplayFactory {
    private static final int LOOP_CNT = 40;
    private static final int MSG_SIGNAL_REFRESH = 1;
    private static final int MSG_SYSFS_WRITE_CGC17_ENC = 3;
    private static final int MSG_SYSFS_WRITE_CGC17_IDX = 2;
    private static final String TAG = "ExynosDisplayFactory";
    private String CALIBRATION_CGC_FILE;
    private String CGC17_CON_SYSFS_PATH;
    private String CGC17_DEC_SYSFS_PATH;
    private String CGC17_ENC_SYSFS_PATH;
    private String CGC17_IDX_SYSFS_PATH;
    private final boolean DEBUG;
    private String DEGAMMA_SFR_SYSFS_PATH;
    private String GAMMA_MATRIX_SYSFS_PATH;
    private String GAMMA_SFR_SYSFS_PATH;
    private String HSC48_IDX_SYSFS_PATH;
    private String HSC48_LCG_SYSFS_PATH;
    private String HSC_SFR_SYSFS_PATH;
    private String SCL_SFR_SYSFS_PATH;
    private String XML_SYSFS_PATH;
    private int mColorModeSetting;
    private String[] mColorModeSettingTable;
    private Context mContext;
    private int mCountDownTimerCount;
    private int[] mCountDownTimerTable;
    private CountDownTimer mCountdownTimer;
    private ExynosDisplayATC mExynosDisplayATC;
    private String mFactoryXMLMode;
    private String mFactoryXMLPath;
    private Handler mHandler;
    private int mIntervalMs;
    private Handler mLocalHandler;
    private int mTimeoutMs;

    public ExynosDisplayFactory(Context context, String arg) {
        this.DEBUG = "eng".equals(Build.TYPE);
        this.mCountdownTimer = null;
        this.mCountDownTimerTable = new int[]{0};
        this.mTimeoutMs = 2400;
        this.mIntervalMs = 60;
        this.mCountDownTimerCount = 0;
        this.XML_SYSFS_PATH = "/sys/class/dqe/dqe/xml";
        this.CGC17_IDX_SYSFS_PATH = "/sys/class/dqe/dqe/cgc17_idx";
        this.CGC17_ENC_SYSFS_PATH = "/sys/class/dqe/dqe/cgc17_enc";
        this.CGC17_DEC_SYSFS_PATH = "/sys/class/dqe/dqe/cgc17_dec";
        this.CGC17_CON_SYSFS_PATH = "/sys/class/dqe/dqe/cgc17_con";
        this.DEGAMMA_SFR_SYSFS_PATH = "/sys/class/dqe/dqe/degamma";
        this.GAMMA_SFR_SYSFS_PATH = "/sys/class/dqe/dqe/gamma";
        this.GAMMA_MATRIX_SYSFS_PATH = "/sys/class/dqe/dqe/gamma_matrix";
        this.HSC48_IDX_SYSFS_PATH = "/sys/class/dqe/dqe/hsc48_idx";
        this.HSC48_LCG_SYSFS_PATH = "/sys/class/dqe/dqe/hsc48_lcg";
        this.HSC_SFR_SYSFS_PATH = "/sys/class/dqe/dqe/hsc";
        this.SCL_SFR_SYSFS_PATH = "/sys/class/dqe/dqe/scl";
        this.CALIBRATION_CGC_FILE = "/mnt/vendor/persist/display/PD2046_cgc.xml";
        this.mFactoryXMLPath = null;
        this.mFactoryXMLMode = null;
        this.mExynosDisplayATC = null;
        this.mColorModeSettingTable = new String[]{"mode1", "mode2", "mode3"};
        this.mHandler = new Handler() { // from class: com.android.server.display.color.ExynosDisplayFactory.3
            @Override // android.os.Handler
            public void handleMessage(Message msg) throws IOException, RemoteException {
                super.handleMessage(msg);
                switch (msg.what) {
                    case 1:
                        ExynosDisplayUtils.sendEmptyUpdate();
                        break;
                    case 2:
                        ExynosDisplayFactory.this.sysfsWriteCGC17_IDX(msg.arg1);
                        break;
                    case 3:
                        ExynosDisplayFactory.this.sysfsWriteCGC17_ENC(msg.obj.toString());
                        break;
                }
            }
        };
        this.mContext = context;
        VSlog.d(TAG, "Used to verify : " + arg);
        this.mFactoryXMLPath = null;
        this.mFactoryXMLMode = null;
        this.mLocalHandler = new Handler(context.getMainLooper());
        this.mLocalHandler.postDelayed(new Runnable() { // from class: com.android.server.display.color.ExynosDisplayFactory.1
            @Override // java.lang.Runnable
            public void run() {
            }
        }, 0L);
    }

    public ExynosDisplayFactory(Context context) {
        this.DEBUG = "eng".equals(Build.TYPE);
        this.mCountdownTimer = null;
        this.mCountDownTimerTable = new int[]{0};
        this.mTimeoutMs = 2400;
        this.mIntervalMs = 60;
        this.mCountDownTimerCount = 0;
        this.XML_SYSFS_PATH = "/sys/class/dqe/dqe/xml";
        this.CGC17_IDX_SYSFS_PATH = "/sys/class/dqe/dqe/cgc17_idx";
        this.CGC17_ENC_SYSFS_PATH = "/sys/class/dqe/dqe/cgc17_enc";
        this.CGC17_DEC_SYSFS_PATH = "/sys/class/dqe/dqe/cgc17_dec";
        this.CGC17_CON_SYSFS_PATH = "/sys/class/dqe/dqe/cgc17_con";
        this.DEGAMMA_SFR_SYSFS_PATH = "/sys/class/dqe/dqe/degamma";
        this.GAMMA_SFR_SYSFS_PATH = "/sys/class/dqe/dqe/gamma";
        this.GAMMA_MATRIX_SYSFS_PATH = "/sys/class/dqe/dqe/gamma_matrix";
        this.HSC48_IDX_SYSFS_PATH = "/sys/class/dqe/dqe/hsc48_idx";
        this.HSC48_LCG_SYSFS_PATH = "/sys/class/dqe/dqe/hsc48_lcg";
        this.HSC_SFR_SYSFS_PATH = "/sys/class/dqe/dqe/hsc";
        this.SCL_SFR_SYSFS_PATH = "/sys/class/dqe/dqe/scl";
        this.CALIBRATION_CGC_FILE = "/mnt/vendor/persist/display/PD2046_cgc.xml";
        this.mFactoryXMLPath = null;
        this.mFactoryXMLMode = null;
        this.mExynosDisplayATC = null;
        this.mColorModeSettingTable = new String[]{"mode1", "mode2", "mode3"};
        this.mHandler = new Handler() { // from class: com.android.server.display.color.ExynosDisplayFactory.3
            @Override // android.os.Handler
            public void handleMessage(Message msg) throws IOException, RemoteException {
                super.handleMessage(msg);
                switch (msg.what) {
                    case 1:
                        ExynosDisplayUtils.sendEmptyUpdate();
                        break;
                    case 2:
                        ExynosDisplayFactory.this.sysfsWriteCGC17_IDX(msg.arg1);
                        break;
                    case 3:
                        ExynosDisplayFactory.this.sysfsWriteCGC17_ENC(msg.obj.toString());
                        break;
                }
            }
        };
        this.mContext = context;
        this.mLocalHandler = new Handler(context.getMainLooper());
        this.mCountDownTimerTable = new int[40];
        for (int i = 0; i < 40; i++) {
            this.mCountDownTimerTable[i] = 0;
        }
        initCountDownTimer();
        this.mFactoryXMLPath = null;
        this.mFactoryXMLMode = "mode1";
        this.mLocalHandler.postDelayed(new Runnable() { // from class: com.android.server.display.color.ExynosDisplayFactory.2
            @Override // java.lang.Runnable
            public void run() throws Throwable {
                ExynosDisplayFactory.this.startCountDownTimer(ExynosDisplayFactory.this.mFactoryXMLPath, ExynosDisplayFactory.this.mFactoryXMLMode);
            }
        }, 0L);
    }

    public void setExynosDisplayATC(ExynosDisplayATC mATC) {
        this.mExynosDisplayATC = mATC;
    }

    private void setFactoryXMLColorMode() {
        ContentResolver resolver = this.mContext.getContentResolver();
        this.mColorModeSetting = Settings.System.getIntForUser(resolver, "display_color_mode", 0, -2);
        VSlog.d(TAG, "display_color_mode:" + this.mColorModeSetting);
        if (this.mColorModeSetting >= this.mColorModeSettingTable.length) {
            this.mColorModeSetting = this.mColorModeSettingTable.length - 1;
        } else if (this.mColorModeSetting < 0) {
            this.mColorModeSetting = 0;
        }
        this.mFactoryXMLMode = this.mColorModeSettingTable[this.mColorModeSetting];
        VSlog.d(TAG, "mColorModeSetting:" + this.mColorModeSetting + ", mFactoryXMLMode=" + this.mFactoryXMLMode);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sysfsWriteCGC17_IDX(int count) throws IOException {
        int rgb = count / 17;
        int idx = count % 17;
        String cgc17_idx = Integer.toString(rgb) + " " + Integer.toString(idx);
        ExynosDisplayUtils.sysfsWriteSting(this.CGC17_IDX_SYSFS_PATH, cgc17_idx);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sysfsWriteCGC17_ENC(String enc) throws IOException {
        ExynosDisplayUtils.sysfsWriteSting(this.CGC17_ENC_SYSFS_PATH, enc);
    }

    private void sysfsWriteCGC17_DEC(String dec) throws IOException {
        ExynosDisplayUtils.sysfsWriteSting(this.CGC17_DEC_SYSFS_PATH, dec);
    }

    private void sysfsWriteCGC17_CON(String con) throws IOException {
        String sysfs = ExynosDisplayUtils.getStringFromFile(this.CGC17_CON_SYSFS_PATH);
        if (sysfs != null && !sysfs.equals("0")) {
            ExynosDisplayUtils.sysfsWriteSting(this.CGC17_CON_SYSFS_PATH, con);
        }
    }

    private void sysfsWriteDEGAMMA(String degamma) throws IOException {
        String sysfs = ExynosDisplayUtils.getStringFromFile(this.DEGAMMA_SFR_SYSFS_PATH);
        if (sysfs != null && !sysfs.equals("0")) {
            ExynosDisplayUtils.sysfsWriteSting(this.DEGAMMA_SFR_SYSFS_PATH, degamma);
        }
    }

    private void sysfsWriteGAMMA(String gamma) throws IOException {
        String sysfs = ExynosDisplayUtils.getStringFromFile(this.GAMMA_SFR_SYSFS_PATH);
        if (sysfs != null && !sysfs.equals("0")) {
            ExynosDisplayUtils.sysfsWriteSting(this.GAMMA_SFR_SYSFS_PATH, gamma);
        }
    }

    private void sysfsWriteGAMMA_MATRIX(String gamma_matrix) throws IOException {
        String sysfs = ExynosDisplayUtils.getStringFromFile(this.GAMMA_MATRIX_SYSFS_PATH);
        if (sysfs != null && !sysfs.equals("0")) {
            ExynosDisplayUtils.sysfsWriteSting(this.GAMMA_MATRIX_SYSFS_PATH, gamma_matrix);
        }
    }

    private void sysfsWriteHSC48_IDX(int idx) throws IOException {
        String hsc48_idx = Integer.toString(idx);
        ExynosDisplayUtils.sysfsWriteSting(this.HSC48_IDX_SYSFS_PATH, hsc48_idx);
    }

    private void sysfsWriteHSC48_LCG(String lcg) throws IOException {
        ExynosDisplayUtils.sysfsWriteSting(this.HSC48_LCG_SYSFS_PATH, lcg);
    }

    private void sysfsWriteHSC(String hsc) throws IOException {
        String sysfs = ExynosDisplayUtils.getStringFromFile(this.HSC_SFR_SYSFS_PATH);
        if (sysfs != null && !sysfs.equals("0")) {
            ExynosDisplayUtils.sysfsWriteSting(this.HSC_SFR_SYSFS_PATH, hsc);
        }
    }

    private void sysfsWriteSCL(String scl) throws IOException {
        String sysfs = ExynosDisplayUtils.getStringFromFile(this.SCL_SFR_SYSFS_PATH);
        if (sysfs != null && !sysfs.equals("0")) {
            ExynosDisplayUtils.sysfsWriteSting(this.SCL_SFR_SYSFS_PATH, scl);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setCalibrationCGC17_ENC(String xml_path, String mode_name, int count) throws Throwable {
        VSlog.d(TAG, "setCalibrationCGC17_ENC + " + count);
        for (int idx = 0; idx < 17; idx++) {
            try {
                String[] temp_array = ExynosDisplayUtils.parserFactoryXMLText(xml_path, mode_name, "cgc17_enc", count, idx);
                if (temp_array != null && temp_array.length >= 1) {
                    String cgc17_enc = temp_array[0];
                    sysfsWriteCGC17_IDX((count * 17) + idx);
                    sysfsWriteCGC17_ENC(cgc17_enc);
                }
                VSlog.d(TAG, "xml cgc17_enc not found");
                return;
            } catch (Exception e) {
                VivoLcmUtils.printStackTrace(e);
            }
        }
        VSlog.d(TAG, "setCalibrationCGC17_ENC - " + count);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setCalibrationCGC17_DEC() throws IOException {
        VSlog.d(TAG, "setCalibrationCGC17_DEC");
        sysfsWriteCGC17_DEC("7");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setCalibrationCGC17_CON(String xml_path, String mode_name) throws Throwable {
        VSlog.d(TAG, "setCalibrationCGC17_CON");
        try {
            String[] temp_array = ExynosDisplayUtils.parserFactoryXMLText(xml_path, mode_name, "cgc17_con", 0, 0);
            if (temp_array == null) {
                VSlog.d(TAG, "xml cgc17_con not found");
            } else if (temp_array.length < 1) {
                VSlog.d(TAG, "xml array size wrong: " + temp_array.length);
            } else {
                String cgc17_con = temp_array[0];
                sysfsWriteCGC17_CON(cgc17_con);
            }
        } catch (Exception e) {
            VivoLcmUtils.printStackTrace(e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setCalibrationDEGAMMA(String xml_path, String mode_name) throws Throwable {
        VSlog.d(TAG, "setCalibrationDEGAMMA");
        try {
            String[] temp_array = ExynosDisplayUtils.parserFactoryXMLText(xml_path, mode_name, "degamma", 0, 0);
            if (temp_array == null) {
                VSlog.d(TAG, "xml degamma not found");
            } else if (temp_array.length < 1) {
                VSlog.d(TAG, "xml array size wrong: " + temp_array.length);
            } else {
                String degamma = temp_array[0];
                sysfsWriteDEGAMMA(degamma);
            }
        } catch (Exception e) {
            VivoLcmUtils.printStackTrace(e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setCalibrationGAMMA(String xml_path, String mode_name) throws Throwable {
        VSlog.d(TAG, "setCalibrationGAMMA");
        try {
            String[] temp_array = ExynosDisplayUtils.parserFactoryXMLText(xml_path, mode_name, "gamma", 0, 0);
            if (temp_array == null) {
                VSlog.d(TAG, "xml gamma not found");
            } else if (temp_array.length < 1) {
                VSlog.d(TAG, "xml array size wrong: " + temp_array.length);
            } else {
                String gamma = temp_array[0];
                sysfsWriteGAMMA(gamma);
            }
        } catch (Exception e) {
            VivoLcmUtils.printStackTrace(e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setCalibrationGAMMA_MATRIX(String xml_path, String mode_name) throws Throwable {
        VSlog.d(TAG, "setCalibrationGAMMA_MATRIX");
        try {
            String[] temp_array = ExynosDisplayUtils.parserFactoryXMLText(xml_path, mode_name, "gamma_matrix", 0, 0);
            if (temp_array == null) {
                VSlog.d(TAG, "xml gamma_matrix not found");
            } else if (temp_array.length < 1) {
                VSlog.d(TAG, "xml array size wrong: " + temp_array.length);
            } else {
                String gamma_matrix = temp_array[0];
                sysfsWriteGAMMA_MATRIX(gamma_matrix);
            }
        } catch (Exception e) {
            VivoLcmUtils.printStackTrace(e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setCalibrationHSC48_LCG(String xml_path, String mode_name, int count) throws Throwable {
        VSlog.d(TAG, "setCalibrationHSC48_LCG: " + count);
        for (int idx = 0; idx < 3; idx++) {
            try {
                String[] temp_array = ExynosDisplayUtils.parserFactoryXMLText(xml_path, mode_name, "hsc48_lcg", idx, 0);
                if (temp_array != null && temp_array.length >= 1) {
                    String hsc48_lcg = temp_array[0];
                    sysfsWriteHSC48_IDX(idx);
                    sysfsWriteHSC48_LCG(hsc48_lcg);
                }
                VSlog.d(TAG, "xml hsc48_lcg not found");
                return;
            } catch (Exception e) {
                VivoLcmUtils.printStackTrace(e);
                return;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setCalibrationHSC(String xml_path, String mode_name) throws Throwable {
        VSlog.d(TAG, "setCalibrationHSC");
        try {
            String[] temp_array = ExynosDisplayUtils.parserFactoryXMLText(xml_path, mode_name, "hsc", 0, 0);
            if (temp_array == null) {
                VSlog.d(TAG, "xml hsc not found");
            } else if (temp_array.length < 1) {
                VSlog.d(TAG, "xml array size wrong: " + temp_array.length);
            } else {
                String hsc = temp_array[0];
                sysfsWriteHSC(hsc);
            }
        } catch (Exception e) {
            VivoLcmUtils.printStackTrace(e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setCalibrationSCL(String xml_path, String mode_name) throws Throwable {
        VSlog.d(TAG, "setCalibrationSCL");
        try {
            String[] temp_array = ExynosDisplayUtils.parserFactoryXMLText(xml_path, mode_name, "scl", 0, 0);
            if (temp_array == null) {
                VSlog.d(TAG, "xml scl not found");
            } else if (temp_array.length < 1) {
                VSlog.d(TAG, "xml array size wrong: " + temp_array.length);
            } else {
                String scl = temp_array[0];
                sysfsWriteSCL(scl);
            }
        } catch (Exception e) {
            VivoLcmUtils.printStackTrace(e);
        }
    }

    protected void setFactoryCalibrationCGC(String mode) throws Throwable {
        String[] cgc_gamut = {"srgb", "dcip3"};
        boolean found = false;
        VSlog.d(TAG, "qlp setFactoryCalibrationCGC:" + mode);
        String xml_path = ExynosDisplayUtils.getStringFromFile("/sys/class/dqe/dqe/xml");
        int beginIndex = "/vendor/etc/dqe/".length() - 1;
        int endIndex = xml_path.length() - 4;
        if (beginIndex < 0 || endIndex > xml_path.length() || endIndex < beginIndex) {
            VSlog.e(TAG, "invalid index, beginIndex=" + beginIndex + " endIndex=" + endIndex);
            return;
        }
        String mfileName = xml_path.substring(beginIndex, endIndex);
        String xml_path2 = "/mnt/vendor/persist/display" + mfileName + "_cgc_factory_calib.xml";
        if (!ExynosDisplayUtils.existFile(xml_path2)) {
            VSlog.e(TAG, "setFactoryCalibrationCGC--final xml[" + xml_path2 + "]not exist!!!");
            return;
        }
        int i = 0;
        while (true) {
            if (i >= cgc_gamut.length) {
                break;
            }
            if (!mode.equals(cgc_gamut[i])) {
                i++;
            } else {
                found = true;
                break;
            }
        }
        if (found) {
            VSlog.d(TAG, "setFactoryCalibrationCGC: xml_path=" + xml_path2 + ", mode=" + mode);
            this.mFactoryXMLPath = xml_path2;
            this.mFactoryXMLMode = mode;
            setCalibrationCGC17_ENC(this.mFactoryXMLPath, this.mFactoryXMLMode, 0);
            setCalibrationCGC17_ENC(this.mFactoryXMLPath, this.mFactoryXMLMode, 1);
            setCalibrationCGC17_ENC(this.mFactoryXMLPath, this.mFactoryXMLMode, 2);
            setCalibrationCGC17_DEC();
            setCalibrationCGC17_CON(this.mFactoryXMLPath, this.mFactoryXMLMode);
            ExynosDisplayUtils.sendEmptyUpdate();
            ExynosDisplayUtils.sendEmptyUpdate();
        } else {
            VSlog.e(TAG, "setFactoryCalibrationCGC: wrong mode: " + mode);
        }
        this.mFactoryXMLPath = null;
        this.mFactoryXMLMode = null;
    }

    private void initCountDownTimer() {
        this.mCountdownTimer = new CountDownTimer(this.mTimeoutMs, this.mIntervalMs) { // from class: com.android.server.display.color.ExynosDisplayFactory.4
            @Override // android.os.CountDownTimer
            public void onTick(long millisUntilFinished) throws Throwable {
                int item_en = ExynosDisplayFactory.this.mCountDownTimerTable[ExynosDisplayFactory.this.mCountDownTimerCount];
                if (ExynosDisplayFactory.this.mCountDownTimerCount <= 0) {
                    if (ExynosDisplayFactory.this.mExynosDisplayATC != null && ExynosDisplayFactory.this.mFactoryXMLPath != null && item_en == 1) {
                        ExynosDisplayFactory.this.mExynosDisplayATC.parserATCXML(ExynosDisplayFactory.this.mFactoryXMLPath, ExynosDisplayFactory.this.mFactoryXMLMode);
                    }
                } else if (ExynosDisplayFactory.this.mCountDownTimerCount <= 1) {
                    if (item_en == 1) {
                        ExynosDisplayFactory.this.setCalibrationDEGAMMA(ExynosDisplayFactory.this.mFactoryXMLPath, ExynosDisplayFactory.this.mFactoryXMLMode);
                    }
                } else if (ExynosDisplayFactory.this.mCountDownTimerCount <= 2) {
                    if (item_en == 1) {
                        ExynosDisplayFactory.this.setCalibrationGAMMA(ExynosDisplayFactory.this.mFactoryXMLPath, ExynosDisplayFactory.this.mFactoryXMLMode);
                    }
                } else if (ExynosDisplayFactory.this.mCountDownTimerCount <= 3) {
                    if (item_en == 1) {
                        ExynosDisplayFactory.this.setCalibrationGAMMA_MATRIX(ExynosDisplayFactory.this.mFactoryXMLPath, ExynosDisplayFactory.this.mFactoryXMLMode);
                    }
                } else if (ExynosDisplayFactory.this.mCountDownTimerCount <= 4) {
                    if (item_en == 1) {
                        ExynosDisplayFactory.this.setCalibrationHSC48_LCG(ExynosDisplayFactory.this.mFactoryXMLPath, ExynosDisplayFactory.this.mFactoryXMLMode, ExynosDisplayFactory.this.mCountDownTimerCount - 4);
                    }
                } else if (ExynosDisplayFactory.this.mCountDownTimerCount <= 5) {
                    if (item_en == 1) {
                        ExynosDisplayFactory.this.setCalibrationHSC(ExynosDisplayFactory.this.mFactoryXMLPath, ExynosDisplayFactory.this.mFactoryXMLMode);
                    }
                } else if (ExynosDisplayFactory.this.mCountDownTimerCount <= 6) {
                    if (item_en == 1) {
                        ExynosDisplayFactory.this.setCalibrationSCL(ExynosDisplayFactory.this.mFactoryXMLPath, ExynosDisplayFactory.this.mFactoryXMLMode);
                    }
                } else if (ExynosDisplayFactory.this.mCountDownTimerCount <= 9) {
                    if (item_en == 1) {
                        ExynosDisplayFactory.this.setCalibrationCGC17_ENC(ExynosDisplayFactory.this.mFactoryXMLPath, ExynosDisplayFactory.this.mFactoryXMLMode, ExynosDisplayFactory.this.mCountDownTimerCount - 7);
                    }
                } else if (ExynosDisplayFactory.this.mCountDownTimerCount <= 10) {
                    if (item_en == 1) {
                        ExynosDisplayFactory.this.setCalibrationCGC17_DEC();
                    }
                } else if (ExynosDisplayFactory.this.mCountDownTimerCount <= 11) {
                    if (item_en == 1) {
                        ExynosDisplayFactory.this.setCalibrationCGC17_CON(ExynosDisplayFactory.this.mFactoryXMLPath, ExynosDisplayFactory.this.mFactoryXMLMode);
                    }
                } else if (ExynosDisplayFactory.this.mCountDownTimerCount <= 12 && ExynosDisplayFactory.this.mHandler != null) {
                    ExynosDisplayFactory.this.mHandler.sendEmptyMessage(1);
                    ExynosDisplayFactory.this.mHandler.sendEmptyMessage(1);
                }
                ExynosDisplayFactory.this.mCountDownTimerCount++;
            }

            @Override // android.os.CountDownTimer
            public void onFinish() {
                VSlog.d(ExynosDisplayFactory.TAG, "CountDownTimer finished = " + ExynosDisplayFactory.this.mCountDownTimerCount);
                ExynosDisplayFactory.this.mCountDownTimerCount = 0;
            }
        };
    }

    private int getItemEnable(String xml_path, String mode_name, String node) throws Throwable {
        try {
            String[] temp_array = ExynosDisplayUtils.parserFactoryXMLText(xml_path, mode_name, node, 0, 0);
            if (temp_array == null || temp_array.length < 1) {
                return 0;
            }
            String[] mItem = temp_array[0].split("\\s*,\\s*");
            int item_en = Integer.parseInt(mItem[0]);
            return item_en;
        } catch (Exception e) {
            VivoLcmUtils.printStackTrace(e);
            return 0;
        }
    }

    protected void startCountDownTimer(String xml_path, String mode_name) throws Throwable {
        String[] temp_array;
        if (xml_path == null) {
            xml_path = ExynosDisplayUtils.getStringFromFile(this.XML_SYSFS_PATH);
        }
        if (mode_name == null) {
            return;
        }
        this.mFactoryXMLPath = xml_path;
        this.mFactoryXMLMode = mode_name;
        if (!ExynosDisplayUtils.existFile(xml_path)) {
            return;
        }
        VSlog.d(TAG, "startCountDownTimer: xml_path=" + xml_path + ", mode_name=" + mode_name);
        for (int i = 0; i < 40; i++) {
            this.mCountDownTimerTable[i] = 0;
        }
        try {
            temp_array = ExynosDisplayUtils.parserXMLNodeText(xml_path, "version");
        } catch (Exception e) {
            VivoLcmUtils.printStackTrace(e);
        }
        if (temp_array != null && temp_array.length >= 1) {
            VSlog.d(TAG, "xml version: " + temp_array[0]);
            String[] temp_array2 = ExynosDisplayUtils.parserFactoryXMLAttribute(xml_path, mode_name, "atc", "al");
            if (temp_array2 != null && temp_array2.length >= 1) {
                this.mCountDownTimerTable[0] = 1;
            }
            VSlog.d(TAG, "atc: enable = " + this.mCountDownTimerTable[0]);
            int item_en = getItemEnable(xml_path, mode_name, "degamma");
            VSlog.d(TAG, "degamma: enable = " + item_en);
            if (item_en > 0) {
                this.mCountDownTimerTable[1] = 1;
            }
            int item_en2 = getItemEnable(xml_path, mode_name, "gamma");
            VSlog.d(TAG, "gamma: enable = " + item_en2);
            if (item_en2 > 0) {
                this.mCountDownTimerTable[2] = 1;
            }
            int item_en3 = getItemEnable(xml_path, mode_name, "gamma_matrix");
            VSlog.d(TAG, "gamma_matrix: enable = " + item_en3);
            if (item_en3 > 0) {
                this.mCountDownTimerTable[3] = 1;
            }
            int item_en4 = getItemEnable(xml_path, mode_name, "hsc");
            VSlog.d(TAG, "hsc: enable = " + item_en4);
            for (int i2 = 4; i2 <= 5; i2++) {
                if (item_en4 > 0) {
                    this.mCountDownTimerTable[i2] = 1;
                }
            }
            int item_en5 = getItemEnable(xml_path, mode_name, "scl");
            VSlog.d(TAG, "scl: enable = " + item_en5);
            if (item_en5 > 0) {
                this.mCountDownTimerTable[6] = 1;
            }
            int item_en6 = getItemEnable(xml_path, mode_name, "cgc17_con");
            VSlog.d(TAG, "cgc17_con: enable = " + item_en6);
            for (int i3 = 7; i3 <= 11; i3++) {
                if (item_en6 > 0) {
                    this.mCountDownTimerTable[i3] = 1;
                }
            }
            if (this.mCountdownTimer != null) {
                this.mCountDownTimerCount = 0;
                this.mCountdownTimer.cancel();
                this.mCountdownTimer.start();
                return;
            }
            return;
        }
        VSlog.d(TAG, "xml version not found");
    }

    protected int getCountDownTimerCount() {
        return this.mCountDownTimerCount;
    }
}
