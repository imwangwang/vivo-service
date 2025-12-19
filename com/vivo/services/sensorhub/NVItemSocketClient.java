package com.vivo.services.sensorhub;

import android.net.LocalSocket;
import android.net.LocalSocketAddress;
import android.os.SystemProperties;
import com.vivo.common.utils.VLog;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;

/* loaded from: classes.dex */
public class NVItemSocketClient {
    private static final String SERVER_NAME = "vivoEmSvr-service";
    private static final String TAG = "NVItemSocketClient";
    private LocalSocket client;
    private LocalSocketAddress localAddr;

    public NVItemSocketClient() throws InterruptedException, IOException {
        int retry = 3;
        while (true) {
            int retry2 = retry - 1;
            if (retry > 0) {
                String emsvr = SystemProperties.get("sys.emsvr.opt", "0");
                String emsvrBak = SystemProperties.get("sys.emsvr.opt.bak", "0");
                if (!emsvr.equals("1") || !emsvrBak.equals("1")) {
                    SystemProperties.set("sys.emsvr.opt", "1");
                    for (int i = 0; i < 1000; i++) {
                        String emsvrBak2 = SystemProperties.get("sys.emsvr.opt.bak", "0");
                        if (!emsvrBak2.equals("1")) {
                            try {
                                Thread.sleep(100L);
                            } catch (InterruptedException e) {
                                e.printStackTrace();
                            }
                        }
                    }
                }
                try {
                    this.client = new LocalSocket();
                    this.localAddr = new LocalSocketAddress(SERVER_NAME, LocalSocketAddress.Namespace.RESERVED);
                    this.client.connect(this.localAddr);
                } catch (Exception e2) {
                    try {
                        VLog.e(TAG, "create socket Exception, retry=" + retry2);
                        if (this.client != null) {
                            this.client.close();
                            this.client = null;
                        }
                        VLog.e(TAG, "stop _em_svr");
                        SystemProperties.set("sys.emsvr.opt", "0");
                    } catch (Exception e3) {
                        VLog.e(TAG, "NullPointerException ex2");
                    }
                }
                if (this.client == null) {
                    retry = retry2;
                } else {
                    return;
                }
            } else {
                return;
            }
        }
    }

