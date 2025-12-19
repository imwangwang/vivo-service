package vendor.vivo.hardware.lcmctl.V1_0;

import android.os.HidlSupport;
import android.os.HwBinder;
import android.os.HwBlob;
import android.os.HwParcel;
import android.os.IHwBinder;
import android.os.IHwInterface;
import android.os.NativeHandle;
import android.os.RemoteException;
import com.android.server.wm.VivoMultiWindowConfig;
import com.android.vivoservices.x.android.hidl.base.V1_0.DebugInfo;
import com.android.vivoservices.x.android.hidl.base.V1_0.IBase;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.Objects;
import vendor.vivoservices.x.com.google.common.base.Ascii;
import vendor.vivoservices.x.com.google.common.primitives.UnsignedBytes;

/* loaded from: classes.dex */
public interface ILcmCtl extends IBase {
    public static final String kInterfaceName = "vendor.vivo.hardware.lcmctl@1.0::ILcmCtl";

    @Override // com.android.vivoservices.x.android.hidl.base.V1_0.IBase
    IHwBinder asBinder();

    @Override // com.android.vivoservices.x.android.hidl.base.V1_0.IBase
    void debug(NativeHandle nativeHandle, ArrayList<String> arrayList) throws RemoteException;

    int getAclLevel() throws RemoteException;

    int getBacklightLevel() throws RemoteException;

    int getCabcLevel() throws RemoteException;

    int getColourGamut() throws RemoteException;

    int getDcDimingValue() throws RemoteException;

    @Override // com.android.vivoservices.x.android.hidl.base.V1_0.IBase
    DebugInfo getDebugInfo() throws RemoteException;

    int getEsdCheckEnable() throws RemoteException;

    int getEsdCheckPs() throws RemoteException;

    String getFeatureAttribute(String str, String str2, String str3) throws RemoteException;

    String getFeatureVersion() throws RemoteException;

    @Override // com.android.vivoservices.x.android.hidl.base.V1_0.IBase
    ArrayList<byte[]> getHashChain() throws RemoteException;

    int getHbmLevel() throws RemoteException;

    int getMaxSreLevel() throws RemoteException;

    int getOreLevel() throws RemoteException;

    int getPanelDiming() throws RemoteException;

    int getPanelID() throws RemoteException;

    String getProp(String str, String str2) throws RemoteException;

    String getPropVersion() throws RemoteException;

    int getSreEnable() throws RemoteException;

    int getSreLevel() throws RemoteException;

    boolean hasFeature(String str) throws RemoteException;

    boolean hasProperty(String str) throws RemoteException;

    @Override // com.android.vivoservices.x.android.hidl.base.V1_0.IBase
    ArrayList<String> interfaceChain() throws RemoteException;

    @Override // com.android.vivoservices.x.android.hidl.base.V1_0.IBase
    String interfaceDescriptor() throws RemoteException;

    boolean isFeatureSupport() throws RemoteException;

    boolean isFileExist(String str) throws RemoteException;

    boolean isPropSupport() throws RemoteException;

    int lcmTests() throws RemoteException;

    @Override // com.android.vivoservices.x.android.hidl.base.V1_0.IBase
    boolean linkToDeath(IHwBinder.DeathRecipient deathRecipient, long j) throws RemoteException;

    @Override // com.android.vivoservices.x.android.hidl.base.V1_0.IBase
    void notifySyspropsChanged() throws RemoteException;

    @Override // com.android.vivoservices.x.android.hidl.base.V1_0.IBase
    void ping() throws RemoteException;

    int powerModeTest() throws RemoteException;

    String readStringFromFile(String str) throws RemoteException;

    int setAclLevel(int i) throws RemoteException;

    int setCabcLevel(int i) throws RemoteException;

    int setColourGamut(int i) throws RemoteException;

    int setDcDimingValue(int i) throws RemoteException;

    int setDitherLevel(int i, int i2) throws RemoteException;

    int setEsdCheckPs(int i) throws RemoteException;

    @Override // com.android.vivoservices.x.android.hidl.base.V1_0.IBase
    void setHALInstrumentation() throws RemoteException;

