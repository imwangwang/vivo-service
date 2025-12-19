package vendor.vivoservices.x.com.android.net.module.util.netlink;

import java.nio.ByteBuffer;

/* loaded from: classes2.dex */
public class StructInetDiagReqV2 {
    public static final int INET_DIAG_REQ_V2_ALL_STATES = -1;
    public static final int STRUCT_SIZE = 56;
    private final StructInetDiagSockId mId;
    private final byte mIdiagExt;
    private final byte mPad;
    private final byte mSdiagFamily;
    private final byte mSdiagProtocol;
    private final int mState;

    public StructInetDiagReqV2(int protocol, StructInetDiagSockId id, int family, int pad, int extension, int state) {
        this.mSdiagFamily = (byte) family;
        this.mSdiagProtocol = (byte) protocol;
        this.mId = id;
        this.mPad = (byte) pad;
        this.mIdiagExt = (byte) extension;
        this.mState = state;
    }

    public void pack(ByteBuffer byteBuffer) {
        byteBuffer.put(this.mSdiagFamily);
        byteBuffer.put(this.mSdiagProtocol);
        byteBuffer.put(this.mIdiagExt);
        byteBuffer.put(this.mPad);
        byteBuffer.putInt(this.mState);
        if (this.mId != null) {
            this.mId.pack(byteBuffer);
        }
    }

    public String toString() {
        String familyStr = NetlinkConstants.stringForAddressFamily(this.mSdiagFamily);
        String protocolStr = NetlinkConstants.stringForAddressFamily(this.mSdiagProtocol);
        return "StructInetDiagReqV2{ sdiag_family{" + familyStr + "}, sdiag_protocol{" + protocolStr + "}, idiag_ext{" + ((int) this.mIdiagExt) + ")}, pad{" + ((int) this.mPad) + "}, idiag_states{" + Integer.toHexString(this.mState) + "}, " + (this.mId != null ? this.mId.toString() : "inet_diag_sockid=null") + "}";
    }
}
