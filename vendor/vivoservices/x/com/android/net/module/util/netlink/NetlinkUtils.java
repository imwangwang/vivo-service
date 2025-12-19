package vendor.vivoservices.x.com.android.net.module.util.netlink;

import android.net.util.SocketUtils;
import android.system.ErrnoException;
import android.system.Os;
import android.system.OsConstants;
import android.system.StructTimeval;
import android.util.Log;
import java.io.FileDescriptor;
import java.io.IOException;
import java.io.InterruptedIOException;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.SocketException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/* loaded from: classes2.dex */
public class NetlinkUtils {
    private static final long CLOCK_TICKS_PER_SECOND = Os.sysconf(OsConstants._SC_CLK_TCK);
    public static final int DEFAULT_RECV_BUFSIZE = 8192;
    public static final int INET_DIAG_INFO = 2;
    public static final int INET_DIAG_MARK = 15;
    public static final int INIT_MARK_VALUE = 0;
    public static final long IO_TIMEOUT_MS = 300;
    public static final int NULL_MASK = 0;
    public static final int SOCKET_DUMP_RECV_BUFSIZE = 131072;
    public static final int SOCKET_RECV_BUFSIZE = 65536;
    private static final String TAG = "NetlinkUtils";
    public static final int TCP_ALIVE_STATE_FILTER = 14;
    private static final int TCP_ESTABLISHED = 1;
    private static final int TCP_SYN_RECV = 3;
    private static final int TCP_SYN_SENT = 2;
    public static final int UNKNOWN_MARK = -1;

    public static boolean enoughBytesRemainForValidNlMsg(ByteBuffer bytes) {
        return bytes.remaining() >= 16;
    }

    private static NetlinkErrorMessage parseNetlinkErrorMessage(ByteBuffer bytes) {
        StructNlMsgHdr nlmsghdr = StructNlMsgHdr.parse(bytes);
        if (nlmsghdr == null || nlmsghdr.nlmsg_type != 2) {
            return null;
        }
        int messageLength = NetlinkConstants.alignedLengthOf(nlmsghdr.nlmsg_len);
        int payloadLength = messageLength - 16;
        if (payloadLength < 0 || payloadLength > bytes.remaining()) {
            bytes.position(bytes.limit());
            return null;
        }
        return NetlinkErrorMessage.parse(nlmsghdr, bytes);
    }

    public static void receiveNetlinkAck(FileDescriptor fd) throws ErrnoException, IllegalArgumentException, InterruptedIOException {
        String errmsg;
        ByteBuffer bytes = recvMessage(fd, 8192, 300L);
        NetlinkErrorMessage response = parseNetlinkErrorMessage(bytes);
        if (response != null && response.getNlMsgError() != null) {
            int errno = response.getNlMsgError().error;
            if (errno != 0) {
                Log.e(TAG, "receiveNetlinkAck, errmsg=" + response.toString());
                throw new ErrnoException(response.toString(), Math.abs(errno));
            }
            return;
        }
        if (response == null) {
            bytes.position(0);
            errmsg = "raw bytes: " + NetlinkConstants.hexify(bytes);
        } else {
            errmsg = response.toString();
        }
        Log.e(TAG, "receiveNetlinkAck, errmsg=" + errmsg);
        throw new ErrnoException(errmsg, OsConstants.EPROTO);
    }

    public static void sendOneShotKernelMessage(int nlProto, byte[] msg) throws ErrnoException {
        FileDescriptor fd = netlinkSocketForProto(nlProto, 65536);
        try {
            try {
                try {
                    connectToKernel(fd);
                    sendMessage(fd, msg, 0, msg.length, 300L);
                    receiveNetlinkAck(fd);
                } catch (SocketException e) {
                    Log.e(TAG, "Error in NetlinkSocket.sendOneShotKernelMessage", e);
                    throw new ErrnoException("Error in NetlinkSocket.sendOneShotKernelMessage", OsConstants.EIO, e);
                }
            } catch (InterruptedIOException e2) {
                Log.e(TAG, "Error in NetlinkSocket.sendOneShotKernelMessage", e2);
                throw new ErrnoException("Error in NetlinkSocket.sendOneShotKernelMessage", OsConstants.ETIMEDOUT, e2);
            }
        } finally {
            closeSocketQuietly(fd);
        }
    }

