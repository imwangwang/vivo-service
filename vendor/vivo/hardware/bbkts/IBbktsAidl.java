package vendor.vivo.hardware.bbkts;

import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.RemoteException;

/* loaded from: classes.dex */
public interface IBbktsAidl extends IInterface {
    public static final String DESCRIPTOR = "vendor$vivo$hardware$bbkts$IBbktsAidl".replace('$', '.');
    public static final String HASH = "185483b5c8b02d21ffe4e4ad8eb0ac2dceac6ddf";
    public static final int VERSION = 1;

    int FingerGestureSwitch(int i) throws RemoteException;

    int SetAppName(byte[] bArr) throws RemoteException;

    int calling_switch(int i) throws RemoteException;

    int dclick_enable(int i) throws RemoteException;

    int dclick_simulate_switch(int i) throws RemoteException;

    int dclick_switch(int i) throws RemoteException;

    int edge_suppress_switch(int i) throws RemoteException;

    int gesture_letter_switch(int i) throws RemoteException;

    int gesture_sign_switch(int i) throws RemoteException;

    int gesture_switch(int i) throws RemoteException;

    int gesture_switch_export(int i) throws RemoteException;

    String getInterfaceHash() throws RemoteException;

    int getInterfaceVersion() throws RemoteException;

    String getVtsDevicesInfo(int i, String str) throws RemoteException;

    int get_driverIC_name() throws RemoteException;

    int gloves_mode_switch(int i) throws RemoteException;

    int lcd_state_set(int i) throws RemoteException;

    int sensor_rx_tx() throws RemoteException;

    int swipe_wakeup_switch(int i) throws RemoteException;

    String touchScreenSysFileRead(String str) throws RemoteException;

    int touchScreenSysFileWrite(String str, String str2) throws RemoteException;

    String vtsSysFileRead(int i, String str) throws RemoteException;

    int vtsSysFileWrite(int i, String str, String str2) throws RemoteException;

    public static class Default implements IBbktsAidl {
        @Override // vendor.vivo.hardware.bbkts.IBbktsAidl
        public int FingerGestureSwitch(int state) throws RemoteException {
            return 0;
        }

        @Override // vendor.vivo.hardware.bbkts.IBbktsAidl
        public int SetAppName(byte[] name) throws RemoteException {
            return 0;
        }

        @Override // vendor.vivo.hardware.bbkts.IBbktsAidl
        public int calling_switch(int state) throws RemoteException {
            return 0;
        }

        @Override // vendor.vivo.hardware.bbkts.IBbktsAidl
        public int dclick_enable(int state) throws RemoteException {
            return 0;
        }

        @Override // vendor.vivo.hardware.bbkts.IBbktsAidl
        public int dclick_simulate_switch(int enable) throws RemoteException {
            return 0;
        }

        @Override // vendor.vivo.hardware.bbkts.IBbktsAidl
        public int dclick_switch(int enable) throws RemoteException {
            return 0;
        }

        @Override // vendor.vivo.hardware.bbkts.IBbktsAidl
        public int edge_suppress_switch(int state) throws RemoteException {
            return 0;
        }

        @Override // vendor.vivo.hardware.bbkts.IBbktsAidl
        public int gesture_letter_switch(int enable) throws RemoteException {
            return 0;
        }

        @Override // vendor.vivo.hardware.bbkts.IBbktsAidl
        public int gesture_sign_switch(int enable) throws RemoteException {
            return 0;
        }

        @Override // vendor.vivo.hardware.bbkts.IBbktsAidl
        public int gesture_switch(int enable) throws RemoteException {
            return 0;
        }

        @Override // vendor.vivo.hardware.bbkts.IBbktsAidl
        public int gesture_switch_export(int enable) throws RemoteException {
            return 0;
        }

        @Override // vendor.vivo.hardware.bbkts.IBbktsAidl
        public String getVtsDevicesInfo(int index, String cmd) throws RemoteException {
            return null;
        }

