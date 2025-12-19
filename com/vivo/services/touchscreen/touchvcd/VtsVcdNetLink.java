package com.vivo.services.touchscreen.touchvcd;

import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.Process;
import android.os.SystemProperties;
import android.system.ErrnoException;
import android.system.Os;
import android.system.OsConstants;
import android.system.StructTimeval;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.common.utils.VLog;
import java.io.FileDescriptor;
import java.io.InterruptedIOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import vendor.vivoservices.x.com.android.net.module.util.netlink.NetlinkMessage;
import vendor.vivoservices.x.com.android.net.module.util.netlink.NetlinkUtils;
import vendor.vivoservices.x.com.android.net.module.util.netlink.StructNlMsgHdr;

/* loaded from: classes.dex */
public class VtsVcdNetLink {
    private static final boolean DEBUG = SystemProperties.get("persist.sys.touch.debug", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
    private static final long IO_TIMEOUT = 100;
    private static final int NETLINK_MSG_LEN = 1024;
    private static final int NETLINK_RECV_BUFF_SIZE = 65536;
    private static final int NETLINK_VIVO_TOUCH = 23;
    private static final int NETLINK_VIVO_TOUCH_ALTERNATE = 27;
    private static final String TAG = "VtsVcdNetLink";
    private WorkerHandler mHandler;
    private ExecutorService mSingleThreadExecutorRecv;
    private boolean mRecvRunning = false;
    private boolean mKernelConnected = false;
    private boolean mStopRcvMsgFromKernel = false;
    private FileDescriptor mKernelFd = null;
    private Runnable mReceiveRunnable = new Runnable() { // from class: com.vivo.services.touchscreen.touchvcd.VtsVcdNetLink.1
        @Override // java.lang.Runnable
        public void run() {
            ByteBuffer byteBuffer = ByteBuffer.allocate(65536);
            VtsVcdNetLink.this.VLogd("receive message thread begin");
            while (!VtsVcdNetLink.this.mStopRcvMsgFromKernel && VtsVcdNetLink.this.mKernelFd != null && VtsVcdNetLink.this.mKernelConnected) {
                try {
                    byteBuffer.clear();
                    int length = VtsVcdNetLink.this.netlinkSocketRecvMessage(VtsVcdNetLink.this.mKernelFd, byteBuffer, 65536, 0L);
                    if (length > 0) {
                        VtsVcdNetLink.this.VLogd("get response: " + byteBuffer + " remaining:" + byteBuffer.remaining() + " limit:" + byteBuffer.limit());
                    }
                    while (length > 0 && byteBuffer.remaining() > 0) {
                        StructNlMsgHdr nlmsghdr_rec = StructNlMsgHdr.parse(byteBuffer);
                        if (nlmsghdr_rec == null) {
                            break;
                        }
                        VtsVcdNetLink.this.VLogd("get response nlmsghdr_rec : " + nlmsghdr_rec);
                        int cmdId = nlmsghdr_rec.nlmsg_type;
                        VtsVcdNetLink.this.notifyReceiveMessage(cmdId, byteBuffer);
                    }
                } catch (ErrnoException e) {
                } catch (Exception ex) {
                    VtsVcdNetLink.this.VLoge("error for kernel msg: " + ex);
                }
            }
            VtsVcdNetLink.this.VLogi("receive message thread exit");
            VtsVcdNetLink.this.mStopRcvMsgFromKernel = false;
        }
    };

    public VtsVcdNetLink(Looper looper) {
        this.mHandler = null;
        this.mSingleThreadExecutorRecv = null;
        this.mSingleThreadExecutorRecv = Executors.newSingleThreadExecutor();
        this.mHandler = new WorkerHandler(looper);
        if (connectKernel()) {
            sendToKernel(1000, 0, "VtsVcdNetLink Test!");
        }
    }

    private boolean connectKernel() {
        if (this.mKernelFd == null) {
            VLogi("start to connect kernel netlink");
            try {
                this.mKernelFd = NetlinkUtils.netlinkSocketForProto(23);
                if (SystemProperties.get("ro.vendor.vivo.product.platform", "").equals("SM8250")) {
                    this.mKernelFd = NetlinkUtils.netlinkSocketForProto(27);
                    VLogi("NETLINK_VIVO_TOUCH_ALTERNATE:27");
                } else {
                    this.mKernelFd = NetlinkUtils.netlinkSocketForProto(23);
                    VLogi("NETLINK_VIVO_TOUCH:23");
                }
                if (this.mKernelFd == null) {
                    VLogi("allocate mKernelFd failed");
                    return false;
                }
            } catch (Exception e) {
                e.printStackTrace();
                return false;
            }
        }
        if (!this.mKernelConnected) {
            try {
                NetlinkUtils.connectToKernel(this.mKernelFd);
                this.mKernelConnected = true;
                VLogi("connect to kernel netlink success");
            } catch (Exception e2) {
                this.mKernelConnected = false;
                e2.printStackTrace();
            }
        }
        return this.mKernelConnected;
    }

    public boolean sendToKernel(int cmdId, int uid, String action) {
        try {
            if (this.mHandler == null) {
                return false;
            }
            Message msg = Message.obtain();
            if (action != null) {
                msg.obj = action;
            }
            msg.what = cmdId;
            msg.arg1 = uid;
            this.mHandler.sendMessage(msg);
            return true;
        } catch (Exception e) {
            VLog.e(TAG, VLog.getStackTraceString(e));
            return false;
        }
    }

    public void sendEventToKernel(int screen, int event, String action) {
        StringBuilder sbuf = new StringBuilder();
        sbuf.append(screen).append(VivoWmsFoldUiUtil.COLON_SEPARATOR);
        sbuf.append(action);
        sendToKernel(event, 0, sbuf.toString());
    }

    private class WorkerHandler extends Handler {
        WorkerHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            VtsVcdNetLink.this.startSendMsgToKernel(msg.what, msg.arg1, (String) msg.obj);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean startSendMsgToKernel(int cmdId, int uid, String action) {
        try {
            if (!connectKernel()) {
                VLoge("cannot connect to kernel, please check.");
                return false;
            }
            startReceiveMessage();
            StructNlMsgHdr nlmsghdr = new StructNlMsgHdr();
            try {
                nlmsghdr.nlmsg_type = (short) cmdId;
                try {
                    nlmsghdr.nlmsg_seq = uid;
                    nlmsghdr.nlmsg_pid = Process.myPid();
                    NetlinkMessage sendMsg = new NetlinkMessage(nlmsghdr);
                    int msg_len = (action == null || action.length() <= 0) ? 16 : 1024;
                    nlmsghdr.nlmsg_len = msg_len;
                    byte[] srcbytes = (action == null || action.length() <= 0) ? null : action.getBytes();
                    byte[] bytes = new byte[msg_len];
                    Arrays.fill(bytes, (byte) 0);
                    if (srcbytes != null) {
                        System.arraycopy(srcbytes, 0, bytes, 16, srcbytes.length);
                    }
                    ByteBuffer byteBuffer = ByteBuffer.wrap(bytes);
                    byteBuffer.order(ByteOrder.nativeOrder());
                    sendMsg.getHeader().pack(byteBuffer);
                    NetlinkUtils.sendMessage(this.mKernelFd, bytes, 0, msg_len, IO_TIMEOUT);
                    VLogi("send to kernel success");
                    return true;
                } catch (Exception e) {
                    e = e;
                    VLoge("Failed send to kernel : " + e);
                    return false;
                }
            } catch (Exception e2) {
                e = e2;
                VLoge("Failed send to kernel : " + e);
                return false;
            }
        } catch (Exception e3) {
            e = e3;
        }
    }

    public void startReceiveMessage() {
        VLogi("startReceiveMessage, running:" + this.mRecvRunning);
        this.mStopRcvMsgFromKernel = false;
        if (!this.mRecvRunning) {
            try {
                if (this.mSingleThreadExecutorRecv != null) {
                    this.mSingleThreadExecutorRecv.execute(this.mReceiveRunnable);
                    this.mRecvRunning = true;
                }
            } catch (Exception e) {
                VLoge("executor running error : " + e);
            }
        }
    }

    public void stopReceiveMessage() {
        VLogi("stopReceiveMessage");
        this.mStopRcvMsgFromKernel = true;
        this.mRecvRunning = false;
    }

    private void checkTimeout(long timeoutMs) {
        if (timeoutMs < 0) {
            throw new IllegalArgumentException("Negative timeouts not permitted");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int netlinkSocketRecvMessage(FileDescriptor fd, ByteBuffer byteBuffer, int bufsize, long timeoutMs) throws ErrnoException, IllegalArgumentException, InterruptedIOException {
        checkTimeout(timeoutMs);
        Os.setsockoptTimeval(fd, OsConstants.SOL_SOCKET, OsConstants.SO_RCVTIMEO, StructTimeval.fromMillis(timeoutMs));
        int length = Os.read(fd, byteBuffer);
        if (length == bufsize) {
            VLogi("maximum read");
        }
        byteBuffer.position(0);
        byteBuffer.limit(length);
        byteBuffer.order(ByteOrder.nativeOrder());
        return length;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void notifyReceiveMessage(int event, Object obj) {
        if (event < 0 || !(obj instanceof ByteBuffer)) {
            return;
        }
        VtsVcdInjector.getInstance().getVtsVcdMonitor().handleReceiveMessage(event, obj);
    }

    protected void VLogi(String s) {
        VLog.i(TAG, s);
    }

    protected void VLoge(String s) {
        VLog.e(TAG, s);
    }

    protected void VLogd(String s) {
        if (DEBUG) {
            VLog.d(TAG, s);
        }
    }
}