    int setHbmLevel(int i) throws RemoteException;

    int setOreLevel(int i) throws RemoteException;

    int setPanelDiming(int i) throws RemoteException;

    boolean setProp(String str, String str2) throws RemoteException;

    int setSreLevel(int i) throws RemoteException;

    int setStcSixZoneConfig(int i) throws RemoteException;

    @Override // com.android.vivoservices.x.android.hidl.base.V1_0.IBase
    boolean unlinkToDeath(IHwBinder.DeathRecipient deathRecipient) throws RemoteException;

    static ILcmCtl asInterface(IHwBinder binder) {
        if (binder == null) {
            return null;
        }
        IHwInterface iface = binder.queryLocalInterface(kInterfaceName);
        if (iface != null && (iface instanceof ILcmCtl)) {
            return (ILcmCtl) iface;
        }
        ILcmCtl proxy = new Proxy(binder);
        try {
            Iterator<String> it = proxy.interfaceChain().iterator();
            while (it.hasNext()) {
                String descriptor = it.next();
                if (descriptor.equals(kInterfaceName)) {
                    return proxy;
                }
            }
        } catch (RemoteException e) {
        }
        return null;
    }

    static ILcmCtl castFrom(IHwInterface iface) {
        if (iface == null) {
            return null;
        }
        return asInterface(iface.asBinder());
    }

    static ILcmCtl getService(String serviceName, boolean retry) throws RemoteException {
        return asInterface(HwBinder.getService(kInterfaceName, serviceName, retry));
    }

    static ILcmCtl getService(boolean retry) throws RemoteException {
        return getService(VivoMultiWindowConfig.KEY_DEFAULT, retry);
    }

    @Deprecated
    static ILcmCtl getService(String serviceName) throws RemoteException {
        return asInterface(HwBinder.getService(kInterfaceName, serviceName));
    }

    @Deprecated
    static ILcmCtl getService() throws RemoteException {
        return getService(VivoMultiWindowConfig.KEY_DEFAULT);
    }

    public static final class Proxy implements ILcmCtl {
        private IHwBinder mRemote;

