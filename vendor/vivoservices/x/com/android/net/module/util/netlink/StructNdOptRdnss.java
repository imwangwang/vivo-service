package vendor.vivoservices.x.com.android.net.module.util.netlink;

import android.util.Log;
import com.android.server.wm.VivoWmsFoldUiUtil;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.BufferUnderflowException;
import java.nio.ByteBuffer;
import java.util.Objects;
import java.util.StringJoiner;
import vendor.vivoservices.x.com.android.net.module.util.Struct;
import vendor.vivoservices.x.com.android.net.module.util.structs.RdnssOption;
import vendor.vivoservices.x.com.google.common.base.Ascii;

/* loaded from: classes2.dex */
public class StructNdOptRdnss extends NdOption {
    public static final byte MIN_OPTION_LEN = 3;
    private static final String TAG = StructNdOptRdnss.class.getSimpleName();
    public static final int TYPE = 25;
    public final RdnssOption header;
    public final Inet6Address[] servers;

    public StructNdOptRdnss(Inet6Address[] servers, long lifetime) {
        super(Ascii.EM, (servers.length * 2) + 1);
        Objects.requireNonNull(servers, "Recursive DNS Servers address array must not be null");
        if (servers.length == 0) {
            throw new IllegalArgumentException("DNS server address array must not be empty");
        }
        this.header = new RdnssOption(Ascii.EM, (byte) ((servers.length * 2) + 1), (short) 0, lifetime);
        this.servers = (Inet6Address[]) servers.clone();
    }

    public static StructNdOptRdnss parse(ByteBuffer buf) {
        if (buf == null || buf.remaining() < 24) {
            return null;
        }
        try {
            RdnssOption header = (RdnssOption) Struct.parse(RdnssOption.class, buf);
            if (header.type != 25) {
                throw new IllegalArgumentException("Invalid type " + ((int) header.type));
            }
            if (header.length < 3 || header.length % 2 == 0) {
                throw new IllegalArgumentException("Invalid length " + ((int) header.length));
            }
            int numOfDnses = (header.length - 1) / 2;
            Inet6Address[] servers = new Inet6Address[numOfDnses];
            for (int i = 0; i < numOfDnses; i++) {
                byte[] rawAddress = new byte[16];
                buf.get(rawAddress);
                servers[i] = (Inet6Address) InetAddress.getByAddress(rawAddress);
            }
            return new StructNdOptRdnss(servers, header.lifetime);
        } catch (IllegalArgumentException | UnknownHostException | BufferUnderflowException e) {
            Log.d(TAG, "Invalid RDNSS option: " + e);
            return null;
        }
    }

    @Override // vendor.vivoservices.x.com.android.net.module.util.netlink.NdOption
    protected void writeToByteBuffer(ByteBuffer buf) {
        this.header.writeToByteBuffer(buf);
        for (int i = 0; i < this.servers.length; i++) {
            buf.put(this.servers[i].getAddress());
        }
    }

    public ByteBuffer toByteBuffer() {
        ByteBuffer buf = ByteBuffer.allocate(Struct.getSize(RdnssOption.class) + (this.servers.length * 16));
        writeToByteBuffer(buf);
        buf.flip();
        return buf;
    }

    @Override // vendor.vivoservices.x.com.android.net.module.util.netlink.NdOption
    public String toString() {
        StringJoiner sj = new StringJoiner(VivoWmsFoldUiUtil.COMMA_SEPARATOR, "[", "]");
        for (int i = 0; i < this.servers.length; i++) {
            sj.add(this.servers[i].getHostAddress());
        }
        return String.format("NdOptRdnss(%s,servers:%s)", this.header.toString(), sj.toString());
    }
}
