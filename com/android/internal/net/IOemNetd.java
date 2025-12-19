package com.android.internal.net;

import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.RemoteException;
import com.android.internal.net.IOemNetdUnsolicitedEventListener;
import java.util.List;

/* loaded from: classes.dex */
public interface IOemNetd extends IInterface {
    public static final String DESCRIPTOR = "com.android.internal.net.IOemNetd";

    int addAllowedListUidForTraffic(int i, boolean z) throws RemoteException;

    void addPolicyRoute(String str, String str2, String str3) throws RemoteException;

    int bindUidToNetwork(int i, String str) throws RemoteException;

    void clearFirewallChain(String str) throws RemoteException;

    void closeInterfaceSockets(String str) throws RemoteException;

    int delBindUid(int i) throws RemoteException;

    void deleteExtraIPv6Addr(String str, String str2) throws RemoteException;

    void destroySocketsOnAddr(String str) throws RemoteException;

    int doPingForVowifi(int i, String str, String str2) throws RemoteException;

    int enableTrafficLimit(boolean z, String str) throws RemoteException;

    CmdResultParcel executeCmd(String str) throws RemoteException;

    CmdResultParcel executeCmdArgs(String[] strArr) throws RemoteException;

    void executeIptableCommand(String str) throws RemoteException;

    void firewallSetMobileUidRule(int i, boolean z) throws RemoteException;

    boolean firewallSetMobileUids(int[] iArr) throws RemoteException;

    boolean firewallSetUidForUserChain(int i, String str, int[] iArr) throws RemoteException;

    void firewallSetWifiUidRule(int i, boolean z) throws RemoteException;

    boolean firewallSetWifiUids(int[] iArr) throws RemoteException;

    void firewallenableVpnChains(int i, boolean z) throws RemoteException;

    void flushDnsCache(int i) throws RemoteException;

    String getMptcpStatusToNative() throws RemoteException;

    int getUidBindedToNetwork(int i) throws RemoteException;

    int getwcnChipThermal(String str) throws RemoteException;

    int initTrafficLimit() throws RemoteException;

    boolean isAlive() throws RemoteException;

    boolean isNudFailedActually(String str) throws RemoteException;

    boolean isNudPassedByMac(String str, String str2) throws RemoteException;

    void limitMobileData() throws RemoteException;

    void notifyCurrentCelluarInterface(String str, boolean z, boolean z2) throws RemoteException;

    void probeIfMtuBlackHole(String str) throws RemoteException;

    void registerOemUnsolicitedEventListener(IOemNetdUnsolicitedEventListener iOemNetdUnsolicitedEventListener) throws RemoteException;

    void runCmds(String str) throws RemoteException;

    int runCommand(String str) throws RemoteException;

    int runCommandArgs(String[] strArr) throws RemoteException;

    void sendExtDatacmdsToNetd(String str) throws RemoteException;

    int setAccelerationMode(int i) throws RemoteException;

    void setBluetoothTetheringStatus(int i) throws RemoteException;

    void setDnsFilterEnable(int i) throws RemoteException;

    void setFirewallUidChainRule(int i, int i2, boolean z) throws RemoteException;

    void setForceProtect(int[] iArr) throws RemoteException;

    void setIMSProtect(String[] strArr) throws RemoteException;

    void setInterfaceThrottle(String str, int i, int i2) throws RemoteException;

    void setMptcpStatusToNative(boolean z) throws RemoteException;

    void setNetfuseUids(int[] iArr) throws RemoteException;

    void setNetfuseWhiteList(String[] strArr) throws RemoteException;

    int setNetidGwForNetCoexist(int i, int i2, String str, String str2) throws RemoteException;

    int setNetworkAccessRuleForUid(String str, String str2, String str3) throws RemoteException;

    int setNetworkForbidRule(String str, String str2) throws RemoteException;

    boolean setSlaStatusWithWeight(boolean z, int i, String str, String str2) throws RemoteException;

    int setTrafficLimit(boolean z, int i) throws RemoteException;

    void setUidNotToVip(String str, int i) throws RemoteException;

    void setUidToVip(String str, int i) throws RemoteException;

    void socketDestroy(OemUidRangeParcel[] oemUidRangeParcelArr, int[] iArr) throws RemoteException;

    void socketDestroyByAddr(String str, boolean z, int i, int i2) throws RemoteException;

    void unregisterOemUnsolicitedEventListener(IOemNetdUnsolicitedEventListener iOemNetdUnsolicitedEventListener) throws RemoteException;

    void updateSlaAppList(List<String> list) throws RemoteException;

    public static class Default implements IOemNetd {
        @Override // com.android.internal.net.IOemNetd
        public boolean isAlive() throws RemoteException {
            return false;
        }

        @Override // com.android.internal.net.IOemNetd
        public void registerOemUnsolicitedEventListener(IOemNetdUnsolicitedEventListener listener) throws RemoteException {
        }

        @Override // com.android.internal.net.IOemNetd
        public boolean firewallSetMobileUids(int[] uids) throws RemoteException {
            return false;
        }