        public Proxy(IHwBinder remote) {
            this.mRemote = (IHwBinder) Objects.requireNonNull(remote);
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public IHwBinder asBinder() {
            return this.mRemote;
        }

        public String toString() {
            try {
                return interfaceDescriptor() + "@Proxy";
            } catch (RemoteException e) {
                return "[class or subclass of vendor.vivo.hardware.lcmctl@1.0::ILcmCtl]@Proxy";
            }
        }

        public final boolean equals(Object other) {
            return HidlSupport.interfacesEqual(this, other);
        }

        public final int hashCode() {
            return asBinder().hashCode();
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl
        public int getPanelDiming() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(ILcmCtl.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(1, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                int _hidl_out_result = _hidl_reply.readInt32();
                return _hidl_out_result;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl
        public int setPanelDiming(int value) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(ILcmCtl.kInterfaceName);
            _hidl_request.writeInt32(value);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(2, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                int _hidl_out_result = _hidl_reply.readInt32();
                return _hidl_out_result;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl
        public int getColourGamut() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(ILcmCtl.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(3, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                int _hidl_out_result = _hidl_reply.readInt32();
                return _hidl_out_result;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl
        public int setColourGamut(int value) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(ILcmCtl.kInterfaceName);
            _hidl_request.writeInt32(value);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(4, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                int _hidl_out_result = _hidl_reply.readInt32();
                return _hidl_out_result;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl
        public int getOreLevel() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(ILcmCtl.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(5, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                int _hidl_out_result = _hidl_reply.readInt32();
                return _hidl_out_result;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl
        public int setOreLevel(int value) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(ILcmCtl.kInterfaceName);
            _hidl_request.writeInt32(value);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(6, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                int _hidl_out_result = _hidl_reply.readInt32();
                return _hidl_out_result;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl
        public int getHbmLevel() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(ILcmCtl.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(7, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                int _hidl_out_result = _hidl_reply.readInt32();
                return _hidl_out_result;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl
        public int setHbmLevel(int value) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(ILcmCtl.kInterfaceName);
            _hidl_request.writeInt32(value);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(8, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                int _hidl_out_result = _hidl_reply.readInt32();
                return _hidl_out_result;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl
        public int getSreLevel() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(ILcmCtl.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(9, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                int _hidl_out_result = _hidl_reply.readInt32();
                return _hidl_out_result;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl
        public int setSreLevel(int value) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(ILcmCtl.kInterfaceName);
            _hidl_request.writeInt32(value);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(10, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                int _hidl_out_result = _hidl_reply.readInt32();
                return _hidl_out_result;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl
        public int getMaxSreLevel() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(ILcmCtl.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(11, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                int _hidl_out_result = _hidl_reply.readInt32();
                return _hidl_out_result;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl
        public int getAclLevel() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(ILcmCtl.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(12, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                int _hidl_out_result = _hidl_reply.readInt32();
                return _hidl_out_result;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl
        public int setAclLevel(int value) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(ILcmCtl.kInterfaceName);
            _hidl_request.writeInt32(value);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(13, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                int _hidl_out_result = _hidl_reply.readInt32();
                return _hidl_out_result;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl
        public int getCabcLevel() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(ILcmCtl.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(14, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                int _hidl_out_result = _hidl_reply.readInt32();
                return _hidl_out_result;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl
        public int setCabcLevel(int value) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(ILcmCtl.kInterfaceName);
            _hidl_request.writeInt32(value);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(15, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                int _hidl_out_result = _hidl_reply.readInt32();
                return _hidl_out_result;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl
        public int getDcDimingValue() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(ILcmCtl.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(16, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                int _hidl_out_result = _hidl_reply.readInt32();
                return _hidl_out_result;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl
        public int setDcDimingValue(int value) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(ILcmCtl.kInterfaceName);
            _hidl_request.writeInt32(value);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(17, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                int _hidl_out_result = _hidl_reply.readInt32();
                return _hidl_out_result;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl
        public int getEsdCheckEnable() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(ILcmCtl.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(18, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                int _hidl_out_result = _hidl_reply.readInt32();
                return _hidl_out_result;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl
        public int getEsdCheckPs() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(ILcmCtl.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(19, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                int _hidl_out_result = _hidl_reply.readInt32();
                return _hidl_out_result;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl
        public int setEsdCheckPs(int value) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(ILcmCtl.kInterfaceName);
            _hidl_request.writeInt32(value);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(20, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                int _hidl_out_result = _hidl_reply.readInt32();
                return _hidl_out_result;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl
        public int getBacklightLevel() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(ILcmCtl.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(21, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                int _hidl_out_result = _hidl_reply.readInt32();
                return _hidl_out_result;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl
        public int getSreEnable() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(ILcmCtl.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(22, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                int _hidl_out_result = _hidl_reply.readInt32();
                return _hidl_out_result;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl
        public int getPanelID() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(ILcmCtl.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(23, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                int _hidl_out_result = _hidl_reply.readInt32();
                return _hidl_out_result;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl
        public int powerModeTest() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(ILcmCtl.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(24, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                int _hidl_out_result = _hidl_reply.readInt32();
                return _hidl_out_result;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl
        public int lcmTests() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(ILcmCtl.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(25, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                int _hidl_out_result = _hidl_reply.readInt32();
                return _hidl_out_result;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl
        public int setStcSixZoneConfig(int enable) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(ILcmCtl.kInterfaceName);
            _hidl_request.writeInt32(enable);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(26, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                int _hidl_out_result = _hidl_reply.readInt32();
                return _hidl_out_result;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl
        public int setDitherLevel(int displayId, int level) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(ILcmCtl.kInterfaceName);
            _hidl_request.writeInt32(displayId);
            _hidl_request.writeInt32(level);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(27, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                int _hidl_out_result = _hidl_reply.readInt32();
                return _hidl_out_result;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl
        public boolean isFileExist(String path) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(ILcmCtl.kInterfaceName);
            _hidl_request.writeString(path);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(28, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                boolean _hidl_out_result = _hidl_reply.readBool();
                return _hidl_out_result;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl
        public String readStringFromFile(String path) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(ILcmCtl.kInterfaceName);
            _hidl_request.writeString(path);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(29, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                String _hidl_out_result = _hidl_reply.readString();
                return _hidl_out_result;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl
        public boolean isFeatureSupport() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(ILcmCtl.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(30, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                boolean _hidl_out_result = _hidl_reply.readBool();
                return _hidl_out_result;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl
        public String getFeatureVersion() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(ILcmCtl.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(31, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                String _hidl_out_result = _hidl_reply.readString();
                return _hidl_out_result;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl
        public boolean hasFeature(String name) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(ILcmCtl.kInterfaceName);
            _hidl_request.writeString(name);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(32, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                boolean _hidl_out_result = _hidl_reply.readBool();
                return _hidl_out_result;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl
        public String getFeatureAttribute(String feature, String attr, String defaultValue) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(ILcmCtl.kInterfaceName);
            _hidl_request.writeString(feature);
            _hidl_request.writeString(attr);
            _hidl_request.writeString(defaultValue);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(33, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                String _hidl_out_result = _hidl_reply.readString();
                return _hidl_out_result;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl
        public boolean isPropSupport() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(ILcmCtl.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(34, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                boolean _hidl_out_result = _hidl_reply.readBool();
                return _hidl_out_result;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl
        public boolean hasProperty(String name) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(ILcmCtl.kInterfaceName);
            _hidl_request.writeString(name);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(35, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                boolean _hidl_out_result = _hidl_reply.readBool();
                return _hidl_out_result;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl
        public String getPropVersion() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(ILcmCtl.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(36, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                String _hidl_out_result = _hidl_reply.readString();
                return _hidl_out_result;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl
        public String getProp(String prop, String defaultValue) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(ILcmCtl.kInterfaceName);
            _hidl_request.writeString(prop);
            _hidl_request.writeString(defaultValue);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(37, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                String _hidl_out_result = _hidl_reply.readString();
                return _hidl_out_result;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl
        public boolean setProp(String prop, String value) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(ILcmCtl.kInterfaceName);
            _hidl_request.writeString(prop);
            _hidl_request.writeString(value);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(38, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                boolean _hidl_out_result = _hidl_reply.readBool();
                return _hidl_out_result;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public ArrayList<String> interfaceChain() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IBase.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(256067662, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                ArrayList<String> _hidl_out_descriptors = _hidl_reply.readStringVector();
                return _hidl_out_descriptors;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public void debug(NativeHandle fd, ArrayList<String> options) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IBase.kInterfaceName);
            _hidl_request.writeNativeHandle(fd);
            _hidl_request.writeStringVector(options);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(256131655, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public String interfaceDescriptor() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IBase.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(256136003, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                String _hidl_out_descriptor = _hidl_reply.readString();
                return _hidl_out_descriptor;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public ArrayList<byte[]> getHashChain() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IBase.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(256398152, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                ArrayList<byte[]> _hidl_out_hashchain = new ArrayList<>();
                HwBlob _hidl_blob = _hidl_reply.readBuffer(16L);
                int _hidl_vec_size = _hidl_blob.getInt32(8L);
                HwBlob childBlob = _hidl_reply.readEmbeddedBuffer(_hidl_vec_size * 32, _hidl_blob.handle(), 0L, true);
                _hidl_out_hashchain.clear();
                for (int _hidl_index_0 = 0; _hidl_index_0 < _hidl_vec_size; _hidl_index_0++) {
                    byte[] _hidl_vec_element = new byte[32];
                    long _hidl_array_offset_1 = _hidl_index_0 * 32;
                    childBlob.copyToInt8Array(_hidl_array_offset_1, _hidl_vec_element, 32);
                    _hidl_out_hashchain.add(_hidl_vec_element);
                }
                return _hidl_out_hashchain;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public void setHALInstrumentation() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IBase.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(256462420, _hidl_request, _hidl_reply, 1);
                _hidl_request.releaseTemporaryStorage();
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public boolean linkToDeath(IHwBinder.DeathRecipient recipient, long cookie) throws RemoteException {
            return this.mRemote.linkToDeath(recipient, cookie);
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public void ping() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IBase.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(256921159, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public DebugInfo getDebugInfo() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IBase.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(257049926, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                DebugInfo _hidl_out_info = new DebugInfo();
                _hidl_out_info.readFromParcel(_hidl_reply);
                return _hidl_out_info;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public void notifySyspropsChanged() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IBase.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(257120595, _hidl_request, _hidl_reply, 1);
                _hidl_request.releaseTemporaryStorage();
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public boolean unlinkToDeath(IHwBinder.DeathRecipient recipient) throws RemoteException {
            return this.mRemote.unlinkToDeath(recipient);
        }
    }

    public static abstract class Stub extends HwBinder implements ILcmCtl {
        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public IHwBinder asBinder() {
            return this;
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public final ArrayList<String> interfaceChain() {
            return new ArrayList<>(Arrays.asList(ILcmCtl.kInterfaceName, IBase.kInterfaceName));
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public void debug(NativeHandle fd, ArrayList<String> options) {
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public final String interfaceDescriptor() {
            return ILcmCtl.kInterfaceName;
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public final ArrayList<byte[]> getHashChain() {
            return new ArrayList<>(Arrays.asList(new byte[]{-50, 96, -111, 98, 4, -9, 2, 88, -15, -4, -58, -27, -21, 92, 47, 64, Ascii.RS, -10, 51, 91, 95, 63, 54, UnsignedBytes.MAX_POWER_OF_TWO, -21, 90, -9, 52, 81, -70, 97, 51}, new byte[]{-20, Ascii.DEL, -41, -98, -48, 45, -6, -123, -68, 73, -108, 38, -83, -82, 62, -66, 35, -17, 5, 36, -13, -51, 105, 87, 19, -109, 36, -72, 59, Ascii.CAN, -54, 76}));
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public final void setHALInstrumentation() {
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public final boolean linkToDeath(IHwBinder.DeathRecipient recipient, long cookie) {
            return true;
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public final void ping() {
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public final DebugInfo getDebugInfo() {
            DebugInfo info = new DebugInfo();
            info.pid = HidlSupport.getPidIfSharable();
            info.ptr = 0L;
            info.arch = 0;
            return info;
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public final void notifySyspropsChanged() {
            HwBinder.enableInstrumentation();
        }

        @Override // vendor.vivo.hardware.lcmctl.V1_0.ILcmCtl, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public final boolean unlinkToDeath(IHwBinder.DeathRecipient recipient) {
            return true;
        }

        public IHwInterface queryLocalInterface(String descriptor) {
            if (ILcmCtl.kInterfaceName.equals(descriptor)) {
                return this;
            }
            return null;
        }

        public void registerAsService(String serviceName) throws RemoteException {
            registerService(serviceName);
        }

        public String toString() {
            return interfaceDescriptor() + "@Stub";
        }

        public void onTransact(int _hidl_code, HwParcel _hidl_request, HwParcel _hidl_reply, int _hidl_flags) throws RemoteException {
            switch (_hidl_code) {
                case 1:
                    _hidl_request.enforceInterface(ILcmCtl.kInterfaceName);
                    int _hidl_out_result = getPanelDiming();
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeInt32(_hidl_out_result);
                    _hidl_reply.send();
                    return;
                case 2:
                    _hidl_request.enforceInterface(ILcmCtl.kInterfaceName);
                    int value = _hidl_request.readInt32();
                    int _hidl_out_result2 = setPanelDiming(value);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeInt32(_hidl_out_result2);
                    _hidl_reply.send();
                    return;
                case 3:
                    _hidl_request.enforceInterface(ILcmCtl.kInterfaceName);
                    int _hidl_out_result3 = getColourGamut();
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeInt32(_hidl_out_result3);
                    _hidl_reply.send();
                    return;
                case 4:
                    _hidl_request.enforceInterface(ILcmCtl.kInterfaceName);
                    int value2 = _hidl_request.readInt32();
                    int _hidl_out_result4 = setColourGamut(value2);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeInt32(_hidl_out_result4);
                    _hidl_reply.send();
                    return;
                case 5:
                    _hidl_request.enforceInterface(ILcmCtl.kInterfaceName);
                    int _hidl_out_result5 = getOreLevel();
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeInt32(_hidl_out_result5);
                    _hidl_reply.send();
                    return;
                case 6:
                    _hidl_request.enforceInterface(ILcmCtl.kInterfaceName);
                    int value3 = _hidl_request.readInt32();
                    int _hidl_out_result6 = setOreLevel(value3);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeInt32(_hidl_out_result6);
                    _hidl_reply.send();
                    return;
                case 7:
                    _hidl_request.enforceInterface(ILcmCtl.kInterfaceName);
                    int _hidl_out_result7 = getHbmLevel();
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeInt32(_hidl_out_result7);
                    _hidl_reply.send();
                    return;
                case 8:
                    _hidl_request.enforceInterface(ILcmCtl.kInterfaceName);
                    int value4 = _hidl_request.readInt32();
                    int _hidl_out_result8 = setHbmLevel(value4);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeInt32(_hidl_out_result8);
                    _hidl_reply.send();
                    return;
                case 9:
                    _hidl_request.enforceInterface(ILcmCtl.kInterfaceName);
                    int _hidl_out_result9 = getSreLevel();
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeInt32(_hidl_out_result9);
                    _hidl_reply.send();
                    return;
                case 10:
                    _hidl_request.enforceInterface(ILcmCtl.kInterfaceName);
                    int value5 = _hidl_request.readInt32();
                    int _hidl_out_result10 = setSreLevel(value5);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeInt32(_hidl_out_result10);
                    _hidl_reply.send();
                    return;
                case 11:
                    _hidl_request.enforceInterface(ILcmCtl.kInterfaceName);
                    int _hidl_out_result11 = getMaxSreLevel();
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeInt32(_hidl_out_result11);
                    _hidl_reply.send();
                    return;
                case 12:
                    _hidl_request.enforceInterface(ILcmCtl.kInterfaceName);
                    int _hidl_out_result12 = getAclLevel();
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeInt32(_hidl_out_result12);
                    _hidl_reply.send();
                    return;
                case 13:
                    _hidl_request.enforceInterface(ILcmCtl.kInterfaceName);
                    int value6 = _hidl_request.readInt32();
                    int _hidl_out_result13 = setAclLevel(value6);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeInt32(_hidl_out_result13);
                    _hidl_reply.send();
                    return;
                case 14:
                    _hidl_request.enforceInterface(ILcmCtl.kInterfaceName);
                    int _hidl_out_result14 = getCabcLevel();
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeInt32(_hidl_out_result14);
                    _hidl_reply.send();
                    return;
                case 15:
                    _hidl_request.enforceInterface(ILcmCtl.kInterfaceName);
                    int value7 = _hidl_request.readInt32();
                    int _hidl_out_result15 = setCabcLevel(value7);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeInt32(_hidl_out_result15);
                    _hidl_reply.send();
                    return;
                case 16:
                    _hidl_request.enforceInterface(ILcmCtl.kInterfaceName);
                    int _hidl_out_result16 = getDcDimingValue();
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeInt32(_hidl_out_result16);
                    _hidl_reply.send();
                    return;
                case 17:
                    _hidl_request.enforceInterface(ILcmCtl.kInterfaceName);
                    int value8 = _hidl_request.readInt32();
                    int _hidl_out_result17 = setDcDimingValue(value8);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeInt32(_hidl_out_result17);
                    _hidl_reply.send();
                    return;
                case 18:
                    _hidl_request.enforceInterface(ILcmCtl.kInterfaceName);
                    int _hidl_out_result18 = getEsdCheckEnable();
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeInt32(_hidl_out_result18);
                    _hidl_reply.send();
                    return;
                case 19:
                    _hidl_request.enforceInterface(ILcmCtl.kInterfaceName);
                    int _hidl_out_result19 = getEsdCheckPs();
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeInt32(_hidl_out_result19);
                    _hidl_reply.send();
                    return;
                case 20:
                    _hidl_request.enforceInterface(ILcmCtl.kInterfaceName);
                    int value9 = _hidl_request.readInt32();
                    int _hidl_out_result20 = setEsdCheckPs(value9);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeInt32(_hidl_out_result20);
                    _hidl_reply.send();
                    return;
                case 21:
                    _hidl_request.enforceInterface(ILcmCtl.kInterfaceName);
                    int _hidl_out_result21 = getBacklightLevel();
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeInt32(_hidl_out_result21);
                    _hidl_reply.send();
                    return;
                case 22:
                    _hidl_request.enforceInterface(ILcmCtl.kInterfaceName);
                    int _hidl_out_result22 = getSreEnable();
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeInt32(_hidl_out_result22);
                    _hidl_reply.send();
                    return;
                case 23:
                    _hidl_request.enforceInterface(ILcmCtl.kInterfaceName);
                    int _hidl_out_result23 = getPanelID();
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeInt32(_hidl_out_result23);
                    _hidl_reply.send();
                    return;
                case 24:
                    _hidl_request.enforceInterface(ILcmCtl.kInterfaceName);
                    int _hidl_out_result24 = powerModeTest();
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeInt32(_hidl_out_result24);
                    _hidl_reply.send();
                    return;
                case 25:
                    _hidl_request.enforceInterface(ILcmCtl.kInterfaceName);
                    int _hidl_out_result25 = lcmTests();
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeInt32(_hidl_out_result25);
                    _hidl_reply.send();
                    return;
                case 26:
                    _hidl_request.enforceInterface(ILcmCtl.kInterfaceName);
                    int enable = _hidl_request.readInt32();
                    int _hidl_out_result26 = setStcSixZoneConfig(enable);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeInt32(_hidl_out_result26);
                    _hidl_reply.send();
                    return;
                case 27:
                    _hidl_request.enforceInterface(ILcmCtl.kInterfaceName);
                    int displayId = _hidl_request.readInt32();
                    int level = _hidl_request.readInt32();
                    int _hidl_out_result27 = setDitherLevel(displayId, level);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeInt32(_hidl_out_result27);
                    _hidl_reply.send();
                    return;
                case 28:
                    _hidl_request.enforceInterface(ILcmCtl.kInterfaceName);
                    String path = _hidl_request.readString();
                    boolean _hidl_out_result28 = isFileExist(path);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeBool(_hidl_out_result28);
                    _hidl_reply.send();
                    return;
                case 29:
                    _hidl_request.enforceInterface(ILcmCtl.kInterfaceName);
                    String path2 = _hidl_request.readString();
                    String _hidl_out_result29 = readStringFromFile(path2);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeString(_hidl_out_result29);
                    _hidl_reply.send();
                    return;
                case 30:
                    _hidl_request.enforceInterface(ILcmCtl.kInterfaceName);
                    boolean _hidl_out_result30 = isFeatureSupport();
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeBool(_hidl_out_result30);
                    _hidl_reply.send();
                    return;
                case 31:
                    _hidl_request.enforceInterface(ILcmCtl.kInterfaceName);
                    String _hidl_out_result31 = getFeatureVersion();
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeString(_hidl_out_result31);
                    _hidl_reply.send();
                    return;
                case 32:
                    _hidl_request.enforceInterface(ILcmCtl.kInterfaceName);
                    String name = _hidl_request.readString();
                    boolean _hidl_out_result32 = hasFeature(name);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeBool(_hidl_out_result32);
                    _hidl_reply.send();
                    return;
                case 33:
                    _hidl_request.enforceInterface(ILcmCtl.kInterfaceName);
                    String feature = _hidl_request.readString();
                    String attr = _hidl_request.readString();
                    String defaultValue = _hidl_request.readString();
                    String _hidl_out_result33 = getFeatureAttribute(feature, attr, defaultValue);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeString(_hidl_out_result33);
                    _hidl_reply.send();
                    return;
                case 34:
                    _hidl_request.enforceInterface(ILcmCtl.kInterfaceName);
                    boolean _hidl_out_result34 = isPropSupport();
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeBool(_hidl_out_result34);
                    _hidl_reply.send();
                    return;
                case 35:
                    _hidl_request.enforceInterface(ILcmCtl.kInterfaceName);
                    String name2 = _hidl_request.readString();
                    boolean _hidl_out_result35 = hasProperty(name2);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeBool(_hidl_out_result35);
                    _hidl_reply.send();
                    return;
                case 36:
                    _hidl_request.enforceInterface(ILcmCtl.kInterfaceName);
                    String _hidl_out_result36 = getPropVersion();
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeString(_hidl_out_result36);
                    _hidl_reply.send();
                    return;
                case 37:
                    _hidl_request.enforceInterface(ILcmCtl.kInterfaceName);
                    String prop = _hidl_request.readString();
                    String defaultValue2 = _hidl_request.readString();
                    String _hidl_out_result37 = getProp(prop, defaultValue2);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeString(_hidl_out_result37);
                    _hidl_reply.send();
                    return;
                case 38:
                    _hidl_request.enforceInterface(ILcmCtl.kInterfaceName);
                    String prop2 = _hidl_request.readString();
                    String value10 = _hidl_request.readString();
                    boolean _hidl_out_result38 = setProp(prop2, value10);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeBool(_hidl_out_result38);
                    _hidl_reply.send();
                    return;
                case 256067662:
                    _hidl_request.enforceInterface(IBase.kInterfaceName);
                    ArrayList<String> _hidl_out_descriptors = interfaceChain();
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeStringVector(_hidl_out_descriptors);
                    _hidl_reply.send();
                    return;
                case 256131655:
                    _hidl_request.enforceInterface(IBase.kInterfaceName);
                    NativeHandle fd = _hidl_request.readNativeHandle();
                    ArrayList<String> options = _hidl_request.readStringVector();
                    debug(fd, options);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.send();
                    return;
                case 256136003:
                    _hidl_request.enforceInterface(IBase.kInterfaceName);
                    String _hidl_out_descriptor = interfaceDescriptor();
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeString(_hidl_out_descriptor);
                    _hidl_reply.send();
                    return;
                case 256398152:
                    _hidl_request.enforceInterface(IBase.kInterfaceName);
                    ArrayList<byte[]> _hidl_out_hashchain = getHashChain();
                    _hidl_reply.writeStatus(0);
                    HwBlob _hidl_blob = new HwBlob(16);
                    int _hidl_vec_size = _hidl_out_hashchain.size();
                    _hidl_blob.putInt32(8L, _hidl_vec_size);
                    _hidl_blob.putBool(12L, false);
                    HwBlob childBlob = new HwBlob(_hidl_vec_size * 32);
                    for (int _hidl_index_0 = 0; _hidl_index_0 < _hidl_vec_size; _hidl_index_0++) {
                        long _hidl_array_offset_1 = _hidl_index_0 * 32;
                        byte[] _hidl_array_item_1 = _hidl_out_hashchain.get(_hidl_index_0);
                        if (_hidl_array_item_1 == null || _hidl_array_item_1.length != 32) {
                            throw new IllegalArgumentException("Array element is not of the expected length");
                        }
                        childBlob.putInt8Array(_hidl_array_offset_1, _hidl_array_item_1);
                    }
                    _hidl_blob.putBlob(0L, childBlob);
                    _hidl_reply.writeBuffer(_hidl_blob);
                    _hidl_reply.send();
                    return;
                case 256462420:
                    _hidl_request.enforceInterface(IBase.kInterfaceName);
                    setHALInstrumentation();
                    return;
                case 256660548:
                default:
                    return;
                case 256921159:
                    _hidl_request.enforceInterface(IBase.kInterfaceName);
                    ping();
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.send();
                    return;
                case 257049926:
                    _hidl_request.enforceInterface(IBase.kInterfaceName);
                    DebugInfo _hidl_out_info = getDebugInfo();
                    _hidl_reply.writeStatus(0);
                    _hidl_out_info.writeToParcel(_hidl_reply);
                    _hidl_reply.send();
                    return;
                case 257120595:
                    _hidl_request.enforceInterface(IBase.kInterfaceName);
                    notifySyspropsChanged();
                    return;
            }
        }
    }
}
