package com.android.server.usb;

import android.R;
import android.app.ActivityManager;
import android.app.ActivityThread;
import android.app.AlertDialog;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.admin.DevicePolicyManager;
import android.app.admin.VivoPolicyManagerInternal;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ActivityInfo;
import android.content.pm.ResolveInfo;
import android.content.pm.UserInfo;
import android.content.res.Resources;
import android.database.ContentObserver;
import android.graphics.drawable.Icon;
import android.hardware.devicestate.DeviceStateManager;
import android.hardware.display.DisplayManager;
import android.hardware.usb.UsbPort;
import android.hardware.usb.UsbPortStatus;
import android.hardware.usb.VivoUsbUtils;
import android.net.Uri;
import android.os.Bundle;
import android.os.FtBuild;
import android.os.Handler;
import android.os.UserHandle;
import android.os.UserManager;
import android.provider.Settings;
import android.util.FtDeviceInfo;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import com.android.internal.notification.SystemNotificationChannels;
import com.android.server.LocalServices;
import com.android.server.usb.UsbDeviceManager;
import com.vivo.frameworkui.vigourdialog.VivoDialogCallbackDefault;
import com.vivo.frameworkui.vigourdialog.VivoDialogHelper;
import com.vivo.services.mediametrics.audio.adspcmd.VivoAdspCmdAnchor;
import vivo.app.VivoFrameworkFactory;
import vivo.app.phonelock.AbsVivoPhoneLockManager;
import vivo.util.VSlog;
import vivo.util.VivoThemeUtil;

/* loaded from: classes.dex */
public class VivoUsbHandlerImpl implements IVivoUsbHandler {
    static final String ACTION_DISABLE_VIVO_ADB_NOTIFICATION = "android.intent.action.DISABLE_VIVO_ADB_NOTIFICATION";
    static final String ACTION_START_OPEN_ADB_TUTORIAL = "com.vivo.space.phonemanual.ManualDetailActivity";
    static final String ACTION_START_OPEN_ADB_TUTORIAL_OVERSEAS = "com.android.bbk_phoneInstructions_jump";
    static final String ACTION_START_VIVO_USB_DIALOG = "android.intent.action.START_VIVO_USB_DIALOG";
    private static final int ADB_NOTIFICATION_ID = 10010;
    private static final long DELAY_TIME = 2200;
    private static final int NOTIFICATION_SHOW_TIME_AT_MOST = 5;
    static final String TAG = "VivoUsbDeviceManager";
    private static final String VIVO_DEVELOPERMENT_NOTIFICATION_SHOW_TIMES = "vivo_development_show_times";
    private static final String VIVO_DEVELOPERMENT_SHOW = "vivo_development_show";
    private static final String VIVO_DEVELOPER_NOT_SHOW_NOTIFICATION = "vivo_developer_not_show_notification";
    private static final String VIVO_DEVELOPER_SHOW_NOTIFICATION = "vivo_developer_show_notification";
    static final int mVivoAdbNotificationId = 110110;
    private boolean isQuickConnectMode;
    private ContentResolver mContentResolver;
    private Context mContext;
    private DeviceStateManager mDeviceStateManager;
    private DisplayManager mDisplayManager;
    private Handler mMainHandler;
    private NotificationManager mNotificationManager;
    private UsbDeviceManager.UsbHandler mUsbHandler;
    private UsbPort mUsbPort;
    private UsbPortStatus mUsbPortStatus;
    private AlertDialog mUsbQuickConnectDialog;
    private long mUsbSelectShowTime;
    private boolean mVivoAdbNotificationShown;
    private VivoCarNetWorking mVivoCarNetWorking;
    private VivoDialogHelper mVivoDialogHelper;
    private VivoUsbCustomization mVivoUsbCustomization;
    private AlertDialog mVivoUsbDialog;
    private IVivoUsbHandlerLegacy mVivoUsbHandlerLegacy;
    private VivoUsbVcodeReport mVivoUsbVcodeReport;
    private boolean mVivoAdbNotificationDisabled = false;
    private int mCurrentState = 1;
    private boolean isFlip = "flip".equals(FtDeviceInfo.getDeviceType());
    private boolean mDialogShow = false;
    private AbsVivoPhoneLockManager mAbsVivoPhoneLockManager = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoPhoneLockManager();