        @Override // vendor.vivo.hardware.bbkts.IBbktsAidl
        public int get_driverIC_name() throws RemoteException {
            return 0;
        }

        @Override // vendor.vivo.hardware.bbkts.IBbktsAidl
        public int gloves_mode_switch(int enable) throws RemoteException {
            return 0;
        }

        @Override // vendor.vivo.hardware.bbkts.IBbktsAidl
        public int lcd_state_set(int state) throws RemoteException {
            return 0;
        }

        @Override // vendor.vivo.hardware.bbkts.IBbktsAidl
        public int sensor_rx_tx() throws RemoteException {
            return 0;
        }

        @Override // vendor.vivo.hardware.bbkts.IBbktsAidl
        public int swipe_wakeup_switch(int state) throws RemoteException {
            return 0;
        }

        @Override // vendor.vivo.hardware.bbkts.IBbktsAidl
        public String touchScreenSysFileRead(String node) throws RemoteException {
            return null;
        }

        @Override // vendor.vivo.hardware.bbkts.IBbktsAidl
        public int touchScreenSysFileWrite(String node, String cmd) throws RemoteException {
            return 0;
        }

        @Override // vendor.vivo.hardware.bbkts.IBbktsAidl
        public String vtsSysFileRead(int index, String node) throws RemoteException {
            return null;
        }

        @Override // vendor.vivo.hardware.bbkts.IBbktsAidl
        public int vtsSysFileWrite(int index, String node, String cmd) throws RemoteException {
            return 0;
        }

        @Override // vendor.vivo.hardware.bbkts.IBbktsAidl
        public int getInterfaceVersion() {
            return 0;
        }

        @Override // vendor.vivo.hardware.bbkts.IBbktsAidl
        public String getInterfaceHash() {
            return "";
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return null;
        }
    }

    public static abstract class Stub extends Binder implements IBbktsAidl {
        static final int TRANSACTION_FingerGestureSwitch = 1;
        static final int TRANSACTION_SetAppName = 2;
        static final int TRANSACTION_calling_switch = 3;
        static final int TRANSACTION_dclick_enable = 4;
        static final int TRANSACTION_dclick_simulate_switch = 5;
        static final int TRANSACTION_dclick_switch = 6;
        static final int TRANSACTION_edge_suppress_switch = 7;
        static final int TRANSACTION_gesture_letter_switch = 8;
        static final int TRANSACTION_gesture_sign_switch = 9;
        static final int TRANSACTION_gesture_switch = 10;
        static final int TRANSACTION_gesture_switch_export = 11;
        static final int TRANSACTION_getInterfaceHash = 16777214;
        static final int TRANSACTION_getInterfaceVersion = 16777215;
        static final int TRANSACTION_getVtsDevicesInfo = 12;
        static final int TRANSACTION_get_driverIC_name = 13;
        static final int TRANSACTION_gloves_mode_switch = 14;
        static final int TRANSACTION_lcd_state_set = 15;
        static final int TRANSACTION_sensor_rx_tx = 16;
        static final int TRANSACTION_swipe_wakeup_switch = 17;
        static final int TRANSACTION_touchScreenSysFileRead = 18;
        static final int TRANSACTION_touchScreenSysFileWrite = 19;
        static final int TRANSACTION_vtsSysFileRead = 20;
        static final int TRANSACTION_vtsSysFileWrite = 21;

        public Stub() {
            markVintfStability();
            attachInterface(this, DESCRIPTOR);
        }

        public static IBbktsAidl asInterface(IBinder obj) {
            if (obj == null) {
                return null;
            }
            IInterface iin = obj.queryLocalInterface(DESCRIPTOR);
            if (iin != null && (iin instanceof IBbktsAidl)) {
                return (IBbktsAidl) iin;
            }
            return new Proxy(obj);
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return this;
        }