        @Override // com.android.internal.net.IOemNetd
        public void firewallSetMobileUidRule(int uid, boolean allow) throws RemoteException {
        }

        @Override // com.android.internal.net.IOemNetd
        public boolean firewallSetWifiUids(int[] uids) throws RemoteException {
            return false;
        }

        @Override // com.android.internal.net.IOemNetd
        public void firewallSetWifiUidRule(int uid, boolean allow) throws RemoteException {
        }

        @Override // com.android.internal.net.IOemNetd
        public boolean firewallSetUidForUserChain(int networkType, String chain, int[] uids) throws RemoteException {
            return false;
        }

        @Override // com.android.internal.net.IOemNetd
        public void firewallenableVpnChains(int networkType, boolean enable) throws RemoteException {
        }

        @Override // com.android.internal.net.IOemNetd
        public void socketDestroy(OemUidRangeParcel[] uidRanges, int[] exemptUids) throws RemoteException {
        }

        @Override // com.android.internal.net.IOemNetd
        public void socketDestroyByAddr(String addrstr, boolean exceptBind, int netId, int permission) throws RemoteException {
        }

        @Override // com.android.internal.net.IOemNetd
        public void setNetfuseUids(int[] uids) throws RemoteException {
        }

        @Override // com.android.internal.net.IOemNetd
        public void setNetfuseWhiteList(String[] addrs) throws RemoteException {
        }

        @Override // com.android.internal.net.IOemNetd
        public void setIMSProtect(String[] addrs) throws RemoteException {
        }

        @Override // com.android.internal.net.IOemNetd
        public void setInterfaceThrottle(String interfaceName, int rxKbps, int txKbps) throws RemoteException {
        }

        @Override // com.android.internal.net.IOemNetd
        public void setFirewallUidChainRule(int uid, int networkType, boolean allow) throws RemoteException {
        }

        @Override // com.android.internal.net.IOemNetd
        public void clearFirewallChain(String chain) throws RemoteException {
        }

        @Override // com.android.internal.net.IOemNetd
        public void flushDnsCache(int netId) throws RemoteException {
        }

        @Override // com.android.internal.net.IOemNetd
        public void addPolicyRoute(String tableName, String detNetAddr, String devName) throws RemoteException {
        }

        @Override // com.android.internal.net.IOemNetd
        public int bindUidToNetwork(int uid, String info) throws RemoteException {
            return 0;
        }

        @Override // com.android.internal.net.IOemNetd
        public int delBindUid(int uid) throws RemoteException {
            return 0;
        }

        @Override // com.android.internal.net.IOemNetd
        public int getUidBindedToNetwork(int uid) throws RemoteException {
            return 0;
        }

        @Override // com.android.internal.net.IOemNetd
        public void destroySocketsOnAddr(String addrstr) throws RemoteException {
        }

        @Override // com.android.internal.net.IOemNetd
        public int setNetworkForbidRule(String operate, String iface) throws RemoteException {
            return 0;
        }

        @Override // com.android.internal.net.IOemNetd
        public int setNetworkAccessRuleForUid(String operate, String iface, String uid) throws RemoteException {
            return 0;
        }

        @Override // com.android.internal.net.IOemNetd
        public int setAccelerationMode(int mode) throws RemoteException {
            return 0;
        }

        @Override // com.android.internal.net.IOemNetd
        public int setNetidGwForNetCoexist(int state, int netid, String netseg, String mask) throws RemoteException {
            return 0;
        }

        @Override // com.android.internal.net.IOemNetd
        public void executeIptableCommand(String cmd) throws RemoteException {
        }

        @Override // com.android.internal.net.IOemNetd
        public void limitMobileData() throws RemoteException {
        }

        @Override // com.android.internal.net.IOemNetd
        public void setForceProtect(int[] uids) throws RemoteException {
        }

        @Override // com.android.internal.net.IOemNetd
        public void unregisterOemUnsolicitedEventListener(IOemNetdUnsolicitedEventListener listener) throws RemoteException {
        }

        @Override // com.android.internal.net.IOemNetd
        public int runCommand(String cmd) throws RemoteException {
            return 0;
        }

        @Override // com.android.internal.net.IOemNetd
        public int runCommandArgs(String[] args) throws RemoteException {
            return 0;
        }

        @Override // com.android.internal.net.IOemNetd
        public CmdResultParcel executeCmd(String cmd) throws RemoteException {
            return null;
        }

        @Override // com.android.internal.net.IOemNetd
        public CmdResultParcel executeCmdArgs(String[] args) throws RemoteException {
            return null;
        }

        @Override // com.android.internal.net.IOemNetd
        public void closeInterfaceSockets(String ifName) throws RemoteException {
        }

        @Override // com.android.internal.net.IOemNetd
        public void runCmds(String cmd) throws RemoteException {
        }

        @Override // com.android.internal.net.IOemNetd
        public void sendExtDatacmdsToNetd(String cmd) throws RemoteException {
        }

        @Override // com.android.internal.net.IOemNetd
        public void setDnsFilterEnable(int enable) throws RemoteException {
        }

        @Override // com.android.internal.net.IOemNetd
        public int doPingForVowifi(int ipv4Flag, String srcIP, String dstIP) throws RemoteException {
            return 0;
        }