    public static boolean sendRtmNewAddressRequest(int ifIndex, InetAddress ip, short prefixlen, int flags, byte scope, long preferred, long valid) {
        Objects.requireNonNull(ip, "IP address to be added should not be null.");
        byte[] msg = RtNetlinkAddressMessage.newRtmNewAddressMessage(1, ip, prefixlen, flags, scope, ifIndex, preferred, valid);
        try {
            sendOneShotKernelMessage(OsConstants.NETLINK_ROUTE, msg);
            return true;
        } catch (ErrnoException e) {
            Log.e(TAG, "Fail to send RTM_NEWADDR to add " + ip.getHostAddress(), e);
            return false;
        }
    }

    public static boolean sendRtmDelAddressRequest(int ifIndex, Inet6Address ip, short prefixlen) {
        Objects.requireNonNull(ip, "IPv6 address to be deleted should not be null.");
        byte[] msg = RtNetlinkAddressMessage.newRtmDelAddressMessage(1, ip, prefixlen, ifIndex);
        try {
            sendOneShotKernelMessage(OsConstants.NETLINK_ROUTE, msg);
            return true;
        } catch (ErrnoException e) {
            Log.e(TAG, "Fail to send RTM_DELADDR to delete " + ip.getHostAddress(), e);
            return false;
        }
    }

    public static FileDescriptor netlinkSocketForProto(int nlProto, int bufferSize) throws ErrnoException {
        FileDescriptor fd = Os.socket(OsConstants.AF_NETLINK, OsConstants.SOCK_DGRAM | OsConstants.SOCK_CLOEXEC, nlProto);
        if (bufferSize > 0) {
            Os.setsockoptInt(fd, OsConstants.SOL_SOCKET, OsConstants.SO_RCVBUF, bufferSize);
        }
        return fd;
    }

    public static FileDescriptor netlinkSocketForProto(int nlProto) throws ErrnoException {
        return netlinkSocketForProto(nlProto, 0);
    }

    public static FileDescriptor createNetLinkInetDiagSocket() throws ErrnoException {
        return netlinkSocketForProto(OsConstants.NETLINK_INET_DIAG);
    }

    public static void connectToKernel(FileDescriptor fd) throws SocketException, ErrnoException {
        Os.connect(fd, SocketUtils.makeNetlinkSocketAddress(0, 0));
    }

    private static void checkTimeout(long timeoutMs) {
        if (timeoutMs < 0) {
            throw new IllegalArgumentException("Negative timeouts not permitted");
        }
    }

    public static ByteBuffer recvMessage(FileDescriptor fd, int bufsize, long timeoutMs) throws ErrnoException, IllegalArgumentException, InterruptedIOException {
        checkTimeout(timeoutMs);
        Os.setsockoptTimeval(fd, OsConstants.SOL_SOCKET, OsConstants.SO_RCVTIMEO, StructTimeval.fromMillis(timeoutMs));
        ByteBuffer byteBuffer = ByteBuffer.allocate(bufsize);
        int length = Os.read(fd, byteBuffer);
        if (length == bufsize) {
            Log.w(TAG, "maximum read");
        }
        byteBuffer.position(0);
        byteBuffer.limit(length);
        byteBuffer.order(ByteOrder.nativeOrder());
        return byteBuffer;
    }

    public static int sendMessage(FileDescriptor fd, byte[] bytes, int offset, int count, long timeoutMs) throws ErrnoException, IllegalArgumentException, InterruptedIOException {
        checkTimeout(timeoutMs);
        Os.setsockoptTimeval(fd, OsConstants.SOL_SOCKET, OsConstants.SO_SNDTIMEO, StructTimeval.fromMillis(timeoutMs));
        return Os.write(fd, bytes, offset, count);
    }

    public static long ticksToMilliSeconds(int intClockTicks) {
        long longClockTicks = intClockTicks & 4294967295L;
        return (1000 * longClockTicks) / CLOCK_TICKS_PER_SECOND;
    }

    private NetlinkUtils() {
    }

