package vendor.vivoservices.x.com.android.net.module.util.netlink;

import android.net.IpPrefix;
import android.system.OsConstants;
import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.nio.ByteBuffer;
import vendor.vivoservices.x.com.android.net.module.util.NetworkStackConstants;

/* loaded from: classes2.dex */
public class RtNetlinkRouteMessage extends NetlinkMessage {
    public static final short RTA_CACHEINFO = 12;
    public static final short RTA_DST = 1;
    public static final short RTA_EXPIRES = 23;
    public static final short RTA_GATEWAY = 5;
    public static final short RTA_IIF = 3;
    public static final short RTA_OIF = 4;
    public static final short RTA_SRC = 2;
    public static final short RTNH_F_UNRESOLVED = 32;
    public static final String TAG = "NetlinkRouteMessage";
    private IpPrefix mDestination;
    private InetAddress mGateway;
    private int mIifIndex;
    private boolean mIsResolved;
    private int mOifIndex;
    private StructRtaCacheInfo mRtaCacheInfo;
    private StructRtMsg mRtmsg;
    private long mSinceLastUseMillis;
    private IpPrefix mSource;

    public RtNetlinkRouteMessage(StructNlMsgHdr header, StructRtMsg rtMsg, IpPrefix source, IpPrefix destination, InetAddress gateway, int iif, int oif, StructRtaCacheInfo cacheInfo) {
        super(header);
        this.mRtmsg = rtMsg;
        this.mSource = source;
        this.mDestination = destination;
        this.mGateway = gateway;
        this.mIifIndex = iif;
        this.mOifIndex = oif;
        this.mRtaCacheInfo = cacheInfo;
        this.mSinceLastUseMillis = -1L;
    }

    public RtNetlinkRouteMessage(StructNlMsgHdr header, StructRtMsg rtMsg) {
        this(header, rtMsg, null, null, null, 0, 0, null);
    }

    public short getRtmFamily() {
        return this.mRtmsg.family;
    }

    public boolean isResolved() {
        return this.mIsResolved;
    }

    public int getIifIndex() {
        return this.mIifIndex;
    }

    public int getInterfaceIndex() {
        return this.mOifIndex;
    }

    public StructRtMsg getRtMsgHeader() {
        return this.mRtmsg;
    }

    public IpPrefix getDestination() {
        return this.mDestination;
    }

    public IpPrefix getSource() {
        return this.mSource;
    }

    public InetAddress getGateway() {
        return this.mGateway;
    }

    public StructRtaCacheInfo getRtaCacheInfo() {
        return this.mRtaCacheInfo;
    }

    public long getSinceLastUseMillis() {
        return this.mSinceLastUseMillis;
    }

    private static boolean matchRouteAddressFamily(InetAddress address, int family) {
        return ((address instanceof Inet4Address) && family == OsConstants.AF_INET) || ((address instanceof Inet6Address) && (family == OsConstants.AF_INET6 || family == 129));
    }

