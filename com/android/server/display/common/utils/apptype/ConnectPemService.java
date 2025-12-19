package com.android.server.display.common.utils.apptype;

import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.ServiceConnection;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Parcel;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.vivo.services.proxy.ProxyConfigs;
import java.util.ArrayList;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class ConnectPemService {
    private static final int MSG_CONNECT_PEM = 2;
    private static final int MSG_REGISTER_BROADCAST = 1;
    private static final String TAG = "ConnectPemService";
    private Context mContext;
    private Handler mHandler;
    private IBinder mRemote;
    private boolean mConnectedPem = false;
    private final BroadcastReceiver mBroadcastReceiver = new ConnectPemReceiver();
    private PemServiceConnection mPemServiceConnection = new PemServiceConnection();

    public ConnectPemService(Context context, Looper looper) {
        this.mContext = context;
        this.mHandler = new ConnectPemHandler(looper);
        this.mHandler.sendEmptyMessageDelayed(1, VivoNetEvolve.RETRY_INTERVAL_UNIT);
    }

    private class ConnectPemHandler extends Handler {
        public ConnectPemHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    ConnectPemService.this.registerBroadCast();
                    break;
                case 2:
                    ConnectPemService.this.connectPem();
                    break;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void registerBroadCast() {
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction("com.vivo.pem.pstart");
        intentFilter.addAction("android.intent.action.LOCKED_BOOT_COMPLETED");
        this.mContext.registerReceiver(this.mBroadcastReceiver, intentFilter, 2);
    }

    private final class ConnectPemReceiver extends BroadcastReceiver {
        private ConnectPemReceiver() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            if (intent == null) {
                return;
            }
            String action = intent.getAction();
            if (ConnectPemService.this.mConnectedPem) {
                return;
            }
            if ("com.vivo.pem.pstart".equals(action) || "android.intent.action.LOCKED_BOOT_COMPLETED".equals(action)) {
                ConnectPemService.this.mHandler.sendEmptyMessageDelayed(2, 100L);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void connectPem() {
        Intent intent = new Intent("com.vivo.pem.PemService");
        intent.setPackage(ProxyConfigs.CTRL_MODULE_PEM);
        try {
            this.mConnectedPem = this.mContext.bindService(intent, this.mPemServiceConnection, 1);
            VSlog.d(TAG, "connect pem, result = " + this.mConnectedPem);
        } catch (Exception e) {
            VSlog.e(TAG, "bindService Exception = " + e);
            this.mConnectedPem = false;
        }
        if (!this.mConnectedPem) {
            this.mHandler.sendEmptyMessageDelayed(2, 10000L);
        }
    }

    public ArrayList<Integer> getSingleAppType(int uid) {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        ArrayList<Integer> tempArray = new ArrayList<>();
        try {
            try {
                data.writeInterfaceToken("com.vivo.pem.IPemr");
                data.writeInt(uid);
                this.mRemote.transact(15, data, reply, 0);
                reply.readException();
                int resultId = reply.readInt();
                int type = reply.readInt();
                int suptype = reply.readInt();
                tempArray.add(0, Integer.valueOf(type));
                tempArray.add(1, Integer.valueOf(suptype));
                VSlog.d(TAG, "getSingleAppType, uid = " + uid + ", result = " + resultId + ",type = " + type + ",suptype = " + suptype);
                int[] subtype = reply.createIntArray();
                for (int i = 0; i < subtype.length; i++) {
                    VSlog.d(TAG, "getSingleAppType uid = " + uid + ", subtype[" + i + "] = " + subtype[i]);
                    tempArray.add(i + 2, Integer.valueOf(subtype[i]));
                }
            } catch (Exception e) {
                VSlog.e(TAG, "getSingleAppType " + e);
            }
            return tempArray;
        } finally {
            reply.recycle();
            data.recycle();
        }
    }

    public ArrayList<ArrayList<Integer>> getAllAppType() throws Throwable {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        ArrayList<ArrayList<Integer>> result = new ArrayList<>();
        try {
            try {
                data.writeInterfaceToken("com.vivo.pem.IPemr");
                data.writeInt(-1);
            } catch (Exception e) {
                e = e;
            } catch (Throwable th) {
                th = th;
                reply.recycle();
                data.recycle();
                throw th;
            }
            try {
                int i = 0;
                this.mRemote.transact(15, data, reply, 0);
                reply.readException();
                int size = reply.readInt();
                VSlog.d(TAG, "getAllAppType size = " + size);
                int index = 0;
                int i2 = 0;
                while (i2 < size) {
                    int uid = reply.readInt();
                    int type = reply.readInt();
                    int suptype = reply.readInt();
                    ArrayList<Integer> tempArray = new ArrayList<>();
                    tempArray.add(i, Integer.valueOf(uid));
                    tempArray.add(1, Integer.valueOf(type));
                    tempArray.add(2, Integer.valueOf(suptype));
                    int[] subtype = reply.createIntArray();
                    if (subtype != null) {
                        for (int j = 0; j < subtype.length; j++) {
                            tempArray.add(j + 3, Integer.valueOf(subtype[j]));
                        }
                        result.add(index, tempArray);
                        index++;
                    }
                    i2++;
                    i = 0;
                }
            } catch (Exception e2) {
                e = e2;
                VSlog.e(TAG, "getAllAppType " + e);
                reply.recycle();
                data.recycle();
                return result;
            }
            reply.recycle();
            data.recycle();
            return result;
        } catch (Throwable th2) {
            th = th2;
            reply.recycle();
            data.recycle();
            throw th;
        }
    }

    private class PemServiceConnection implements ServiceConnection {
        private PemServiceConnection() {
        }

        @Override // android.content.ServiceConnection
        public void onServiceConnected(ComponentName name, IBinder service) {
            ConnectPemService.this.mRemote = service;
            VSlog.d(ConnectPemService.TAG, "onServiceConnected!");
        }

        @Override // android.content.ServiceConnection
        public void onServiceDisconnected(ComponentName name) {
            VSlog.d(ConnectPemService.TAG, "onServiceDisconnected!");
            ConnectPemService.this.mConnectedPem = false;
            ConnectPemService.this.mRemote = null;
        }
    }
}
