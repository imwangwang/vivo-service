package com.vivo.dr;

import android.location.GnssStatus;
import android.location.Location;
import android.os.Binder;
import android.os.Bundle;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.RemoteException;
import com.vivo.dr.ILocMonitorCallback;
import java.util.Map;

/* loaded from: classes.dex */
public interface ILocMonitorService extends IInterface {
    public static final String DESCRIPTOR = "com.vivo.dr.ILocMonitorService";

    void onNavigatingStatusChanged(boolean z) throws RemoteException;

    void onProviderRequestChanged(String str, String[] strArr) throws RemoteException;

    void onReportGpsLocation(boolean z, Location location) throws RemoteException;

    void onReportLocation(String str, Location location) throws RemoteException;

    void onReportSvStatus(GnssStatus gnssStatus) throws RemoteException;

    void onSendExtraCommand(String[] strArr, String str, String str2, Bundle bundle) throws RemoteException;

    void setCallback(ILocMonitorCallback iLocMonitorCallback) throws RemoteException;

    void updateConfig(Map map) throws RemoteException;

    public static class Default implements ILocMonitorService {
        @Override // com.vivo.dr.ILocMonitorService
        public void setCallback(ILocMonitorCallback callback) throws RemoteException {
        }

        @Override // com.vivo.dr.ILocMonitorService
        public void updateConfig(Map config) throws RemoteException {
        }

        @Override // com.vivo.dr.ILocMonitorService
        public void onNavigatingStatusChanged(boolean nav) throws RemoteException {
        }

        @Override // com.vivo.dr.ILocMonitorService
        public void onProviderRequestChanged(String provider, String[] pkgList) throws RemoteException {
        }

        @Override // com.vivo.dr.ILocMonitorService
        public void onReportGpsLocation(boolean started, Location location) throws RemoteException {
        }

        @Override // com.vivo.dr.ILocMonitorService
        public void onReportLocation(String provider, Location location) throws RemoteException {
        }

        @Override // com.vivo.dr.ILocMonitorService
        public void onReportSvStatus(GnssStatus gnssStatus) throws RemoteException {
        }

        @Override // com.vivo.dr.ILocMonitorService
        public void onSendExtraCommand(String[] pkg, String provider, String command, Bundle extras) throws RemoteException {
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return null;
        }
    }

    public static abstract class Stub extends Binder implements ILocMonitorService {
        static final int TRANSACTION_onNavigatingStatusChanged = 3;
        static final int TRANSACTION_onProviderRequestChanged = 4;
        static final int TRANSACTION_onReportGpsLocation = 5;
        static final int TRANSACTION_onReportLocation = 6;
        static final int TRANSACTION_onReportSvStatus = 7;
        static final int TRANSACTION_onSendExtraCommand = 8;
        static final int TRANSACTION_setCallback = 1;
        static final int TRANSACTION_updateConfig = 2;

        public Stub() {
            attachInterface(this, ILocMonitorService.DESCRIPTOR);
        }

