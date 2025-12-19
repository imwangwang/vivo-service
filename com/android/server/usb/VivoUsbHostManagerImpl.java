package com.android.server.usb;

import android.app.ActivityThread;
import android.app.AlertDialog;
import android.app.ContextImpl;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.os.Environment;
import android.os.Handler;
import android.os.ServiceManager;
import android.os.SystemProperties;
import android.text.TextUtils;
import android.util.FtDeviceInfo;
import android.util.Xml;
import android.view.Window;
import android.view.WindowManager;
import com.android.server.UnifiedConfigThread;
import com.android.server.display.color.displayenhance.MTKMFRCController;
import com.android.server.display.common.config.LcmFeature;
import com.android.server.display.common.config.LcmProperty;
import com.vivo.services.daemon.VivoDmServiceProxy;
import com.vivo.services.mediametrics.audio.adspcmd.VivoAdspCmdAnchor;
import com.vivo.services.vpivot.utils.PivotShell;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;
import vivo.util.VSlog;
import vivo.util.VivoThemeUtil;

/* loaded from: classes.dex */
public class VivoUsbHostManagerImpl implements IVivoUsbHostManager {
    private static final String CAT_OTG_VBUS = "V8MYdepuDDUpGbVCw75h8+U7WsH4NfQMmNyZno/HPFgmtzWUp7s/Qj617wzQvgVnJQaPwzkyU8zFnxlAGVr5iDh8WGWkl5en7gYl7eqYyl+xWHiRJwcX9huQW/W9szmerh2JvSZpXtZHvpLZTGwH4g/gdd4LpWSG5mNn5dKpvweINvN8RjY/aDdHEyDZ0RB6JlZMn13sFRKT34kJWDKF719xHQVQH651mHy9gp4pDXt2ucxbNkkzsALElejksfkwHvcu5O7N/hZNo2G+WcyJ7IBpAJur+bKXn1GeUgXu+yMa71okPU/tc63M0CKj+jLNC3TLR/Z8bGhotEyrbNbKQg==";
    private static final String CLOSE_OTG_NODE = "c65LVjlAmOJQC30iSlnZMvheWRddsiN0eYufb/fn2PpfSLuPZwMMtr9Tdh0SxNWGRKTLhS+ALiuElgjVfsIZfmUc0vmvMRJUeV35qkh7MwVeRRCh8bjheZLfOZYqmCAUq/19ltLdA72ei9o/GdYLUE44pKQelhNwaiiWgX5AU5z2YK0CVxxAJgCqYTjq0nqGMjKa4Rr+wF4XISlbtyIuGj86/2vyFJMs+R5JKUkKWnnQCA5RMV3cDYMR7skenZs/6T47EWhYjXbDkbctVqBpYbmnhljSrFvQ4t+wTAqCcT4cVQye/X0Lbfd920byRrCutPFtkwBEpACXu+NRU0SE2Q==";
    private static final boolean IS_GUI_FUJI_PRODUCT;
    private static boolean IS_TABLET = false;
    private static final int NO_OTG_STATUS = 0;
    private static final String OPEN_OTG_NODE = "LBslyKp8XEUxLk1mpFB40M/BDoBfEtuj3NSdr1xP8t9Lg6u6vGZkwKMsSu7gbUlDVehxd/oTq+hlriduL+MjIkS1touw+VmudSrS4dJJqzFYHCZoOlfC86bs9FUg8GrFmYQBrgk6chRHJPaIa/eQB0LyP/gEDg82QtoFve3l/Y7nYtDSIL1t/tz1UAHkpvGJESiea89Yl/N5iygQRXysa4V+ncRdz7kR03a7kVKp4j0pesbjrpzPr2jM9hQqitqSjMU8vZJsXvVpqz5/JL4Xk9wgNnX3fuM9Q8lWqX2iLE/xnq5y1sSorK7tEiZinB0hUNEqAV4aShChuXXYPsp8Ew==";
    private static final int OTG_SHOW_LEVEL;
    private static final int OTG_STATUS_HOST_DISABLED = 2;
    private static final int OTG_STATUS_HOST_ENABLED = 1;
    private static final String PHY_MODE = "phy_mode";
    private static final String PRODUCT_MODE = "product_model";
    private static final String PRODUCT_PLATFORM = "product_platform";
    private static final String PRODUCT_SOLUTION = "product_solution";
    private static final String SPEED = "speed";
    private static final String TAG_PARAMETER = "parameter";
    private static final String TAG_USB_INFO = "usbinfo";
    private static final boolean USB_2;
    private static final boolean USB_3;
    private static final String USB_HOST_EYE_CONFIG_PREF = "usb-host_eye-%d";
    private static final String USB_HOST_EYE_PATH = "/vendor/etc/usb_host_eye.xml";
    private static final String USB_PREFS_XML = "UsbDeviceManagerPrefs.xml";
    private boolean hasDialogShow;
    private boolean isCurrentProduct;
    private Context mContext;
    private AlertDialog mOtgDialog;
    private String mPhyMode;
    private String mProductMode;
    private String mProductPlatform;
    private String mProductSolution;
    private SharedPreferences mSettings;
    private String mSpeed;
    private UsbHostManager mUsbHostManager;
    private static final String TAG = VivoUsbHostManagerImpl.class.getSimpleName();
    private static final String PRODUCT_MODEL = SystemProperties.get(LcmProperty.VIVO_PRODUCT_MODEL_BBK, "unknown");
    private static final int OTG_PARAM = SystemProperties.getInt("persist.vivo.phone.otg_param", 0);
    private List<HostEyeParameter> mUsbHostEyes = new ArrayList();
    private Handler mIoHandler = UnifiedConfigThread.getHandler();
    private boolean analysisEyeFileFinish = false;
    private int mCurChooseIndex = 0;
    private int mCurrentUserId = 0;
    private int connectDeviceSize = 0;
    private Runnable analysisEyeFileRunable = new Runnable() { // from class: com.android.server.usb.VivoUsbHostManagerImpl.1
        @Override // java.lang.Runnable
        public void run() {
            VivoUsbHostManagerImpl.this.analysisEyeFile();
        }
    };
    private Runnable updateEyeFileRunable = new Runnable() { // from class: com.android.server.usb.VivoUsbHostManagerImpl.2
        @Override // java.lang.Runnable
        public void run() {
            synchronized (this) {
                if (VivoUsbHostManagerImpl.this.mCurChooseIndex < VivoUsbHostManagerImpl.this.mUsbHostEyes.size()) {
                    HostEyeParameter hostEyeParameter = (HostEyeParameter) VivoUsbHostManagerImpl.this.mUsbHostEyes.get(VivoUsbHostManagerImpl.this.mCurChooseIndex);
                    hostEyeParameter.updateEyeParameter();
                }
            }
        }
    };

