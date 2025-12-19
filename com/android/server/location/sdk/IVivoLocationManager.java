package com.android.server.location.sdk;

import android.location.Location;
import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.RemoteException;
import com.android.server.location.sdk.IVivoLocationDramManagerCallback;
import com.android.server.location.sdk.IVivoLocationGeofenceCallback;
import java.util.List;

/* loaded from: classes.dex */
public interface IVivoLocationManager extends IInterface {
    public static final String DESCRIPTOR = "com.android.server.location.sdk.IVivoLocationManager";

    void addProximityAlertPolygon(List<Location> list, long j, String str, IVivoLocationGeofenceCallback iVivoLocationGeofenceCallback) throws RemoteException;

    void addProximityAlertRound(double d, double d2, float f, long j, String str, IVivoLocationGeofenceCallback iVivoLocationGeofenceCallback) throws RemoteException;

    void addProximityAlertWifi(List<String> list, int[] iArr, long j, String str, IVivoLocationGeofenceCallback iVivoLocationGeofenceCallback) throws RemoteException;

    void aieEnableScp(boolean z, String str) throws RemoteException;

    void aieRequestDramUpdate() throws RemoteException;

    boolean isLowPowerValid() throws RemoteException;

    void removeProximityAlert() throws RemoteException;

    void removeProximityAlertById(String str) throws RemoteException;

    void setLowPowerCallbackForAie(IVivoLocationDramManagerCallback iVivoLocationDramManagerCallback) throws RemoteException;

    void updateDramFinish(boolean z, String str) throws RemoteException;

    public static class Default implements IVivoLocationManager {
        @Override // com.android.server.location.sdk.IVivoLocationManager
        public boolean isLowPowerValid() throws RemoteException {
            return false;
        }

        @Override // com.android.server.location.sdk.IVivoLocationManager
        public void addProximityAlertRound(double latitude, double longitude, float radius, long expiration, String id, IVivoLocationGeofenceCallback callback) throws RemoteException {
        }

        @Override // com.android.server.location.sdk.IVivoLocationManager
        public void addProximityAlertPolygon(List<Location> points, long expiration, String id, IVivoLocationGeofenceCallback callback) throws RemoteException {
        }

        @Override // com.android.server.location.sdk.IVivoLocationManager
        public void addProximityAlertWifi(List<String> bssids, int[] level, long expiration, String id, IVivoLocationGeofenceCallback callback) throws RemoteException {
        }

        @Override // com.android.server.location.sdk.IVivoLocationManager
        public void removeProximityAlert() throws RemoteException {
        }

        @Override // com.android.server.location.sdk.IVivoLocationManager
        public void removeProximityAlertById(String id) throws RemoteException {
        }

        @Override // com.android.server.location.sdk.IVivoLocationManager
        public void aieRequestDramUpdate() throws RemoteException {
        }

        @Override // com.android.server.location.sdk.IVivoLocationManager
        public void updateDramFinish(boolean success, String cause) throws RemoteException {
        }

        @Override // com.android.server.location.sdk.IVivoLocationManager
        public void setLowPowerCallbackForAie(IVivoLocationDramManagerCallback callback) throws RemoteException {
        }

        @Override // com.android.server.location.sdk.IVivoLocationManager
        public void aieEnableScp(boolean enable, String reason) throws RemoteException {
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return null;
        }
    }

    public static abstract class Stub extends Binder implements IVivoLocationManager {
        static final int TRANSACTION_addProximityAlertPolygon = 3;
        static final int TRANSACTION_addProximityAlertRound = 2;
        static final int TRANSACTION_addProximityAlertWifi = 4;
        static final int TRANSACTION_aieEnableScp = 10;
        static final int TRANSACTION_aieRequestDramUpdate = 7;
        static final int TRANSACTION_isLowPowerValid = 1;
        static final int TRANSACTION_removeProximityAlert = 5;
        static final int TRANSACTION_removeProximityAlertById = 6;
        static final int TRANSACTION_setLowPowerCallbackForAie = 9;
        static final int TRANSACTION_updateDramFinish = 8;

        public Stub() {
            attachInterface(this, IVivoLocationManager.DESCRIPTOR);
        }

