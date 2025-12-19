package vendor.vivoservices.x.com.android.net.module.util.netlink.xfrm;

import android.system.OsConstants;
import java.net.InetAddress;
import java.net.UnknownHostException;
import vendor.vivoservices.x.com.android.net.module.util.Struct;

/* loaded from: classes2.dex */
public class StructXfrmAddressT extends Struct {
    public static final int STRUCT_SIZE = 16;

    @Struct.Field(arraysize = 16, order = 0, type = Struct.Type.ByteArray)
    public final byte[] address;

    public StructXfrmAddressT(byte[] address) {
        this.address = (byte[]) address.clone();
    }

    public StructXfrmAddressT(InetAddress inetAddress) {
        this.address = new byte[16];
        byte[] addressBytes = inetAddress.getAddress();
        System.arraycopy(addressBytes, 0, this.address, 0, addressBytes.length);
    }

    public InetAddress getAddress(int family) {
        byte[] addressBytes;
        if (family == OsConstants.AF_INET6) {
            addressBytes = this.address;
        } else if (family == OsConstants.AF_INET) {
            addressBytes = new byte[4];
            System.arraycopy(this.address, 0, addressBytes, 0, addressBytes.length);
        } else {
            throw new IllegalArgumentException("Invalid IP family " + family);
        }
        try {
            return InetAddress.getByAddress(addressBytes);
        } catch (UnknownHostException e) {
            throw new IllegalArgumentException("Illegal length of IP address " + addressBytes.length, e);
        }
    }
}
