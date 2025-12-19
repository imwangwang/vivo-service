package com.vivo.services.touchscreen.touchvcd;

import android.content.Context;
import android.net.LocalServerSocket;
import android.net.LocalSocket;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemProperties;
import com.android.server.display.common.config.LcmProperty;
import com.vivo.common.utils.VLog;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/* loaded from: classes.dex */
public class VtsVcdSocket {
    private static final int MSG_SOCKET_INIT = 1000;
    private static final String SOCKET_NAME = "com.vivo.services.touchscreen.touchvcd.VtsVcdSocket";
    private WorkerHandler mHandler;
    private ExecutorService mSingleThreadExecutor;
    private static String TAG = "VtsVcdSocket";
    private static final boolean DEBUG = SystemProperties.get("persist.sys.touch.debug", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
    private static final Object mLock = new Object();
    private Looper mVtsVcdLooper = null;
    private Context mContext = null;
    private volatile boolean mStopThread = false;
    private Runnable mReceiveRunnable = new Runnable() { // from class: com.vivo.services.touchscreen.touchvcd.VtsVcdSocket.1
        @Override // java.lang.Runnable
        public void run() throws IOException {
            VtsVcdSocket.this.VLogi("socket thread begin!");
            boolean once = false;
            byte[] buf = new byte[1024];
            InputStream streamIn = null;
            OutputStream streamOut = null;
            LocalSocket localSocket = null;
            LocalServerSocket localServerSocket = VtsVcdSocket.this.createSocket();
            if (localServerSocket == null) {
                VtsVcdSocket.this.mStopThread = true;
            }
            while (!VtsVcdSocket.this.mStopThread) {
                try {
                    localSocket = localServerSocket.accept();
                    VtsVcdSocket.this.VLogd("socket client connected to localServerSocket");
                    try {
                        streamIn = localSocket.getInputStream();
                        try {
                            streamOut = localSocket.getOutputStream();
                            if (!once) {
                                byte[] srcbytes = "VtsVcdSocket Server!".getBytes();
                                try {
                                    streamOut.write(srcbytes, 0, "VtsVcdSocket Server!".length());
                                    once = true;
                                } catch (Exception e) {
                                    VtsVcdSocket.this.VLoge("Error executing " + e);
                                    VtsVcdSocket.this.close(streamIn, streamOut, localSocket);
                                }
                            }
                            int total = 0;
                            while (true) {
                                try {
                                    if (streamIn.available() <= 0 && total != 0) {
                                        break;
                                    }
                                    if (total < 1024) {
                                        int bytesRead = streamIn.read(buf, total, 1024 - total);
                                        if (bytesRead > 0) {
                                            total += bytesRead;
                                        }
                                    } else {
                                        VtsVcdSocket.this.VLoge("message too long: truncating");
                                        break;
                                    }
                                } catch (IOException e2) {
                                    VtsVcdSocket.this.VLoge("There is an exception when reading from or writing to socket" + e2);
                                    VtsVcdSocket.this.close(streamIn, streamOut, localSocket);
                                }
                            }
                            ByteBuffer response = ByteBuffer.wrap(buf);
                            response.order(ByteOrder.nativeOrder());
                            int event = response.getInt();
                            VtsVcdSocket.this.notifyReceiveMessage(event, response);
                            VtsVcdSocket.this.close(streamIn, streamOut, localSocket);
                        } catch (IOException e3) {
                            VtsVcdSocket.this.VLoge("getOutputStream() failed!" + e3);
                            VtsVcdSocket.this.close(streamIn, streamOut, localSocket);
                        }
                    } catch (IOException e4) {
                        VtsVcdSocket.this.VLoge("getInputStream() failed!" + e4);
                        VtsVcdSocket.this.close(streamIn, streamOut, localSocket);
                    }
                } catch (IOException e5) {
                    VtsVcdSocket.this.VLoge("localSocketServer accept() failed!" + e5);
                    VtsVcdSocket.this.close(streamIn, streamOut, localSocket);
                }
            }
            VtsVcdSocket.this.VLogi("The LocalSocketServer thread is going to stop !!!");
            if (localServerSocket != null) {
                try {
                    localServerSocket.close();
                } catch (IOException e6) {
                    VtsVcdSocket.this.VLogi("Exception on close of server socket" + e6);
                }
            }
        }
    };

    public VtsVcdSocket(Looper looper) {
        this.mHandler = null;
        this.mSingleThreadExecutor = null;
        this.mSingleThreadExecutor = Executors.newSingleThreadExecutor();
        this.mHandler = new WorkerHandler(looper);
        this.mHandler.sendMessage(this.mHandler.obtainMessage(1000));
    }

    private class WorkerHandler extends Handler {
        WorkerHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1000:
                    try {
                        if (VtsVcdSocket.this.mSingleThreadExecutor != null) {
                            VtsVcdSocket.this.mSingleThreadExecutor.execute(VtsVcdSocket.this.mReceiveRunnable);
                            break;
                        }
                    } catch (Exception e) {
                        VtsVcdSocket.this.VLoge("executor running error : " + e);
                    }
                    break;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public LocalServerSocket createSocket() {
        try {
            return new LocalServerSocket(SOCKET_NAME);
        } catch (IOException e) {
            VLoge("LocalSocketServer create failure." + e);
            return null;
        }
    }

    private void close() {
        this.mStopThread = true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void close(InputStream streamIn, OutputStream streamOut, LocalSocket localSocket) throws IOException {
        if (streamIn != null) {
            try {
                streamIn.close();
            } catch (IOException ie) {
                VLoge("close fail." + ie);
            }
        }
        if (streamOut != null) {
            try {
                streamOut.close();
            } catch (IOException ie2) {
                VLoge("close fail." + ie2);
            }
        }
        if (localSocket != null) {
            try {
                localSocket.close();
            } catch (IOException ie3) {
                VLoge("close fail." + ie3);
            }
        }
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