        public static IVivoLocationManager asInterface(IBinder obj) {
            if (obj == null) {
                return null;
            }
            IInterface iin = obj.queryLocalInterface(IVivoLocationManager.DESCRIPTOR);
            if (iin != null && (iin instanceof IVivoLocationManager)) {
                return (IVivoLocationManager) iin;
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
                data.enforceInterface(IVivoLocationManager.DESCRIPTOR);
            }
            if (code == 1598968902) {
                reply.writeString(IVivoLocationManager.DESCRIPTOR);
                return true;
            }
            switch (code) {
                case 1:
                    boolean _result = isLowPowerValid();
                    reply.writeNoException();
                    reply.writeBoolean(_result);
                    return true;
                case 2:
                    double _arg0 = data.readDouble();
                    double _arg1 = data.readDouble();
                    float _arg2 = data.readFloat();
                    long _arg3 = data.readLong();
                    String _arg4 = data.readString();
                    IVivoLocationGeofenceCallback _arg5 = IVivoLocationGeofenceCallback.Stub.asInterface(data.readStrongBinder());
                    data.enforceNoDataAvail();
                    addProximityAlertRound(_arg0, _arg1, _arg2, _arg3, _arg4, _arg5);
                    reply.writeNoException();
                    return true;
                case 3:
                    List<Location> _arg02 = data.createTypedArrayList(Location.CREATOR);
                    long _arg12 = data.readLong();
                    String _arg22 = data.readString();
                    IVivoLocationGeofenceCallback _arg32 = IVivoLocationGeofenceCallback.Stub.asInterface(data.readStrongBinder());
                    data.enforceNoDataAvail();
                    addProximityAlertPolygon(_arg02, _arg12, _arg22, _arg32);
                    reply.writeNoException();
                    return true;
                case 4:
                    List<String> _arg03 = data.createStringArrayList();
                    int[] _arg13 = data.createIntArray();
                    long _arg23 = data.readLong();
                    String _arg33 = data.readString();
                    IVivoLocationGeofenceCallback _arg42 = IVivoLocationGeofenceCallback.Stub.asInterface(data.readStrongBinder());
                    data.enforceNoDataAvail();
                    addProximityAlertWifi(_arg03, _arg13, _arg23, _arg33, _arg42);
                    reply.writeNoException();
                    return true;
                case 5:
                    removeProximityAlert();
                    reply.writeNoException();
                    return true;
                case 6:
                    String _arg04 = data.readString();
                    data.enforceNoDataAvail();
                    removeProximityAlertById(_arg04);
                    reply.writeNoException();
                    return true;
                case 7:
                    aieRequestDramUpdate();
                    reply.writeNoException();
                    return true;
                case 8:
                    boolean _arg05 = data.readBoolean();
                    String _arg14 = data.readString();
                    data.enforceNoDataAvail();
                    updateDramFinish(_arg05, _arg14);
                    reply.writeNoException();
                    return true;
                case 9:
                    IVivoLocationDramManagerCallback _arg06 = IVivoLocationDramManagerCallback.Stub.asInterface(data.readStrongBinder());
                    data.enforceNoDataAvail();
                    setLowPowerCallbackForAie(_arg06);
                    reply.writeNoException();
                    return true;
                case 10:
                    boolean _arg07 = data.readBoolean();
                    String _arg15 = data.readString();
                    data.enforceNoDataAvail();
                    aieEnableScp(_arg07, _arg15);
                    reply.writeNoException();
                    return true;
                default:
                    return super.onTransact(code, data, reply, flags);
            }
        }

        private static class Proxy implements IVivoLocationManager {
            private IBinder mRemote;

            Proxy(IBinder remote) {
                this.mRemote = remote;
            }

            @Override // android.os.IInterface
            public IBinder asBinder() {
                return this.mRemote;
            }

            public String getInterfaceDescriptor() {
                return IVivoLocationManager.DESCRIPTOR;
            }

            @Override // com.android.server.location.sdk.IVivoLocationManager
            public boolean isLowPowerValid() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IVivoLocationManager.DESCRIPTOR);
                    this.mRemote.transact(1, _data, _reply, 0);
                    _reply.readException();
                    boolean _result = _reply.readBoolean();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.server.location.sdk.IVivoLocationManager
            public void addProximityAlertRound(double latitude, double longitude, float radius, long expiration, String id, IVivoLocationGeofenceCallback callback) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IVivoLocationManager.DESCRIPTOR);
                    _data.writeDouble(latitude);
                    _data.writeDouble(longitude);
                    _data.writeFloat(radius);
                    _data.writeLong(expiration);
                    _data.writeString(id);
                    _data.writeStrongInterface(callback);
                    this.mRemote.transact(2, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.server.location.sdk.IVivoLocationManager
            public void addProximityAlertPolygon(List<Location> points, long expiration, String id, IVivoLocationGeofenceCallback callback) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IVivoLocationManager.DESCRIPTOR);
                    _data.writeTypedList(points, 0);
                    _data.writeLong(expiration);
                    _data.writeString(id);
                    _data.writeStrongInterface(callback);
                    this.mRemote.transact(3, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.server.location.sdk.IVivoLocationManager
            public void addProximityAlertWifi(List<String> bssids, int[] level, long expiration, String id, IVivoLocationGeofenceCallback callback) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IVivoLocationManager.DESCRIPTOR);
                    _data.writeStringList(bssids);
                    _data.writeIntArray(level);
                    _data.writeLong(expiration);
                    _data.writeString(id);
                    _data.writeStrongInterface(callback);
                    this.mRemote.transact(4, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.server.location.sdk.IVivoLocationManager
            public void removeProximityAlert() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IVivoLocationManager.DESCRIPTOR);
                    this.mRemote.transact(5, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.server.location.sdk.IVivoLocationManager
            public void removeProximityAlertById(String id) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IVivoLocationManager.DESCRIPTOR);
                    _data.writeString(id);
                    this.mRemote.transact(6, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.server.location.sdk.IVivoLocationManager
            public void aieRequestDramUpdate() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IVivoLocationManager.DESCRIPTOR);
                    this.mRemote.transact(7, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.server.location.sdk.IVivoLocationManager
            public void updateDramFinish(boolean success, String cause) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IVivoLocationManager.DESCRIPTOR);
                    _data.writeBoolean(success);
                    _data.writeString(cause);
                    this.mRemote.transact(8, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.server.location.sdk.IVivoLocationManager
            public void setLowPowerCallbackForAie(IVivoLocationDramManagerCallback callback) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IVivoLocationManager.DESCRIPTOR);
                    _data.writeStrongInterface(callback);
                    this.mRemote.transact(9, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.server.location.sdk.IVivoLocationManager
            public void aieEnableScp(boolean enable, String reason) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IVivoLocationManager.DESCRIPTOR);
                    _data.writeBoolean(enable);
                    _data.writeString(reason);
                    this.mRemote.transact(10, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }
        }
    }
}
