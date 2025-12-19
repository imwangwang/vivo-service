package vendor.mediatek.hardware.gpuserv;

import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.RemoteException;

/* loaded from: classes.dex */
public interface ICodeEnum extends IInterface {
    public static final String DESCRIPTOR = "vendor$mediatek$hardware$gpuserv$ICodeEnum".replace('$', '.');
    public static final int ERROR_BAD_PARAM = -2;
    public static final int ERROR_GENERAL = -1;
    public static final int ERROR_LACK_OF_DATA = -5;
    public static final int ERROR_LICENSE_OUTDATED = -10;
    public static final int ERROR_LICENSE_VERIFY = -9;
    public static final int ERROR_NOT_READY = -3;
    public static final int ERROR_NOT_SUPPORT = -7;
    public static final int ERROR_OUT_OF_MEMORY = -4;
    public static final int ERROR_SERVICE_NA = -8;
    public static final int ERROR_SUCCESS = 0;
    public static final int ERROR_UNINITIALIZED = -6;
    public static final String HASH = "7c4ba80d84b06fa23f7d1839f603495c94d391de";
    public static final int OPT_DEBUG = 1;
    public static final int OPT_LOGFILE_ON = 2;
    public static final int PERF_COMMAND_CUSTOM = 1;
    public static final int PERF_COMMAND_SCENARIO = 0;
    public static final int TG_DEFAULT = 0;
    public static final int TG_OTHER = 3;
    public static final int TG_RENDER = 1;
    public static final int TG_RENDERWORK = 2;
    public static final int VERSION = 2;

    String getInterfaceHash() throws RemoteException;

    int getInterfaceVersion() throws RemoteException;

    public static class Default implements ICodeEnum {
        @Override // vendor.mediatek.hardware.gpuserv.ICodeEnum
        public int getInterfaceVersion() {
            return 0;
        }

        @Override // vendor.mediatek.hardware.gpuserv.ICodeEnum
        public String getInterfaceHash() {
            return "";
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return null;
        }
    }

    public static abstract class Stub extends Binder implements ICodeEnum {
        static final int TRANSACTION_getInterfaceHash = 16777214;
        static final int TRANSACTION_getInterfaceVersion = 16777215;

        public Stub() {
            markVintfStability();
            attachInterface(this, DESCRIPTOR);
        }

        public static ICodeEnum asInterface(IBinder obj) {
            if (obj == null) {
                return null;
            }
            IInterface iin = obj.queryLocalInterface(DESCRIPTOR);
            if (iin != null && (iin instanceof ICodeEnum)) {
                return (ICodeEnum) iin;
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
            return super.onTransact(code, data, reply, flags);
        }

        private static class Proxy implements ICodeEnum {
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

            @Override // vendor.mediatek.hardware.gpuserv.ICodeEnum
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

            @Override // vendor.mediatek.hardware.gpuserv.ICodeEnum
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