        @Override // android.os.Binder
        public boolean onTransact(int code, Parcel data, Parcel reply, int flags) throws RemoteException {
            String descriptor = DESCRIPTOR;
            if (code >= 1 && code <= 16777215) {
                data.enforceInterface(descriptor);
            }
            if (code == 1598968902) {
                reply.writeString(descriptor);
                return true;
            }
            if (code == 16777215) {
                reply.writeNoException();
                reply.writeInt(getInterfaceVersion());
                return true;
            }
            if (code == TRANSACTION_getInterfaceHash) {
                reply.writeNoException();
                reply.writeString(getInterfaceHash());
                return true;
            }
            switch (code) {
                case 1:
                    int _arg0 = data.readInt();
                    data.enforceNoDataAvail();
                    int _result = FingerGestureSwitch(_arg0);
                    reply.writeNoException();
                    reply.writeInt(_result);
                    return true;
                case 2:
                    byte[] _arg02 = data.createByteArray();
                    data.enforceNoDataAvail();
                    int _result2 = SetAppName(_arg02);
                    reply.writeNoException();
                    reply.writeInt(_result2);
                    return true;
                case 3:
                    int _arg03 = data.readInt();
                    data.enforceNoDataAvail();
                    int _result3 = calling_switch(_arg03);
                    reply.writeNoException();
                    reply.writeInt(_result3);
                    return true;
                case 4:
                    int _arg04 = data.readInt();
                    data.enforceNoDataAvail();
                    int _result4 = dclick_enable(_arg04);
                    reply.writeNoException();
                    reply.writeInt(_result4);
                    return true;
                case 5:
                    int _arg05 = data.readInt();
                    data.enforceNoDataAvail();
                    int _result5 = dclick_simulate_switch(_arg05);
                    reply.writeNoException();
                    reply.writeInt(_result5);
                    return true;
                case 6:
                    int _arg06 = data.readInt();
                    data.enforceNoDataAvail();
                    int _result6 = dclick_switch(_arg06);
                    reply.writeNoException();
                    reply.writeInt(_result6);
                    return true;
                case 7:
                    int _arg07 = data.readInt();
                    data.enforceNoDataAvail();
                    int _result7 = edge_suppress_switch(_arg07);
                    reply.writeNoException();
                    reply.writeInt(_result7);
                    return true;
                case 8:
                    int _arg08 = data.readInt();
                    data.enforceNoDataAvail();
                    int _result8 = gesture_letter_switch(_arg08);
                    reply.writeNoException();
                    reply.writeInt(_result8);
                    return true;
                case 9:
                    int _arg09 = data.readInt();
                    data.enforceNoDataAvail();
                    int _result9 = gesture_sign_switch(_arg09);
                    reply.writeNoException();
                    reply.writeInt(_result9);
                    return true;
                case 10:
                    int _arg010 = data.readInt();
                    data.enforceNoDataAvail();
                    int _result10 = gesture_switch(_arg010);
                    reply.writeNoException();
                    reply.writeInt(_result10);
                    return true;
                case 11:
                    int _arg011 = data.readInt();
                    data.enforceNoDataAvail();
                    int _result11 = gesture_switch_export(_arg011);
                    reply.writeNoException();
                    reply.writeInt(_result11);
                    return true;
                case 12:
                    int _arg012 = data.readInt();
                    String _arg1 = data.readString();
                    data.enforceNoDataAvail();
                    String _result12 = getVtsDevicesInfo(_arg012, _arg1);
                    reply.writeNoException();
                    reply.writeString(_result12);
                    return true;
                case 13:
                    int _result13 = get_driverIC_name();
                    reply.writeNoException();
                    reply.writeInt(_result13);
                    return true;
                case 14:
                    int _arg013 = data.readInt();
                    data.enforceNoDataAvail();
                    int _result14 = gloves_mode_switch(_arg013);
                    reply.writeNoException();
                    reply.writeInt(_result14);
                    return true;
                case 15:
                    int _arg014 = data.readInt();
                    data.enforceNoDataAvail();
                    int _result15 = lcd_state_set(_arg014);
                    reply.writeNoException();
                    reply.writeInt(_result15);
                    return true;
                case 16:
                    int _result16 = sensor_rx_tx();
                    reply.writeNoException();
                    reply.writeInt(_result16);
                    return true;
                case 17:
                    int _arg015 = data.readInt();
                    data.enforceNoDataAvail();
                    int _result17 = swipe_wakeup_switch(_arg015);
                    reply.writeNoException();
                    reply.writeInt(_result17);
                    return true;
                case 18:
                    String _arg016 = data.readString();
                    data.enforceNoDataAvail();
                    String _result18 = touchScreenSysFileRead(_arg016);
                    reply.writeNoException();
                    reply.writeString(_result18);
                    return true;
                case 19:
                    String _arg017 = data.readString();
                    String _arg12 = data.readString();
                    data.enforceNoDataAvail();
                    int _result19 = touchScreenSysFileWrite(_arg017, _arg12);
                    reply.writeNoException();
                    reply.writeInt(_result19);
                    return true;
                case 20:
                    int _arg018 = data.readInt();
                    String _arg13 = data.readString();
                    data.enforceNoDataAvail();
                    String _result20 = vtsSysFileRead(_arg018, _arg13);
                    reply.writeNoException();
                    reply.writeString(_result20);
                    return true;
                case 21:
                    int _arg019 = data.readInt();
                    String _arg14 = data.readString();
                    String _arg2 = data.readString();
                    data.enforceNoDataAvail();
                    int _result21 = vtsSysFileWrite(_arg019, _arg14, _arg2);
                    reply.writeNoException();
                    reply.writeInt(_result21);
                    return true;
                default:
                    return super.onTransact(code, data, reply, flags);
            }
        }

