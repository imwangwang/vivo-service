package com.vivo.fuzzylocationservice;

import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.RemoteException;
import com.vivo.fuzzylocationservice.IFuzzyLocationCallback;
import java.util.Map;

/* loaded from: classes.dex */
public interface IFuzzyLocationService extends IInterface {
    public static final String DESCRIPTOR = "com.vivo.fuzzylocationservice.IFuzzyLocationService";

    void addListener(IFuzzyLocationCallback iFuzzyLocationCallback) throws RemoteException;

    void onConfigurationUpdated(Map map) throws RemoteException;

    void removeListener(IFuzzyLocationCallback iFuzzyLocationCallback) throws RemoteException;

    public static class Default implements IFuzzyLocationService {
        @Override // com.vivo.fuzzylocationservice.IFuzzyLocationService
        public void addListener(IFuzzyLocationCallback callback) throws RemoteException {
        }

        @Override // com.vivo.fuzzylocationservice.IFuzzyLocationService
        public void removeListener(IFuzzyLocationCallback callback) throws RemoteException {
        }

        @Override // com.vivo.fuzzylocationservice.IFuzzyLocationService
        public void onConfigurationUpdated(Map configuration) throws RemoteException {
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return null;
        }
    }

    public static abstract class Stub extends Binder implements IFuzzyLocationService {
        static final int TRANSACTION_addListener = 1;
        static final int TRANSACTION_onConfigurationUpdated = 3;
        static final int TRANSACTION_removeListener = 2;

        public Stub() {
            attachInterface(this, IFuzzyLocationService.DESCRIPTOR);
        }

        public static IFuzzyLocationService asInterface(IBinder obj) {
            if (obj == null) {
                return null;
            }
            IInterface iin = obj.queryLocalInterface(IFuzzyLocationService.DESCRIPTOR);
            if (iin != null && (iin instanceof IFuzzyLocationService)) {
                return (IFuzzyLocationService) iin;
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
                data.enforceInterface(IFuzzyLocationService.DESCRIPTOR);
            }
            if (code == 1598968902) {
                reply.writeString(IFuzzyLocationService.DESCRIPTOR);
                return true;
            }
            switch (code) {
                case 1:
                    IFuzzyLocationCallback _arg0 = IFuzzyLocationCallback.Stub.asInterface(data.readStrongBinder());
                    data.enforceNoDataAvail();
                    addListener(_arg0);
                    reply.writeNoException();
                    return true;
                case 2:
                    IFuzzyLocationCallback _arg02 = IFuzzyLocationCallback.Stub.asInterface(data.readStrongBinder());
                    data.enforceNoDataAvail();
                    removeListener(_arg02);
                    reply.writeNoException();
                    return true;
                case 3:
                    ClassLoader cl = getClass().getClassLoader();
                    Map _arg03 = data.readHashMap(cl);
                    data.enforceNoDataAvail();
                    onConfigurationUpdated(_arg03);
                    reply.writeNoException();
                    return true;
                default:
                    return super.onTransact(code, data, reply, flags);
            }
        }

        private static class Proxy implements IFuzzyLocationService {
            private IBinder mRemote;

            Proxy(IBinder remote) {
                this.mRemote = remote;
            }

            @Override // android.os.IInterface
            public IBinder asBinder() {
                return this.mRemote;
            }

            public String getInterfaceDescriptor() {
                return IFuzzyLocationService.DESCRIPTOR;
            }

            @Override // com.vivo.fuzzylocationservice.IFuzzyLocationService
            public void addListener(IFuzzyLocationCallback callback) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IFuzzyLocationService.DESCRIPTOR);
                    _data.writeStrongInterface(callback);
                    this.mRemote.transact(1, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.vivo.fuzzylocationservice.IFuzzyLocationService
            public void removeListener(IFuzzyLocationCallback callback) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IFuzzyLocationService.DESCRIPTOR);
                    _data.writeStrongInterface(callback);
                    this.mRemote.transact(2, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.vivo.fuzzylocationservice.IFuzzyLocationService
            public void onConfigurationUpdated(Map configuration) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IFuzzyLocationService.DESCRIPTOR);
                    _data.writeMap(configuration);
                    this.mRemote.transact(3, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }
        }
    }
}
