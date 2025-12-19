package vendor.vivoservices.x.com.android.net.module.util.netlink;

import android.system.OsConstants;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.BufferUnderflowException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/* loaded from: classes2.dex */
public class NduseroptMessage extends NetlinkMessage {
    static final int NDUSEROPT_SRCADDR = 1;
    public static final int STRUCT_SIZE = 16;
    public final byte family;
    public final byte icmp_code;
    public final byte icmp_type;
    public final int ifindex;
    public final NdOption option;
    public final int opts_len;
    public final InetAddress srcaddr;

    public NduseroptMessage(StructNlMsgHdr header, byte family, int optslen, int ifindex, byte icmptype, byte icmpcode, NdOption option, InetAddress srcaddr) {
        super(header);
        this.family = family;
        this.opts_len = optslen;
        this.ifindex = ifindex;
        this.icmp_type = icmptype;
        this.icmp_code = icmpcode;
        this.option = option;
        this.srcaddr = srcaddr;
    }

    NduseroptMessage(StructNlMsgHdr header, ByteBuffer buf) throws UnknownHostException {
        super(header);
        buf.order(ByteOrder.nativeOrder());
        int start = buf.position();
        this.family = buf.get();
        buf.get();
        this.opts_len = Short.toUnsignedInt(buf.getShort());
        this.ifindex = buf.getInt();
        this.icmp_type = buf.get();
        this.icmp_code = buf.get();
        buf.position(buf.position() + 6);
        buf.order(ByteOrder.BIG_ENDIAN);
        try {
            ByteBuffer slice = buf.slice();
            slice.limit(this.opts_len);
            this.option = NdOption.parse(slice);
            int newPosition = start + 16 + this.opts_len;
            if (newPosition >= buf.limit()) {
                throw new IllegalArgumentException("ND option extends past end of buffer");
            }
            buf.position(newPosition);
            StructNlAttr nla = StructNlAttr.parse(buf);
            if (nla == null || nla.nla_type != 1 || nla.nla_value == null) {
                throw new IllegalArgumentException("Invalid source address in ND useropt");
            }
            if (this.family == OsConstants.AF_INET6) {
                this.srcaddr = Inet6Address.getByAddress((String) null, nla.nla_value, this.ifindex);
            } else {
                this.srcaddr = InetAddress.getByAddress(nla.nla_value);
            }
        } catch (Throwable th) {
            int newPosition2 = start + 16 + this.opts_len;
            if (newPosition2 >= buf.limit()) {
                throw new IllegalArgumentException("ND option extends past end of buffer");
            }
            buf.position(newPosition2);
            throw th;
        }
    }

    public static NduseroptMessage parse(StructNlMsgHdr header, ByteBuffer buf) {
        if (buf == null || buf.remaining() < 16) {
            return null;
        }
        ByteOrder oldOrder = buf.order();
        try {
            return new NduseroptMessage(header, buf);
        } catch (IllegalArgumentException | UnknownHostException | BufferUnderflowException e) {
            return null;
        } finally {
            buf.order(oldOrder);
        }
    }

    @Override // vendor.vivoservices.x.com.android.net.module.util.netlink.NetlinkMessage
    public String toString() {
        return String.format("Nduseroptmsg(family:%d, opts_len:%d, ifindex:%d, icmp_type:%d, icmp_code:%d, srcaddr: %s, %s)", Byte.valueOf(this.family), Integer.valueOf(this.opts_len), Integer.valueOf(this.ifindex), Integer.valueOf(Byte.toUnsignedInt(this.icmp_type)), Integer.valueOf(Byte.toUnsignedInt(this.icmp_code)), this.srcaddr.getHostAddress(), this.option);
    }
}