    public VivoUsbHandlerImpl(UsbDeviceManager.UsbHandler usbHandler, Context context) {
        this.mContext = context;
        this.mUsbHandler = usbHandler;
        this.mMainHandler = new Handler(this.mContext.getMainLooper());
        this.mVivoUsbCustomization = new VivoUsbCustomization(this.mContext, this.mUsbHandler);
        this.mContentResolver = context.getContentResolver();
        registQuickConnect();
        this.mDisplayManager = (DisplayManager) context.getSystemService("display");
        this.mDeviceStateManager = (DeviceStateManager) context.getSystemService("device_state");
        VSlog.d(TAG, "has register deviceState callback");
        registerStartDialogReceiver();
        registerDisableVivoAdbNotificationReceiver();
        registAdbReceiver();
        if (!VivoUsbUtils.IS_OVERSEAS) {
            new DeveloperContentObserver(this.mUsbHandler).register(this.mContentResolver);
        }
        this.mVivoCarNetWorking = new VivoCarNetWorking(context, usbHandler);
        this.mVivoUsbVcodeReport = new VivoUsbVcodeReport();
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction("FAN_XIANG_CHONG_DIAN");
        intentFilter.addAction("TING_ZHI_CHONG_DIAN");
        this.mContext.registerReceiver(new BroadcastReceiver() { // from class: com.android.server.usb.VivoUsbHandlerImpl.1
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context2, Intent intent) {
                VivoUsbHandlerImpl.this.switchPortRole();
            }
        }, intentFilter, 4);
    }

    public void setVivoUsbHandlerLegacy(IVivoUsbHandlerLegacy usbHandlerLegacy) {
        this.mVivoUsbHandlerLegacy = usbHandlerLegacy;
    }

    private void registQuickConnect() {
        IntentFilter quickConnectModeFilter = new IntentFilter();
        quickConnectModeFilter.addAction("VIVO_MTP_USB_FAST_CONNECT");
        this.mContext.registerReceiver(new BroadcastReceiver() { // from class: com.android.server.usb.VivoUsbHandlerImpl.2
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context, final Intent intent) {
                VivoUsbHandlerImpl.this.mMainHandler.postDelayed(new Runnable() { // from class: com.android.server.usb.VivoUsbHandlerImpl.2.1
                    @Override // java.lang.Runnable
                    public void run() {
                        if (VivoUsbUtils.isAdbEnabled(VivoUsbHandlerImpl.this.mContentResolver)) {
                            UsbDeviceManager usbDeviceManager = VivoUsbHandlerImpl.this.mUsbHandler.mUsbDeviceManager;
                            if (UsbDeviceManager.isCarNetWorkingFunction(VivoUsbHandlerImpl.this.mUsbHandler.mCurrentFunctions)) {
                                VivoUsbHandlerImpl.this.mUsbHandler.mUsbDeviceManager.setCurrentFunctions(0L);
                                return;
                            }
                        }
                        VivoUsbHandlerImpl.this.cancelVivoUsbDialog();
                        VivoUsbHandlerImpl.this.canclQuickConnectDialog();
                        VivoUsbHandlerImpl.this.showQuickConnectDialog(intent.getStringExtra("vivo_mtp_usb_fast_connect"));
                    }
                }, VivoUsbHandlerImpl.this.getDelayTime());
            }
        }, quickConnectModeFilter, 2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showVivoUsbDialog(long currentFunctions, final int outTpye) throws Resources.NotFoundException {
        Context context;
        String[] functions;
        int checked;
        String[] functions2;
        if (this.mUsbQuickConnectDialog != null && this.mUsbQuickConnectDialog.isShowing()) {
            return;
        }
        if (this.mUsbHandler.mConnected || outTpye != 2) {
            this.mUsbSelectShowTime = System.currentTimeMillis();
            cancelVivoUsbDialog();
            if (this.mCurrentState == 0 && this.isFlip) {
                context = getSystemUiContext(1);
            } else {
                Context context2 = getSystemUiContext(0);
                context = context2;
            }
            Resources r = this.mContext.getResources();
            String title = r.getString(51250023);
            String charging = r.getString(51250025);
            String photos = r.getString(51250029);
            String files = r.getString(51250028);
            if (!supportEnhanceConnection()) {
                functions = new String[3];
            } else {
                functions = new String[4];
                functions[3] = r.getString(51249931);
            }
            functions[0] = charging;
            functions[1] = photos;
            functions[2] = files;
            String cancel = r.getString(R.string.cancel);
            UsbDeviceManager usbDeviceManager = this.mUsbHandler.mUsbDeviceManager;
            if (UsbDeviceManager.isCarNetWorkingFunction(currentFunctions) || (isCarNetWorkingConnect() && currentFunctions == 2)) {
                int checked2 = functions.length;
                checked = checked2 <= 3 ? 0 : 3;
            } else if (currentFunctions == 16) {
                checked = 1;
            } else if (currentFunctions == 4) {
                checked = 2;
            } else {
                checked = 0;
            }
            if (this.mUsbHandler.isUsbTransferAllowed()) {
                functions2 = functions;
            } else {
                functions2 = new String[]{charging};
            }
            String[] functions3 = functions2;
            final int checked3 = checked;
            if (showVivoDialogNew(context, functions2, cancel, title, outTpye, checked3)) {
                return;
            }
            AlertDialog.Builder builder = new AlertDialog.Builder(context, VivoThemeUtil.getSystemThemeStyle(VivoThemeUtil.ThemeType.DIALOG_ALERT));
            builder.setCancelable(true);
            builder.setTitle(title);
            builder.setSingleChoiceItems(functions3, checked3, new DialogInterface.OnClickListener() { // from class: com.android.server.usb.VivoUsbHandlerImpl.3
                @Override // android.content.DialogInterface.OnClickListener
                public void onClick(DialogInterface dialog, int which) {
                    VivoUsbHandlerImpl.this.onClickItem(which, checked3);
                }
            });
            builder.setNegativeButton(cancel, new DialogInterface.OnClickListener() { // from class: com.android.server.usb.VivoUsbHandlerImpl.4
                @Override // android.content.DialogInterface.OnClickListener
                public void onClick(DialogInterface dialog, int which) {
                    VivoUsbHandlerImpl.this.onCancelClick(checked3);
                }
            });
            this.mVivoUsbDialog = builder.create();
            this.mVivoUsbDialog.setCanceledOnTouchOutside(true);
            this.mVivoUsbDialog.setOnDismissListener(new DialogInterface.OnDismissListener() { // from class: com.android.server.usb.VivoUsbHandlerImpl.5
                @Override // android.content.DialogInterface.OnDismissListener
                public void onDismiss(DialogInterface dialog) {
                    VivoUsbHandlerImpl.this.onDialogDismiss(checked3, outTpye);
                }
            });
            Window window = this.mVivoUsbDialog.getWindow();
            WindowManager.LayoutParams lp = window.getAttributes();
            lp.type = VivoAdspCmdAnchor.VIVO_AUDIO_MM_EVENTTYPE;
            lp.gravity = VivoUsbUtils.IS_TABLET ? 17 : 80;
            lp.width = -1;
            lp.height = -2;
            lp.setTitle("VivoUsbDialog");
            window.clearFlags(8);
            window.clearFlags(16);
            lp.privateFlags = 16 | lp.privateFlags;
            lp.setTrustedOverlay();
            window.setAttributes(lp);
            this.mVivoUsbDialog.show();
        }
    }

    public void cancelVivoUsbDialogDelayed(int delay) {
        this.mMainHandler.postDelayed(new Runnable() { // from class: com.android.server.usb.VivoUsbHandlerImpl.6
            @Override // java.lang.Runnable
            public void run() {
                VivoUsbHandlerImpl.this.cancelVivoUsbDialog();
            }
        }, delay);
    }

    public void cancelVivoUsbDialog() {
        VSlog.d(TAG, "Cancel usb dialog");
        if (this.mVivoUsbDialog != null) {
            this.mVivoUsbDialog.dismiss();
        } else if (this.mVivoDialogHelper != null) {
            try {
                this.mVivoDialogHelper.dismissDialog();
            } catch (Exception e) {
                VSlog.e(TAG, "cancelVivoUsbDialog error");
            }
        }
    }

    public void registerStartDialogReceiver() {
        BroadcastReceiver startDialogReceiver = new BroadcastReceiver() { // from class: com.android.server.usb.VivoUsbHandlerImpl.7
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context, Intent intent) {
                VivoUsbHandlerImpl.this.mMainHandler.post(new Runnable() { // from class: com.android.server.usb.VivoUsbHandlerImpl.7.1
                    @Override // java.lang.Runnable
                    public void run() throws Resources.NotFoundException {
                        VivoUsbHandlerImpl.this.showVivoUsbDialog(VivoUsbHandlerImpl.this.mUsbHandler.mCurrentFunctions, 2);
                    }
                });
            }
        };
        this.mContext.registerReceiver(startDialogReceiver, new IntentFilter(ACTION_START_VIVO_USB_DIALOG), 4);
    }

    public void registerDisableVivoAdbNotificationReceiver() {
        BroadcastReceiver disableVivoAdbNotificationReceiver = new BroadcastReceiver() { // from class: com.android.server.usb.VivoUsbHandlerImpl.8
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context, Intent intent) {
                Settings.System.putString(VivoUsbHandlerImpl.this.mContext.getContentResolver(), "usb.adb.debug.noti.disabled", "yes");
                VivoUsbHandlerImpl.this.mVivoAdbNotificationDisabled = true;
                VivoUsbHandlerImpl.this.mUsbHandler.updateAdbNotification(false);
            }
        };
        this.mContext.registerReceiver(disableVivoAdbNotificationReceiver, new IntentFilter(ACTION_DISABLE_VIVO_ADB_NOTIFICATION), 4);
    }

    public void updateVivoAdbNotification(boolean isAdbEnabled, boolean connnected, boolean force) throws Resources.NotFoundException {
        if (this.mNotificationManager == null) {
            VSlog.d(TAG, "updateVivoAdbNotification boot not completed, return");
            return;
        }
        if (VivoUsbUtils.IS_VOS) {
            return;
        }
        if (!isAdbEnabled && connnected && !this.mVivoAdbNotificationDisabled) {
            if (force && this.mVivoAdbNotificationShown) {
                this.mVivoAdbNotificationShown = false;
                VSlog.d(TAG, "updateVivoAdbNotification cancelAsUser, isAdbEnabled:" + isAdbEnabled + ", connnected:" + connnected + ", force:" + force);
                this.mNotificationManager.cancelAsUser(null, mVivoAdbNotificationId, UserHandle.ALL);
            }
            if (!this.mVivoAdbNotificationShown) {
                realShowVivoAdbNotification();
                return;
            }
            return;
        }
        if (this.mVivoAdbNotificationShown) {
            this.mVivoAdbNotificationShown = false;
            VSlog.d(TAG, "updateVivoAdbNotification cancelAsUser, isAdbEnabled:" + isAdbEnabled + ", connnected:" + connnected + ", force:" + force);
            this.mNotificationManager.cancelAsUser(null, mVivoAdbNotificationId, UserHandle.ALL);
        }
    }

    public void finishBoot() {
        this.mNotificationManager = (NotificationManager) this.mContext.getSystemService("notification");
        this.mVivoAdbNotificationDisabled = "yes".equals(Settings.System.getString(this.mContentResolver, "usb.adb.debug.noti.disabled"));
        if (!VivoUsbUtils.isAdbEnabled(this.mContentResolver) && VivoUsbUtils.isDebugPortFunctions() && VivoUsbUtils.IS_VUSBD_DISABLE_PRODUCT) {
            VivoUsbUtils.openAdbSwitch(this.mContentResolver);
        }
    }

    public void handleMessageUpdateState(boolean connected, boolean configured) {
        if (this.mVivoUsbHandlerLegacy != null) {
            this.mVivoUsbHandlerLegacy.handleMessageUpdateState(connected, configured);
        }
    }

    public void handleUEventConnect(boolean connected, boolean configured, boolean hasMessage) {
        if (!connected || configured) {
            return;
        }
        if (this.mUsbHandler.mCurrentFunctions == 2) {
            cancelVivoUsbDialog();
            return;
        }
        if (!hasMessage) {
            boolean setupWizardHasRun = true;
            try {
                setupWizardHasRun = 1 == Settings.System.getIntForUser(this.mContentResolver, "setup_wizard_has_run", this.mUsbHandler.mCurrentUser);
            } catch (Settings.SettingNotFoundException e) {
                VSlog.e(TAG, "Setting SETUP_WIZARD_HAS_RUN not found", e);
            }
            if (!VivoUsbUtils.IS_VOS && !VivoUsbUtils.isProductLine() && !VivoUsbUtils.isNetworkAccess() && setupWizardHasRun) {
                this.mMainHandler.post(new Runnable() { // from class: com.android.server.usb.VivoUsbHandlerImpl.9
                    @Override // java.lang.Runnable
                    public void run() throws Resources.NotFoundException {
                        VivoUsbHandlerImpl.this.showVivoUsbDialog(VivoUsbHandlerImpl.this.mUsbHandler.mCurrentFunctions, 1);
                    }
                });
            }
        }
    }

    public boolean isPhoneLocked() {
        return this.mAbsVivoPhoneLockManager != null && 1 == this.mAbsVivoPhoneLockManager.isPhoneLocked();
    }

    public long getUsbCustomizedFunction() {
        return this.mVivoUsbCustomization.getUsbCustomizedFunction();
    }

    public boolean isAllowedToSetRndis() {
        return this.mVivoUsbCustomization.isAllowedToSetRndis();
    }

    public boolean isAdbAllowed() {
        return this.mVivoUsbCustomization.isAdbAllowed();
    }

    public void dummy() {
    }

    public static class VivoUsbCustomization {
        private Context mContext;
        private DevicePolicyManager mDevicePolicyManager;
        private UsbDeviceManager.UsbHandler mUsbHandler;
        private int mUsbTransferMode = 0;
        private int mUsbRndisMode = 0;
        private int mUsbAdbMode = 0;
        private long mUsbCustomizedFunction = -1;
        private VivoPolicyManagerInternal mVivoPolicyManagerInternal = (VivoPolicyManagerInternal) LocalServices.getService(VivoPolicyManagerInternal.class);

        public VivoUsbCustomization(Context context, UsbDeviceManager.UsbHandler usbHandler) {
            this.mContext = context;
            this.mUsbHandler = usbHandler;
            this.mDevicePolicyManager = (DevicePolicyManager) this.mContext.getSystemService("device_policy");
            initCustomUsbConfig();
        }

        private void initCustomUsbConfig() {
            updateUsbTransferMode();
            updateUsbRndisMode();
            updateUsbAdbMode();
            if (this.mVivoPolicyManagerInternal != null) {
                this.mVivoPolicyManagerInternal.setVivoPolicyListener(new VivoPolicyManagerInternal.VivoPolicyListener() { // from class: com.android.server.usb.VivoUsbHandlerImpl.VivoUsbCustomization.1
                    public void onVivoPolicyChanged(int poId) {
                        if (poId == 0 || poId == 9) {
                            VivoUsbCustomization.this.updateUsbTransferMode();
                            if (VivoUsbCustomization.this.mUsbCustomizedFunction >= 0) {
                                VivoUsbCustomization.this.mUsbHandler.mUsbDeviceManager.setCurrentFunctions(VivoUsbCustomization.this.mUsbCustomizedFunction);
                            }
                        }
                        if (poId == 0 || poId == 11) {
                            VivoUsbCustomization.this.updateUsbRndisMode();
                            if (!VivoUsbCustomization.this.isAllowedToSetRndis() && VivoUsbCustomization.this.mUsbHandler.mCurrentFunctions == 32) {
                                VivoUsbCustomization.this.mUsbHandler.mUsbDeviceManager.setCurrentFunctions(0L);
                            }
                        }
                        if (poId == 0 || poId == 10) {
                            VivoUsbCustomization.this.updateUsbAdbMode();
                            if (!VivoUsbCustomization.this.isAdbAllowed() && VivoUsbCustomization.this.mUsbHandler.isAdbEnabled()) {
                                VivoUsbCustomization.this.mUsbHandler.mUsbDeviceManager.setCurrentFunctions(VivoUsbCustomization.this.mUsbHandler.mCurrentFunctions);
                            }
                        }
                    }
                });
            }
        }

        public void updateUsbTransferMode() {
            this.mUsbTransferMode = this.mDevicePolicyManager.getRestrictionPolicy(null, 9, ActivityManager.getCurrentUser());
            VSlog.d(VivoUsbHandlerImpl.TAG, "updateUsbTransferMode mUsbTransferMode:" + this.mUsbTransferMode);
            setUsbCustomizedFunction();
        }

        public void setUsbCustomizedFunction() {
            if (this.mUsbTransferMode == 0) {
                this.mUsbCustomizedFunction = -1L;
            } else if (this.mUsbTransferMode == 1) {
                this.mUsbCustomizedFunction = 0L;
            } else if (this.mUsbTransferMode == 10) {
                this.mUsbCustomizedFunction = 4L;
            } else if (this.mUsbTransferMode == 11) {
                this.mUsbCustomizedFunction = 16L;
            }
            VSlog.d(VivoUsbHandlerImpl.TAG, "setUsbCustomizedFunction mUsbCustomizedFunction:" + this.mUsbCustomizedFunction);
        }

        public long getUsbCustomizedFunction() {
            return this.mUsbCustomizedFunction;
        }

        public void updateUsbRndisMode() {
            this.mUsbRndisMode = this.mDevicePolicyManager.getRestrictionPolicy(null, 11, ActivityManager.getCurrentUser());
            VSlog.d(VivoUsbHandlerImpl.TAG, "updateUsbRndisMode mUsbRndisMode:" + this.mUsbRndisMode);
        }

        boolean isAllowedToSetRndis() {
            return this.mUsbRndisMode != 1;
        }

        public void updateUsbAdbMode() {
            this.mUsbAdbMode = this.mDevicePolicyManager.getRestrictionPolicy(null, 10, ActivityManager.getCurrentUser());
            VSlog.d(VivoUsbHandlerImpl.TAG, "updateUsbAdbMode mUsbAdbMode:" + this.mUsbAdbMode);
        }

        boolean isAdbAllowed() {
            return this.mUsbAdbMode != 1;
        }
    }

    private void setQuickConnectModeExit() {
        canclQuickConnectDialog();
        if (this.isQuickConnectMode) {
            VivoUsbUtils.closeAdbSwitch(this.mContentResolver);
            this.isQuickConnectMode = false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void canclQuickConnectDialog() {
        if (this.mUsbQuickConnectDialog != null) {
            this.mUsbQuickConnectDialog.dismiss();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showQuickConnectDialog(String pcName) {
        Resources resources = this.mContext.getResources();
        Context context = getSystemUiContext(0);
        AlertDialog.Builder builder = new AlertDialog.Builder(context, VivoThemeUtil.getSystemThemeStyle(VivoThemeUtil.ThemeType.DIALOG_ALERT));
        builder.setCancelable(true);
        View view = new UsbQuickConnectDialog(this.mContext, pcName);
        builder.setView(view).setPositiveButton(resources.getString(51250032), new DialogInterface.OnClickListener() { // from class: com.android.server.usb.VivoUsbHandlerImpl.11
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialog, int which) {
                VivoUsbHandlerImpl.this.isQuickConnectMode = true;
                VivoUsbUtils.openAdbSwitch(VivoUsbHandlerImpl.this.mContentResolver);
                if (VivoUsbHandlerImpl.this.mUsbQuickConnectDialog != null) {
                    VivoUsbHandlerImpl.this.mUsbQuickConnectDialog.dismiss();
                }
            }
        }).setNegativeButton(resources.getString(51250031), new DialogInterface.OnClickListener() { // from class: com.android.server.usb.VivoUsbHandlerImpl.10
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i) {
                if (VivoUsbHandlerImpl.this.mUsbQuickConnectDialog != null) {
                    VivoUsbHandlerImpl.this.mUsbQuickConnectDialog.dismiss();
                }
            }
        });
        this.mUsbQuickConnectDialog = builder.create();
        this.mUsbQuickConnectDialog.create();
        if (FtBuild.getRomVersion() >= 13.0f) {
            this.mUsbQuickConnectDialog.getButton(-1).setTextColor(context.getColorStateList(50856160));
            this.mUsbQuickConnectDialog.getButton(-1).setBackgroundResource(50464627);
            this.mUsbQuickConnectDialog.getButton(-1).getPaint().setFontVariationSettings("'wght' 700");
            this.mUsbQuickConnectDialog.getButton(-2).setTextColor(context.getColorStateList(50856163));
            this.mUsbQuickConnectDialog.getButton(-2).getPaint().setFontVariationSettings("'wght' 600");
        }
        this.mUsbQuickConnectDialog.setCanceledOnTouchOutside(true);
        Window window = this.mUsbQuickConnectDialog.getWindow();
        WindowManager.LayoutParams lp = window.getAttributes();
        lp.type = VivoAdspCmdAnchor.VIVO_AUDIO_MM_EVENTTYPE;
        lp.gravity = VivoUsbUtils.IS_TABLET ? 17 : 80;
        window.clearFlags(8);
        window.clearFlags(16);
        lp.privateFlags = 16 | lp.privateFlags;
        window.setAttributes(lp);
        this.mUsbQuickConnectDialog.show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public long getDelayTime() {
        if ((this.mVivoUsbDialog == null || !this.mVivoUsbDialog.isShowing()) && !this.mDialogShow) {
            return 0L;
        }
        long des = DELAY_TIME - (System.currentTimeMillis() - this.mUsbSelectShowTime);
        long desTime = des > 0 ? des : 0L;
        return desTime;
    }

    private Context getSystemUiContext(int display) {
        return ActivityThread.currentActivityThread().getSystemUiContext(display);
    }

    public void updatePortStatus(UsbPortStatus usbPortStatus, UsbPort usbPort) {
        this.mUsbPortStatus = usbPortStatus;
        this.mUsbPort = usbPort;
        this.mVivoUsbVcodeReport.updatePortStatus(usbPortStatus);
        if (!usbPortStatus.isConnected()) {
            setQuickConnectModeExit();
            cancelVivoUsbDialogDelayed(200);
        }
    }

    public void updateHostStatus(Intent intent, boolean isUsbDeviceAttached) {
        this.mVivoUsbVcodeReport.updateHostStatus(intent, isUsbDeviceAttached);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void openDeveloper() {
        Intent intent = new Intent("android.settings.APPLICATION_DEVELOPMENT_SETTINGS");
        intent.addFlags(268468224);
        ResolveInfo resolveInfo = this.mContext.getPackageManager().resolveActivity(intent, 1048576);
        if (resolveInfo != null) {
            ActivityInfo activityInfo = resolveInfo.activityInfo;
            if (activityInfo != null) {
                intent.setPackage(activityInfo.packageName);
            }
            this.mContext.startActivity(intent);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void openAdbTutorial() {
        Intent startOpenAdbTutorialIntent = new Intent(ACTION_START_OPEN_ADB_TUTORIAL);
        startOpenAdbTutorialIntent.putExtra("com.vivo.space.ikey.UNITED_ENTER_EXTRA_CATEGORY", 1);
        startOpenAdbTutorialIntent.putExtra("com.vivo.space.ikey.UNITED_ENTER_EXTRA_STR", "usbdebug");
        startOpenAdbTutorialIntent.setFlags(874512384);
        ResolveInfo resolveInfo = this.mContext.getPackageManager().resolveActivity(startOpenAdbTutorialIntent, 0);
        if (resolveInfo != null) {
            this.mContext.startActivity(startOpenAdbTutorialIntent);
        }
    }

    private PendingIntent getPendingIntent(String action) {
        Intent intent = new Intent(action);
        return PendingIntent.getBroadcast(this.mContext, ADB_NOTIFICATION_ID, intent, 486539264);
    }

    private void registAdbReceiver() {
        IntentFilter adbIntentFilter = new IntentFilter();
        adbIntentFilter.addAction(VIVO_DEVELOPER_NOT_SHOW_NOTIFICATION);
        adbIntentFilter.addAction(VIVO_DEVELOPER_SHOW_NOTIFICATION);
        this.mContext.registerReceiver(new BroadcastReceiver() { // from class: com.android.server.usb.VivoUsbHandlerImpl.12
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context, Intent intent) {
                String action = intent.getAction();
                if (VivoUsbHandlerImpl.VIVO_DEVELOPER_NOT_SHOW_NOTIFICATION.equals(action)) {
                    VivoUsbHandlerImpl.this.cancelVivoAdbNotification();
                    Settings.Global.putInt(VivoUsbHandlerImpl.this.mContext.getContentResolver(), VivoUsbHandlerImpl.VIVO_DEVELOPERMENT_NOTIFICATION_SHOW_TIMES, 5);
                    VivoUsbHandlerImpl.this.openAdbTutorial();
                } else if (VivoUsbHandlerImpl.VIVO_DEVELOPER_SHOW_NOTIFICATION.equals(action)) {
                    VivoUsbHandlerImpl.this.openDeveloper();
                }
            }
        }, adbIntentFilter, 4);
    }

    private final class DeveloperContentObserver extends ContentObserver {
        private final Uri mVivoDeveloperShow;

        public DeveloperContentObserver(Handler handler) {
            super(handler);
            this.mVivoDeveloperShow = Settings.Global.getUriFor(VivoUsbHandlerImpl.VIVO_DEVELOPERMENT_SHOW);
        }

        public void register(ContentResolver contentResolver) {
            contentResolver.registerContentObserver(this.mVivoDeveloperShow, false, this, -1);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) throws Resources.NotFoundException {
            if (this.mVivoDeveloperShow.equals(uri)) {
                boolean isDeveloperShow = Settings.Global.getInt(VivoUsbHandlerImpl.this.mContext.getContentResolver(), VivoUsbHandlerImpl.VIVO_DEVELOPERMENT_SHOW, 0) == 1;
                if (isDeveloperShow) {
                    Settings.Global.putInt(VivoUsbHandlerImpl.this.mContext.getContentResolver(), VivoUsbHandlerImpl.VIVO_DEVELOPERMENT_NOTIFICATION_SHOW_TIMES, 5);
                }
                boolean isAdbEnabled = Settings.Global.getInt(VivoUsbHandlerImpl.this.mContentResolver, "adb_enabled", 0) == 1;
                if (isAdbEnabled) {
                    return;
                }
                if (VivoUsbHandlerImpl.this.mVivoAdbNotificationShown) {
                    VivoUsbHandlerImpl.this.cancelVivoAdbNotification();
                }
                if (VivoUsbHandlerImpl.this.mUsbHandler.mConnected) {
                    VivoUsbHandlerImpl.this.realShowVivoAdbNotification();
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void realShowVivoAdbNotification() throws Resources.NotFoundException {
        PendingIntent pi;
        CharSequence content;
        boolean isDeveloperShow = Settings.Global.getInt(this.mContext.getContentResolver(), VIVO_DEVELOPERMENT_SHOW, 0) == 1;
        int showNum = Settings.Global.getInt(this.mContext.getContentResolver(), VIVO_DEVELOPERMENT_NOTIFICATION_SHOW_TIMES, 0);
        if (!isDeveloperShow && showNum == 5) {
            VSlog.d(TAG, "updateVivoAdbNotification isDeveloperShow： " + isDeveloperShow + ", showNum: " + showNum);
            return;
        }
        int userId = ActivityManager.getCurrentUser();
        UserInfo userInfo = UserManager.get(this.mContext).getUserInfo(userId);
        if (!userInfo.isAdmin()) {
            VSlog.d(TAG, "realShowVivoAdbNotification is not Admin");
            cancelVivoAdbNotification();
            return;
        }
        this.mVivoAdbNotificationShown = true;
        Bundle bundle = new Bundle();
        bundle.putInt("vivo.summaryIconRes", 50465299);
        Intent disableVivoAdbNotificationIntent = new Intent(ACTION_DISABLE_VIVO_ADB_NOTIFICATION);
        PendingIntent disableVivoAdbNotificationPendingIntent = PendingIntent.getBroadcastAsUser(this.mContext, 0, disableVivoAdbNotificationIntent, 50331648, UserHandle.ALL);
        if (VivoUsbUtils.IS_OVERSEAS) {
            Intent startOpenAdbTutorialOverseasIntent = new Intent(ACTION_START_OPEN_ADB_TUTORIAL_OVERSEAS);
            startOpenAdbTutorialOverseasIntent.putExtra("main_title", "更多应用");
            startOpenAdbTutorialOverseasIntent.putExtra("sub_title", "USB连接说明");
            startOpenAdbTutorialOverseasIntent.putExtra("app_name", "usb_debug");
            startOpenAdbTutorialOverseasIntent.setComponent(new ComponentName("com.android.BBKPhoneInstructions", "com.android.BBKPhoneInstructions.SkipReceiver"));
            pi = PendingIntent.getBroadcastAsUser(this.mContext, 0, startOpenAdbTutorialOverseasIntent, 50331648, UserHandle.CURRENT);
        } else if (isDeveloperShow) {
            pi = getPendingIntent(VIVO_DEVELOPER_SHOW_NOTIFICATION);
        } else {
            Settings.Global.putInt(this.mContext.getContentResolver(), VIVO_DEVELOPERMENT_NOTIFICATION_SHOW_TIMES, showNum + 1);
            pi = getPendingIntent(VIVO_DEVELOPER_NOT_SHOW_NOTIFICATION);
        }
        CharSequence title = this.mContext.getResources().getText(51250021);
        if (isDeveloperShow) {
            content = this.mContext.getResources().getText(51249211);
        } else {
            content = this.mContext.getResources().getText(51250020);
        }
        CharSequence tip = this.mContext.getResources().getText(51250022);
        Notification.Builder builder = new Notification.Builder(this.mContext, SystemNotificationChannels.DEVELOPER_IMPORTANT).setSmallIcon(50464275).setWhen(0L).setOngoing(true).setTicker(title).setDefaults(0).setColor(this.mContext.getColor(R.color.system_notification_accent_color)).setContentTitle(title).setContentText(content).setContentIntent(pi).addAction(50465299, tip, disableVivoAdbNotificationPendingIntent).setExtras(bundle).setVisibility(1);
        Notification notification = builder.build();
        VSlog.d(TAG, "updateVivoAdbNotification notifyAsUser");
        this.mNotificationManager.notifyAsUser(null, mVivoAdbNotificationId, notification, UserHandle.ALL);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void cancelVivoAdbNotification() {
        VSlog.d(TAG, "cancel adb notification");
        this.mVivoAdbNotificationShown = false;
        this.mNotificationManager.cancelAsUser(null, mVivoAdbNotificationId, UserHandle.ALL);
    }

    public void logEnableAccessory(boolean enableAccessory, boolean enableAudio) {
        this.mVivoCarNetWorking.logEnableAccessory(enableAccessory, enableAudio);
    }

    public void setCarNetWorkingProperty() {
        this.mVivoCarNetWorking.setCarNetWorkingProperty();
    }

    public boolean isCarNetWorkingMode() {
        return this.mVivoCarNetWorking.isCarNetWorkingMode();
    }

    public boolean isNeedForceRestart() {
        return this.mVivoCarNetWorking.isNeedForceRestart();
    }

    public void setExitCarNetWorkingMode() {
        cancelVivoUsbDialog();
        this.mVivoCarNetWorking.setExitCarNetWorkingMode();
    }

    private void startConnectVehicle() {
        this.mMainHandler.postDelayed(new Runnable() { // from class: com.android.server.usb.VivoUsbHandlerImpl.13
            @Override // java.lang.Runnable
            public void run() {
                VivoUsbHandlerImpl.this.mVivoCarNetWorking.startConnectVehicle();
            }
        }, 500L);
    }

    private boolean hasCarUsbSevice() {
        return this.mVivoCarNetWorking.hasCarUsbSevice();
    }

    public boolean isCarNetWorkingConnect() {
        return this.mVivoCarNetWorking.isCarNetWorkingConnect();
    }

    public void setAccessoryList(String[] accessorys) {
        this.mVivoCarNetWorking.setAccessoryList(accessorys);
    }

    public void onUnlockUser() {
        this.mVivoCarNetWorking.onUnlockUser();
    }

    public boolean supportEnhanceConnection() {
        return this.mVivoCarNetWorking.hasCarUsbSevice() && VivoUsbUtils.SUPPORT_CAR_MTP && getUsbCustomizedFunction() < 0;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void switchPortRole() {
        if (this.mUsbPort != null) {
            int newPowerole = this.mUsbHandler.mSinkPower ? 1 : 2;
            int dataRole = this.mUsbHandler.mSinkPower ? 1 : 2;
            this.mUsbPort.setRoles(newPowerole, this.mUsbPortStatus == null ? 0 : dataRole);
        }
    }

    private PendingIntent createButtonActionPendingIntent(String key, int id) {
        Intent intent = new Intent();
        intent.setAction(key);
        return PendingIntent.getBroadcast(this.mContext, id, intent, 486539264);
    }

    public void setUsbNotificationBuild(Notification.Builder builder, int resId, PendingIntent pendingIntent) throws Resources.NotFoundException {
        if (!VivoUsbUtils.IS_VOS && resId != 17042547) {
            Intent usbIntent = new Intent(ACTION_START_VIVO_USB_DIALOG);
            pendingIntent = PendingIntent.getBroadcastAsUser(this.mContext, 0, usbIntent, 50331648, UserHandle.ALL);
            if (VivoUsbUtils.isNetworkAccess()) {
                Intent usbIntent2 = Intent.makeRestartActivityTask(new ComponentName("com.android.settings", "com.android.settings.deviceinfo.UsbSettings"));
                pendingIntent = PendingIntent.getActivityAsUser(this.mContext, 0, usbIntent2, 33554432, null, UserHandle.CURRENT);
            }
        }
        int powerRole = 0;
        if (this.mUsbHandler.mSupportsAllCombinations && VivoUsbUtils.IS_REVERSE_CHARGING_PRODUCT) {
            if (resId == 17042514) {
                powerRole = 1;
                CharSequence message = this.mContext.getResources().getText(51249946);
                CharSequence title = this.mContext.getResources().getText(51249935);
                builder.addAction(new Notification.Action.Builder((Icon) null, this.mContext.getResources().getText(51249251), createButtonActionPendingIntent("FAN_XIANG_CHONG_DIAN", 1)).build()).setContentTitle(title).setContentText(message);
            } else if (resId == 17042544) {
                powerRole = 2;
                CharSequence message2 = this.mContext.getResources().getText(51249945);
                builder.addAction(new Notification.Action.Builder((Icon) null, this.mContext.getResources().getText(51249250), createButtonActionPendingIntent("TING_ZHI_CHONG_DIAN", 2)).build()).setContentText(message2);
            }
        }
        if (!this.mUsbHandler.mHostConnected || VivoUsbUtils.IS_VOS) {
            builder.setContentIntent(pendingIntent);
        }
        if (!VivoUsbUtils.IS_VOS) {
            Bundle bundle = new Bundle();
            bundle.putInt("vivo.summaryIconRes", 50465299);
            if (powerRole != 0 && Settings.Secure.getInt(this.mContentResolver, "support_custom_notification_always_expand", 1) == 1) {
                bundle.putBoolean("custom_always_expand", true);
            }
            builder.setExtras(bundle);
            builder.setSmallIcon(50465295);
        }
    }

    public void updateUsbStateBroadcastParameter(Intent intent) {
        UsbDeviceManager usbDeviceManager = this.mUsbHandler.mUsbDeviceManager;
        if (UsbDeviceManager.isCarNetWorkingFunction(this.mUsbHandler.mCurrentFunctions)) {
            intent.putExtra("is_connected_whitelist_device", true);
            intent.putExtra("should_start_special_mode", true);
        } else {
            if (VivoUsbUtils.shouldStartMtpServer()) {
                intent.putExtra("is_connected_whitelist_device", true);
                if (this.mVivoCarNetWorking.isBluetoothConnectedToWhitelistDevice()) {
                    intent.putExtra("should_start_special_mode", true);
                    return;
                }
                return;
            }
            intent.putExtra("is_connected_whitelist_device", false);
        }
    }

    public long getVivoUsbCustomFunction(long usbFunctions) {
        if (isPhoneLocked()) {
            VSlog.d(TAG, "Phone locked by carrier, change usbFunctions to: " + usbFunctions);
            usbFunctions = 0;
        }
        long usbCustomizedFunction = getUsbCustomizedFunction();
        if (usbCustomizedFunction >= 0 && usbFunctions != usbCustomizedFunction) {
            VSlog.d(TAG, "Usb function customized, change usbFunctions to: " + usbCustomizedFunction);
            return usbCustomizedFunction;
        }
        return usbFunctions;
    }

    public boolean canSetEnabledFunctions(long usbFunctions) {
        if (usbFunctions == 32 && !isAllowedToSetRndis()) {
            VSlog.d(TAG, "Usb function customized, not allowed to set rndis");
            return false;
        }
        if (!shouldStopSetEnabledFunctions(usbFunctions) || getUsbCustomizedFunction() >= 0) {
            return true;
        }
        UsbDeviceManager usbDeviceManager = this.mUsbHandler.mUsbDeviceManager;
        return UsbDeviceManager.isCarNetWorkingFunction(usbFunctions);
    }

    private boolean shouldStopSetEnabledFunctions(long usbFunctions) {
        if (VivoUsbUtils.isDebugPortFunctions()) {
            if (VivoUsbUtils.IS_EM_AUTHORIZED) {
                if (usbFunctions != 4) {
                    VSlog.d(TAG, "Stop to set enabled functions from debugport to:" + usbFunctions + ", em authorized");
                    return true;
                }
                return false;
            }
            if (usbFunctions == 0) {
                VSlog.d(TAG, "Stop to set enabled functions from debugport to:0");
                return true;
            }
            return false;
        }
        return false;
    }

    private boolean showVivoDialogNew(Context context, String[] functions, String negativeButton, String title, final int outType, final int checked) {
        if (!VivoDialogHelper.isSupportVDialog(context, true)) {
            return false;
        }
        this.mVivoDialogHelper = new VivoDialogHelper();
        this.mVivoDialogHelper.showSingleChoiceDialog(context, -4, title, functions, checked, "", negativeButton, new VivoDialogCallbackDefault() { // from class: com.android.server.usb.VivoUsbHandlerImpl.14
            public void onPositiveButtonClicked() {
            }

            public void onNegativeButtonClicked() {
                VivoUsbHandlerImpl.this.onCancelClick(checked);
            }

            public void onSingleChoiceItemClicked(int pos) {
                VivoUsbHandlerImpl.this.onClickItem(pos, checked);
            }

            public void onDismiss() {
                VivoUsbHandlerImpl.this.mDialogShow = false;
                VivoUsbHandlerImpl.this.onDialogDismiss(checked, outType);
            }

            public void onShow() {
                VivoUsbHandlerImpl.this.mDialogShow = true;
            }

            public WindowManager.LayoutParams modifyWindowParams(WindowManager.LayoutParams attributes) {
                attributes.type = VivoAdspCmdAnchor.VIVO_AUDIO_MM_EVENTTYPE;
                attributes.gravity = VivoUsbUtils.IS_TABLET ? 17 : 80;
                attributes.setTitle("VivoUsbDialog");
                attributes.privateFlags |= 16;
                return attributes;
            }
        });
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onClickItem(int which, int checked) {
        switch (which) {
            case 0:
                this.mVivoUsbVcodeReport.onClickItem(1, checked);
                this.mUsbHandler.mUsbDeviceManager.setCurrentFunctions(0L);
                cancelVivoUsbDialogDelayed(200);
                break;
            case 1:
                this.mVivoUsbVcodeReport.onClickItem(2, checked);
                this.mUsbHandler.mUsbDeviceManager.setCurrentFunctions(16L);
                cancelVivoUsbDialogDelayed(200);
                break;
            case 2:
                this.mVivoUsbVcodeReport.onClickItem(3, checked);
                this.mUsbHandler.mUsbDeviceManager.setCurrentFunctions(4L);
                cancelVivoUsbDialogDelayed(200);
                break;
            case 3:
                this.mVivoUsbVcodeReport.onClickItem(6, checked);
                cancelVivoUsbDialogDelayed(200);
                startConnectVehicle();
                break;
            default:
                cancelVivoUsbDialog();
                break;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onCancelClick(int checked) {
        this.mVivoUsbVcodeReport.onClickItem(4, checked);
        cancelVivoUsbDialog();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onDialogDismiss(int checked, int outType) {
        this.mVivoUsbVcodeReport.onDialogDismiss(checked, outType);
    }
}