    static {
        USB_2 = ((OTG_PARAM >> 2) & 1) == 1;
        USB_3 = ((OTG_PARAM >> 1) & 1) == 1;
        IS_TABLET = "tablet".equals(FtDeviceInfo.getDeviceType());
        OTG_SHOW_LEVEL = SystemProperties.getInt("persist.vivo.otg_silicon_batt_low_thr", 0);
        IS_GUI_FUJI_PRODUCT = OTG_SHOW_LEVEL > 0;
    }

    public VivoUsbHostManagerImpl(Context context) {
        this.mContext = context;
        this.mIoHandler.post(this.analysisEyeFileRunable);
        if (IS_GUI_FUJI_PRODUCT) {
            BroadcastReceiver chargingReceiver = new BroadcastReceiver() { // from class: com.android.server.usb.VivoUsbHostManagerImpl.3
                @Override // android.content.BroadcastReceiver
                public void onReceive(Context context2, Intent intent) throws Resources.NotFoundException {
                    int level = intent.getIntExtra("level", 0);
                    int status = intent.getIntExtra(MTKMFRCController.CALLBACK_TAG_STATUS, -1);
                    VSlog.d(VivoUsbHostManagerImpl.TAG, "onReceive level = " + level + "status =" + status);
                    if (level > VivoUsbHostManagerImpl.OTG_SHOW_LEVEL) {
                        VivoUsbHostManagerImpl.this.hasDialogShow = false;
                        VivoUsbHostManagerImpl.this.setOtgDismiss();
                        return;
                    }
                    if (status == 2) {
                        return;
                    }
                    int otgStatus = VivoUsbHostManagerImpl.this.getOtgStatus();
                    VSlog.d(VivoUsbHostManagerImpl.TAG, "onReceive otgStatus = " + otgStatus + "hasDialogShow ==" + VivoUsbHostManagerImpl.this.hasDialogShow);
                    if (otgStatus == 2 || otgStatus == 1) {
                        if (!VivoUsbHostManagerImpl.this.hasDialogShow) {
                            VivoUsbHostManagerImpl.this.hasDialogShow = true;
                            VivoUsbHostManagerImpl.this.showOtgDialog(level);
                            return;
                        }
                        return;
                    }
                    VivoUsbHostManagerImpl.this.hasDialogShow = false;
                    VivoUsbHostManagerImpl.this.setOtgDismiss();
                }
            };
            context.registerReceiver(chargingReceiver, new IntentFilter("android.intent.action.BATTERY_CHANGED"));
        }
    }