        @Override // com.android.internal.net.IOemNetd
        public void setBluetoothTetheringStatus(int status) throws RemoteException {
        }

        @Override // com.android.internal.net.IOemNetd
        public void deleteExtraIPv6Addr(String oldIpv6Addr, String interfName) throws RemoteException {
        }

        @Override // com.android.internal.net.IOemNetd
        public String getMptcpStatusToNative() throws RemoteException {
            return null;
        }

        @Override // com.android.internal.net.IOemNetd
        public void setMptcpStatusToNative(boolean enable) throws RemoteException {
        }

        @Override // com.android.internal.net.IOemNetd
        public void notifyCurrentCelluarInterface(String ifName, boolean v4_provision, boolean v6_provision) throws RemoteException {
        }

        @Override // com.android.internal.net.IOemNetd
        public int initTrafficLimit() throws RemoteException {
            return 0;
        }

        @Override // com.android.internal.net.IOemNetd
        public int enableTrafficLimit(boolean enabled, String ifName) throws RemoteException {
            return 0;
        }

        @Override // com.android.internal.net.IOemNetd
        public int setTrafficLimit(boolean enabled, int bw) throws RemoteException {
            return 0;
        }

        @Override // com.android.internal.net.IOemNetd
        public int addAllowedListUidForTraffic(int uid, boolean add) throws RemoteException {
            return 0;
        }

        @Override // com.android.internal.net.IOemNetd
        public void setUidToVip(String ifName, int uid) throws RemoteException {
        }

        @Override // com.android.internal.net.IOemNetd
        public void setUidNotToVip(String ifName, int uid) throws RemoteException {
        }

        @Override // com.android.internal.net.IOemNetd
        public boolean setSlaStatusWithWeight(boolean enabled, int weight, String wName, String mName) throws RemoteException {
            return false;
        }

        @Override // com.android.internal.net.IOemNetd
        public void updateSlaAppList(List<String> appList) throws RemoteException {
        }

        @Override // com.android.internal.net.IOemNetd
        public int getwcnChipThermal(String ifname) throws RemoteException {
            return 0;
        }

        @Override // com.android.internal.net.IOemNetd
        public boolean isNudFailedActually(String ifName) throws RemoteException {
            return false;
        }

        @Override // com.android.internal.net.IOemNetd
        public boolean isNudPassedByMac(String ifName, String macAddr) throws RemoteException {
            return false;
        }

        @Override // com.android.internal.net.IOemNetd
        public void probeIfMtuBlackHole(String ifName) throws RemoteException {
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return null;
        }
    }

    public static abstract class Stub extends Binder implements IOemNetd {
        static final int TRANSACTION_addAllowedListUidForTraffic = 48;
        static final int TRANSACTION_addPolicyRoute = 18;
        static final int TRANSACTION_bindUidToNetwork = 19;
        static final int TRANSACTION_clearFirewallChain = 16;
        static final int TRANSACTION_closeInterfaceSockets = 35;
        static final int TRANSACTION_delBindUid = 20;
        static final int TRANSACTION_deleteExtraIPv6Addr = 41;
        static final int TRANSACTION_destroySocketsOnAddr = 22;
        static final int TRANSACTION_doPingForVowifi = 39;
        static final int TRANSACTION_enableTrafficLimit = 46;
        static final int TRANSACTION_executeCmd = 33;
        static final int TRANSACTION_executeCmdArgs = 34;
        static final int TRANSACTION_executeIptableCommand = 27;
        static final int TRANSACTION_firewallSetMobileUidRule = 4;
        static final int TRANSACTION_firewallSetMobileUids = 3;
        static final int TRANSACTION_firewallSetUidForUserChain = 7;
        static final int TRANSACTION_firewallSetWifiUidRule = 6;
        static final int TRANSACTION_firewallSetWifiUids = 5;
        static final int TRANSACTION_firewallenableVpnChains = 8;
        static final int TRANSACTION_flushDnsCache = 17;
        static final int TRANSACTION_getMptcpStatusToNative = 42;
        static final int TRANSACTION_getUidBindedToNetwork = 21;
        static final int TRANSACTION_getwcnChipThermal = 53;
        static final int TRANSACTION_initTrafficLimit = 45;
        static final int TRANSACTION_isAlive = 1;
        static final int TRANSACTION_isNudFailedActually = 54;
        static final int TRANSACTION_isNudPassedByMac = 55;
        static final int TRANSACTION_limitMobileData = 28;
        static final int TRANSACTION_notifyCurrentCelluarInterface = 44;
        static final int TRANSACTION_probeIfMtuBlackHole = 56;
        static final int TRANSACTION_registerOemUnsolicitedEventListener = 2;
        static final int TRANSACTION_runCmds = 36;
        static final int TRANSACTION_runCommand = 31;
        static final int TRANSACTION_runCommandArgs = 32;
        static final int TRANSACTION_sendExtDatacmdsToNetd = 37;
        static final int TRANSACTION_setAccelerationMode = 25;
        static final int TRANSACTION_setBluetoothTetheringStatus = 40;
        static final int TRANSACTION_setDnsFilterEnable = 38;
        static final int TRANSACTION_setFirewallUidChainRule = 15;
        static final int TRANSACTION_setForceProtect = 29;
        static final int TRANSACTION_setIMSProtect = 13;
        static final int TRANSACTION_setInterfaceThrottle = 14;
        static final int TRANSACTION_setMptcpStatusToNative = 43;
        static final int TRANSACTION_setNetfuseUids = 11;
        static final int TRANSACTION_setNetfuseWhiteList = 12;
        static final int TRANSACTION_setNetidGwForNetCoexist = 26;
        static final int TRANSACTION_setNetworkAccessRuleForUid = 24;
        static final int TRANSACTION_setNetworkForbidRule = 23;
        static final int TRANSACTION_setSlaStatusWithWeight = 51;
        static final int TRANSACTION_setTrafficLimit = 47;
        static final int TRANSACTION_setUidNotToVip = 50;
        static final int TRANSACTION_setUidToVip = 49;
        static final int TRANSACTION_socketDestroy = 9;
        static final int TRANSACTION_socketDestroyByAddr = 10;
        static final int TRANSACTION_unregisterOemUnsolicitedEventListener = 30;
        static final int TRANSACTION_updateSlaAppList = 52;

