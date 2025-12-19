package com.android.server.am.frozen.policy;

import android.os.IBinder;
import android.os.RemoteException;
import com.android.server.am.frozen.state.SystemState;
import com.vivo.vpsnh.IFreezeNetCtrl;
import com.vivo.vpsnh.IFreezeNetCtrlUnsolicitedEventListener;
import com.vivo.vpsnh.IVpsnhService;
import com.vivo.vpsnh.TcpInfoParcel;
import com.vivo.vpsnh.TcpPacketParcel;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class FreezeNetCtrl2 implements FreezeNetCtrlInterface {
    private static final String TAG = FrozenImApp.class.getSimpleName();
    private FrozenImApp mForzenImApp;
    private IFreezeNetCtrl mFreezeNetCtrl;
    private IVpsnhService mIVpsnh;
    private IBinder.DeathRecipient mDeathRecipient = new IBinder.DeathRecipient() { // from class: com.android.server.am.frozen.policy.FreezeNetCtrl2.1
        @Override // android.os.IBinder.DeathRecipient
        public void binderDied() {
            FreezeNetCtrl2.this.mForzenImApp.binderDiedCallback();
        }
    };
    private IFreezeNetCtrlUnsolicitedEventListener mNetEventListener = new IFreezeNetCtrlUnsolicitedEventListener.Stub() { // from class: com.android.server.am.frozen.policy.FreezeNetCtrl2.2
        @Override // com.vivo.vpsnh.IFreezeNetCtrlUnsolicitedEventListener
        public void onRegistered() {
            if (SystemState.DEBUG) {
                VSlog.i(FreezeNetCtrl2.TAG, "IFreezeNetCtrlUnsolicitedEventListener onRegistered");
            }
            FreezeNetCtrl2.this.mForzenImApp.setNetBoosterLive(true);
        }

        @Override // com.vivo.vpsnh.IFreezeNetCtrlUnsolicitedEventListener
        public void onTcpPacketInput(int uid, TcpInfoParcel tcpInfoParcel, TcpPacketParcel tcpPacketParcel) {
            if (SystemState.DEBUG) {
                VSlog.i(FreezeNetCtrl2.TAG, "onTcpPacketInput uid " + uid + ", tcpInfo " + tcpInfoParcel + ", tcpPacket " + tcpPacketParcel);
            }
            FreezeNetCtrl2.this.mForzenImApp.onTcpPacketInputCallback(tcpInfoParcel.uid);
        }

        @Override // com.vivo.vpsnh.IFreezeNetCtrlUnsolicitedEventListener
        public void onTcpError(int errReason, TcpInfoParcel tcpInfoParcel) {
            if (SystemState.DEBUG) {
                VSlog.i(FreezeNetCtrl2.TAG, "onTcpError errReason " + errReason + ", " + tcpInfoParcel);
            }
            if (tcpInfoParcel == null) {
                return;
            }
            FreezeNetCtrl2.this.mForzenImApp.onTcpErrorCallback(tcpInfoParcel.uid, errReason);
        }

        @Override // com.vivo.vpsnh.IFreezeNetCtrlUnsolicitedEventListener
        public void onTcpConnect(TcpInfoParcel tcpInfoParcel) {
            if (SystemState.DEBUG) {
                VSlog.i(FreezeNetCtrl2.TAG, "onTcpConnect " + tcpInfoParcel);
            }
            if (tcpInfoParcel == null) {
                return;
            }
            TcpInfo tcpInfo = FreezeNetCtrl2.this.getTcpInfo(tcpInfoParcel);
            FreezeNetCtrl2.this.mForzenImApp.onTcpConnectCallback(tcpInfo);
        }

        @Override // com.vivo.vpsnh.IFreezeNetCtrlUnsolicitedEventListener
        public void onTcpDisConnect(TcpInfoParcel tcpInfoParcel) {
            if (SystemState.DEBUG) {
                VSlog.i(FreezeNetCtrl2.TAG, "onTcpDisConnect " + tcpInfoParcel);
            }
            if (tcpInfoParcel == null) {
                return;
            }
            TcpInfo tcpInfo = FreezeNetCtrl2.this.getTcpInfo(tcpInfoParcel);
            FreezeNetCtrl2.this.mForzenImApp.onTcpDisConnectCallback(tcpInfo);
        }
    };

    public FreezeNetCtrl2(FrozenImApp frozenImApp, IVpsnhService ivpsnh) {
        this.mForzenImApp = frozenImApp;
        this.mIVpsnh = ivpsnh;
        if (this.mIVpsnh != null) {
            try {
                this.mFreezeNetCtrl = IFreezeNetCtrl.Stub.asInterface(this.mIVpsnh.getFreezeNetCtrl());
            } catch (RemoteException e) {
                VSlog.e(TAG, "ipsnh getFreezeNetCtrl failed : " + e);
            }
        }
    }

    @Override // com.android.server.am.frozen.policy.FreezeNetCtrlInterface
    public void registerUnsolicitedEventListener() throws RemoteException {
        try {
            if (this.mFreezeNetCtrl != null) {
                this.mFreezeNetCtrl.registerUnsolicitedEventListener(this.mNetEventListener);
                this.mFreezeNetCtrl.asBinder().linkToDeath(this.mDeathRecipient, 0);
            }
        } catch (RemoteException e) {
            VSlog.e(TAG, "registerUnsolicitedEventListener failed : " + e);
        }
    }

    @Override // com.android.server.am.frozen.policy.FreezeNetCtrlInterface
    public void unregisterUnsolicitedEventListener() {
        if (this.mFreezeNetCtrl != null) {
            try {
                this.mFreezeNetCtrl.unregisterUnsolicitedEventListener(this.mNetEventListener);
            } catch (Exception e) {
                VSlog.e(TAG, "unregisterUnsolicitedEventListener error : " + e);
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
                this.mFreezeNetCtrl.setUidFreezeState(uid, frozen);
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
    }

    /* JADX INFO: Access modifiers changed from: private */
    public TcpInfo getTcpInfo(TcpInfoParcel tcpInfoParcel) {
        if (tcpInfoParcel == null) {
            return null;
        }
        return new TcpInfo(tcpInfoParcel.uid, tcpInfoParcel.pid, tcpInfoParcel.family, tcpInfoParcel.sport, tcpInfoParcel.dport, tcpInfoParcel.srcAddress, tcpInfoParcel.dstAddress, tcpInfoParcel.ifIndex);
    }
}
