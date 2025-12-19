package com.android.server.net.watchlist.vivonetevolve.netlink;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.system.ErrnoException;
import android.system.NetlinkSocketAddress;
import android.system.Os;
import android.system.OsConstants;
import android.text.TextUtils;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import java.io.FileDescriptor;
import java.io.InterruptedIOException;
import java.net.SocketException;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoKernelChannel extends Handler implements VivoNetEvolveMsgHandler {
    private static final int EVENT_HANDLE_CONCERN_VNE_MSG = 2;
    private static final int EVENT_RECV_MSG_FROM_KERNEL = 1;
    private static final int EVENT_START_KERNEL_CHANNEL = 0;
    private static final int NETLINK_NO_ENOBUFS = 5;
    private static final int SOL_NETLINK = 270;
    private static final int SYSTEMSERVER_PORT = 101;
    private static final String TAG = "VNE-VKC";
    private FileDescriptor mChannelFd;
    private Thread mChannelListenThread;
    private Object mChannelLock;
    private Set<Integer> mConcernMsgs;
    private int mConnectRetryTime;
    private Context mContext;
    private VivoNetEvolveMsgDispatcher mVneMsgDispatcher;

    public VivoKernelChannel(Context context, Looper looper, VivoNetEvolveMsgDispatcher vneMsgDispather) {
        super(looper);
        this.mConnectRetryTime = 0;
        this.mChannelLock = new Object();
        this.mChannelFd = null;
        this.mChannelListenThread = null;
        this.mConcernMsgs = (Set) Stream.of((Object[]) new Integer[]{2, 3, 5, 7, 8, 10}).collect(Collectors.toSet());
        this.mContext = context;
        this.mVneMsgDispatcher = vneMsgDispather;
        this.mVneMsgDispatcher.registerConcernMsg(this.mConcernMsgs, this);
    }

    @Override // android.os.Handler
    public void handleMessage(Message msg) throws ErrnoException, InterruptedIOException {
        switch (msg.what) {
            case 0:
                startKernelChannel();
                break;
            case 1:
                onNetlinkMsgReceived((ByteBuffer) msg.obj);
                break;
            case 2:
                onHandleVivoNetEvolveMsg((VivoNetEvolveMsg) msg.obj);
                break;
        }
    }

    public void connect() {
        sendUniqueMessage(obtainMessage(0), 0L);
    }

    @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsgHandler
    public void handleVivoNetEvolveMsg(VivoNetEvolveMsg msg) {
        if (this.mConcernMsgs.contains(Integer.valueOf(msg.getMsgId()))) {
            sendMessage(obtainMessage(2, msg));
        } else {
            log("received unconcerned vne msg = " + msg.getMsgId());
        }
    }

    private void startKernelChannel() {
        connectToKernel();
        synchronized (this.mChannelLock) {
            if (this.mChannelFd != null) {
                VivoNetEvolveMsg msg = VivoNetEvolveMsgFactory.buildEmptyMsg(0);
                this.mVneMsgDispatcher.dispatchVneMsg(msg);
                this.mConnectRetryTime = 0;
                this.mChannelListenThread = new Thread(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.netlink.VivoKernelChannel.1
                    @Override // java.lang.Runnable
                    public void run() throws SocketException, ErrnoException, InterruptedIOException {
                        int nlMsgLen;
                        while (true) {
                            try {
                                byte[] nlMsgHdrBytes = new byte[16];
                                int readLen = Os.recvfrom(VivoKernelChannel.this.mChannelFd, nlMsgHdrBytes, 0, 16, OsConstants.MSG_PEEK, null);
                                if (readLen >= 16) {
                                    ByteBuffer nlMsgHdrBuffer = ByteBuffer.wrap(nlMsgHdrBytes);
                                    nlMsgHdrBuffer.position(0);
                                    nlMsgHdrBuffer.limit(readLen);
                                    NetlinkMsgHdr nlMsgHdr = NetlinkMsgHdr.parseFrom(nlMsgHdrBuffer);
                                    if (nlMsgHdr != null) {
                                        nlMsgLen = nlMsgHdr.nlmsg_len;
                                    } else {
                                        VivoKernelChannel.log("ChannelListenThread: parse fail with enough content: " + readLen);
                                        nlMsgLen = readLen;
                                    }
                                } else {
                                    nlMsgLen = readLen;
                                }
                                byte[] nlMsgBytes = new byte[nlMsgLen];
                                int readLen2 = Os.read(VivoKernelChannel.this.mChannelFd, nlMsgBytes, 0, nlMsgLen);
                                if (readLen2 == nlMsgLen) {
                                    ByteBuffer contentBuffer = ByteBuffer.wrap(nlMsgBytes);
                                    contentBuffer.position(0);
                                    contentBuffer.limit(nlMsgLen);
                                    VivoKernelChannel.this.sendMessage(VivoKernelChannel.this.obtainMessage(1, contentBuffer));
                                } else {
                                    VivoKernelChannel.log("ChannelListenThread: unMatched ReadLen = " + readLen2 + ", NlMsgLen = " + nlMsgLen);
                                }
                            } catch (Exception e) {
                                VivoKernelChannel.log("ChannelListenThread exception = " + e.getMessage());
                                VivoKernelChannel.this.sendUniqueMessage(VivoKernelChannel.this.obtainMessage(0), VivoBackupCommonUtil.TIMEOUT_MONITOR_INTERVAL);
                                return;
                            }
                        }
                    }
                });
                this.mChannelListenThread.start();
            } else {
                log("connectToKernel failed time = " + this.mConnectRetryTime);
                if (this.mConnectRetryTime < 5) {
                    sendUniqueMessage(obtainMessage(0), VivoBackupCommonUtil.TIMEOUT_MONITOR_INTERVAL);
                }
            }
        }
    }

    private void connectToKernel() {
        synchronized (this.mChannelLock) {
            this.mConnectRetryTime++;
            if (this.mChannelFd != null) {
                try {
                    Os.close(this.mChannelFd);
                } catch (Exception e) {
                }
                this.mChannelFd = null;
            }
            try {
                this.mChannelFd = Os.socket(OsConstants.AF_NETLINK, OsConstants.SOCK_DGRAM | OsConstants.SOCK_CLOEXEC, 28);
                Os.bind(this.mChannelFd, new NetlinkSocketAddress(101, 0));
                Os.connect(this.mChannelFd, new NetlinkSocketAddress(0, 0));
                Os.setsockoptInt(this.mChannelFd, OsConstants.SOL_SOCKET, OsConstants.SO_RCVBUF, 1048576);
                Os.setsockoptInt(this.mChannelFd, 270, 5, 1);
                log("connectToKernel success fd = " + this.mChannelFd);
            } catch (Exception e2) {
                String exceptionCause = e2.getMessage();
                log("connectToKernel failed: " + exceptionCause);
                if (!TextUtils.isEmpty(exceptionCause) && exceptionCause.contains("EPROTONOSUPPORT")) {
                    log("connectToKernel failed: kernel dont support, fail permanent!");
                    this.mConnectRetryTime = Integer.MAX_VALUE;
                }
            }
        }
    }

    private void onNetlinkMsgReceived(ByteBuffer recvContents) {
        do {
            try {
                if (recvContents.remaining() <= 16) {
                    log("parseNetlinkMsg: remaining length = " + recvContents.remaining() + " not enough");
                    return;
                }
                NetlinkMsgHdr nlMsgHdr = NetlinkMsgHdr.parseFrom(recvContents);
                if (nlMsgHdr.nlmsg_type != 3 && nlMsgHdr.nlmsg_type != 2) {
                    int msgLen = nlMsgHdr.nlmsg_len - 16;
                    if (recvContents.remaining() < msgLen) {
                        log("parseNetlinkMsg: content left not match, left = " + recvContents.remaining() + ", expect = " + msgLen);
                        return;
                    }
                    byte[] msgData = new byte[msgLen];
                    recvContents.get(msgData, 0, msgLen);
                    ByteBuffer msgDataBuffer = ByteBuffer.wrap(msgData);
                    msgDataBuffer.position(0);
                    msgDataBuffer.limit(msgLen);
                    VivoNetEvolveMsg msg = VivoNetEvolveMsgFactory.parseMsgFrom(msgDataBuffer);
                    this.mVneMsgDispatcher.dispatchVneMsg(msg);
                }
                log("parseNetlinkMsg: already parse to end");
                return;
            } catch (Exception e) {
                log("parseNetlinkMsg exception = " + e.getMessage());
                return;
            }
        } while (recvContents.remaining() > 0);
    }

    private void onHandleVivoNetEvolveMsg(VivoNetEvolveMsg msg) throws ErrnoException, InterruptedIOException {
        try {
            if (this.mChannelFd == null) {
                log("msg = " + msg.getMsgId() + " sendMessageToKernel failed, kernel not connected");
                return;
            }
            byte[] diagMsg = buildNetlinkMsg(msg);
            if (diagMsg == null) {
                log("build message failed");
            } else {
                Os.write(this.mChannelFd, diagMsg, 0, diagMsg.length);
            }
        } catch (Exception e) {
            log("sendMessageToKernel e = " + e.getMessage());
        }
    }

    private byte[] buildNetlinkMsg(VivoNetEvolveMsg msg) {
        try {
            byte[] bytes = new byte[msg.getContentLen() + 16];
            Arrays.fill(bytes, (byte) 0);
            ByteBuffer byteBuffer = ByteBuffer.wrap(bytes);
            NetlinkMsgHdr msgHdr = new NetlinkMsgHdr();
            msgHdr.nlmsg_len = bytes.length;
            msgHdr.nlmsg_type = (short) 0;
            msgHdr.nlmsg_flags = (short) 0;
            msgHdr.writeTo(byteBuffer);
            boolean success = msg.writeContentTo(byteBuffer);
            if (success) {
                return bytes;
            }
            return null;
        } catch (Exception e) {
            log("buildNetlinkMsg failed e = " + e.getMessage());
            return null;
        }
    }

    private void sendUniqueMessage(int msgId, long delay) {
        Message msg = obtainMessage(msgId);
        sendUniqueMessage(msg, delay);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendUniqueMessage(Message message, long delay) {
        if (hasMessages(message.what)) {
            removeMessages(message.what);
        }
        if (delay > 0) {
            sendMessageDelayed(message, delay);
        } else {
            sendMessage(message);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void log(String s) {
        VSlog.d(TAG, s);
    }
}
