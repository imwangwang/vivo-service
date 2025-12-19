package com.vivo.services.rms.sdk;

import android.os.Bundle;
import android.os.IBinder;
import android.os.Parcel;
import android.os.RemoteException;
import com.vivo.services.rms.sdk.args.Args;
import java.io.FileDescriptor;

/* loaded from: classes.dex */
public class IEventCallbackProxy implements IEventCallback {
    private IBinder mRemote;

    public IEventCallbackProxy(IBinder remote) {
        this.mRemote = remote;
    }

    @Override // android.os.IInterface
    public IBinder asBinder() {
        return this.mRemote;
    }

    public String getInterfaceDescriptor() {
        return IEventCallback.DESCRIPTOR;
    }

    @Override // com.vivo.services.rms.sdk.IEventCallback
    public void onProcessEvent(int event, Args args) throws RemoteException {
        Parcel data = Parcel.obtain();
        try {
            data.writeInt(event);
            args.writeToParcel(data, 0);
            this.mRemote.transact(1, data, null, 0);
        } finally {
            data.recycle();
        }
    }

    @Override // com.vivo.services.rms.sdk.IEventCallback
    public void onSystemEvent(int event, Args args) throws RemoteException {
        Parcel data = Parcel.obtain();
        try {
            data.writeInt(event);
            args.writeToParcel(data, 0);
            this.mRemote.transact(2, data, null, 0);
        } finally {
            data.recycle();
        }
    }

    @Override // com.vivo.services.rms.sdk.IEventCallback
    public void dumpData(FileDescriptor fd, String[] args) throws RemoteException {
        Parcel data = Parcel.obtain();
        try {
            data.writeFileDescriptor(fd);
            data.writeStringArray(args);
            this.mRemote.transact(3, data, null, 0);
        } finally {
            data.recycle();
        }
    }

    @Override // com.vivo.services.rms.sdk.IEventCallback
    public int myPid() throws RemoteException {
        Parcel reply = Parcel.obtain();
        Parcel data = Parcel.obtain();
        try {
            this.mRemote.transact(4, data, reply, 0);
            int pid = reply.readInt();
            return pid;
        } finally {
            data.recycle();
            reply.recycle();
        }
    }

    @Override // com.vivo.services.rms.sdk.IEventCallback
    public void doInit(Bundle bundle) throws RemoteException {
        Parcel data = Parcel.obtain();
        try {
            bundle.writeToParcel(data, 0);
            this.mRemote.transact(5, data, null, 0);
        } finally {
            data.recycle();
        }
    }

    @Override // com.vivo.services.rms.sdk.IEventCallback
    public void onPackageFreezeStateChanged(boolean frozen, String pkgName, int uid, int[] pids) throws RemoteException {
        Parcel data = Parcel.obtain();
        try {
            data.writeInt(frozen ? 1 : 0);
            data.writeString(pkgName);
            data.writeInt(uid);
            data.writeIntArray(pids);
            this.mRemote.transact(6, data, null, 1);
        } finally {
            data.recycle();
        }
    }

    @Override // com.vivo.services.rms.sdk.IEventCallback
    public void onPackageFreezeStateChanged2(boolean frozen, String pkgName, int uid, int[] pids, int curOwnerFlag, int lastOwnerFlag, long stateChangedUpTime, long duration, String reason) throws Throwable {
        Parcel data = Parcel.obtain();
        try {
            data.writeInt(frozen ? 1 : 0);
        } catch (Throwable th) {
            th = th;
        }
        try {
            data.writeString(pkgName);
        } catch (Throwable th2) {
            th = th2;
            data.recycle();
            throw th;
        }
        try {
            data.writeInt(uid);
        } catch (Throwable th3) {
            th = th3;
            data.recycle();
            throw th;
        }
        try {
            data.writeIntArray(pids);
            try {
                data.writeInt(curOwnerFlag);
            } catch (Throwable th4) {
                th = th4;
                data.recycle();
                throw th;
            }
            try {
                data.writeInt(lastOwnerFlag);
            } catch (Throwable th5) {
                th = th5;
                data.recycle();
                throw th;
            }
            try {
                data.writeLong(stateChangedUpTime);
                try {
                    data.writeLong(duration);
                    if (reason == null) {
                        data.writeInt(0);
                    } else {
                        data.writeInt(1);
                        data.writeString(reason);
                    }
                    try {
                        this.mRemote.transact(8, data, null, 1);
                        data.recycle();
                    } catch (Throwable th6) {
                        th = th6;
                        data.recycle();
                        throw th;
                    }
                } catch (Throwable th7) {
                    th = th7;
                }
            } catch (Throwable th8) {
                th = th8;
                data.recycle();
                throw th;
            }
        } catch (Throwable th9) {
            th = th9;
            data.recycle();
            throw th;
        }
    }
}
