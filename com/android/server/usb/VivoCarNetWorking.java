package com.android.server.usb;

import android.bluetooth.BluetoothDevice;
import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ResolveInfo;
import android.database.ContentObserver;
import android.database.Cursor;
import android.hardware.usb.VivoUsbUtils;
import android.net.Uri;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.os.UserHandle;
import com.android.server.usb.UsbDeviceManager;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoCarNetWorking {
    private static final String CAR_CLASS_NAME = "com.vivo.car.networking.base.monitor.CarUsbService";
    private static final String CAR_PKG_NAME = "com.vivo.car.networking";
    public static final String QUERY_WHITELIST_KEYWORDS_URL = "content://com.vivo.car.networking.bluetoothWhiteList/bluetooth_whitelist";
    private static final String TAG = "VivoCarNetWorking";
    private ContentResolver mContentResolver;
    private Context mContext;
    private UsbDeviceManager.UsbHandler mUsbHandler;
    private String mVserialNo;
    public List<String> mBluetoothDevices = Collections.synchronizedList(new LinkedList());
    public List<String> mWhitelistKeywords = Collections.synchronizedList(new LinkedList());
    public boolean mBluetoothConnectedToWhitelistDevice = false;
    private String mSerialNo = getSystemProperty("ro.serialno", "");
    private List<String> mAccessorys = new ArrayList();
    private String[] mAccessoryArray = {"Carbit", "Baidu", "ICCOA", "SDL", "Neusoft_CHERY_ZYHL"};

    public VivoCarNetWorking(Context context, UsbDeviceManager.UsbHandler handler) {
        this.mContext = context;
        this.mUsbHandler = handler;
        this.mContentResolver = context.getContentResolver();
        registerWhitelistKeywordsObserver();
        registerBluetoothReceiver();
    }

    public void logEnableAccessory(boolean enableAccessory, boolean enableAudio) {
        if (!enableAccessory && !enableAudio) {
            VSlog.d(TAG, "enableAccessory and enableAudio false");
        }
    }

    public void setCarNetWorkingProperty() {
        try {
            if (this.mBluetoothConnectedToWhitelistDevice) {
                String newVSerialNo = generateNewVserialNo(this.mSerialNo);
                VSlog.d(TAG, "Setting vserialno to: " + newVSerialNo);
                setSystemProperty("sys.usb.vserialno", newVSerialNo);
                setSystemProperty("sys.usb.vcar.mode", "1");
                if (!waitForVserialNoState(newVSerialNo)) {
                    VSlog.e(TAG, "Failed to set vserialno to " + newVSerialNo);
                }
                return;
            }
            if (!"".equals(this.mVserialNo) && !this.mSerialNo.equals(this.mVserialNo)) {
                VSlog.d(TAG, "Restoring vserialno to: " + this.mSerialNo);
                setSystemProperty("sys.usb.vserialno", this.mSerialNo);
                setSystemProperty("sys.usb.vcar.mode", "0");
                if (!waitForVserialNoState(this.mSerialNo)) {
                    VSlog.e(TAG, "Failed to set vserialno to " + this.mSerialNo);
                }
            }
        } catch (Exception e) {
            VSlog.e(TAG, "Exception in changing vserialno: ", e);
        }
    }

    public boolean isCarNetWorkingMode() {
        return "1".equals(getSystemProperty("debug.epm.carnetworking", "0"));
    }

    public boolean isBluetoothConnectedToWhitelistDevice() {
        return this.mBluetoothConnectedToWhitelistDevice;
    }

    public boolean isNeedForceRestart() {
        if (this.mBluetoothConnectedToWhitelistDevice) {
            return true;
        }
        this.mVserialNo = getSystemProperty("sys.usb.vserialno.state", "");
        return ("".equals(this.mVserialNo) || this.mVserialNo.equals(this.mSerialNo)) ? false : true;
    }

    public void setExitCarNetWorkingMode() {
        if ("1".equals(SystemProperties.get("debug.epm.carnetworking", "0"))) {
            try {
                SystemProperties.set("debug.epm.carnetworking", "0");
            } catch (Exception e) {
                VSlog.e(TAG, "Exception in set debug.epm.carnetworking property", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public List<String> getWhitelistKeywords() {
        List<String> whitelistKeywords = new LinkedList<>();
        Cursor cursor = this.mContentResolver.query(Uri.parse(QUERY_WHITELIST_KEYWORDS_URL), null, null, null, null);
        try {
            try {
            } catch (Exception e) {
                VSlog.e(TAG, "Exception in query whitelist keywords:", e);
                if (cursor != null) {
                }
            }
            if (cursor == null) {
                VSlog.e(TAG, "Whitelist keywords cursor is null");
                return whitelistKeywords;
            }
            cursor.moveToPosition(-1);
            while (cursor.moveToNext()) {
                String whitelistKeyword = cursor.getString(0);
                whitelistKeywords.add(whitelistKeyword);
            }
            if (cursor != null) {
                cursor.close();
            }
            VSlog.d(TAG, "mWhitelistKeywords: " + whitelistKeywords);
            return whitelistKeywords;
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
    }

    private void registerWhitelistKeywordsObserver() {
        ContentObserver whitelistKeywordsContentObserver = new ContentObserver(null) { // from class: com.android.server.usb.VivoCarNetWorking.1
            @Override // android.database.ContentObserver
            public void onChange(boolean selfChange) {
                VSlog.d(VivoCarNetWorking.TAG, "Whitelist keywords changeed!");
                VivoCarNetWorking.this.mWhitelistKeywords = VivoCarNetWorking.this.getWhitelistKeywords();
                VivoCarNetWorking.this.updateBluetoothConnectedToWhitelistDevice();
            }
        };
        this.mContentResolver.registerContentObserver(Uri.parse(QUERY_WHITELIST_KEYWORDS_URL), false, whitelistKeywordsContentObserver);
    }

    private void registerBluetoothReceiver() {
        BroadcastReceiver bluetoothReceiver = new BroadcastReceiver() { // from class: com.android.server.usb.VivoCarNetWorking.2
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context, Intent intent) {
                String connectedDeviceName;
                String action = intent.getAction();
                if (action == null) {
                    return;
                }
                VSlog.d(VivoCarNetWorking.TAG, "bluetooth receiver receive action:" + action);
                if (action.equals("android.bluetooth.device.action.ACL_CONNECTED")) {
                    BluetoothDevice connectedDevice = (BluetoothDevice) intent.getParcelableExtra("android.bluetooth.device.extra.DEVICE");
                    if (connectedDevice != null && (connectedDeviceName = connectedDevice.getName()) != null) {
                        VivoCarNetWorking.this.mBluetoothDevices.add(connectedDeviceName);
                    }
                } else if (action.equals("android.bluetooth.device.action.ACL_DISCONNECTED")) {
                    BluetoothDevice disconnectedDevice = (BluetoothDevice) intent.getParcelableExtra("android.bluetooth.device.extra.DEVICE");
                    if (disconnectedDevice != null) {
                        VivoCarNetWorking.this.mBluetoothDevices.remove(disconnectedDevice.getName());
                    }
                } else if (action.equals("android.bluetooth.adapter.action.STATE_CHANGED")) {
                    int state = intent.getIntExtra("android.bluetooth.adapter.extra.STATE", Integer.MIN_VALUE);
                    VSlog.d(VivoCarNetWorking.TAG, "STATE_CHANGED: " + state);
                    if (state == 10) {
                        VivoCarNetWorking.this.mBluetoothDevices.clear();
                    }
                }
                VivoCarNetWorking.this.updateBluetoothConnectedToWhitelistDevice();
            }
        };
        this.mContext.registerReceiver(bluetoothReceiver, new IntentFilter("android.bluetooth.device.action.ACL_CONNECTED"));
        this.mContext.registerReceiver(bluetoothReceiver, new IntentFilter("android.bluetooth.device.action.ACL_DISCONNECTED"));
        this.mContext.registerReceiver(bluetoothReceiver, new IntentFilter("android.bluetooth.adapter.action.STATE_CHANGED"));
    }

    public void updateBluetoothConnectedToWhitelistDevice() {
        for (String bluetoothDevice : this.mBluetoothDevices) {
            for (String whitelistKeyword : this.mWhitelistKeywords) {
                if (bluetoothDevice.contains(whitelistKeyword)) {
                    VSlog.d(TAG, "update mBluetoothConnectedToWhitelistDevice: true");
                    this.mBluetoothConnectedToWhitelistDevice = true;
                    return;
                }
            }
        }
        VSlog.d(TAG, "update mBluetoothConnectedToWhitelistDevice: false");
        this.mBluetoothConnectedToWhitelistDevice = false;
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r1v1 */
    /* JADX WARN: Type inference failed for: r1v6 */
    /* JADX WARN: Type inference failed for: r1v7 */
    private String generateNewVserialNo(String str) {
        int i;
        char c;
        char[] charArray = str.toCharArray();
        boolean z = VivoUsbUtils.NEED_NEW_VSERIAL_RULE;
        int length = charArray.length;
        int i2 = 0;
        ?? r1 = z;
        while (i2 < length && charArray[i2] == '0') {
            i2++;
            r1 = (r1 == true ? 1 : 0) + 1;
        }
        int length2 = r1;
        if (r1 > charArray.length - 1) {
            length2 = VivoUsbUtils.NEED_NEW_VSERIAL_RULE ? 0 : charArray.length - 1;
        }
        char c2 = charArray[length2];
        if (c2 >= '0' && c2 <= '9') {
            i = c2 - '0';
        } else {
            i = (c2 - 'a') + 10;
        }
        int i3 = i ^ 1;
        if (i3 >= 0 && i3 <= 9) {
            c = (char) (i3 + 48);
        } else {
            c = (char) ((i3 - 10) + 97);
        }
        charArray[length2] = c;
        return new String(charArray);
    }

    private boolean waitForVserialNoState(String newVSerialNo) {
        String value = "";
        for (int i = 0; i < 20; i++) {
            value = getSystemProperty("sys.usb.vserialno.state", "");
            if (newVSerialNo.equals(value)) {
                return true;
            }
            SystemClock.sleep(50L);
        }
        VSlog.e(TAG, "waitForVserialNoState(" + newVSerialNo + ") FAILED: got " + value);
        return false;
    }

    public void onUnlockUser() {
        updateWhitelistDeviceAfterGetWhitelist();
        if (this.mBluetoothConnectedToWhitelistDevice) {
            resetCurrentFunctions();
        }
    }

    private void updateWhitelistDeviceAfterGetWhitelist() {
        this.mWhitelistKeywords = getWhitelistKeywords();
        if (this.mWhitelistKeywords.size() > 0 && this.mBluetoothDevices.size() > 0) {
            updateBluetoothConnectedToWhitelistDevice();
        }
    }

    private void resetCurrentFunctions() {
        this.mUsbHandler.mUsbDeviceManager.setCurrentFunctions(this.mUsbHandler.mCurrentFunctions);
    }

    public void startConnectVehicle() {
        Intent intent = new Intent();
        intent.setClassName(CAR_PKG_NAME, CAR_CLASS_NAME);
        this.mContext.startServiceAsUser(intent, UserHandle.CURRENT);
    }

    public boolean isCarNetWorkingConnect() {
        if (this.mUsbHandler.mCurrentAccessory != null) {
            String manufacturer = this.mUsbHandler.mCurrentAccessory.getManufacturer();
            for (int i = 0; i < this.mAccessoryArray.length; i++) {
                if (this.mAccessoryArray[i].equals(manufacturer)) {
                    return true;
                }
            }
            if (this.mAccessorys.size() > 0) {
                return this.mAccessorys.contains(manufacturer);
            }
            return false;
        }
        return false;
    }

    public boolean hasCarUsbSevice() {
        Intent intent = new Intent();
        intent.setClassName(CAR_PKG_NAME, CAR_CLASS_NAME);
        ResolveInfo resolveInfo = this.mContext.getPackageManager().resolveService(intent, 786432);
        return resolveInfo != null;
    }

    public void setAccessoryList(String[] accessorys) {
        if (accessorys != null) {
            this.mAccessorys.clear();
            for (String str : accessorys) {
                this.mAccessorys.add(str);
            }
        }
    }

    private void setSystemProperty(String prop, String val) {
        SystemProperties.set(prop, val);
    }

    private String getSystemProperty(String prop, String def) {
        return SystemProperties.get(prop, def);
    }
}