        public Stub() {
            attachInterface(this, IOemNetd.DESCRIPTOR);
        }

        public static IOemNetd asInterface(IBinder obj) {
            if (obj == null) {
                return null;
            }
            IInterface iin = obj.queryLocalInterface(IOemNetd.DESCRIPTOR);
            if (iin != null && (iin instanceof IOemNetd)) {
                return (IOemNetd) iin;
            }
            return new Proxy(obj);
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return this;
        }

        @Override // android.os.Binder
        public boolean onTransact(int code, Parcel data, Parcel reply, int flags) throws RemoteException {
            if (code >= 1 && code <= 16777215) {
                data.enforceInterface(IOemNetd.DESCRIPTOR);
            }
            if (code == 1598968902) {
                reply.writeString(IOemNetd.DESCRIPTOR);
                return true;
            }
            switch (code) {
                case 1:
                    boolean _result = isAlive();
                    reply.writeNoException();
                    reply.writeBoolean(_result);
                    return true;
                case 2:
                    IOemNetdUnsolicitedEventListener _arg0 = IOemNetdUnsolicitedEventListener.Stub.asInterface(data.readStrongBinder());
                    data.enforceNoDataAvail();
                    registerOemUnsolicitedEventListener(_arg0);
                    reply.writeNoException();
                    return true;
                case 3:
                    int[] _arg02 = data.createIntArray();
                    data.enforceNoDataAvail();
                    boolean _result2 = firewallSetMobileUids(_arg02);
                    reply.writeNoException();
                    reply.writeBoolean(_result2);
                    return true;
                case 4:
                    int _arg03 = data.readInt();
                    boolean _arg1 = data.readBoolean();
                    data.enforceNoDataAvail();
                    firewallSetMobileUidRule(_arg03, _arg1);
                    reply.writeNoException();
                    return true;
                case 5:
                    int[] _arg04 = data.createIntArray();
                    data.enforceNoDataAvail();
                    boolean _result3 = firewallSetWifiUids(_arg04);
                    reply.writeNoException();
                    reply.writeBoolean(_result3);
                    return true;
                case 6:
                    int _arg05 = data.readInt();
                    boolean _arg12 = data.readBoolean();
                    data.enforceNoDataAvail();
                    firewallSetWifiUidRule(_arg05, _arg12);
                    reply.writeNoException();
                    return true;
                case 7:
                    int _arg06 = data.readInt();
                    String _arg13 = data.readString();
                    int[] _arg2 = data.createIntArray();
                    data.enforceNoDataAvail();
                    boolean _result4 = firewallSetUidForUserChain(_arg06, _arg13, _arg2);
                    reply.writeNoException();
                    reply.writeBoolean(_result4);
                    return true;
                case 8:
                    int _arg07 = data.readInt();
                    boolean _arg14 = data.readBoolean();
                    data.enforceNoDataAvail();
                    firewallenableVpnChains(_arg07, _arg14);
                    return true;
                case 9:
                    OemUidRangeParcel[] _arg08 = (OemUidRangeParcel[]) data.createTypedArray(OemUidRangeParcel.CREATOR);
                    int[] _arg15 = data.createIntArray();
                    data.enforceNoDataAvail();
                    socketDestroy(_arg08, _arg15);
                    return true;
                case 10:
                    String _arg09 = data.readString();
                    boolean _arg16 = data.readBoolean();
                    int _arg22 = data.readInt();
                    int _arg3 = data.readInt();
                    data.enforceNoDataAvail();
                    socketDestroyByAddr(_arg09, _arg16, _arg22, _arg3);
                    return true;
                case 11:
                    int[] _arg010 = data.createIntArray();
                    data.enforceNoDataAvail();
                    setNetfuseUids(_arg010);
                    return true;
                case 12:
                    String[] _arg011 = data.createStringArray();
                    data.enforceNoDataAvail();
                    setNetfuseWhiteList(_arg011);
                    return true;
                case 13:
                    String[] _arg012 = data.createStringArray();
                    data.enforceNoDataAvail();
                    setIMSProtect(_arg012);
                    return true;
                case 14:
                    String _arg013 = data.readString();
                    int _arg17 = data.readInt();
                    int _arg23 = data.readInt();
                    data.enforceNoDataAvail();
                    setInterfaceThrottle(_arg013, _arg17, _arg23);
                    reply.writeNoException();
                    return true;
                case 15:
                    int _arg014 = data.readInt();
                    int _arg18 = data.readInt();
                    boolean _arg24 = data.readBoolean();
                    data.enforceNoDataAvail();
                    setFirewallUidChainRule(_arg014, _arg18, _arg24);
                    reply.writeNoException();
                    return true;
                case 16:
                    String _arg015 = data.readString();
                    data.enforceNoDataAvail();
                    clearFirewallChain(_arg015);
                    reply.writeNoException();
                    return true;
                case 17:
                    int _arg016 = data.readInt();
                    data.enforceNoDataAvail();
                    flushDnsCache(_arg016);
                    reply.writeNoException();
                    return true;
                case 18:
                    String _arg017 = data.readString();
                    String _arg19 = data.readString();
                    String _arg25 = data.readString();
                    data.enforceNoDataAvail();
                    addPolicyRoute(_arg017, _arg19, _arg25);
                    reply.writeNoException();
                    return true;
                case 19:
                    int _arg018 = data.readInt();
                    String _arg110 = data.readString();
                    data.enforceNoDataAvail();
                    int _result5 = bindUidToNetwork(_arg018, _arg110);
                    reply.writeNoException();
                    reply.writeInt(_result5);
                    return true;
                case 20:
                    int _arg019 = data.readInt();
                    data.enforceNoDataAvail();
                    int _result6 = delBindUid(_arg019);
                    reply.writeNoException();
                    reply.writeInt(_result6);
                    return true;
                case 21:
                    int _arg020 = data.readInt();
                    data.enforceNoDataAvail();
                    int _result7 = getUidBindedToNetwork(_arg020);
                    reply.writeNoException();
                    reply.writeInt(_result7);
                    return true;
                case 22:
                    String _arg021 = data.readString();
                    data.enforceNoDataAvail();
                    destroySocketsOnAddr(_arg021);
                    reply.writeNoException();
                    return true;
                case 23:
                    String _arg022 = data.readString();
                    String _arg111 = data.readString();
                    data.enforceNoDataAvail();
                    int _result8 = setNetworkForbidRule(_arg022, _arg111);
                    reply.writeNoException();
                    reply.writeInt(_result8);
                    return true;
                case 24:
                    String _arg023 = data.readString();
                    String _arg112 = data.readString();
                    String _arg26 = data.readString();
                    data.enforceNoDataAvail();
                    int _result9 = setNetworkAccessRuleForUid(_arg023, _arg112, _arg26);
                    reply.writeNoException();
                    reply.writeInt(_result9);
                    return true;
                case 25:
                    int _arg024 = data.readInt();
                    data.enforceNoDataAvail();
                    int _result10 = setAccelerationMode(_arg024);
                    reply.writeNoException();
                    reply.writeInt(_result10);
                    return true;
                case 26:
                    int _arg025 = data.readInt();
                    int _arg113 = data.readInt();
                    String _arg27 = data.readString();
                    String _arg32 = data.readString();
                    data.enforceNoDataAvail();
                    int _result11 = setNetidGwForNetCoexist(_arg025, _arg113, _arg27, _arg32);
                    reply.writeNoException();
                    reply.writeInt(_result11);
                    return true;
                case 27:
                    String _arg026 = data.readString();
                    data.enforceNoDataAvail();
                    executeIptableCommand(_arg026);
                    reply.writeNoException();
                    return true;
                case 28:
                    limitMobileData();
                    return true;
                case 29:
                    int[] _arg027 = data.createIntArray();
                    data.enforceNoDataAvail();
                    setForceProtect(_arg027);
                    return true;
                case 30:
                    IOemNetdUnsolicitedEventListener _arg028 = IOemNetdUnsolicitedEventListener.Stub.asInterface(data.readStrongBinder());
                    data.enforceNoDataAvail();
                    unregisterOemUnsolicitedEventListener(_arg028);
                    return true;
                case 31:
                    String _arg029 = data.readString();
                    data.enforceNoDataAvail();
                    int _result12 = runCommand(_arg029);
                    reply.writeNoException();
                    reply.writeInt(_result12);
                    return true;
                case 32:
                    String[] _arg030 = data.createStringArray();
                    data.enforceNoDataAvail();
                    int _result13 = runCommandArgs(_arg030);
                    reply.writeNoException();
                    reply.writeInt(_result13);
                    return true;
                case 33:
                    String _arg031 = data.readString();
                    data.enforceNoDataAvail();
                    CmdResultParcel _result14 = executeCmd(_arg031);
                    reply.writeNoException();
                    reply.writeTypedObject(_result14, 1);
                    return true;
                case 34:
                    String[] _arg032 = data.createStringArray();
                    data.enforceNoDataAvail();
                    CmdResultParcel _result15 = executeCmdArgs(_arg032);
                    reply.writeNoException();
                    reply.writeTypedObject(_result15, 1);
                    return true;
                case 35:
                    String _arg033 = data.readString();
                    data.enforceNoDataAvail();
                    closeInterfaceSockets(_arg033);
                    reply.writeNoException();
                    return true;
                case 36:
                    String _arg034 = data.readString();
                    data.enforceNoDataAvail();
                    runCmds(_arg034);
                    return true;
                case 37:
                    String _arg035 = data.readString();
                    data.enforceNoDataAvail();
                    sendExtDatacmdsToNetd(_arg035);
                    return true;
                case 38:
                    int _arg036 = data.readInt();
                    data.enforceNoDataAvail();
                    setDnsFilterEnable(_arg036);
                    return true;
                case 39:
                    int _arg037 = data.readInt();
                    String _arg114 = data.readString();
                    String _arg28 = data.readString();
                    data.enforceNoDataAvail();
                    int _result16 = doPingForVowifi(_arg037, _arg114, _arg28);
                    reply.writeNoException();
                    reply.writeInt(_result16);
                    return true;
                case 40:
                    int _arg038 = data.readInt();
                    data.enforceNoDataAvail();
                    setBluetoothTetheringStatus(_arg038);
                    return true;
                case 41:
                    String _arg039 = data.readString();
                    String _arg115 = data.readString();
                    data.enforceNoDataAvail();
                    deleteExtraIPv6Addr(_arg039, _arg115);
                    return true;
                case 42:
                    String _result17 = getMptcpStatusToNative();
                    reply.writeNoException();
                    reply.writeString(_result17);
                    return true;
                case 43:
                    boolean _arg040 = data.readBoolean();
                    data.enforceNoDataAvail();
                    setMptcpStatusToNative(_arg040);
                    return true;
                case 44:
                    String _arg041 = data.readString();
                    boolean _arg116 = data.readBoolean();
                    boolean _arg29 = data.readBoolean();
                    data.enforceNoDataAvail();
                    notifyCurrentCelluarInterface(_arg041, _arg116, _arg29);
                    return true;
                case 45:
                    int _result18 = initTrafficLimit();
                    reply.writeNoException();
                    reply.writeInt(_result18);
                    return true;
                case 46:
                    boolean _arg042 = data.readBoolean();
                    String _arg117 = data.readString();
                    data.enforceNoDataAvail();
                    int _result19 = enableTrafficLimit(_arg042, _arg117);
                    reply.writeNoException();
                    reply.writeInt(_result19);
                    return true;
                case 47:
                    boolean _arg043 = data.readBoolean();
                    int _arg118 = data.readInt();
                    data.enforceNoDataAvail();
                    int _result20 = setTrafficLimit(_arg043, _arg118);
                    reply.writeNoException();
                    reply.writeInt(_result20);
                    return true;
                case 48:
                    int _arg044 = data.readInt();
                    boolean _arg119 = data.readBoolean();
                    data.enforceNoDataAvail();
                    int _result21 = addAllowedListUidForTraffic(_arg044, _arg119);
                    reply.writeNoException();
                    reply.writeInt(_result21);
                    return true;
                case 49:
                    String _arg045 = data.readString();
                    int _arg120 = data.readInt();
                    data.enforceNoDataAvail();
                    setUidToVip(_arg045, _arg120);
                    return true;
                case 50:
                    String _arg046 = data.readString();
                    int _arg121 = data.readInt();
                    data.enforceNoDataAvail();
                    setUidNotToVip(_arg046, _arg121);
                    return true;
                case 51:
                    boolean _arg047 = data.readBoolean();
                    int _arg122 = data.readInt();
                    String _arg210 = data.readString();
                    String _arg33 = data.readString();
                    data.enforceNoDataAvail();
                    boolean _result22 = setSlaStatusWithWeight(_arg047, _arg122, _arg210, _arg33);
                    reply.writeNoException();
                    reply.writeBoolean(_result22);
                    return true;
                case 52:
                    List<String> _arg048 = data.createStringArrayList();
                    data.enforceNoDataAvail();
                    updateSlaAppList(_arg048);
                    reply.writeNoException();
                    return true;
                case 53:
                    String _arg049 = data.readString();
                    data.enforceNoDataAvail();
                    int _result23 = getwcnChipThermal(_arg049);
                    reply.writeNoException();
                    reply.writeInt(_result23);
                    return true;
                case 54:
                    String _arg050 = data.readString();
                    data.enforceNoDataAvail();
                    boolean _result24 = isNudFailedActually(_arg050);
                    reply.writeNoException();
                    reply.writeBoolean(_result24);
                    return true;
                case 55:
                    String _arg051 = data.readString();
                    String _arg123 = data.readString();
                    data.enforceNoDataAvail();
                    boolean _result25 = isNudPassedByMac(_arg051, _arg123);
                    reply.writeNoException();
                    reply.writeBoolean(_result25);
                    return true;
                case 56:
                    String _arg052 = data.readString();
                    data.enforceNoDataAvail();
                    probeIfMtuBlackHole(_arg052);
                    reply.writeNoException();
                    return true;
                default:
                    return super.onTransact(code, data, reply, flags);
            }
        }

