package com.vivo.services.rms.sdk;

import android.os.Binder;
import android.os.Bundle;
import android.os.IBinder;
import android.os.Parcel;
import android.os.ParcelFileDescriptor;
import android.os.Process;
import android.os.RemoteException;
import com.vivo.services.rms.sdk.args.Args;
import java.io.IOException;

/* loaded from: classes.dex */
public abstract class IEventCallbackNative extends Binder implements IEventCallback {
    public IEventCallbackNative() {
        attachInterface(this, IEventCallback.DESCRIPTOR);
    }

    public static IEventCallback asInterface(IBinder obj) {
        if (obj == null) {
            return null;
        }
        IEventCallback in = (IEventCallback) obj.queryLocalInterface(IEventCallback.DESCRIPTOR);
        if (in != null) {
            return in;
        }
        return new IEventCallbackProxy(obj);
    }

    @Override // android.os.IInterface
    public IBinder asBinder() {
        return this;
    }

    @Override // android.os.Binder
    public boolean onTransact(int code, Parcel data, Parcel reply, int flags) throws IOException, RemoteException {
        boolean hasReason;
        String reason;
        switch (code) {
            case 1:
                int event = data.readInt();
                Args args = Args.CREATOR.createFromParcel(data);
                onProcessEvent(event, args);
                reply.writeNoException();
                return true;
            case 2:
                int event2 = data.readInt();
                Args args2 = Args.CREATOR.createFromParcel(data);
                onSystemEvent(event2, args2);
                reply.writeNoException();
                return true;
            case 3:
                ParcelFileDescriptor fd = data.readFileDescriptor();
                String[] args3 = data.createStringArray();
                if (fd != null) {
                    try {
                        dumpData(fd.getFileDescriptor(), args3);
                        try {
                            fd.close();
                        } catch (IOException e) {
                        }
                    } finally {
                    }
                }
                reply.writeNoException();
                return true;
            case 4:
                reply.writeInt(myPid());
                return true;
            case 5:
                Bundle bundle = new Bundle();
                bundle.readFromParcel(data);
                doInit(bundle);
                reply.writeNoException();
                return true;
            case 6:
                hasReason = data.readInt() == 1;
                String pkgName = data.readString();
                int uid = data.readInt();
                int[] pids = data.createIntArray();
                onPackageFreezeStateChanged(hasReason, pkgName, uid, pids);
                return true;
            case 7:
            default:
                return super.onTransact(code, data, reply, flags);
            case 8:
                boolean frozen = data.readInt() == 1;
                String pkgName2 = data.readString();
                int uid2 = data.readInt();
                int[] pids2 = data.createIntArray();
                int curFlag = data.readInt();
                int lastFlag = data.readInt();
                long stateChangeUpTime = data.readLong();
                long duration = data.readLong();
                hasReason = data.readInt() == 1;
                if (!hasReason) {
                    reason = null;
                } else {
                    String reason2 = data.readString();
                    reason = reason2;
                }
                onPackageFreezeStateChanged2(frozen, pkgName2, uid2, pids2, curFlag, lastFlag, stateChangeUpTime, duration, reason);
                return true;
        }
    }

    @Override // com.vivo.services.rms.sdk.IEventCallback
    public int myPid() throws RemoteException {
        return Process.myPid();
    }
}
