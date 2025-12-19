package vendor.vivoservices.x.com.android.net.module.util.netlink.xfrm;

import android.util.Log;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import vendor.vivoservices.x.com.android.net.module.util.Struct;
import vendor.vivoservices.x.com.android.net.module.util.netlink.StructNlAttr;
import vendor.vivoservices.x.com.android.net.module.util.netlink.StructNlMsgHdr;

/* loaded from: classes2.dex */
public class XfrmNetlinkNewSaMessage extends XfrmNetlinkMessage {
    private static final String TAG = XfrmNetlinkNewSaMessage.class.getSimpleName();
    private final StructXfrmReplayStateEsn mXfrmReplayStateEsn;
    private final StructXfrmUsersaInfo mXfrmUsersaInfo;

    private XfrmNetlinkNewSaMessage(StructNlMsgHdr header, StructXfrmUsersaInfo xfrmUsersaInfo, StructXfrmReplayStateEsn xfrmReplayStateEsn) {
        super(header);
        this.mXfrmUsersaInfo = xfrmUsersaInfo;
        this.mXfrmReplayStateEsn = xfrmReplayStateEsn;
    }

    @Override // vendor.vivoservices.x.com.android.net.module.util.netlink.xfrm.XfrmNetlinkMessage
    protected void packPayload(ByteBuffer byteBuffer) {
        this.mXfrmUsersaInfo.writeToByteBuffer(byteBuffer);
        if (this.mXfrmReplayStateEsn != null) {
            this.mXfrmReplayStateEsn.writeToByteBuffer(byteBuffer);
        }
    }

    static XfrmNetlinkNewSaMessage parseInternal(StructNlMsgHdr nlmsghdr, ByteBuffer byteBuffer) {
        StructXfrmUsersaInfo xfrmUsersaInfo = (StructXfrmUsersaInfo) Struct.parse(StructXfrmUsersaInfo.class, byteBuffer);
        if (xfrmUsersaInfo == null) {
            Log.d(TAG, "parse: fail to parse xfrmUsersaInfo");
            return null;
        }
        StructXfrmReplayStateEsn xfrmReplayStateEsn = null;
        int payloadLen = nlmsghdr.nlmsg_len - 16;
        int parsedLength = StructXfrmUsersaInfo.STRUCT_SIZE;
        while (parsedLength < payloadLen) {
            StructNlAttr attr = StructNlAttr.parse(byteBuffer);
            if (attr == null) {
                Log.d(TAG, "parse: fail to parse netlink attributes");
                return null;
            }
            ByteBuffer attrValueBuff = ByteBuffer.wrap(attr.nla_value);
            attrValueBuff.order(ByteOrder.nativeOrder());
            if (attr.nla_type == 23) {
                xfrmReplayStateEsn = StructXfrmReplayStateEsn.parse(attrValueBuff);
            }
            parsedLength += attr.nla_len;
        }
        if (xfrmReplayStateEsn == null) {
            Log.d(TAG, "parse: xfrmReplayStateEsn not found");
            return null;
        }
        XfrmNetlinkNewSaMessage msg = new XfrmNetlinkNewSaMessage(nlmsghdr, xfrmUsersaInfo, xfrmReplayStateEsn);
        return msg;
    }

    public long getTxSequenceNumber() {
        return this.mXfrmReplayStateEsn.getTxSequenceNumber();
    }

    public long getRxSequenceNumber() {
        return this.mXfrmReplayStateEsn.getRxSequenceNumber();
    }

    public byte[] getBitmap() {
        return this.mXfrmReplayStateEsn.getBitmap();
    }

    public long getPacketCount() {
        return this.mXfrmUsersaInfo.getCurrentLifetime().packets.longValue();
    }

    public long getByteCount() {
        return this.mXfrmUsersaInfo.getCurrentLifetime().bytes.longValue();
    }

    public StructXfrmUsersaInfo getXfrmUsersaInfo() {
        return this.mXfrmUsersaInfo;
    }
}
