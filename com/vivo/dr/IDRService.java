package com.vivo.dr;

import android.location.GnssStatus;
import android.location.Location;
import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.RemoteException;
import com.vivo.dr.IDRClient;

/* loaded from: classes.dex */
public interface IDRService extends IInterface {
    public static final String DESCRIPTOR = "com.vivo.dr.IDRService";

    void setListener(IDRClient iDRClient) throws RemoteException;

    void start() throws RemoteException;

    void stop() throws RemoteException;

    void updateDRConfig(int i, int i2) throws RemoteException;

    void updateDRConfig_v2(int i, int i2, boolean z) throws RemoteException;

    void updateLocationChanged(Location location) throws RemoteException;

    void updateNmeaChanged(String str, long j) throws RemoteException;

    void updateSatelliteStatusChanged(int i, int[] iArr, float[] fArr, float[] fArr2, float[] fArr3, float[] fArr4) throws RemoteException;

    void updateSatelliteStatusChanged_v2(GnssStatus gnssStatus) throws RemoteException;

    public static class Default implements IDRService {
        @Override // com.vivo.dr.IDRService
        public void start() throws RemoteException {
        }

        @Override // com.vivo.dr.IDRService
        public void stop() throws RemoteException {
        }

        @Override // com.vivo.dr.IDRService
        public void setListener(IDRClient client) throws RemoteException {
        }

        @Override // com.vivo.dr.IDRService
        public void updateLocationChanged(Location location) throws RemoteException {
        }

        @Override // com.vivo.dr.IDRService
        public void updateSatelliteStatusChanged(int svCount, int[] prnWithFlags, float[] cn0s, float[] elevations, float[] azimuths, float[] carrierFreqs) throws RemoteException {
        }

        @Override // com.vivo.dr.IDRService
        public void updateNmeaChanged(String nmea, long time) throws RemoteException {
        }

        @Override // com.vivo.dr.IDRService
        public void updateDRConfig(int mode, int vdrMaxPredictTime) throws RemoteException {
        }

        @Override // com.vivo.dr.IDRService
        public void updateDRConfig_v2(int mode, int vdrMaxPredictTime, boolean dcStatus) throws RemoteException {
        }

        @Override // com.vivo.dr.IDRService
        public void updateSatelliteStatusChanged_v2(GnssStatus gnssStatus) throws RemoteException {
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return null;
        }
    }

    public static abstract class Stub extends Binder implements IDRService {
        static final int TRANSACTION_setListener = 3;
        static final int TRANSACTION_start = 1;
        static final int TRANSACTION_stop = 2;
        static final int TRANSACTION_updateDRConfig = 7;
        static final int TRANSACTION_updateDRConfig_v2 = 8;
        static final int TRANSACTION_updateLocationChanged = 4;
        static final int TRANSACTION_updateNmeaChanged = 6;
        static final int TRANSACTION_updateSatelliteStatusChanged = 5;
        static final int TRANSACTION_updateSatelliteStatusChanged_v2 = 9;

        public Stub() {
            attachInterface(this, IDRService.DESCRIPTOR);
        }

