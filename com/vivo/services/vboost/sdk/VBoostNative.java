package com.vivo.services.vboost.sdk;

import android.os.Binder;
import android.os.Bundle;
import android.os.IBinder;
import android.os.Parcel;
import android.os.RemoteException;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public abstract class VBoostNative extends Binder implements IVBoost {
    public static final String SERVICE_NAME = "vboost";
    private static final String TAG = "VBoost[VBoostNative]";
    public static final String VERSION = "1.0";

    public VBoostNative() {
        attachInterface(this, IVBoost.DESCRIPTOR);
    }

    public static IVBoost asInterface(IBinder obj) {
        if (obj == null) {
            return null;
        }
        return (IVBoost) obj.queryLocalInterface(IVBoost.DESCRIPTOR);
    }

    @Override // android.os.IInterface
    public IBinder asBinder() {
        return this;
    }

    @Override // android.os.Binder
    public boolean onTransact(int code, Parcel data, Parcel reply, int flags) throws RemoteException {
        switch (code) {
            case 1:
                if (data != null) {
                    data.enforceInterface(IVBoost.DESCRIPTOR);
                    int id = data.readInt();
                    int apiId = data.readInt();
                    try {
                        Bundle requestBundle = data.readBundle();
                        if (requestBundle == null) {
                            if (reply != null) {
                                reply.writeInt(-2);
                            }
                        } else {
                            int callingPid = getCallingPid();
                            int result = setBundle(callingPid > 0 ? callingPid : requestBundle.getInt("pid", -1), id, apiId, requestBundle);
                            if (reply != null) {
                                reply.writeInt(result);
                            }
                        }
                        if (reply != null) {
                            reply.writeNoException();
                        }
                        return true;
                    } catch (Exception e) {
                        if (reply != null) {
                            reply.writeException(e);
                        }
                        VSlog.e(TAG, "analyze bundle failed!!! call transaction code:" + code, e);
                    }
                }
                return false;
            case 2:
                if (data != null) {
                    data.enforceInterface(IVBoost.DESCRIPTOR);
                    int id2 = data.readInt();
                    int apiId2 = data.readInt();
                    try {
                        Bundle requestBundle2 = data.readBundle();
                        if (requestBundle2 == null) {
                            if (reply != null) {
                                reply.writeBundle(new Bundle());
                            }
                        } else {
                            int callingPid2 = getCallingPid();
                            Bundle replyBundle = getBundle(callingPid2 > 0 ? callingPid2 : requestBundle2.getInt("pid", -1), id2, apiId2, requestBundle2);
                            if (reply != null) {
                                reply.writeBundle(replyBundle != null ? replyBundle : new Bundle());
                            }
                        }
                        if (reply != null) {
                            reply.writeNoException();
                        }
                        return true;
                    } catch (Exception e2) {
                        if (reply != null) {
                            reply.writeException(e2);
                        }
                        VSlog.e(TAG, "analyze bundle failed!!! call transaction code:" + code, e2);
                    }
                }
                return false;
            default:
                return super.onTransact(code, data, reply, flags);
        }
    }
}