        private static class Proxy implements IOemNetd {
            private IBinder mRemote;

            Proxy(IBinder remote) {
                this.mRemote = remote;
            }

            @Override // android.os.IInterface
            public IBinder asBinder() {
                return this.mRemote;
            }

            public String getInterfaceDescriptor() {
                return IOemNetd.DESCRIPTOR;
            }

            @Override // com.android.internal.net.IOemNetd
            public boolean isAlive() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    this.mRemote.transact(1, _data, _reply, 0);
                    _reply.readException();
                    boolean _result = _reply.readBoolean();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public void registerOemUnsolicitedEventListener(IOemNetdUnsolicitedEventListener listener) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeStrongInterface(listener);
                    this.mRemote.transact(2, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public boolean firewallSetMobileUids(int[] uids) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeIntArray(uids);
                    this.mRemote.transact(3, _data, _reply, 0);
                    _reply.readException();
                    boolean _result = _reply.readBoolean();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public void firewallSetMobileUidRule(int uid, boolean allow) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeInt(uid);
                    _data.writeBoolean(allow);
                    this.mRemote.transact(4, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public boolean firewallSetWifiUids(int[] uids) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeIntArray(uids);
                    this.mRemote.transact(5, _data, _reply, 0);
                    _reply.readException();
                    boolean _result = _reply.readBoolean();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public void firewallSetWifiUidRule(int uid, boolean allow) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeInt(uid);
                    _data.writeBoolean(allow);
                    this.mRemote.transact(6, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public boolean firewallSetUidForUserChain(int networkType, String chain, int[] uids) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeInt(networkType);
                    _data.writeString(chain);
                    _data.writeIntArray(uids);
                    this.mRemote.transact(7, _data, _reply, 0);
                    _reply.readException();
                    boolean _result = _reply.readBoolean();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public void firewallenableVpnChains(int networkType, boolean enable) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeInt(networkType);
                    _data.writeBoolean(enable);
                    this.mRemote.transact(8, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public void socketDestroy(OemUidRangeParcel[] uidRanges, int[] exemptUids) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeTypedArray(uidRanges, 0);
                    _data.writeIntArray(exemptUids);
                    this.mRemote.transact(9, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public void socketDestroyByAddr(String addrstr, boolean exceptBind, int netId, int permission) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeString(addrstr);
                    _data.writeBoolean(exceptBind);
                    _data.writeInt(netId);
                    _data.writeInt(permission);
                    this.mRemote.transact(10, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public void setNetfuseUids(int[] uids) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeIntArray(uids);
                    this.mRemote.transact(11, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public void setNetfuseWhiteList(String[] addrs) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeStringArray(addrs);
                    this.mRemote.transact(12, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public void setIMSProtect(String[] addrs) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeStringArray(addrs);
                    this.mRemote.transact(13, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public void setInterfaceThrottle(String interfaceName, int rxKbps, int txKbps) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeString(interfaceName);
                    _data.writeInt(rxKbps);
                    _data.writeInt(txKbps);
                    this.mRemote.transact(14, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public void setFirewallUidChainRule(int uid, int networkType, boolean allow) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeInt(uid);
                    _data.writeInt(networkType);
                    _data.writeBoolean(allow);
                    this.mRemote.transact(15, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public void clearFirewallChain(String chain) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeString(chain);
                    this.mRemote.transact(16, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public void flushDnsCache(int netId) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeInt(netId);
                    this.mRemote.transact(17, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public void addPolicyRoute(String tableName, String detNetAddr, String devName) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeString(tableName);
                    _data.writeString(detNetAddr);
                    _data.writeString(devName);
                    this.mRemote.transact(18, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public int bindUidToNetwork(int uid, String info) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeInt(uid);
                    _data.writeString(info);
                    this.mRemote.transact(19, _data, _reply, 0);
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public int delBindUid(int uid) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeInt(uid);
                    this.mRemote.transact(20, _data, _reply, 0);
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public int getUidBindedToNetwork(int uid) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeInt(uid);
                    this.mRemote.transact(21, _data, _reply, 0);
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public void destroySocketsOnAddr(String addrstr) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeString(addrstr);
                    this.mRemote.transact(22, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public int setNetworkForbidRule(String operate, String iface) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeString(operate);
                    _data.writeString(iface);
                    this.mRemote.transact(23, _data, _reply, 0);
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public int setNetworkAccessRuleForUid(String operate, String iface, String uid) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeString(operate);
                    _data.writeString(iface);
                    _data.writeString(uid);
                    this.mRemote.transact(24, _data, _reply, 0);
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public int setAccelerationMode(int mode) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeInt(mode);
                    this.mRemote.transact(25, _data, _reply, 0);
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public int setNetidGwForNetCoexist(int state, int netid, String netseg, String mask) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeInt(state);
                    _data.writeInt(netid);
                    _data.writeString(netseg);
                    _data.writeString(mask);
                    this.mRemote.transact(26, _data, _reply, 0);
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public void executeIptableCommand(String cmd) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeString(cmd);
                    this.mRemote.transact(27, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public void limitMobileData() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    this.mRemote.transact(28, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public void setForceProtect(int[] uids) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeIntArray(uids);
                    this.mRemote.transact(29, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public void unregisterOemUnsolicitedEventListener(IOemNetdUnsolicitedEventListener listener) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeStrongInterface(listener);
                    this.mRemote.transact(30, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public int runCommand(String cmd) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeString(cmd);
                    this.mRemote.transact(31, _data, _reply, 0);
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public int runCommandArgs(String[] args) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeStringArray(args);
                    this.mRemote.transact(32, _data, _reply, 0);
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public CmdResultParcel executeCmd(String cmd) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeString(cmd);
                    this.mRemote.transact(33, _data, _reply, 0);
                    _reply.readException();
                    CmdResultParcel _result = (CmdResultParcel) _reply.readTypedObject(CmdResultParcel.CREATOR);
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public CmdResultParcel executeCmdArgs(String[] args) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeStringArray(args);
                    this.mRemote.transact(34, _data, _reply, 0);
                    _reply.readException();
                    CmdResultParcel _result = (CmdResultParcel) _reply.readTypedObject(CmdResultParcel.CREATOR);
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public void closeInterfaceSockets(String ifName) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeString(ifName);
                    this.mRemote.transact(35, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public void runCmds(String cmd) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeString(cmd);
                    this.mRemote.transact(36, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public void sendExtDatacmdsToNetd(String cmd) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeString(cmd);
                    this.mRemote.transact(37, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public void setDnsFilterEnable(int enable) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeInt(enable);
                    this.mRemote.transact(38, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public int doPingForVowifi(int ipv4Flag, String srcIP, String dstIP) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeInt(ipv4Flag);
                    _data.writeString(srcIP);
                    _data.writeString(dstIP);
                    this.mRemote.transact(39, _data, _reply, 0);
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public void setBluetoothTetheringStatus(int status) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeInt(status);
                    this.mRemote.transact(40, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public void deleteExtraIPv6Addr(String oldIpv6Addr, String interfName) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeString(oldIpv6Addr);
                    _data.writeString(interfName);
                    this.mRemote.transact(41, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public String getMptcpStatusToNative() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    this.mRemote.transact(42, _data, _reply, 0);
                    _reply.readException();
                    String _result = _reply.readString();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public void setMptcpStatusToNative(boolean enable) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeBoolean(enable);
                    this.mRemote.transact(43, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public void notifyCurrentCelluarInterface(String ifName, boolean v4_provision, boolean v6_provision) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeString(ifName);
                    _data.writeBoolean(v4_provision);
                    _data.writeBoolean(v6_provision);
                    this.mRemote.transact(44, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public int initTrafficLimit() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    this.mRemote.transact(45, _data, _reply, 0);
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public int enableTrafficLimit(boolean enabled, String ifName) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeBoolean(enabled);
                    _data.writeString(ifName);
                    this.mRemote.transact(46, _data, _reply, 0);
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public int setTrafficLimit(boolean enabled, int bw) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeBoolean(enabled);
                    _data.writeInt(bw);
                    this.mRemote.transact(47, _data, _reply, 0);
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public int addAllowedListUidForTraffic(int uid, boolean add) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeInt(uid);
                    _data.writeBoolean(add);
                    this.mRemote.transact(48, _data, _reply, 0);
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public void setUidToVip(String ifName, int uid) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeString(ifName);
                    _data.writeInt(uid);
                    this.mRemote.transact(49, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public void setUidNotToVip(String ifName, int uid) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeString(ifName);
                    _data.writeInt(uid);
                    this.mRemote.transact(50, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public boolean setSlaStatusWithWeight(boolean enabled, int weight, String wName, String mName) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeBoolean(enabled);
                    _data.writeInt(weight);
                    _data.writeString(wName);
                    _data.writeString(mName);
                    this.mRemote.transact(51, _data, _reply, 0);
                    _reply.readException();
                    boolean _result = _reply.readBoolean();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public void updateSlaAppList(List<String> appList) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeStringList(appList);
                    this.mRemote.transact(52, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public int getwcnChipThermal(String ifname) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeString(ifname);
                    this.mRemote.transact(53, _data, _reply, 0);
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public boolean isNudFailedActually(String ifName) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeString(ifName);
                    this.mRemote.transact(54, _data, _reply, 0);
                    _reply.readException();
                    boolean _result = _reply.readBoolean();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public boolean isNudPassedByMac(String ifName, String macAddr) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeString(ifName);
                    _data.writeString(macAddr);
                    this.mRemote.transact(55, _data, _reply, 0);
                    _reply.readException();
                    boolean _result = _reply.readBoolean();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetd
            public void probeIfMtuBlackHole(String ifName) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IOemNetd.DESCRIPTOR);
                    _data.writeString(ifName);
                    this.mRemote.transact(56, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }
        }
    }
}
