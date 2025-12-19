package android.netboosterd;

import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.RemoteException;

/* loaded from: classes.dex */
public interface IIpcWakeupUnsolicitedEventListener extends IInterface {
    public static final String DESCRIPTOR = "android.netboosterd.IIpcWakeupUnsolicitedEventListener";

    void onCcciMipcWakeupReasonUnsol(int i, int i2) throws RemoteException;

    void onQrtrWakeupReasonUnsol(int i, long j, int i2) throws RemoteException;

    public static class Default implements IIpcWakeupUnsolicitedEventListener {
        @Override // android.netboosterd.IIpcWakeupUnsolicitedEventListener
        public void onQrtrWakeupReasonUnsol(int svcId, long preview, int msgId) throws RemoteException {
        }

        @Override // android.netboosterd.IIpcWakeupUnsolicitedEventListener
        public void onCcciMipcWakeupReasonUnsol(int channel, int msgId) throws RemoteException {
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return null;
        }
    }

    public static abstract class Stub extends Binder implements IIpcWakeupUnsolicitedEventListener {
        static final int TRANSACTION_onCcciMipcWakeupReasonUnsol = 2;
        static final int TRANSACTION_onQrtrWakeupReasonUnsol = 1;

        public Stub() {
            attachInterface(this, IIpcWakeupUnsolicitedEventListener.DESCRIPTOR);
        }

        public static IIpcWakeupUnsolicitedEventListener asInterface(IBinder obj) {
            if (obj == null) {
                return null;
            }
            IInterface iin = obj.queryLocalInterface(IIpcWakeupUnsolicitedEventListener.DESCRIPTOR);
            if (iin != null && (iin instanceof IIpcWakeupUnsolicitedEventListener)) {
                return (IIpcWakeupUnsolicitedEventListener) iin;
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
                data.enforceInterface(IIpcWakeupUnsolicitedEventListener.DESCRIPTOR);
            }
            if (code == 1598968902) {
                reply.writeString(IIpcWakeupUnsolicitedEventListener.DESCRIPTOR);
                return true;
            }
            switch (code) {
                case 1:
                    int _arg0 = data.readInt();
                    long _arg1 = data.readLong();
                    int _arg2 = data.readInt();
                    data.enforceNoDataAvail();
                    onQrtrWakeupReasonUnsol(_arg0, _arg1, _arg2);
                    return true;
                case 2:
                    int _arg02 = data.readInt();
                    int _arg12 = data.readInt();
                    data.enforceNoDataAvail();
                    onCcciMipcWakeupReasonUnsol(_arg02, _arg12);
                    return true;
                default:
                    return super.onTransact(code, data, reply, flags);
            }
        }

        private static class Proxy implements IIpcWakeupUnsolicitedEventListener {
            private IBinder mRemote;

            Proxy(IBinder remote) {
                this.mRemote = remote;
            }

            @Override // android.os.IInterface
            public IBinder asBinder() {
                return this.mRemote;
            }

            public String getInterfaceDescriptor() {
                return IIpcWakeupUnsolicitedEventListener.DESCRIPTOR;
            }

            @Override // android.netboosterd.IIpcWakeupUnsolicitedEventListener
            public void onQrtrWakeupReasonUnsol(int svcId, long preview, int msgId) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IIpcWakeupUnsolicitedEventListener.DESCRIPTOR);
                    _data.writeInt(svcId);
                    _data.writeLong(preview);
                    _data.writeInt(msgId);
                    this.mRemote.transact(1, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // android.netboosterd.IIpcWakeupUnsolicitedEventListener
            public void onCcciMipcWakeupReasonUnsol(int channel, int msgId) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IIpcWakeupUnsolicitedEventListener.DESCRIPTOR);
                    _data.writeInt(channel);
                    _data.writeInt(msgId);
                    this.mRemote.transact(2, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }
        }
    }
}
