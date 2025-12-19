package com.android.server;

import android.content.Context;
import android.net.INetd;
import android.net.INetdUnsolicitedEventListener;
import android.net.util.NetdService;
import android.os.Message;
import android.os.RemoteException;
import android.os.ServiceSpecificException;
import com.android.internal.net.IOemNetd;
import com.android.server.net.NetworkManagementService;
import com.android.server.power.ShutdownThread;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoNetworkManagementServiceImpl implements IVivoNetworkManagementService {
    private static final long MAX_TIMEOUT_GET_NETD_SERVICE = 50000;
    private static final String REBOOT_REASON_NETD_HANGED = "fatal: getNetd hung";
    static final String TAG = "VivoNmsImpl";
    private Context mContext;
    private INetd mNetdService;
    private NetworkManagementService mNms;
    private IOemNetd mOemNetd;

    public VivoNetworkManagementServiceImpl(NetworkManagementService nms, Context c) {
        this.mNms = nms;
        this.mContext = c;
    }

    public INetd connectNativeNetdService(INetdUnsolicitedEventListener listener) {
        INetd netdService = NetdService.get(MAX_TIMEOUT_GET_NETD_SERVICE);
        if (netdService == null) {
            Runnable runnable = new Runnable() { // from class: com.android.server.VivoNetworkManagementServiceImpl.1
                @Override // java.lang.Runnable
                public void run() {
                    synchronized (this) {
                        VSlog.e(VivoNetworkManagementServiceImpl.TAG, "get netservice hang in 50000, try reboot device");
                        ShutdownThread.rebootOrShutdown((Context) null, true, VivoNetworkManagementServiceImpl.REBOOT_REASON_NETD_HANGED);
                    }
                }
            };
            Message msg = Message.obtain(UiThread.getHandler(), runnable);
            msg.setAsynchronous(true);
            UiThread.getHandler().sendMessage(msg);
        } else {
            try {
                netdService.registerUnsolicitedEventListener(listener);
                VSlog.d(TAG, "Register unsolicited event listener");
                this.mOemNetd = netdService.getOemNetd() == null ? null : IOemNetd.Stub.asInterface(netdService.getOemNetd());
            } catch (RemoteException | ServiceSpecificException e) {
                VSlog.e(TAG, "Failed to set Netd unsolicited event listener " + e);
            }
        }
        return netdService;
    }

    public void dummy() {
    }

    public void setInterfaceThrottle(String iface, int rxKbps, int txKbps) {
        try {
            if (this.mOemNetd != null) {
                this.mOemNetd.setInterfaceThrottle(iface, rxKbps, txKbps);
            } else {
                VSlog.e(TAG, "mOemNetd is null! ");
            }
        } catch (RemoteException | ServiceSpecificException e) {
            throw new IllegalStateException(e);
        }
    }

    public void setFirewallUidChainRule(int uid, int networkType, boolean allow) {
        try {
            if (this.mOemNetd != null) {
                this.mOemNetd.setFirewallUidChainRule(uid, networkType, allow);
            } else {
                VSlog.e(TAG, "mOemNetd is null! ");
            }
        } catch (RemoteException | ServiceSpecificException e) {
            throw new IllegalStateException(e);
        }
    }

    public void clearFirewallChain(String chain) {
        try {
            if (this.mOemNetd != null) {
                this.mOemNetd.clearFirewallChain(chain);
            } else {
                VSlog.e(TAG, "mOemNetd is null! ");
            }
        } catch (RemoteException | ServiceSpecificException e) {
            throw new IllegalStateException(e);
        }
    }

    public void sendFlushDnsCacheCmd(int netId) {
        try {
            if (this.mOemNetd != null) {
                this.mOemNetd.flushDnsCache(netId);
            } else {
                VSlog.e(TAG, "mOemNetd is null! ");
            }
        } catch (RemoteException | ServiceSpecificException e) {
            throw new IllegalStateException(e);
        }
    }

    public void addPolicyRoute(String tableName, String detNetAddr, String devName) {
        try {
            if (this.mOemNetd != null) {
                this.mOemNetd.addPolicyRoute(tableName, detNetAddr, devName);
            } else {
                VSlog.e(TAG, "mOemNetd is null! ");
            }
        } catch (RemoteException | ServiceSpecificException e) {
            throw new IllegalStateException(e);
        }
    }

    public void bindUidToNetwork(int uid, String info) {
        try {
            if (this.mOemNetd != null) {
                this.mOemNetd.bindUidToNetwork(uid, info);
            } else {
                VSlog.e(TAG, "mOemNetd is null! ");
            }
        } catch (RemoteException | ServiceSpecificException e) {
            throw new IllegalStateException(e);
        }
    }

    public void delBindUid(int uid) {
        try {
            if (this.mOemNetd != null) {
                this.mOemNetd.delBindUid(uid);
            } else {
                VSlog.e(TAG, "mOemNetd is null! ");
            }
        } catch (RemoteException | ServiceSpecificException e) {
            throw new IllegalStateException(e);
        }
    }

    public int getUidBindedToNetwork(int uid) {
        try {
            if (this.mOemNetd != null) {
                return this.mOemNetd.getUidBindedToNetwork(uid);
            }
            VSlog.e(TAG, "mOemNetd is null! ");
            return -1;
        } catch (RemoteException | ServiceSpecificException e) {
            throw new IllegalStateException(e);
        }
    }

    public void setNetworkForbidRule(String operate, String iface) {
        try {
            if (this.mOemNetd != null) {
                this.mOemNetd.setNetworkForbidRule(operate, iface);
            } else {
                VSlog.e(TAG, "mOemNetd is null! ");
            }
        } catch (RemoteException | ServiceSpecificException e) {
            throw new IllegalStateException(e);
        }
    }

    public void setNetworkAccessRuleForUid(String operate, String iface, int uid) {
        try {
            if (this.mOemNetd != null) {
                this.mOemNetd.setNetworkAccessRuleForUid(operate, iface, String.valueOf(uid));
            } else {
                VSlog.e(TAG, "mOemNetd is null! ");
            }
        } catch (RemoteException | ServiceSpecificException e) {
            throw new IllegalStateException(e);
        }
    }

    public void setAccelerationMode(int mode) {
        try {
            if (this.mOemNetd != null) {
                this.mOemNetd.setAccelerationMode(mode);
            } else {
                VSlog.e(TAG, "mOemNetd is null! ");
            }
        } catch (RemoteException | ServiceSpecificException e) {
            throw new IllegalStateException(e);
        }
    }

    public void destroySocketsOnAddr(String addr) {
        try {
            if (this.mOemNetd != null) {
                this.mOemNetd.destroySocketsOnAddr(addr);
            } else {
                VSlog.e(TAG, "mOemNetd is null! ");
            }
        } catch (RemoteException | ServiceSpecificException e) {
            throw new IllegalStateException(e);
        }
    }

    public int setNetidGwForNetCoexist(int state, int netid, String netseg, String mask) {
        try {
            if (this.mOemNetd != null) {
                this.mOemNetd.setNetidGwForNetCoexist(state, netid, netseg, mask);
                return 0;
            }
            VSlog.e(TAG, "mOemNetd is null! ");
            return -1;
        } catch (RemoteException | ServiceSpecificException e) {
            throw new IllegalStateException(e);
        }
    }

    public void executeIptableCommand(String cmd) {
        try {
            if (this.mOemNetd != null) {
                this.mOemNetd.executeIptableCommand(cmd);
            } else {
                VSlog.e(TAG, "mOemNetd is null! ");
            }
        } catch (RemoteException | ServiceSpecificException e) {
            throw new IllegalStateException(e);
        }
    }
}