        public static IDRService asInterface(IBinder obj) {
            if (obj == null) {
                return null;
            }
            IInterface iin = obj.queryLocalInterface(IDRService.DESCRIPTOR);
            if (iin != null && (iin instanceof IDRService)) {
                return (IDRService) iin;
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
                data.enforceInterface(IDRService.DESCRIPTOR);
            }
            if (code == 1598968902) {
                reply.writeString(IDRService.DESCRIPTOR);
                return true;
            }
            switch (code) {
                case 1:
                    start();
                    return true;
                case 2:
                    stop();
                    return true;
                case 3:
                    IDRClient _arg0 = IDRClient.Stub.asInterface(data.readStrongBinder());
                    data.enforceNoDataAvail();
                    setListener(_arg0);
                    return true;
                case 4:
                    Location _arg02 = (Location) data.readTypedObject(Location.CREATOR);
                    data.enforceNoDataAvail();
                    updateLocationChanged(_arg02);
                    return true;
                case 5:
                    int _arg03 = data.readInt();
                    int[] _arg1 = data.createIntArray();
                    float[] _arg2 = data.createFloatArray();
                    float[] _arg3 = data.createFloatArray();
                    float[] _arg4 = data.createFloatArray();
                    float[] _arg5 = data.createFloatArray();
                    data.enforceNoDataAvail();
                    updateSatelliteStatusChanged(_arg03, _arg1, _arg2, _arg3, _arg4, _arg5);
                    return true;
                case 6:
                    String _arg04 = data.readString();
                    long _arg12 = data.readLong();
                    data.enforceNoDataAvail();
                    updateNmeaChanged(_arg04, _arg12);
                    return true;
                case 7:
                    int _arg05 = data.readInt();
                    int _arg13 = data.readInt();
                    data.enforceNoDataAvail();
                    updateDRConfig(_arg05, _arg13);
                    return true;
                case 8:
                    int _arg06 = data.readInt();
                    int _arg14 = data.readInt();
                    boolean _arg22 = data.readBoolean();
                    data.enforceNoDataAvail();
                    updateDRConfig_v2(_arg06, _arg14, _arg22);
                    return true;
                case 9:
                    GnssStatus _arg07 = (GnssStatus) data.readTypedObject(GnssStatus.CREATOR);
                    data.enforceNoDataAvail();
                    updateSatelliteStatusChanged_v2(_arg07);
                    return true;
                default:
                    return super.onTransact(code, data, reply, flags);
            }
        }

        private static class Proxy implements IDRService {
            private IBinder mRemote;

            Proxy(IBinder remote) {
                this.mRemote = remote;
            }

            @Override // android.os.IInterface
            public IBinder asBinder() {
                return this.mRemote;
            }

            public String getInterfaceDescriptor() {
                return IDRService.DESCRIPTOR;
            }

            @Override // com.vivo.dr.IDRService
            public void start() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IDRService.DESCRIPTOR);
                    this.mRemote.transact(1, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.dr.IDRService
            public void stop() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IDRService.DESCRIPTOR);
                    this.mRemote.transact(2, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.dr.IDRService
            public void setListener(IDRClient client) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IDRService.DESCRIPTOR);
                    _data.writeStrongInterface(client);
                    this.mRemote.transact(3, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.dr.IDRService
            public void updateLocationChanged(Location location) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IDRService.DESCRIPTOR);
                    _data.writeTypedObject(location, 0);
                    this.mRemote.transact(4, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.dr.IDRService
            public void updateSatelliteStatusChanged(int svCount, int[] prnWithFlags, float[] cn0s, float[] elevations, float[] azimuths, float[] carrierFreqs) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IDRService.DESCRIPTOR);
                    _data.writeInt(svCount);
                    _data.writeIntArray(prnWithFlags);
                    _data.writeFloatArray(cn0s);
                    _data.writeFloatArray(elevations);
                    _data.writeFloatArray(azimuths);
                    _data.writeFloatArray(carrierFreqs);
                    this.mRemote.transact(5, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.dr.IDRService
            public void updateNmeaChanged(String nmea, long time) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IDRService.DESCRIPTOR);
                    _data.writeString(nmea);
                    _data.writeLong(time);
                    this.mRemote.transact(6, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.dr.IDRService
            public void updateDRConfig(int mode, int vdrMaxPredictTime) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IDRService.DESCRIPTOR);
                    _data.writeInt(mode);
                    _data.writeInt(vdrMaxPredictTime);
                    this.mRemote.transact(7, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.dr.IDRService
            public void updateDRConfig_v2(int mode, int vdrMaxPredictTime, boolean dcStatus) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IDRService.DESCRIPTOR);
                    _data.writeInt(mode);
                    _data.writeInt(vdrMaxPredictTime);
                    _data.writeBoolean(dcStatus);
                    this.mRemote.transact(8, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.dr.IDRService
            public void updateSatelliteStatusChanged_v2(GnssStatus gnssStatus) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IDRService.DESCRIPTOR);
                    _data.writeTypedObject(gnssStatus, 0);
                    this.mRemote.transact(9, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }
        }
    }
}