    public static RtNetlinkRouteMessage parse(StructNlMsgHdr header, ByteBuffer byteBuffer) {
        StructRtMsg rtmsg = StructRtMsg.parse(byteBuffer);
        if (rtmsg == null) {
            return null;
        }
        RtNetlinkRouteMessage routeMsg = new RtNetlinkRouteMessage(header, rtmsg);
        int rtmFamily = routeMsg.mRtmsg.family;
        routeMsg.mIsResolved = (routeMsg.mRtmsg.flags & 32) == 0;
        int baseOffset = byteBuffer.position();
        StructNlAttr nlAttr = StructNlAttr.findNextAttrOfType((short) 1, byteBuffer);
        if (nlAttr != null) {
            InetAddress destination = nlAttr.getValueAsInetAddress();
            if (destination == null || !matchRouteAddressFamily(destination, rtmFamily)) {
                return null;
            }
            routeMsg.mDestination = new IpPrefix(destination, routeMsg.mRtmsg.dstLen);
        } else if (rtmFamily == OsConstants.AF_INET) {
            routeMsg.mDestination = new IpPrefix(NetworkStackConstants.IPV4_ADDR_ANY, 0);
        } else {
            if (rtmFamily != OsConstants.AF_INET6 && rtmFamily != 129) {
                return null;
            }
            routeMsg.mDestination = new IpPrefix(NetworkStackConstants.IPV6_ADDR_ANY, 0);
        }
        byteBuffer.position(baseOffset);
        StructNlAttr nlAttr2 = StructNlAttr.findNextAttrOfType((short) 2, byteBuffer);
        if (nlAttr2 != null) {
            InetAddress source = nlAttr2.getValueAsInetAddress();
            if (source == null || !matchRouteAddressFamily(source, rtmFamily)) {
                return null;
            }
            routeMsg.mSource = new IpPrefix(source, routeMsg.mRtmsg.srcLen);
        }
        byteBuffer.position(baseOffset);
        StructNlAttr nlAttr3 = StructNlAttr.findNextAttrOfType((short) 5, byteBuffer);
        if (nlAttr3 != null) {
            routeMsg.mGateway = nlAttr3.getValueAsInetAddress();
            if (routeMsg.mGateway == null || !matchRouteAddressFamily(routeMsg.mGateway, rtmFamily)) {
                return null;
            }
        }
        byteBuffer.position(baseOffset);
        StructNlAttr nlAttr4 = StructNlAttr.findNextAttrOfType((short) 3, byteBuffer);
        if (nlAttr4 != null) {
            Integer iifInteger = nlAttr4.getValueAsInteger();
            if (iifInteger == null) {
                return null;
            }
            routeMsg.mIifIndex = iifInteger.intValue();
        }
        byteBuffer.position(baseOffset);
        StructNlAttr nlAttr5 = StructNlAttr.findNextAttrOfType((short) 4, byteBuffer);
        if (nlAttr5 != null) {
            routeMsg.mOifIndex = nlAttr5.getValueAsInt(0);
        }
        byteBuffer.position(baseOffset);
        StructNlAttr nlAttr6 = StructNlAttr.findNextAttrOfType((short) 12, byteBuffer);
        if (nlAttr6 != null) {
            routeMsg.mRtaCacheInfo = StructRtaCacheInfo.parse(nlAttr6.getValueAsByteBuffer());
        }
        byteBuffer.position(baseOffset);
        StructNlAttr nlAttr7 = StructNlAttr.findNextAttrOfType((short) 23, byteBuffer);
        if (nlAttr7 != null) {
            Long sinceLastUseCentis = nlAttr7.getValueAsLong();
            if (sinceLastUseCentis == null) {
                return null;
            }
            routeMsg.mSinceLastUseMillis = sinceLastUseCentis.longValue() * 10;
        }
        return routeMsg;
    }

    public void pack(ByteBuffer byteBuffer) {
        getHeader().pack(byteBuffer);
        this.mRtmsg.pack(byteBuffer);
        if (this.mSource != null) {
            StructNlAttr source = new StructNlAttr((short) 2, this.mSource.getAddress());
            source.pack(byteBuffer);
        }
        if (this.mDestination != null) {
            StructNlAttr destination = new StructNlAttr((short) 1, this.mDestination.getAddress());
            destination.pack(byteBuffer);
        }
        if (this.mGateway != null) {
            StructNlAttr gateway = new StructNlAttr((short) 5, this.mGateway.getAddress());
            gateway.pack(byteBuffer);
        }
        if (this.mIifIndex != 0) {
            StructNlAttr iifindex = new StructNlAttr((short) 3, this.mIifIndex);
            iifindex.pack(byteBuffer);
        }
        if (this.mOifIndex != 0) {
            StructNlAttr oifindex = new StructNlAttr((short) 4, this.mOifIndex);
            oifindex.pack(byteBuffer);
        }
        if (this.mRtaCacheInfo != null) {
            StructNlAttr cacheInfo = new StructNlAttr((short) 12, this.mRtaCacheInfo.writeToBytes());
            cacheInfo.pack(byteBuffer);
        }
        if (this.mSinceLastUseMillis >= 0) {
            long sinceLastUseCentis = this.mSinceLastUseMillis / 10;
            StructNlAttr expires = new StructNlAttr((short) 23, sinceLastUseCentis);
            expires.pack(byteBuffer);
        }
    }

    @Override // vendor.vivoservices.x.com.android.net.module.util.netlink.NetlinkMessage
    public String toString() {
        return "RtNetlinkRouteMessage{ nlmsghdr{" + this.mHeader.toString(Integer.valueOf(OsConstants.NETLINK_ROUTE)) + "}, Rtmsg{" + this.mRtmsg.toString() + "}, " + (this.mSource == null ? "" : "source{" + this.mSource.getAddress().getHostAddress() + "}, ") + (this.mDestination == null ? "" : "destination{" + this.mDestination.getAddress().getHostAddress() + "}, ") + "gateway{" + (this.mGateway == null ? "" : this.mGateway.getHostAddress()) + "}, " + (this.mIifIndex == 0 ? "" : "iifindex{" + this.mIifIndex + "}, ") + "oifindex{" + this.mOifIndex + "}, rta_cacheinfo{" + (this.mRtaCacheInfo == null ? "" : this.mRtaCacheInfo.toString()) + "} " + (this.mSinceLastUseMillis >= 0 ? "sinceLastUseMillis{" + this.mSinceLastUseMillis + "}" : "") + "}";
    }
}
