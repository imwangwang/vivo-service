package vendor.vivoservices.x.com.android.net.module.util.netlink;

import java.nio.ByteBuffer;

/* loaded from: classes2.dex */
public class NetlinkErrorMessage extends NetlinkMessage {
    private StructNlMsgErr mNlMsgErr;

    public static NetlinkErrorMessage parse(StructNlMsgHdr header, ByteBuffer byteBuffer) {
        NetlinkErrorMessage errorMsg = new NetlinkErrorMessage(header);
        errorMsg.mNlMsgErr = StructNlMsgErr.parse(byteBuffer);
        if (errorMsg.mNlMsgErr == null) {
            return null;
        }
        return errorMsg;
    }

    NetlinkErrorMessage(StructNlMsgHdr header) {
        super(header);
        this.mNlMsgErr = null;
    }

    public StructNlMsgErr getNlMsgError() {
        return this.mNlMsgErr;
    }

    @Override // vendor.vivoservices.x.com.android.net.module.util.netlink.NetlinkMessage
    public String toString() {
        return "NetlinkErrorMessage{ nlmsghdr{" + (this.mHeader == null ? "" : this.mHeader.toString()) + "}, nlmsgerr{" + (this.mNlMsgErr != null ? this.mNlMsgErr.toString() : "") + "} }";
    }
}