        private static class Proxy implements IBbktsAidl {
            private IBinder mRemote;
            private int mCachedVersion = -1;
            private String mCachedHash = "-1";

            Proxy(IBinder remote) {
                this.mRemote = remote;
            }

            @Override // android.os.IInterface
            public IBinder asBinder() {
                return this.mRemote;
            }

            public String getInterfaceDescriptor() {
                return DESCRIPTOR;
            }

            @Override // vendor.vivo.hardware.bbkts.IBbktsAidl
            public int FingerGestureSwitch(int state) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(state);
                    boolean _status = this.mRemote.transact(1, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method FingerGestureSwitch is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.bbkts.IBbktsAidl
            public int SetAppName(byte[] name) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeByteArray(name);
                    boolean _status = this.mRemote.transact(2, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method SetAppName is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.bbkts.IBbktsAidl
            public int calling_switch(int state) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(state);
                    boolean _status = this.mRemote.transact(3, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method calling_switch is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.bbkts.IBbktsAidl
            public int dclick_enable(int state) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(state);
                    boolean _status = this.mRemote.transact(4, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method dclick_enable is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.bbkts.IBbktsAidl
            public int dclick_simulate_switch(int enable) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(enable);
                    boolean _status = this.mRemote.transact(5, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method dclick_simulate_switch is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.bbkts.IBbktsAidl
            public int dclick_switch(int enable) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(enable);
                    boolean _status = this.mRemote.transact(6, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method dclick_switch is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.bbkts.IBbktsAidl
            public int edge_suppress_switch(int state) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(state);
                    boolean _status = this.mRemote.transact(7, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method edge_suppress_switch is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.bbkts.IBbktsAidl
            public int gesture_letter_switch(int enable) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(enable);
                    boolean _status = this.mRemote.transact(8, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method gesture_letter_switch is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.bbkts.IBbktsAidl
            public int gesture_sign_switch(int enable) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(enable);
                    boolean _status = this.mRemote.transact(9, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method gesture_sign_switch is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.bbkts.IBbktsAidl
            public int gesture_switch(int enable) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(enable);
                    boolean _status = this.mRemote.transact(10, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method gesture_switch is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.bbkts.IBbktsAidl
            public int gesture_switch_export(int enable) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(enable);
                    boolean _status = this.mRemote.transact(11, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method gesture_switch_export is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.bbkts.IBbktsAidl
            public String getVtsDevicesInfo(int index, String cmd) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(index);
                    _data.writeString(cmd);
                    boolean _status = this.mRemote.transact(12, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method getVtsDevicesInfo is unimplemented.");
                    }
                    _reply.readException();
                    String _result = _reply.readString();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.bbkts.IBbktsAidl
            public int get_driverIC_name() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    boolean _status = this.mRemote.transact(13, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method get_driverIC_name is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.bbkts.IBbktsAidl
            public int gloves_mode_switch(int enable) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(enable);
                    boolean _status = this.mRemote.transact(14, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method gloves_mode_switch is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.bbkts.IBbktsAidl
            public int lcd_state_set(int state) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(state);
                    boolean _status = this.mRemote.transact(15, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method lcd_state_set is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.bbkts.IBbktsAidl
            public int sensor_rx_tx() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    boolean _status = this.mRemote.transact(16, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method sensor_rx_tx is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.bbkts.IBbktsAidl
            public int swipe_wakeup_switch(int state) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(state);
                    boolean _status = this.mRemote.transact(17, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method swipe_wakeup_switch is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.bbkts.IBbktsAidl
            public String touchScreenSysFileRead(String node) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(node);
                    boolean _status = this.mRemote.transact(18, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method touchScreenSysFileRead is unimplemented.");
                    }
                    _reply.readException();
                    String _result = _reply.readString();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.bbkts.IBbktsAidl
            public int touchScreenSysFileWrite(String node, String cmd) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(node);
                    _data.writeString(cmd);
                    boolean _status = this.mRemote.transact(19, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method touchScreenSysFileWrite is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.bbkts.IBbktsAidl
            public String vtsSysFileRead(int index, String node) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(index);
                    _data.writeString(node);
                    boolean _status = this.mRemote.transact(20, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method vtsSysFileRead is unimplemented.");
                    }
                    _reply.readException();
                    String _result = _reply.readString();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.bbkts.IBbktsAidl
            public int vtsSysFileWrite(int index, String node, String cmd) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(index);
                    _data.writeString(node);
                    _data.writeString(cmd);
                    boolean _status = this.mRemote.transact(21, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method vtsSysFileWrite is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.bbkts.IBbktsAidl
            public int getInterfaceVersion() throws RemoteException {
                if (this.mCachedVersion == -1) {
                    Parcel data = Parcel.obtain(asBinder());
                    Parcel reply = Parcel.obtain();
                    try {
                        data.writeInterfaceToken(DESCRIPTOR);
                        this.mRemote.transact(16777215, data, reply, 0);
                        reply.readException();
                        this.mCachedVersion = reply.readInt();
                    } finally {
                        reply.recycle();
                        data.recycle();
                    }
                }
                return this.mCachedVersion;
            }

            @Override // vendor.vivo.hardware.bbkts.IBbktsAidl
            public synchronized String getInterfaceHash() throws RemoteException {
                if ("-1".equals(this.mCachedHash)) {
                    Parcel data = Parcel.obtain(asBinder());
                    Parcel reply = Parcel.obtain();
                    try {
                        data.writeInterfaceToken(DESCRIPTOR);
                        this.mRemote.transact(Stub.TRANSACTION_getInterfaceHash, data, reply, 0);
                        reply.readException();
                        this.mCachedHash = reply.readString();
                        reply.recycle();
                        data.recycle();
                    } catch (Throwable th) {
                        reply.recycle();
                        data.recycle();
                        throw th;
                    }
                }
                return this.mCachedHash;
            }
        }
    }
}
