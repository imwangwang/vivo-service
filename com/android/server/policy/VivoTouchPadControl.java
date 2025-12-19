package com.android.server.policy;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.bluetooth.BluetoothAdapter;
import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.Resources;
import android.database.ContentObserver;
import android.graphics.BitmapFactory;
import android.hardware.input.InputManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.InputDevice;
import android.widget.Toast;
import com.android.server.LocalServices;
import com.android.server.display.brightness.VivoLcmBrightnessController;
import com.android.server.input.InputManagerInternal;
import com.android.server.multilandswin.VivoMultiLandsConstants;
import com.vivo.common.utils.VLog;
import java.net.URISyntaxException;

/* loaded from: classes.dex */
public class VivoTouchPadControl {
    private static final String ACTION_TOUCHPAD_DISABLE_NOTIFICATION_CANCEL = "com.android.server.touchpad.ACTION_TOUCHPAD_DISABLE_NOTIFICATION_CANCEL";
    private static final String ACTION_TOUCHPAD_DISABLE_NOTIFICATION_CLICK = "com.android.server.touchpad.ACTION_TOUCHPAD_DISABLE_NOTIFICATION_CLICK";
    private static final String KEY_DISABLE_TRACKPAD_SWITCH = "disable_trackpad_switch";
    public static final String NOTIFCATION_CHANNEL_KEYBOARD = "VIVO_SMART_KEYBOARD";
    public static final int NOTIFICATION_ID_WHEN_DISABLE_TOUCHPAD = 1;
    private static final String TAG = "VivoTouchPadControl";
    private static final int VERSION = 1;
    private Context mContext;
    private Handler mHandler;
    private boolean mDisableTouchPad = false;
    private boolean mDisableTouchPadNotificationShown = false;
    private int mDeviceId = Integer.MIN_VALUE;
    private InputManager.InputDeviceListener inputDeviceListener = new InputManager.InputDeviceListener() { // from class: com.android.server.policy.VivoTouchPadControl.1
        @Override // android.hardware.input.InputManager.InputDeviceListener
        public void onInputDeviceAdded(int deviceId) {
        }

        @Override // android.hardware.input.InputManager.InputDeviceListener
        public void onInputDeviceRemoved(int deviceId) {
            if (VivoTouchPadControl.this.mDisableTouchPadNotificationShown && VivoTouchPadControl.this.mDeviceId == deviceId) {
                VLog.d(VivoTouchPadControl.TAG, "device remove deviceId:" + deviceId);
                VivoTouchPadControl.this.cancelNotification();
            }
        }

        @Override // android.hardware.input.InputManager.InputDeviceListener
        public void onInputDeviceChanged(int deviceId) {
        }
    };
    private BroadcastReceiver mReceiver = new BroadcastReceiver() { // from class: com.android.server.policy.VivoTouchPadControl.2
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) throws URISyntaxException {
            if (VivoTouchPadControl.ACTION_TOUCHPAD_DISABLE_NOTIFICATION_CANCEL.equals(intent.getAction())) {
                VLog.d(VivoTouchPadControl.TAG, "receive notification cancel");
                VivoTouchPadControl.this.cancelNotification();
            } else if (VivoTouchPadControl.ACTION_TOUCHPAD_DISABLE_NOTIFICATION_CLICK.equals(intent.getAction())) {
                VLog.d(VivoTouchPadControl.TAG, "receive notification click");
                VivoTouchPadControl.this.cancelNotification();
                VivoTouchPadControl.this.startActivityWhenNotificationClick();
            }
        }
    };

    public VivoTouchPadControl(Context context, Handler handler) {
        this.mContext = context;
        this.mHandler = handler;
        Settings.Global.putInt(this.mContext.getContentResolver(), "trackpad_version", 1);
        ContentObserver co = new ContentObserver(handler) { // from class: com.android.server.policy.VivoTouchPadControl.3
            @Override // android.database.ContentObserver
            public void onChange(boolean sefChange) {
                VivoTouchPadControl.this.onEnableDisableSettingsChange();
            }
        };
        this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor(KEY_DISABLE_TRACKPAD_SWITCH), false, co, -1);
        onEnableDisableSettingsChange();
    }

    public void systemReady() {
        NotificationChannel smartKeyboardChannel = new NotificationChannel(NOTIFCATION_CHANNEL_KEYBOARD, "vivo Smart keyboard", 4);
        smartKeyboardChannel.setBlockable(true);
        NotificationManager nm = (NotificationManager) this.mContext.getSystemService(NotificationManager.class);
        nm.createNotificationChannel(smartKeyboardChannel);
        InputManager im = (InputManager) this.mContext.getSystemService(InputManager.class);
        im.registerInputDeviceListener(this.inputDeviceListener, this.mHandler);
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction(ACTION_TOUCHPAD_DISABLE_NOTIFICATION_CANCEL);
        intentFilter.addAction(ACTION_TOUCHPAD_DISABLE_NOTIFICATION_CLICK);
        this.mContext.registerReceiver(this.mReceiver, intentFilter, null, this.mHandler, 2);
    }

    public void onUserChange() {
        VLog.d(TAG, "onUserChange");
        this.mHandler.post(new Runnable() { // from class: com.android.server.policy.VivoTouchPadControl.4
            @Override // java.lang.Runnable
            public void run() {
                VivoTouchPadControl.this.cancelNotification();
            }
        });
        onEnableDisableSettingsChange();
    }

    public void onScreenOff() {
        VLog.d(TAG, "onScreenOff");
        this.mHandler.post(new Runnable() { // from class: com.android.server.policy.VivoTouchPadControl.5
            @Override // java.lang.Runnable
            public void run() {
                VivoTouchPadControl.this.cancelNotification();
            }
        });
    }

    public void performShortcut(final String str, final int i) {
        final boolean z = this.mDisableTouchPad;
        this.mHandler.post(new Runnable() { // from class: com.android.server.policy.VivoTouchPadControl.6
            @Override // java.lang.Runnable
            public void run() throws Resources.NotFoundException {
                int fcn_name;
                VivoTouchPadControl.this.showEnableOrDisableToast(z);
                if (VDC_FOR_PAD_J_1.getInstance().isMacMode()) {
                    fcn_name = z ? 47 : 46;
                } else {
                    fcn_name = z ? 13 : 12;
                }
                VDC_FOR_PAD_J_1.getInstance().recordForKeyboardShortcut(fcn_name, str, i);
            }
        });
        Settings.Secure.putIntForUser(this.mContext.getContentResolver(), KEY_DISABLE_TRACKPAD_SWITCH, !this.mDisableTouchPad ? 1 : 0, -2);
        VLog.d(TAG, "performShortcut change state to " + (this.mDisableTouchPad ? VivoMultiLandsConstants.CLIENT_ENABLE : "disable"));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showEnableOrDisableToast(boolean disableTouchpad) throws Resources.NotFoundException {
        String content = this.mContext.getResources().getString(disableTouchpad ? 51250203 : 51250179);
        Toast.makeText(this.mContext, content, 0).show();
    }

    public void triggerGestureWhenTouchPadDisable(final InputDevice inputDevice) {
        VLog.d(TAG, "triggerGestureWhenTouchPadDisable");
        final int deviceId = inputDevice != null ? inputDevice.getId() : Integer.MIN_VALUE;
        this.mHandler.post(new Runnable() { // from class: com.android.server.policy.VivoTouchPadControl.7
            @Override // java.lang.Runnable
            public void run() {
                if (!VivoTouchPadControl.this.mDisableTouchPadNotificationShown) {
                    VivoTouchPadControl.this.showNotification(deviceId, inputDevice != null ? inputDevice.getUniqueId() : null);
                }
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onEnableDisableSettingsChange() {
        ContentResolver cr = this.mContext.getContentResolver();
        this.mDisableTouchPad = Settings.Secure.getIntForUser(cr, KEY_DISABLE_TRACKPAD_SWITCH, 0, -2) == 1;
        VLog.d(TAG, " mDisableTouchPad:" + this.mDisableTouchPad);
        boolean isNeedDisableTouchPad = this.mDisableTouchPad;
        ((InputManagerInternal) LocalServices.getService(InputManagerInternal.class)).updateEnableOrDisableTouchPad(isNeedDisableTouchPad);
        this.mHandler.post(new Runnable() { // from class: com.android.server.policy.VivoTouchPadControl.8
            @Override // java.lang.Runnable
            public void run() {
                VivoTouchPadControl.this.cancelNotification();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showNotification(int deviceId, String uniqueId) {
        String name = null;
        if (!TextUtils.isEmpty(uniqueId)) {
            try {
                name = BluetoothAdapter.getDefaultAdapter().getRemoteDevice(uniqueId.toUpperCase()).getAlias();
            } catch (Exception e) {
                VLog.e(TAG, "get device name cause exception", e);
            }
        } else {
            VLog.d(TAG, "uniqueId is null or emptry id:" + uniqueId);
        }
        if (TextUtils.isEmpty(name)) {
            name = "vivo Smart Keyboard";
        }
        try {
            VLog.d(TAG, "showNotification deviceId:" + deviceId + " uniqueId:" + uniqueId + " name:" + name);
            Intent clickIntent = new Intent(ACTION_TOUCHPAD_DISABLE_NOTIFICATION_CLICK);
            clickIntent.setPackage(this.mContext.getPackageName());
            PendingIntent clickPendingIntent = PendingIntent.getBroadcast(this.mContext, 0, clickIntent, VivoLcmBrightnessController.SCENE_WALLPAPER_BBQ);
            Intent cancelIntent = new Intent(ACTION_TOUCHPAD_DISABLE_NOTIFICATION_CANCEL);
            cancelIntent.setPackage(this.mContext.getPackageName());
            PendingIntent cancelPendingIntent = PendingIntent.getBroadcast(this.mContext, 0, cancelIntent, VivoLcmBrightnessController.SCENE_WALLPAPER_BBQ);
            Resources r = this.mContext.getResources();
            Bundle bundle = new Bundle();
            bundle.putInt("vivo.summaryIconRes", 50465954);
            Notification notification = new Notification.Builder(this.mContext, NOTIFCATION_CHANNEL_KEYBOARD).setContentTitle(r.getString(51250182, name)).setContentText(r.getString(51250180)).setContentIntent(clickPendingIntent).setDeleteIntent(cancelPendingIntent).setSmallIcon(50465954).setLargeIcon(BitmapFactory.decodeResource(r, 50465953)).setExtras(bundle).setAutoCancel(true).build();
            NotificationManager nm = (NotificationManager) this.mContext.getSystemService(NotificationManager.class);
            nm.notifyAsUser(null, 1, notification, UserHandle.CURRENT);
            this.mDisableTouchPadNotificationShown = true;
            this.mDeviceId = deviceId;
            VDC_FOR_PAD_J_1.getInstance().recordShowDisableTouchPadNotification();
        } catch (Exception e2) {
            VLog.d(TAG, "showNotification e:" + e2.toString());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void cancelNotification() {
        if (this.mDisableTouchPadNotificationShown) {
            VLog.d(TAG, "cancelNotification");
            NotificationManager nm = (NotificationManager) this.mContext.getSystemService(NotificationManager.class);
            nm.cancelAsUser(null, 1, UserHandle.CURRENT);
            this.mDisableTouchPadNotificationShown = false;
            this.mDeviceId = Integer.MIN_VALUE;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void startActivityWhenNotificationClick() throws URISyntaxException {
        try {
            String deeplink = Settings.Secure.getStringForUser(this.mContext.getContentResolver(), "smart_keyboard_setting_key_link", -2);
            if (TextUtils.isEmpty(deeplink)) {
                deeplink = "smartkeyboard://com.vivo.smartkeyboard/keyboard?from=system_disable_trackpad_nt&to=SmartKeyboardSettingKey";
            }
            Intent intent = Intent.parseUri(deeplink, 1);
            intent.addFlags(268435456);
            this.mContext.startActivityAsUser(intent, UserHandle.CURRENT);
        } catch (Exception e) {
            VLog.d(TAG, "startActivityWhenNotificationClick e:" + e.toString());
        }
    }
}