    /* JADX WARN: Multi-variable type inference failed */
    private static <T extends NetlinkMessage> void getAndProcessNetlinkDumpMessagesWithFd(FileDescriptor fd, byte[] dumpRequestMessage, int nlFamily, Class<T> msgClass, Consumer<T> consumer) throws SocketException, ErrnoException, IllegalArgumentException, InterruptedIOException {
        connectToKernel(fd);
        sendMessage(fd, dumpRequestMessage, 0, dumpRequestMessage.length, 300L);
        while (true) {
            ByteBuffer buf = recvMessage(fd, 8192, 300L);
            while (true) {
                if (buf.remaining() > 0) {
                    int position = buf.position();
                    NetlinkMessage nlMsg = NetlinkMessage.parse(buf, nlFamily);
                    if (nlMsg == null) {
                        buf.position(position);
                        Log.e(TAG, "Failed to parse netlink message: " + NetlinkConstants.hexify(buf));
                        break;
                    } else {
                        if (nlMsg.getHeader().nlmsg_type == 3) {
                            return;
                        }
                        if (!msgClass.isInstance(nlMsg)) {
                            Log.wtf(TAG, "Received unexpected netlink message: " + nlMsg);
                        } else {
                            consumer.accept(nlMsg);
                        }
                    }
                }
            }
        }
    }

    public static <T extends NetlinkMessage> void getAndProcessNetlinkDumpMessages(byte[] dumpRequestMessage, int nlFamily, Class<T> msgClass, Consumer<T> func) throws SocketException, ErrnoException, InterruptedIOException {
        FileDescriptor fd = netlinkSocketForProto(nlFamily, 131072);
        try {
            getAndProcessNetlinkDumpMessagesWithFd(fd, dumpRequestMessage, nlFamily, msgClass, func);
        } finally {
            closeSocketQuietly(fd);
        }
    }

    private static byte[] newIpv6MulticastRouteDumpRequest() {
        StructNlMsgHdr nlmsghdr = new StructNlMsgHdr();
        nlmsghdr.nlmsg_type = (short) 26;
        nlmsghdr.nlmsg_flags = (short) 769;
        StructRtMsg rtMsg = new StructRtMsg(NetlinkConstants.RTNL_FAMILY_IP6MR, (short) 0, (short) 0, (short) 0, (short) 0, (short) 0, (short) 0, (short) 0, 0L);
        RtNetlinkRouteMessage msg = new RtNetlinkRouteMessage(nlmsghdr, rtMsg);
        nlmsghdr.nlmsg_len = 28;
        byte[] bytes = new byte[NetlinkConstants.alignedLengthOf(28)];
        ByteBuffer byteBuffer = ByteBuffer.wrap(bytes);
        byteBuffer.order(ByteOrder.nativeOrder());
        msg.pack(byteBuffer);
        return bytes;
    }

    public static List<RtNetlinkRouteMessage> getIpv6MulticastRoutes() {
        byte[] dumpMsg = newIpv6MulticastRouteDumpRequest();
        final List<RtNetlinkRouteMessage> routes = new ArrayList<>();
        Consumer<RtNetlinkRouteMessage> handleNlDumpMsg = new Consumer() { // from class: vendor.vivoservices.x.com.android.net.module.util.netlink.NetlinkUtils$$ExternalSyntheticLambda0
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                NetlinkUtils.lambda$getIpv6MulticastRoutes$0(routes, (RtNetlinkRouteMessage) obj);
            }
        };
        try {
            getAndProcessNetlinkDumpMessages(dumpMsg, OsConstants.NETLINK_ROUTE, RtNetlinkRouteMessage.class, handleNlDumpMsg);
            return routes;
        } catch (ErrnoException | InterruptedIOException | SocketException e) {
            Log.e(TAG, "Failed to dump multicast routes");
            return routes;
        }
    }

    static /* synthetic */ void lambda$getIpv6MulticastRoutes$0(List routes, RtNetlinkRouteMessage msg) {
        if (msg.getRtmFamily() == 129) {
            routes.add(msg);
        }
    }

    private static void closeSocketQuietly(FileDescriptor fd) {
        try {
            SocketUtils.closeSocket(fd);
        } catch (IOException e) {
        }
    }
}