    public synchronized String sendMessage(String message) throws IOException {
        OutputStream netOut = null;
        BufferedReader in = null;
        String response = "";
        if (this.client == null) {
            VLog.d(TAG, "the client is null");
            return "error";
        }
        try {
            try {
                netOut = this.client.getOutputStream();
                netOut.write(message.getBytes());
                in = new BufferedReader(new InputStreamReader(this.client.getInputStream()));
                while (true) {
                    String line = in.readLine();
                    if (line == null) {
                        break;
                    }
                    response = response + line + "\n";
                }
                if (response.endsWith("\n")) {
                    response = response.substring(0, response.length() - 1);
                }
                if (netOut != null) {
                    netOut.close();
                }
                in.close();
                if (this.client != null) {
                    this.client.close();
                    this.client = null;
                }
            } catch (IOException e) {
                e.printStackTrace();
                response = "error";
                SystemProperties.set("sys.emsvr.opt", "1");
                if (netOut != null) {
                    netOut.close();
                }
                if (in != null) {
                    in.close();
                }
                if (this.client != null) {
                    this.client.close();
                    this.client = null;
                }
            } catch (Exception e2) {
                e2.printStackTrace();
                response = "error";
                if (netOut != null) {
                    netOut.close();
                }
                if (in != null) {
                    in.close();
                }
                if (this.client != null) {
                    this.client.close();
                    this.client = null;
                }
            }
            return response;
        } catch (Throwable th) {
            if (0 != 0) {
                netOut.close();
            }
            if (0 != 0) {
                in.close();
            }
            if (this.client != null) {
                this.client.close();
                this.client = null;
            }
            throw th;
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:33:0x00ac A[PHI: r2
      0x00ac: PHI (r2v2 'response' java.lang.String) = (r2v1 'response' java.lang.String), (r2v3 'response' java.lang.String) binds: [B:32:0x00aa, B:41:0x00c4] A[DONT_GENERATE, DONT_INLINE]] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public java.lang.String sendMessage(java.lang.String r9, boolean r10) throws java.io.IOException {
        /*
            r8 = this;
            r0 = 0
            r1 = 0
            java.lang.String r2 = ""
            android.net.LocalSocket r3 = r8.client
            java.lang.String r4 = "NVItemSocketClient"
            if (r3 != 0) goto L11
            java.lang.String r3 = "the client is null"
            com.vivo.common.utils.VLog.d(r4, r3)
            return r2
        L11:
            r3 = 0
            android.net.LocalSocket r5 = r8.client     // Catch: java.lang.Throwable -> L94 java.lang.Exception -> L96 java.io.IOException -> Lb4
            java.io.OutputStream r5 = r5.getOutputStream()     // Catch: java.lang.Throwable -> L94 java.lang.Exception -> L96 java.io.IOException -> Lb4
            r0 = r5
            byte[] r5 = r9.getBytes()     // Catch: java.lang.Throwable -> L94 java.lang.Exception -> L96 java.io.IOException -> Lb4
            r0.write(r5)     // Catch: java.lang.Throwable -> L94 java.lang.Exception -> L96 java.io.IOException -> Lb4
            java.io.BufferedReader r5 = new java.io.BufferedReader     // Catch: java.lang.Throwable -> L94 java.lang.Exception -> L96 java.io.IOException -> Lb4
            java.io.InputStreamReader r6 = new java.io.InputStreamReader     // Catch: java.lang.Throwable -> L94 java.lang.Exception -> L96 java.io.IOException -> Lb4
            android.net.LocalSocket r7 = r8.client     // Catch: java.lang.Throwable -> L94 java.lang.Exception -> L96 java.io.IOException -> Lb4
            java.io.InputStream r7 = r7.getInputStream()     // Catch: java.lang.Throwable -> L94 java.lang.Exception -> L96 java.io.IOException -> Lb4
            r6.<init>(r7)     // Catch: java.lang.Throwable -> L94 java.lang.Exception -> L96 java.io.IOException -> Lb4
            r5.<init>(r6)     // Catch: java.lang.Throwable -> L94 java.lang.Exception -> L96 java.io.IOException -> Lb4
            r1 = r5
        L31:
            java.lang.String r5 = r1.readLine()     // Catch: java.lang.Throwable -> L94 java.lang.Exception -> L96 java.io.IOException -> Lb4
            if (r5 != 0) goto L7b
        L38:
            if (r10 != 0) goto L4f
            java.lang.String r6 = "ok\n"
            boolean r6 = r2.endsWith(r6)     // Catch: java.lang.Throwable -> L94 java.lang.Exception -> L96 java.io.IOException -> Lb4
            if (r6 == 0) goto L4f
            int r6 = r2.length()     // Catch: java.lang.Throwable -> L94 java.lang.Exception -> L96 java.io.IOException -> Lb4
            int r6 = r6 + (-3)
            r7 = 0
            java.lang.String r6 = r2.substring(r7, r6)     // Catch: java.lang.Throwable -> L94 java.lang.Exception -> L96 java.io.IOException -> Lb4
            r2 = r6
        L4f:
            java.lang.StringBuilder r6 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> L94 java.lang.Exception -> L96 java.io.IOException -> Lb4
            r6.<init>()     // Catch: java.lang.Throwable -> L94 java.lang.Exception -> L96 java.io.IOException -> Lb4
            java.lang.String r7 = "response:"
            java.lang.StringBuilder r6 = r6.append(r7)     // Catch: java.lang.Throwable -> L94 java.lang.Exception -> L96 java.io.IOException -> Lb4
            java.lang.StringBuilder r6 = r6.append(r2)     // Catch: java.lang.Throwable -> L94 java.lang.Exception -> L96 java.io.IOException -> Lb4
            java.lang.String r6 = r6.toString()     // Catch: java.lang.Throwable -> L94 java.lang.Exception -> L96 java.io.IOException -> Lb4
            com.vivo.common.utils.VLog.d(r4, r6)     // Catch: java.lang.Throwable -> L94 java.lang.Exception -> L96 java.io.IOException -> Lb4
            if (r0 == 0) goto L6b
            r0.close()
        L6b:
            r1.close()
            android.net.LocalSocket r4 = r8.client
            if (r4 == 0) goto Lc7
            android.net.LocalSocket r4 = r8.client
            r4.close()
            r8.client = r3
            goto Lc7
        L7b:
            java.lang.StringBuilder r6 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> L94 java.lang.Exception -> L96 java.io.IOException -> Lb4
            r6.<init>()     // Catch: java.lang.Throwable -> L94 java.lang.Exception -> L96 java.io.IOException -> Lb4
            java.lang.StringBuilder r6 = r6.append(r2)     // Catch: java.lang.Throwable -> L94 java.lang.Exception -> L96 java.io.IOException -> Lb4
            java.lang.StringBuilder r6 = r6.append(r5)     // Catch: java.lang.Throwable -> L94 java.lang.Exception -> L96 java.io.IOException -> Lb4
            java.lang.String r7 = "\n"
            java.lang.StringBuilder r6 = r6.append(r7)     // Catch: java.lang.Throwable -> L94 java.lang.Exception -> L96 java.io.IOException -> Lb4
            java.lang.String r6 = r6.toString()     // Catch: java.lang.Throwable -> L94 java.lang.Exception -> L96 java.io.IOException -> Lb4
            r2 = r6
            goto L31
        L94:
            r4 = move-exception
            goto Lc8
        L96:
            r4 = move-exception
            r4.printStackTrace()     // Catch: java.lang.Throwable -> L94
            java.lang.String r5 = "error"
            r2 = r5
            if (r0 == 0) goto La3
            r0.close()
        La3:
            if (r1 == 0) goto La8
            r1.close()
        La8:
            android.net.LocalSocket r4 = r8.client
            if (r4 == 0) goto Lc7
        Lac:
            android.net.LocalSocket r4 = r8.client
            r4.close()
            r8.client = r3
            goto Lc7
        Lb4:
            r4 = move-exception
            r4.printStackTrace()     // Catch: java.lang.Throwable -> L94
            if (r0 == 0) goto Lbd
            r0.close()
        Lbd:
            if (r1 == 0) goto Lc2
            r1.close()
        Lc2:
            android.net.LocalSocket r4 = r8.client
            if (r4 == 0) goto Lc7
            goto Lac
        Lc7:
            return r2
        Lc8:
            if (r0 == 0) goto Lcd
            r0.close()
        Lcd:
            if (r1 == 0) goto Ld2
            r1.close()
        Ld2:
            android.net.LocalSocket r5 = r8.client
            if (r5 == 0) goto Ldd
            android.net.LocalSocket r5 = r8.client
            r5.close()
            r8.client = r3
        Ldd:
            throw r4
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.sensorhub.NVItemSocketClient.sendMessage(java.lang.String, boolean):java.lang.String");
    }

    public synchronized String sendMessageReadByte(String message) throws IOException {
        String response;
        byte[] buffer;
        int length;
        OutputStream netOut = null;
        InputStream in = null;
        if (this.client == null) {
            VLog.d(TAG, "the client is null");
            return "error";
        }
        try {
            try {
                netOut = this.client.getOutputStream();
                netOut.write(message.getBytes());
                VLog.d(TAG, "read...");
                in = this.client.getInputStream();
                buffer = new byte[1024];
                length = in.read(buffer, 0, 1024);
                VLog.d(TAG, "length:" + length);
            } catch (IOException e) {
                e.printStackTrace();
                response = "error";
                SystemProperties.set("sys.emsvr.opt", "1");
                if (netOut != null) {
                    netOut.close();
                }
                if (in != null) {
                    in.close();
                }
                if (this.client != null) {
                    this.client.close();
                }
            } catch (Exception e2) {
                e2.printStackTrace();
                response = "error";
                if (netOut != null) {
                    netOut.close();
                }
                if (in != null) {
                    in.close();
                }
                if (this.client != null) {
                    this.client.close();
                }
            }
            if (length < 0) {
                return null;
            }
            byte[] result = new byte[length];
            System.arraycopy(buffer, 0, result, 0, length);
            response = new String(result);
            VLog.d(TAG, "receive:" + response);
            if (response.endsWith("\n")) {
                response = response.substring(0, response.length() - 1);
            }
            if (netOut != null) {
                netOut.close();
            }
            if (in != null) {
                in.close();
            }
            if (this.client != null) {
                this.client.close();
                this.client = null;
            }
            return response;
        } finally {
            if (0 != 0) {
                netOut.close();
            }
            if (0 != 0) {
                in.close();
            }
            if (this.client != null) {
                this.client.close();
                this.client = null;
            }
        }
    }
}
