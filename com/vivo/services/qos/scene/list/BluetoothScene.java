package com.vivo.services.qos.scene.list;

import android.bluetooth.BluetoothDevice;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.text.TextUtils;
import android.util.ArraySet;
import com.vivo.services.qos.QoSCoreThread;
import com.vivo.services.qos.scene.BaseScene;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.Iterator;
import java.util.concurrent.atomic.AtomicBoolean;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class BluetoothScene extends BaseScene {
    public static final String ACTION_VIVO_BT_SPEED_UP = "android.bluetooth.vivo.service.action.speeding";
    public static final String BT_ACTION = "bt_action";
    public static final String BT_PARAMS = "bt_params";
    private boolean isBluetoothBaseScan;
    private boolean isBluetoothOpen;
    private int mCurrentScreenState;
    private final BluetoothReceiver mReceiver;
    private static final ArraySet<String> sBluetoothDevices = new ArraySet<>();
    private static final AtomicBoolean sBlueToothConnect = new AtomicBoolean();

    public BluetoothScene(int i, String str, Context context) {
        super(i, str, context);
        this.mReceiver = new BluetoothReceiver();
        this.isBluetoothOpen = false;
        this.isBluetoothBaseScan = false;
        this.mCurrentScreenState = -1;
        setScheduler(new H(QoSCoreThread.getInstance().getLooper()));
    }

    @Override // com.vivo.services.qos.scene.BaseScene
    protected void active() {
        try {
            registerReceiver();
        } catch (Exception e) {
            VSlog.e(this.TAG, "register bluetooth receiver failed!!!", e);
        }
    }

    @Override // com.vivo.services.qos.scene.BaseScene
    protected void inactive() {
        try {
            unRegisterReceiver();
        } catch (Exception e) {
            VSlog.e(this.TAG, "unRegister bluetooth receiver failed!!!", e);
        }
    }

    @Override // com.vivo.services.qos.scene.BaseScene
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        if (pw != null) {
            pw.println("Bluetooth Scene Information:");
            pw.println();
            synchronized (sBluetoothDevices) {
                pw.println("BluetoothConnected:" + sBluetoothDevices);
                if (!sBluetoothDevices.isEmpty()) {
                    pw.println();
                    pw.println("Connected Devices:");
                    pw.println();
                    Iterator<String> it = sBluetoothDevices.iterator();
                    while (it.hasNext()) {
                        String device = it.next();
                        pw.println(device);
                    }
                }
            }
            pw.println();
        }
    }

    private void registerReceiver() {
        IntentFilter filter = new IntentFilter();
        filter.addAction("android.bluetooth.device.action.ACL_DISCONNECTED");
        filter.addAction("android.bluetooth.device.action.ACL_CONNECTED");
        filter.addAction("android.bluetooth.adapter.action.BLE_STATE_CHANGED");
        filter.addAction(ACTION_VIVO_BT_SPEED_UP);
        this.mContext.registerReceiver(this.mReceiver, filter, 2);
    }

    private void unRegisterReceiver() {
        this.mContext.unregisterReceiver(this.mReceiver);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String stateToString(int state) {
        switch (state) {
            case 10:
                return "OFF";
            case 11:
                return "TURNING_ON";
            case 12:
                return "ON";
            case 13:
                return "TURNING_OFF";
            default:
                return "unKnown";
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateBluetoothState() {
        synchronized (sBluetoothDevices) {
            boolean connected = !sBluetoothDevices.isEmpty();
            if (sBlueToothConnect.get() != connected) {
                sBlueToothConnect.set(connected);
                if (connected && this.mScheduler.hasMessages(1)) {
                    this.mScheduler.removeMessages(1);
                }
                sendStates(connected, null);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendStates(boolean begin, String reason) {
        onSceneChangeNotify(-1, -1, begin, -1, -1, -1, null, null, null, -1, reason, -1L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    class BluetoothReceiver extends BroadcastReceiver {
        private BluetoothReceiver() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, final Intent intent) {
            if (intent == null) {
                return;
            }
            BluetoothScene.this.mScheduler.post(new Runnable() { // from class: com.vivo.services.qos.scene.list.BluetoothScene$BluetoothReceiver$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onReceive$0(intent, intent);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onReceive$0(Intent finalIntent, Intent intent) {
            String action = finalIntent.getAction();
            if ("android.bluetooth.device.action.ACL_CONNECTED".equals(action)) {
                BluetoothDevice device = (BluetoothDevice) intent.getParcelableExtra("android.bluetooth.device.extra.DEVICE");
                String name = device != null ? device.getName() : "";
                VSlog.i(BluetoothScene.this.TAG, "BluetoothReceiver action:" + action + ", deviceName:" + name);
                synchronized (BluetoothScene.sBluetoothDevices) {
                    BluetoothScene.sBluetoothDevices.add(name);
                }
            } else if ("android.bluetooth.device.action.ACL_DISCONNECTED".equals(action)) {
                BluetoothDevice device2 = (BluetoothDevice) intent.getParcelableExtra("android.bluetooth.device.extra.DEVICE");
                String name2 = device2 != null ? device2.getName() : "";
                VSlog.i(BluetoothScene.this.TAG, "BluetoothReceiver action:" + action + ", deviceName:" + name2);
                synchronized (BluetoothScene.sBluetoothDevices) {
                    BluetoothScene.sBluetoothDevices.remove(name2);
                }
            } else if ("android.bluetooth.adapter.action.BLE_STATE_CHANGED".equals(action)) {
                int state = intent.getIntExtra("android.bluetooth.adapter.extra.STATE", Integer.MIN_VALUE);
                VSlog.i(BluetoothScene.this.TAG, "BluetoothReceiver action:" + action + ", state:" + BluetoothScene.this.stateToString(state));
                if (state == 10) {
                    synchronized (BluetoothScene.sBluetoothDevices) {
                        BluetoothScene.sBluetoothDevices.clear();
                    }
                    BluetoothScene.this.sendStates(false, BluetoothScene.this.stateToString(state));
                    BluetoothScene.this.isBluetoothOpen = false;
                } else if (state == 12) {
                    BluetoothScene.this.sendStates(true, BluetoothScene.this.stateToString(state));
                    BluetoothScene.this.isBluetoothOpen = true;
                }
            } else if (BluetoothScene.ACTION_VIVO_BT_SPEED_UP.equals(action)) {
                String btAction = intent.getStringExtra(BluetoothScene.BT_ACTION);
                String callPackage = intent.getStringExtra(BluetoothScene.BT_PARAMS);
                VSlog.i(BluetoothScene.this.TAG, "BluetoothReceiver action:" + action + ", btAction:" + btAction + " callPackage:" + callPackage);
                if (TextUtils.equals(btAction, "scan") && BluetoothScene.this.mCurrentScreenState == 2) {
                    BluetoothScene.this.handleBluetoothBaseScan(true);
                    return;
                }
            }
            BluetoothScene.this.updateBluetoothState();
        }
    }

    public void notifyScreenState(int screenState) {
        this.mCurrentScreenState = screenState;
        if (this.isBluetoothOpen) {
            handleBluetoothBaseScan(screenState == 2);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleBluetoothBaseScan(boolean begin) {
        if (!this.isBluetoothBaseScan && !begin) {
            VSlog.i(this.TAG, "handleBluetoothBaseScan not need cancel");
            return;
        }
        if (sBluetoothDevices.isEmpty()) {
            VSlog.i(this.TAG, "handleBluetoothBaseScan begin:" + begin);
            if (this.mScheduler.hasMessages(1)) {
                this.mScheduler.removeMessages(1);
            }
            sendStates(begin, null);
            this.isBluetoothBaseScan = begin;
            if (begin) {
                this.mScheduler.sendEmptyMessageDelayed(1, 3000L);
            }
        }
    }

    private class H extends Handler {
        private static final int MSG_BLUETOOTH_BASE_SCAN = 1;

        private H(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    BluetoothScene.this.sendStates(false, null);
                    BluetoothScene.this.isBluetoothBaseScan = false;
                    break;
            }
        }
    }
}