        public static ILocMonitorService asInterface(IBinder obj) {
            if (obj == null) {
                return null;
            }
            IInterface iin = obj.queryLocalInterface(ILocMonitorService.DESCRIPTOR);
            if (iin != null && (iin instanceof ILocMonitorService)) {
                return (ILocMonitorService) iin;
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
                data.enforceInterface(ILocMonitorService.DESCRIPTOR);
            }
            if (code == 1598968902) {
                reply.writeString(ILocMonitorService.DESCRIPTOR);
                return true;
            }
            switch (code) {
                case 1:
                    ILocMonitorCallback _arg0 = ILocMonitorCallback.Stub.asInterface(data.readStrongBinder());
                    data.enforceNoDataAvail();
                    setCallback(_arg0);
                    return true;
                case 2:
                    ClassLoader cl = getClass().getClassLoader();
                    Map _arg02 = data.readHashMap(cl);
                    data.enforceNoDataAvail();
                    updateConfig(_arg02);
                    return true;
                case 3:
                    boolean _arg03 = data.readBoolean();
                    data.enforceNoDataAvail();
                    onNavigatingStatusChanged(_arg03);
                    return true;
                case 4:
                    String _arg04 = data.readString();
                    String[] _arg1 = data.createStringArray();
                    data.enforceNoDataAvail();
                    onProviderRequestChanged(_arg04, _arg1);
                    return true;
                case 5:
                    boolean _arg05 = data.readBoolean();
                    Location _arg12 = (Location) data.readTypedObject(Location.CREATOR);
                    data.enforceNoDataAvail();
                    onReportGpsLocation(_arg05, _arg12);
                    return true;
                case 6:
                    String _arg06 = data.readString();
                    Location _arg13 = (Location) data.readTypedObject(Location.CREATOR);
                    data.enforceNoDataAvail();
                    onReportLocation(_arg06, _arg13);
                    return true;
                case 7:
                    GnssStatus _arg07 = (GnssStatus) data.readTypedObject(GnssStatus.CREATOR);
                    data.enforceNoDataAvail();
                    onReportSvStatus(_arg07);
                    return true;
                case 8:
                    String[] _arg08 = data.createStringArray();
                    String _arg14 = data.readString();
                    String _arg2 = data.readString();
                    Bundle _arg3 = (Bundle) data.readTypedObject(Bundle.CREATOR);
                    data.enforceNoDataAvail();
                    onSendExtraCommand(_arg08, _arg14, _arg2, _arg3);
                    return true;
                default:
                    return super.onTransact(code, data, reply, flags);
            }
        }

        private static class Proxy implements ILocMonitorService {
            private IBinder mRemote;

            Proxy(IBinder remote) {
                this.mRemote = remote;
            }

            @Override // android.os.IInterface
            public IBinder asBinder() {
                return this.mRemote;
            }

            public String getInterfaceDescriptor() {
                return ILocMonitorService.DESCRIPTOR;
            }

            @Override // com.vivo.dr.ILocMonitorService
            public void setCallback(ILocMonitorCallback callback) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(ILocMonitorService.DESCRIPTOR);
                    _data.writeStrongInterface(callback);
                    this.mRemote.transact(1, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.dr.ILocMonitorService
            public void updateConfig(Map config) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(ILocMonitorService.DESCRIPTOR);
                    _data.writeMap(config);
                    this.mRemote.transact(2, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.dr.ILocMonitorService
            public void onNavigatingStatusChanged(boolean nav) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(ILocMonitorService.DESCRIPTOR);
                    _data.writeBoolean(nav);
                    this.mRemote.transact(3, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.dr.ILocMonitorService
            public void onProviderRequestChanged(String provider, String[] pkgList) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(ILocMonitorService.DESCRIPTOR);
                    _data.writeString(provider);
                    _data.writeStringArray(pkgList);
                    this.mRemote.transact(4, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.dr.ILocMonitorService
            public void onReportGpsLocation(boolean started, Location location) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(ILocMonitorService.DESCRIPTOR);
                    _data.writeBoolean(started);
                    _data.writeTypedObject(location, 0);
                    this.mRemote.transact(5, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.dr.ILocMonitorService
            public void onReportLocation(String provider, Location location) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(ILocMonitorService.DESCRIPTOR);
                    _data.writeString(provider);
                    _data.writeTypedObject(location, 0);
                    this.mRemote.transact(6, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.dr.ILocMonitorService
            public void onReportSvStatus(GnssStatus gnssStatus) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(ILocMonitorService.DESCRIPTOR);
                    _data.writeTypedObject(gnssStatus, 0);
                    this.mRemote.transact(7, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.dr.ILocMonitorService
            public void onSendExtraCommand(String[] pkg, String provider, String command, Bundle extras) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(ILocMonitorService.DESCRIPTOR);
                    _data.writeStringArray(pkg);
                    _data.writeString(provider);
                    _data.writeString(command);
                    _data.writeTypedObject(extras, 0);
                    this.mRemote.transact(8, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }
        }
    }
}
