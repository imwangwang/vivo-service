package vendor.vivoservices.x.com.android.net.module.util.netlink.xfrm;

import android.system.OsConstants;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.nio.ByteBuffer;
import vendor.vivoservices.x.com.android.net.module.util.Struct;
import vendor.vivoservices.x.com.android.net.module.util.netlink.StructNlMsgHdr;

/* loaded from: classes2.dex */
public class XfrmNetlinkGetSaMessage extends XfrmNetlinkMessage {
    private final StructXfrmUsersaId mXfrmUsersaId;

    private XfrmNetlinkGetSaMessage(StructNlMsgHdr header, StructXfrmUsersaId xfrmUsersaId) {
        super(header);
        this.mXfrmUsersaId = xfrmUsersaId;
    }

    private XfrmNetlinkGetSaMessage(StructNlMsgHdr header, InetAddress destAddress, long spi, short proto) {
        super(header);
        int family = destAddress instanceof Inet4Address ? OsConstants.AF_INET : OsConstants.AF_INET6;
        this.mXfrmUsersaId = new StructXfrmUsersaId(destAddress, spi, family, proto);
    }

    @Override // vendor.vivoservices.x.com.android.net.module.util.netlink.xfrm.XfrmNetlinkMessage
    protected void packPayload(ByteBuffer byteBuffer) {
        this.mXfrmUsersaId.writeToByteBuffer(byteBuffer);
    }

    static XfrmNetlinkGetSaMessage parseInternal(StructNlMsgHdr nlmsghdr, ByteBuffer byteBuffer) {
        StructXfrmUsersaId xfrmUsersaId = (StructXfrmUsersaId) Struct.parse(StructXfrmUsersaId.class, byteBuffer);
        if (xfrmUsersaId == null) {
            return null;
        }
        return new XfrmNetlinkGetSaMessage(nlmsghdr, xfrmUsersaId);
    }

    public static byte[] newXfrmNetlinkGetSaMessage(InetAddress destAddress, long spi, short proto) {
        StructNlMsgHdr nlmsghdr = new StructNlMsgHdr(24, (short) 18, (short) 1, 0);
        XfrmNetlinkGetSaMessage message = new XfrmNetlinkGetSaMessage(nlmsghdr, destAddress, spi, proto);
        ByteBuffer byteBuffer = newNlMsgByteBuffer(24);
        message.pack(byteBuffer);
        return byteBuffer.array();
    }

    public StructXfrmUsersaId getStructXfrmUsersaId() {
        return this.mXfrmUsersaId;
    }
}
