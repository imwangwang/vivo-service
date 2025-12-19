package com.vivo.dr;

import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.RemoteException;
import com.vivo.dr.IDMClient;
import java.util.Map;

/* loaded from: classes.dex */
public interface IDMService extends IInterface {
    public static final String DESCRIPTOR = "com.vivo.dr.IDMService";

    void recordKeyInfo(Map map) throws RemoteException;

    void recordLoopLog(String str) throws RemoteException;

    void reportLocationEvent(int i, String str) throws RemoteException;

    void setCallback(IDMClient iDMClient) throws RemoteException;

    void updateConfig(Map map) throws RemoteException;

    public static class Default implements IDMService {
        @Override // com.vivo.dr.IDMService
        public void reportLocationEvent(int eventType, String stack) throws RemoteException {
        }

        @Override // com.vivo.dr.IDMService
        public void recordLoopLog(String log) throws RemoteException {
        }

        @Override // com.vivo.dr.IDMService
        public void recordKeyInfo(Map map) throws RemoteException {
        }

        @Override // com.vivo.dr.IDMService
        public void setCallback(IDMClient client) throws RemoteException {
        }

        @Override // com.vivo.dr.IDMService
        public void updateConfig(Map configs) throws RemoteException {
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return null;
        }
    }

    public static abstract class Stub extends Binder implements IDMService {
        static final int TRANSACTION_recordKeyInfo = 3;
        static final int TRANSACTION_recordLoopLog = 2;
        static final int TRANSACTION_reportLocationEvent = 1;
        static final int TRANSACTION_setCallback = 4;
        static final int TRANSACTION_updateConfig = 5;

        public Stub() {
            attachInterface(this, IDMService.DESCRIPTOR);
        }

        public static IDMService asInterface(IBinder obj) {
            if (obj == null) {
                return null;
            }
            IInterface iin = obj.queryLocalInterface(IDMService.DESCRIPTOR);
            if (iin != null && (iin instanceof IDMService)) {
                return (IDMService) iin;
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
                data.enforceInterface(IDMService.DESCRIPTOR);
            }
            if (code == 1598968902) {
                reply.writeString(IDMService.DESCRIPTOR);
                return true;
            }
            switch (code) {
                case 1:
                    int _arg0 = data.readInt();
                    String _arg1 = data.readString();
                    data.enforceNoDataAvail();
                    reportLocationEvent(_arg0, _arg1);
                    return true;
                case 2:
                    String _arg02 = data.readString();
                    data.enforceNoDataAvail();
                    recordLoopLog(_arg02);
                    return true;
                case 3:
                    ClassLoader cl = getClass().getClassLoader();
                    Map _arg03 = data.readHashMap(cl);
                    data.enforceNoDataAvail();
                    recordKeyInfo(_arg03);
                    return true;
                case 4:
                    IDMClient _arg04 = IDMClient.Stub.asInterface(data.readStrongBinder());
                    data.enforceNoDataAvail();
                    setCallback(_arg04);
                    return true;
                case 5:
                    ClassLoader cl2 = getClass().getClassLoader();
                    Map _arg05 = data.readHashMap(cl2);
                    data.enforceNoDataAvail();
                    updateConfig(_arg05);
                    return true;
                default:
                    return super.onTransact(code, data, reply, flags);
            }
        }

        private static class Proxy implements IDMService {
            private IBinder mRemote;

            Proxy(IBinder remote) {
                this.mRemote = remote;
            }

            @Override // android.os.IInterface
            public IBinder asBinder() {
                return this.mRemote;
            }

            public String getInterfaceDescriptor() {
                return IDMService.DESCRIPTOR;
            }

            @Override // com.vivo.dr.IDMService
            public void reportLocationEvent(int eventType, String stack) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IDMService.DESCRIPTOR);
                    _data.writeInt(eventType);
                    _data.writeString(stack);
                    this.mRemote.transact(1, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.dr.IDMService
            public void recordLoopLog(String log) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IDMService.DESCRIPTOR);
                    _data.writeString(log);
                    this.mRemote.transact(2, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.dr.IDMService
            public void recordKeyInfo(Map map) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IDMService.DESCRIPTOR);
                    _data.writeMap(map);
                    this.mRemote.transact(3, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.dr.IDMService
            public void setCallback(IDMClient client) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IDMService.DESCRIPTOR);
                    _data.writeStrongInterface(client);
                    this.mRemote.transact(4, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.dr.IDMService
            public void updateConfig(Map configs) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IDMService.DESCRIPTOR);
                    _data.writeMap(configs);
                    this.mRemote.transact(5, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }
        }
    }
}
