package com.android.server.am.frozen.policy;

import android.netboosterd.IFreezeNetCtrl;
import android.netboosterd.IFreezeNetCtrlUnsolicitedEventListener;
import android.netboosterd.INetBoosterd;
import android.netboosterd.TcpInfoParcel;
import android.os.IBinder;
import android.os.RemoteException;
import com.android.server.am.frozen.state.SystemState;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class FreezeNetCtrl1 implements FreezeNetCtrlInterface {
    private static final String TAG = FrozenImApp.class.getSimpleName();
    private FrozenImApp mForzenImApp;
    private IFreezeNetCtrl mFreezeNetCtrl;
    private INetBoosterd mNetBoosterd;
    private IBinder.DeathRecipient mDeathRecipient = new IBinder.DeathRecipient() { // from class: com.android.server.am.frozen.policy.FreezeNetCtrl1.1
        @Override // android.os.IBinder.DeathRecipient
        public void binderDied() {
            FreezeNetCtrl1.this.mForzenImApp.binderDiedCallback();
        }
    };
    private IFreezeNetCtrlUnsolicitedEventListener mNetEventListener = new IFreezeNetCtrlUnsolicitedEventListener.Stub() { // from class: com.android.server.am.frozen.policy.FreezeNetCtrl1.2
        @Override // android.netboosterd.IFreezeNetCtrlUnsolicitedEventListener
        public void onRegistered() {
            if (SystemState.DEBUG) {
                VSlog.i(FreezeNetCtrl1.TAG, "IFreezeNetCtrlUnsolicitedEventListener onRegistered");
            }
            FreezeNetCtrl1.this.mForzenImApp.setNetBoosterLive(true);
        }

        @Override // android.netboosterd.IFreezeNetCtrlUnsolicitedEventListener
        public void onNetPacketInput(int uid, int flag, TcpInfoParcel tcpInfoParcel) {
            if (SystemState.DEBUG) {
                VSlog.i(FreezeNetCtrl1.TAG, "onNetPacketInput uid " + uid + ", flag " + flag + ", " + tcpInfoParcel);
            }
            FreezeNetCtrl1.this.mForzenImApp.onTcpPacketInputCallback(tcpInfoParcel.uid);
        }

        @Override // android.netboosterd.IFreezeNetCtrlUnsolicitedEventListener
        public void onHbDiscover(int uid, TcpInfoParcel tcpInfoParcel) {
            if (SystemState.DEBUG) {
                VSlog.i(FreezeNetCtrl1.TAG, "onHbDiscover " + tcpInfoParcel);
            }
        }

        @Override // android.netboosterd.IFreezeNetCtrlUnsolicitedEventListener
        public void onHbDisconnect(int uid, TcpInfoParcel tcpInfoParcel) {
            if (SystemState.DEBUG) {
                VSlog.i(FreezeNetCtrl1.TAG, "onHbDisconnect " + tcpInfoParcel);
            }
        }

        @Override // android.netboosterd.IFreezeNetCtrlUnsolicitedEventListener
        public void onHbRefresh(int uid, TcpInfoParcel tcpInfoParcel) {
            if (SystemState.DEBUG) {
                VSlog.i(FreezeNetCtrl1.TAG, "onHbRefresh " + tcpInfoParcel);
            }
        }

        @Override // android.netboosterd.IFreezeNetCtrlUnsolicitedEventListener
        public void onSockError(int errReason, TcpInfoParcel tcpInfoParcel) {
            if (SystemState.DEBUG) {
                VSlog.i(FreezeNetCtrl1.TAG, "onSockError errReason " + errReason + ", " + tcpInfoParcel);
            }
            if (tcpInfoParcel == null) {
                return;
            }
            FreezeNetCtrl1.this.mForzenImApp.onTcpErrorCallback(tcpInfoParcel.uid, errReason);
        }

        @Override // android.netboosterd.IFreezeNetCtrlUnsolicitedEventListener
        public void onTcpConnect(TcpInfoParcel tcpInfoParcel) {
            if (SystemState.DEBUG) {
                VSlog.i(FreezeNetCtrl1.TAG, "onTcpConnect " + tcpInfoParcel);
            }
            if (tcpInfoParcel == null) {
                return;
            }
            TcpInfo tcpInfo = FreezeNetCtrl1.this.getTcpInfo(tcpInfoParcel);
            FreezeNetCtrl1.this.mForzenImApp.onTcpConnectCallback(tcpInfo);
        }

        @Override // android.netboosterd.IFreezeNetCtrlUnsolicitedEventListener
        public void onTcpDisConnect(TcpInfoParcel tcpInfoParcel) {
            if (SystemState.DEBUG) {
                VSlog.i(FreezeNetCtrl1.TAG, "onTcpDisConnect " + tcpInfoParcel);
            }
            if (tcpInfoParcel == null) {
                return;
            }
            TcpInfo tcpInfo = FreezeNetCtrl1.this.getTcpInfo(tcpInfoParcel);
            FreezeNetCtrl1.this.mForzenImApp.onTcpDisConnectCallback(tcpInfo);
        }
    };

    public FreezeNetCtrl1(FrozenImApp frozenImApp, INetBoosterd netBoosterd) {
        this.mForzenImApp = frozenImApp;
        this.mNetBoosterd = netBoosterd;
        if (this.mNetBoosterd != null) {
            try {
                this.mFreezeNetCtrl = IFreezeNetCtrl.Stub.asInterface(this.mNetBoosterd.getFreezeNetCtrl());
            } catch (Exception e) {
                VSlog.e(TAG, "netBoosterd getFreezeNetCtrl failed : " + e);
            }
        }
    }

    @Override // com.android.server.am.frozen.policy.FreezeNetCtrlInterface
    public void registerUnsolicitedEventListener() throws RemoteException {
        if (this.mFreezeNetCtrl != null) {
            try {
                this.mFreezeNetCtrl.registerUnsolicitedEventListener(this.mNetEventListener);
                this.mFreezeNetCtrl.asBinder().linkToDeath(this.mDeathRecipient, 0);
            } catch (RemoteException e) {
                VSlog.e(TAG, "registerUnsolicitedEventListener failed : " + e);
            }
        }
    }

    @Override // com.android.server.am.frozen.policy.FreezeNetCtrlInterface
    public void unregisterUnsolicitedEventListener() {
        if (this.mFreezeNetCtrl != null) {
            try {
                this.mFreezeNetCtrl.unregisterUnsolicitedEventListener(this.mNetEventListener);
            } catch (RemoteException e) {
                VSlog.e(TAG, "unregisterUnsolicitedEventListener failed : " + e);
            }
        }
    }

    @Override // com.android.server.am.frozen.policy.FreezeNetCtrlInterface
    public void startTrackerUid(int uid) {
        if (this.mFreezeNetCtrl != null) {
            try {
                this.mFreezeNetCtrl.startTrackerUid(uid);
            } catch (Exception e) {
                VSlog.e(TAG, "startTrackerUid error : " + e);
            }
        }
    }

    @Override // com.android.server.am.frozen.policy.FreezeNetCtrlInterface
    public void stopTrackerUid(int uid) {
        if (this.mFreezeNetCtrl != null) {
            try {
                this.mFreezeNetCtrl.stopTrackerUid(uid);
            } catch (Exception e) {
                VSlog.e(TAG, "stopTrackerUid error : " + e);
            }
        }
    }

    @Override // com.android.server.am.frozen.policy.FreezeNetCtrlInterface
    public void setUidFreezeState(int uid, boolean frozen) {
        if (this.mFreezeNetCtrl != null) {
            try {
                this.mFreezeNetCtrl.setProcessFreezeState(uid, frozen);
            } catch (Exception e) {
                VSlog.e(TAG, "setUidFreezeState error : " + e);
            }
        }
    }

    @Override // com.android.server.am.frozen.policy.FreezeNetCtrlInterface
    public void setNatInfo(int second) {
        if (this.mFreezeNetCtrl != null) {
            try {
                this.mFreezeNetCtrl.setNatInfo(second);
            } catch (Exception e) {
                VSlog.e(TAG, "setNatInfo error : " + e);
            }
        }
    }

    @Override // com.android.server.am.frozen.policy.FreezeNetCtrlInterface
    public void destroySocket(int uid, int pid) {
        if (this.mFreezeNetCtrl != null) {
            try {
                this.mFreezeNetCtrl.destroySocket(uid, pid);
            } catch (Exception e) {
                VSlog.e(TAG, "destroySocket error : " + e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public TcpInfo getTcpInfo(TcpInfoParcel tcpInfoParcel) {
        if (tcpInfoParcel == null) {
            return null;
        }
        return new TcpInfo(tcpInfoParcel.uid, tcpInfoParcel.pid, tcpInfoParcel.family, tcpInfoParcel.sport, tcpInfoParcel.dport, tcpInfoParcel.srcAddress, tcpInfoParcel.dstAddress, tcpInfoParcel.ifIndex, tcpInfoParcel.tcpMstamp, tcpInfoParcel.bornStamp);
    }
}