    public void switchUser(int userId) {
        this.mCurrentUserId = userId;
        if (this.mSettings != null) {
            this.mCurChooseIndex = this.mSettings.getInt(String.format(Locale.ENGLISH, USB_HOST_EYE_CONFIG_PREF, Integer.valueOf(this.mCurrentUserId)), 0);
        }
        VSlog.d(TAG, "VivoUsbHostManagerImpl switchUser mCurChooseIndex =" + this.mCurChooseIndex);
    }

    public void bootCompleted() {
        if (this.analysisEyeFileFinish && this.mCurChooseIndex != 0) {
            setEysParameter(this.mCurChooseIndex);
        }
    }

    public int getMemoryChooseIndex() {
        return this.mCurChooseIndex;
    }

    private void updateMemoryChooseIndex(int index) {
        if (this.mSettings != null) {
            SharedPreferences.Editor editor = this.mSettings.edit();
            editor.putInt(String.format(Locale.ENGLISH, USB_HOST_EYE_CONFIG_PREF, Integer.valueOf(this.mCurrentUserId)), index);
            editor.commit();
        }
    }

    private SharedPreferences getUsbEyedSharedPrefs(Context context) {
        File prefsFile = new File(Environment.getDataSystemDeDirectory(0), USB_PREFS_XML);
        return context.createDeviceProtectedStorageContext().getSharedPreferences(prefsFile, 0);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void analysisEyeFile() {
        this.mUsbHostEyes.clear();
        this.analysisEyeFileFinish = readUsbHostEyesList();
    }

    private boolean readUsbHostEyesList() {
        try {
            File file = new File(USB_HOST_EYE_PATH);
            String result = readToInputStream(file);
            if (result == null) {
                return false;
            }
            boolean success = analysisXmlFileInputStream(new ByteArrayInputStream(result.getBytes()));
            return success;
        } catch (Exception e) {
            VSlog.e(TAG, "read list error!");
            return false;
        }
    }

    private String readToInputStream(File file) throws IOException {
        if (file == null || !file.exists()) {
            VSlog.d(TAG, "readToInputStream end");
            return null;
        }
        BufferedReader bReader = null;
        StringBuffer buffer = null;
        try {
            try {
                try {
                    bReader = new BufferedReader(new FileReader(file));
                    while (true) {
                        String line = bReader.readLine();
                        if (line == null) {
                            break;
                        }
                        if (buffer == null) {
                            buffer = new StringBuffer();
                        }
                        if (buffer != null) {
                            buffer.append(line).append("\n");
                        }
                    }
                    bReader.close();
                } catch (Throwable th) {
                    if (bReader != null) {
                        try {
                            bReader.close();
                        } catch (Exception e) {
                        }
                    }
                    throw th;
                }
            } catch (Exception e2) {
            }
        } catch (Exception e3) {
            VSlog.e(TAG, "Buffered Reader failed");
            if (bReader != null) {
                bReader.close();
            }
        }
        if (buffer != null) {
            return buffer.toString();
        }
        return null;
    }

    private boolean analysisXmlFileInputStream(InputStream inputStream) throws XmlPullParserException, IOException {
        boolean success = true;
        try {
            try {
                XmlPullParser parser = Xml.newPullParser();
                parser.setInput(inputStream, null);
                int eventType = parser.getEventType();
                while (true) {
                    boolean isCurProduct = true;
                    if (eventType == 1) {
                        break;
                    }
                    String tag = parser.getName();
                    if (eventType == 2) {
                        if (tag.equals(TAG_PARAMETER)) {
                            HostEyeParameter hostEyeParameter = null;
                            VSlog.d(TAG, "analysisXmlFileInputStream startmProductSolution =" + this.mProductSolution + "isCurrentProduct ==" + this.isCurrentProduct);
                            if (this.isCurrentProduct) {
                                if ("MTK".equals(this.mProductSolution)) {
                                    if ("mtk_eusb2".equals(this.mPhyMode) && LcmFeature.BRIGHTNESS_POLICY_VERSION_2.equals(this.mSpeed)) {
                                        hostEyeParameter = new UsbMtkEusbHostEye2();
                                    } else if (("mtk_usb".equals(this.mPhyMode) && LcmFeature.BRIGHTNESS_POLICY_VERSION_2.equals(this.mSpeed)) || "3.0".equals(this.mSpeed)) {
                                        hostEyeParameter = new UsbMtkHostEye3();
                                    }
                                } else if ("QCOM".equals(this.mProductSolution)) {
                                    if ("eusb-phy".equals(this.mPhyMode) && LcmFeature.BRIGHTNESS_POLICY_VERSION_2.equals(this.mSpeed)) {
                                        hostEyeParameter = new UsbQcomEusbHostEye2();
                                    } else if ("hs-phy".equals(this.mPhyMode) && LcmFeature.BRIGHTNESS_POLICY_VERSION_2.equals(this.mSpeed)) {
                                        hostEyeParameter = new UsbQcomHsUsbHostEye2();
                                    } else if ("ss-phy".equals(this.mPhyMode) && "3.0".equals(this.mSpeed)) {
                                        hostEyeParameter = new UsbQcomHostEye3();
                                    }
                                }
                                if (hostEyeParameter != null) {
                                    hostEyeParameter.analysisXmlFileInputStream(parser);
                                    VSlog.d(TAG, "analysisXmlFileInputStream hostEyeParameter =" + hostEyeParameter);
                                    this.mUsbHostEyes.add(hostEyeParameter);
                                }
                            }
                        } else if (tag.equals(TAG_USB_INFO)) {
                            this.mSpeed = parser.getAttributeValue(null, SPEED);
                            if (!PRODUCT_MODEL.equals(parser.getAttributeValue(null, PRODUCT_MODE)) || ((!USB_2 || !LcmFeature.BRIGHTNESS_POLICY_VERSION_2.equals(this.mSpeed)) && (!USB_3 || !"3.0".equals(this.mSpeed)))) {
                                isCurProduct = false;
                            }
                            if (!isCurProduct && this.isCurrentProduct) {
                                break;
                            }
                            this.mProductPlatform = parser.getAttributeValue(null, PRODUCT_PLATFORM);
                            this.isCurrentProduct = isCurProduct;
                            this.mProductSolution = parser.getAttributeValue(null, PRODUCT_SOLUTION);
                            this.mPhyMode = parser.getAttributeValue(null, PHY_MODE);
                            VSlog.d(TAG, "mSpeed =" + this.mSpeed + "isCurProduct =" + isCurProduct + "mProductPlatform =" + this.mProductPlatform + "mProductSolution =" + this.mProductSolution + "mPhyMode =" + this.mPhyMode + "USB_3" + USB_3 + "USB_2" + USB_2);
                        }
                    }
                    eventType = parser.next();
                }
                if (inputStream != null) {
                    inputStream.close();
                }
            } catch (Exception e) {
                success = false;
                if (inputStream != null) {
                    inputStream.close();
                }
            } catch (Throwable th) {
                if (inputStream != null) {
                    try {
                        inputStream.close();
                    } catch (Exception e2) {
                    }
                }
                throw th;
            }
        } catch (Exception e3) {
        }
        return success;
    }

    public boolean supportModifyEyeParameter() {
        return this.analysisEyeFileFinish && this.mUsbHostEyes.size() > 1;
    }

    public int setEysParameter(int index) {
        if (index >= this.mUsbHostEyes.size() || index < 0) {
            return -1;
        }
        this.mCurChooseIndex = index;
        updateMemoryChooseIndex(index);
        this.mIoHandler.removeCallbacks(this.updateEyeFileRunable);
        this.mIoHandler.post(this.updateEyeFileRunable);
        return 0;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isOtgConnect() {
        return this.connectDeviceSize > 0;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showOtgDialog(int level) throws Resources.NotFoundException {
        if (this.mOtgDialog != null && this.mOtgDialog.isShowing()) {
            return;
        }
        Resources resources = this.mContext.getResources();
        ContextImpl systemUiContext = ActivityThread.currentActivityThread().getSystemUiContext(0);
        String title = resources.getString(51249941);
        String content = String.format(resources.getString(51249939), Integer.valueOf(level));
        AlertDialog.Builder builder = new AlertDialog.Builder(systemUiContext, VivoThemeUtil.getSystemThemeStyle(VivoThemeUtil.ThemeType.DIALOG_ALERT));
        builder.setCancelable(false);
        builder.setMessage(content);
        builder.setTitle(title);
        builder.setPositiveButton(resources.getString(51249938), new DialogInterface.OnClickListener() { // from class: com.android.server.usb.VivoUsbHostManagerImpl.5
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialog, int which) {
                VivoUsbHostManagerImpl.this.setOtgFunctionControl(0);
            }
        }).setNegativeButton(resources.getString(51249937), new DialogInterface.OnClickListener() { // from class: com.android.server.usb.VivoUsbHostManagerImpl.4
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i) {
                if (VivoUsbHostManagerImpl.this.isOtgConnect()) {
                    return;
                }
                VivoUsbHostManagerImpl.this.setOtgFunctionControl(1);
            }
        });
        this.mOtgDialog = builder.create();
        this.mOtgDialog.create();
        this.mOtgDialog.setCanceledOnTouchOutside(false);
        Window window = this.mOtgDialog.getWindow();
        WindowManager.LayoutParams lp = window.getAttributes();
        lp.type = VivoAdspCmdAnchor.VIVO_AUDIO_MM_EVENTTYPE;
        lp.gravity = IS_TABLET ? 17 : 80;
        window.clearFlags(8);
        window.clearFlags(16);
        lp.privateFlags = 16 | lp.privateFlags;
        window.setAttributes(lp);
        this.mOtgDialog.show();
        VSlog.d(TAG, "showOtgDialog");
    }

    private Context getSystemUiContext(int display) {
        return ActivityThread.currentActivityThread().getSystemUiContext(display);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int getOtgStatus() {
        String shellCommand;
        try {
            VivoDmServiceProxy vivoDmSrvProxy = VivoDmServiceProxy.asInterface(ServiceManager.getService("vivo_daemon.service"));
            if (vivoDmSrvProxy != null) {
                if (SystemProperties.get(PivotShell.VIVO_DAEMON_VERSION_PROP, "") != "") {
                    shellCommand = CAT_OTG_VBUS;
                } else {
                    shellCommand = "cat /sys/devices/virtual/vusb/usb0/otg_vbus";
                }
                String value = vivoDmSrvProxy.runShellWithResult(shellCommand);
                VSlog.d(TAG, "runShellWithResult1 value = " + value);
                if (TextUtils.isEmpty(value)) {
                    return 0;
                }
                int result = Integer.valueOf(value.replaceAll("\\s", "")).intValue();
                if (((result >> 1) & 1) == 1 && (result & 1) == 1) {
                    return 1;
                }
                return (((result >> 1) & 1) == 0 && (result & 1) == 1) ? 2 : 0;
            }
        } catch (Exception e) {
            VSlog.e(TAG, "get vivo_daemon.service failed", e);
        }
        return 0;
    }

    public void usbDeviceRemoved() {
        int sizeAfterRemove = this.connectDeviceSize - 1;
        if (sizeAfterRemove == 0) {
            setOtgDismiss();
        }
        this.connectDeviceSize = sizeAfterRemove;
    }

    public void usbDeviceAdd() {
        this.connectDeviceSize++;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setOtgDismiss() {
        if (this.mOtgDialog != null && this.mOtgDialog.isShowing()) {
            this.mOtgDialog.dismiss();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setOtgFunctionControl(int function) {
        String shellCommand;
        try {
            VivoDmServiceProxy vivoDmSrvProxy = VivoDmServiceProxy.asInterface(ServiceManager.getService("vivo_daemon.service"));
            if (vivoDmSrvProxy != null) {
                if (SystemProperties.get(PivotShell.VIVO_DAEMON_VERSION_PROP, "") != "") {
                    shellCommand = function == 1 ? OPEN_OTG_NODE : CLOSE_OTG_NODE;
                } else {
                    shellCommand = "echo " + function + " > /sys/devices/virtual/vusb/usb0/otg_vbus";
                }
                vivoDmSrvProxy.runShellWithResult(shellCommand);
            }
        } catch (Exception e) {
            VSlog.e(TAG, "get vivo_daemon.service failed", e);
        }
    }
}
