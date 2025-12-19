package com.android.server.biometrics.sensors.fingerprint;

import android.content.Context;
import android.icu.text.SimpleDateFormat;
import android.os.Binder;
import android.os.Build;
import android.os.Debug;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Process;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.os.SharedMemory;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.system.ErrnoException;
import android.system.OsConstants;
import android.text.TextUtils;
import android.util.JsonReader;
import com.android.server.ServiceThread;
import com.android.server.SystemService;
import com.android.server.Watchdog;
import com.android.server.biometrics.sensors.fingerprint.aidl.AnalysisAidlHal;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.fingerprint.Slog;
import com.vivo.fingerprint.analysis.AnalysisEvent;
import com.vivo.fingerprint.analysis.AnalysisSession;
import com.vivo.fingerprint.analysis.IAnalysisEventCallback;
import com.vivo.fingerprint.analysis.IAnalysisLogCallback;
import com.vivo.fingerprint.analysis.IAnalysisService;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileDescriptor;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.io.Reader;
import java.io.StringReader;
import java.nio.BufferOverflowException;
import java.nio.ByteBuffer;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import vendor.vivo.hardware.biometrics.analysis.IAnalysis;

/* loaded from: classes.dex */
public class AnalysisService extends SystemService {
    private static final boolean DEBUG;
    public static final boolean DEBUGGABLE;
    private static final int MAX_EVENT_NAME_LENGTH = 32;
    private static final int MAX_SAVED_SESSION_COUNT = 512;
    private static final int MSG_CAPTURE_LOG = 4;
    private static final int MSG_INSERT_STUB = 1;
    private static final int MSG_ON_SESSION_CALLBACK_REGISTERED = 5;
    private static final int MSG_ON_SESSION_FINISHED = 2;
    private static final int MSG_RELEASE_SHARED_MEMORY = 3;
    public static final String TAG = "AnalysisService";
    private static final String TAG_EVENT = "event";
    private static final String TAG_EVENTS = "events";
    private static final String TAG_FLAGS = "flags";
    private static final String TAG_ID = "id";
    private static final String TAG_SESSION = "session";
    private static final String TAG_TIME = "time";
    private static final String TAG_TIMEBASE = "timebase";
    private static final String TAG_TYPE = "type";
    private static final String TAG_VALUE = "value";
    private IAnalysisHal mAnalysisHal;
    private AnalysisHalCallback mAnalysisHalCallback;
    private final Map<String, Callback> mCallbackList;
    private ArrayDeque<SessionExtend> mFinishedSessions;
    private Handler mHandler;
    private final ServiceThread mHandlerThread;
    private final IAnalysisService.Stub mInterface;
    private int mReceivedSessionCount;

    public interface AnalysisHalCallback {
        void onSessionEvent(int i, String str, String str2, int i2);

        void onSessionFinished(String str);
    }

    public interface IAnalysisHal {
        void checkAnalysisHalService();

        boolean insertStub(long j, String str, String str2, String str3);

        boolean isSessionEnabled(String str);

        boolean isSessionExist(String str);

        void registerSession(String str, String str2, int i);

        void setSessionCallback(AnalysisHalCallback analysisHalCallback);

        void setSessionEnabled(String str, boolean z);

        void unregisterSession(String str);
    }

    static {
        DEBUG = SystemProperties.getBoolean("persist.sys.log.ctrl", Build.IS_DEBUGGABLE) || Build.IS_DEBUGGABLE;
        DEBUGGABLE = SystemProperties.getBoolean("persist.sys.fingerprint.analysis_debuggable", DEBUG);
    }

    public AnalysisService(Context context) {
        super(context);
        this.mAnalysisHalCallback = new AnonymousClass1();
        this.mHandlerThread = new ServiceThread(TAG, 10, true);
        this.mHandlerThread.start();
        this.mHandler = new AnalysisHandler(this.mHandlerThread.getLooper());
        Watchdog.getInstance().addThread(this.mHandler);
        this.mCallbackList = new HashMap();
        this.mFinishedSessions = new ArrayDeque<>(512);
        if (isSupportAnalysisAidl()) {
            this.mAnalysisHal = new AnalysisAidlHal(context);
            this.mAnalysisHal.setSessionCallback(this.mAnalysisHalCallback);
        }
        this.mReceivedSessionCount = 0;
        this.mInterface = new AnalysisServiceWrapper();
    }

    private static boolean isSupportAnalysisAidl() {
        String[] instances = ServiceManager.getDeclaredInstances(IAnalysis.DESCRIPTOR);
        if (instances == null || instances.length <= 0) {
            Slog.debug(TAG, "no IAnalysis aidl service!");
            return false;
        }
        Slog.debug(TAG, "IAnalysis instances:" + Arrays.toString(instances));
        return true;
    }

    public void onStart() {
        Slog.debug(TAG, "publish binder service.");
        publishBinderService("analysis", this.mInterface);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void insertStub(long timeStamp, String name, String value, String target) {
        if (TextUtils.isEmpty(name)) {
            return;
        }
        if (value == null) {
            value = "";
        }
        if (target == null) {
            target = "";
        }
        if (DEBUGGABLE) {
            if (!TextUtils.isEmpty(value)) {
                if (!TextUtils.isEmpty(target)) {
                    Slog.debug(TAG, String.format("insertStub: %s, %s, %s", name, value, target));
                } else {
                    Slog.debug(TAG, String.format("insertStub: %s, %s", name, value));
                }
            } else {
                Slog.debug(TAG, String.format("insertStub: %s", name));
            }
        }
        if (this.mAnalysisHal == null || !this.mAnalysisHal.insertStub(timeStamp, name, value, target)) {
            Slog.info(TAG, "hal died, discard event " + name);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void notifyMissedSessionsIfNeeded(String name) {
        Iterator<SessionExtend> itr = this.mFinishedSessions.descendingIterator();
        while (itr.hasNext()) {
            SessionExtend session = itr.next();
            if (TextUtils.equals(name, session.name)) {
                if (!session.notified) {
                    if (DEBUGGABLE) {
                        Slog.info(TAG, "notify missed session: " + session.name);
                    }
                    notifySessionFinished(session);
                    session.notified = true;
                    return;
                }
                return;
            }
        }
    }

    private boolean notifySessionFinished(SessionExtend session) {
        boolean notified = false;
        synchronized (this.mCallbackList) {
            try {
                Callback callback = this.mCallbackList.get(session.name);
                if (callback != null && callback.callback != null) {
                    callback.callback.onSessionFinished(session);
                    notified = true;
                } else if (DEBUGGABLE) {
                    Slog.info(TAG, "no callback handle session " + session.name);
                }
            } catch (RemoteException e) {
                Slog.error(TAG, "client died when notify finished:" + e.getMessage());
                this.mCallbackList.remove(session.name);
            }
        }
        return notified;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleSessionFinished(String json) throws IOException {
        SessionExtend session = null;
        if (DEBUGGABLE) {
            Slog.debug(TAG, String.format("RECEIVED JSON: %s", json));
        }
        StringReader reader = new StringReader(json);
        try {
            try {
                session = readJsonStream(reader);
            } catch (IOException e) {
                Slog.error(TAG, "parse result failed:" + e.getMessage());
            }
            if (session == null) {
                Slog.warning(TAG, "session decode failed!");
                return;
            }
            boolean notified = notifySessionFinished(session);
            if (DEBUGGABLE) {
                dumpSession(session);
            }
            if (this.mFinishedSessions.size() >= 512) {
                this.mFinishedSessions.removeFirst();
            }
            SessionExtend sessionCopy = new SessionExtend(session);
            sessionCopy.json = json;
            sessionCopy.notified = notified;
            this.mFinishedSessions.addLast(sessionCopy);
        } finally {
            reader.close();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleSessionEvent(int action, String senssionName, String eventName, int flags) {
        synchronized (this.mCallbackList) {
            try {
                Callback callback = this.mCallbackList.get(senssionName);
                if (callback != null && callback.callback != null) {
                    callback.callback.onSessionEvent(action, senssionName, eventName, flags);
                } else if (DEBUGGABLE) {
                    Slog.info(TAG, "no callback handle session " + senssionName);
                }
            } catch (RemoteException e) {
                Slog.error(TAG, "client died when notify finished:" + e.getMessage());
                this.mCallbackList.remove(senssionName);
            }
        }
    }

    public SessionExtend readJsonStream(Reader in) throws IOException {
        JsonReader reader = new JsonReader(in);
        try {
            return readSession(reader);
        } finally {
            reader.close();
        }
    }

    public SessionExtend readSession(JsonReader reader) throws IOException {
        SessionExtend session = new SessionExtend();
        reader.beginObject();
        while (reader.hasNext()) {
            String name = reader.nextName();
            if (name.equals(TAG_SESSION)) {
                session.name = reader.nextString();
            } else if (name.equals("type")) {
                session.type = reader.nextInt();
            } else if (name.equals(TAG_EVENTS)) {
                session.events = readEventArray(reader);
            } else if (name.equals("id")) {
                session.id = reader.nextLong();
            } else {
                Slog.warning(TAG, "Unknown tag " + name);
                reader.skipValue();
            }
        }
        reader.endObject();
        return session;
    }

    private ArrayList<AnalysisEvent> readEventArray(JsonReader reader) throws IOException {
        ArrayList<AnalysisEvent> events = new ArrayList<>();
        reader.beginArray();
        while (reader.hasNext()) {
            AnalysisEvent event = readEvent(reader);
            events.add(event);
        }
        reader.endArray();
        return events;
    }

    private AnalysisEvent readEvent(JsonReader reader) throws IOException {
        AnalysisEvent event = new AnalysisEvent();
        reader.beginObject();
        while (reader.hasNext()) {
            String name = reader.nextName();
            if (name.equals(TAG_EVENT)) {
                event.name = reader.nextString();
            } else if (name.equals("value")) {
                event.value = reader.nextString();
            } else if (name.equals(TAG_TIMEBASE)) {
                event.timebase = reader.nextString();
            } else if (name.equals(TAG_FLAGS)) {
                event.flags = reader.nextInt();
            } else if (name.equals("time")) {
                event.timestamp = readTime(reader);
            } else {
                Slog.warning(TAG, "Unknown tag " + name);
                reader.skipValue();
            }
        }
        reader.endObject();
        return event;
    }

    private long[] readTime(JsonReader reader) throws IOException {
        int index = 0;
        long[] time = new long[2];
        reader.beginArray();
        while (reader.hasNext()) {
            if (index < time.length) {
                time[index] = reader.nextLong();
                index++;
            } else {
                Slog.warning(TAG, "overflow when read timestamp");
                reader.skipValue();
            }
        }
        reader.endArray();
        return time;
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Code restructure failed: missing block: B:10:0x0039, code lost:
    
        com.vivo.fingerprint.Slog.debug(com.android.server.biometrics.sensors.fingerprint.AnalysisService.TAG, "reach limit bytes");
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public boolean captureKernelLog(java.io.OutputStream r12, long r13) {
        /*
            r11 = this;
            java.lang.String r0 = "AnalysisService"
            r1 = 0
            r2 = 0
            r3 = 0
            java.lang.String r4 = "/system/bin/dmesg"
            java.lang.String r5 = "-S"
            java.lang.String[] r4 = new java.lang.String[]{r4, r5}     // Catch: java.lang.Throwable -> L47 java.io.IOException -> L49
            java.lang.Runtime r5 = java.lang.Runtime.getRuntime()     // Catch: java.lang.Throwable -> L47 java.io.IOException -> L49
            java.lang.Process r5 = r5.exec(r4)     // Catch: java.lang.Throwable -> L47 java.io.IOException -> L49
            java.io.OutputStream r6 = r5.getOutputStream()     // Catch: java.lang.Throwable -> L47 java.io.IOException -> L49
            r6.close()     // Catch: java.lang.Throwable -> L47 java.io.IOException -> L49
            java.io.InputStream r6 = r5.getInputStream()     // Catch: java.lang.Throwable -> L47 java.io.IOException -> L49
            r2 = r6
            r6 = 163840(0x28000, float:2.29589E-40)
            byte[] r6 = new byte[r6]     // Catch: java.lang.Throwable -> L47 java.io.IOException -> L49
        L26:
            int r7 = r6.length     // Catch: java.lang.Throwable -> L47 java.io.IOException -> L49
            int r7 = r2.read(r6, r3, r7)     // Catch: java.lang.Throwable -> L47 java.io.IOException -> L49
            r8 = r7
            if (r7 < 0) goto L40
            if (r8 <= 0) goto L34
            r12.write(r6, r3, r8)     // Catch: java.lang.Throwable -> L47 java.io.IOException -> L49
            int r1 = r1 + r8
        L34:
            long r9 = (long) r1     // Catch: java.lang.Throwable -> L47 java.io.IOException -> L49
            int r7 = (r9 > r13 ? 1 : (r9 == r13 ? 0 : -1))
            if (r7 < 0) goto L26
            java.lang.String r7 = "reach limit bytes"
            com.vivo.fingerprint.Slog.debug(r0, r7)     // Catch: java.lang.Throwable -> L47 java.io.IOException -> L49
        L40:
            if (r2 == 0) goto L45
            libcore.io.IoUtils.closeQuietly(r2)
        L45:
            r0 = 1
            return r0
        L47:
            r0 = move-exception
            goto L56
        L49:
            r4 = move-exception
            java.lang.String r5 = "capture kernel log failed!"
            com.vivo.fingerprint.Slog.error(r0, r5, r4)     // Catch: java.lang.Throwable -> L47
            if (r2 == 0) goto L55
            libcore.io.IoUtils.closeQuietly(r2)
        L55:
            return r3
        L56:
            if (r2 == 0) goto L5b
            libcore.io.IoUtils.closeQuietly(r2)
        L5b:
            throw r0
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.biometrics.sensors.fingerprint.AnalysisService.captureKernelLog(java.io.OutputStream, long):boolean");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean captureFingerprintServiceLog(OutputStream os) {
        PrintWriter pw = new PrintWriter(os);
        Slog.dump((FileDescriptor) null, pw, (String[]) null);
        pw.flush();
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean captureFrameworkServiceLog(OutputStream os) {
        PrintWriter pw = new PrintWriter(os);
        com.vivo.fingerprint.external.Slog.dump((FileDescriptor) null, pw, (String[]) null);
        pw.flush();
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Removed duplicated region for block: B:35:0x00db A[ORIG_RETURN, RETURN] */
    /* JADX WARN: Removed duplicated region for block: B:49:? A[RETURN, SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public boolean dumpStackTraces(java.io.OutputStream r9, int r10, int r11, int r12) throws java.io.IOException {
        /*
            r8 = this;
            java.lang.String r0 = "delete "
            java.lang.String r1 = " failed:"
            r6 = 0
            r7 = 0
            r2 = r8
            r3 = r10
            r4 = r11
            r5 = r12
            java.lang.String r2 = r2.dumpStackTraces(r3, r4, r5, r6, r7)
            r3 = 0
            java.lang.String r4 = "AnalysisService"
            if (r2 == 0) goto Lc2
            java.lang.StringBuilder r5 = new java.lang.StringBuilder
            r5.<init>()
            java.lang.String r6 = "dumpStackTraces success for "
            java.lang.StringBuilder r5 = r5.append(r6)
            java.lang.StringBuilder r5 = r5.append(r11)
            java.lang.String r6 = " to "
            java.lang.StringBuilder r5 = r5.append(r6)
            java.lang.StringBuilder r5 = r5.append(r2)
            java.lang.String r5 = r5.toString()
            com.vivo.fingerprint.Slog.debug(r4, r5)
            java.io.FileInputStream r5 = new java.io.FileInputStream     // Catch: java.lang.Throwable -> L6e java.io.IOException -> L70
            r5.<init>(r2)     // Catch: java.lang.Throwable -> L6e java.io.IOException -> L70
            android.os.FileUtils.copy(r5, r9)     // Catch: java.lang.Throwable -> L64
            r5.close()     // Catch: java.lang.Throwable -> L6e java.io.IOException -> L70
            java.lang.String[] r5 = new java.lang.String[r3]     // Catch: java.io.IOException -> L4a
            java.nio.file.Path r5 = java.nio.file.Paths.get(r2, r5)     // Catch: java.io.IOException -> L4a
            java.nio.file.Files.delete(r5)     // Catch: java.io.IOException -> L4a
        L49:
            goto L9d
        L4a:
            r5 = move-exception
            java.lang.StringBuilder r6 = new java.lang.StringBuilder
            r6.<init>()
        L50:
            java.lang.StringBuilder r0 = r6.append(r0)
            java.lang.StringBuilder r0 = r0.append(r2)
            java.lang.StringBuilder r0 = r0.append(r1)
            java.lang.String r0 = r0.toString()
            com.vivo.fingerprint.Slog.error(r4, r0, r5)
            goto L9d
        L64:
            r6 = move-exception
            r5.close()     // Catch: java.lang.Throwable -> L69
            goto L6d
        L69:
            r7 = move-exception
            r6.addSuppressed(r7)     // Catch: java.lang.Throwable -> L6e java.io.IOException -> L70
        L6d:
            throw r6     // Catch: java.lang.Throwable -> L6e java.io.IOException -> L70
        L6e:
            r5 = move-exception
            goto L9e
        L70:
            r5 = move-exception
            java.lang.StringBuilder r6 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> L6e
            r6.<init>()     // Catch: java.lang.Throwable -> L6e
            java.lang.String r7 = "copy "
            java.lang.StringBuilder r6 = r6.append(r7)     // Catch: java.lang.Throwable -> L6e
            java.lang.StringBuilder r6 = r6.append(r2)     // Catch: java.lang.Throwable -> L6e
            java.lang.StringBuilder r6 = r6.append(r1)     // Catch: java.lang.Throwable -> L6e
            java.lang.String r6 = r6.toString()     // Catch: java.lang.Throwable -> L6e
            com.vivo.fingerprint.Slog.error(r4, r6, r5)     // Catch: java.lang.Throwable -> L6e
            java.lang.String[] r5 = new java.lang.String[r3]     // Catch: java.io.IOException -> L96
            java.nio.file.Path r5 = java.nio.file.Paths.get(r2, r5)     // Catch: java.io.IOException -> L96
            java.nio.file.Files.delete(r5)     // Catch: java.io.IOException -> L96
            goto L49
        L96:
            r5 = move-exception
            java.lang.StringBuilder r6 = new java.lang.StringBuilder
            r6.<init>()
            goto L50
        L9d:
            goto Ld9
        L9e:
            java.lang.String[] r3 = new java.lang.String[r3]     // Catch: java.io.IOException -> La8
            java.nio.file.Path r3 = java.nio.file.Paths.get(r2, r3)     // Catch: java.io.IOException -> La8
            java.nio.file.Files.delete(r3)     // Catch: java.io.IOException -> La8
            goto Lc1
        La8:
            r3 = move-exception
            java.lang.StringBuilder r6 = new java.lang.StringBuilder
            r6.<init>()
            java.lang.StringBuilder r0 = r6.append(r0)
            java.lang.StringBuilder r0 = r0.append(r2)
            java.lang.StringBuilder r0 = r0.append(r1)
            java.lang.String r0 = r0.toString()
            com.vivo.fingerprint.Slog.error(r4, r0, r3)
        Lc1:
            throw r5
        Lc2:
            java.lang.StringBuilder r0 = new java.lang.StringBuilder
            r0.<init>()
            java.lang.String r1 = "failed to dumpStackTraces for pid="
            java.lang.StringBuilder r0 = r0.append(r1)
            java.lang.StringBuilder r0 = r0.append(r11)
            java.lang.String r0 = r0.toString()
            com.vivo.fingerprint.Slog.warning(r4, r0)
        Ld9:
            if (r2 == 0) goto Ldc
            r3 = 1
        Ldc:
            return r3
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.biometrics.sensors.fingerprint.AnalysisService.dumpStackTraces(java.io.OutputStream, int, int, int):boolean");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String dumpStackTraces(int type, int pid, int timeoutSeconds, String dir, String file) throws IOException {
        if (TextUtils.isEmpty(dir)) {
            dir = "/data/anr";
        }
        File tracesFile = null;
        if (TextUtils.isEmpty(file)) {
            try {
                tracesFile = File.createTempFile("temp_anr_", ".txt", new File(dir));
                tracesFile.deleteOnExit();
                Slog.debug(TAG, "created ANR temporary file:" + tracesFile.getAbsolutePath());
            } catch (IOException e) {
                Slog.warning(TAG, "Exception creating temporary ANR dump file:", e);
            }
        } else {
            tracesFile = new File(dir, file);
        }
        if (tracesFile == null) {
            return null;
        }
        boolean ret = false;
        if (type == 1) {
            ret = Debug.dumpJavaBacktraceToFileTimeout(pid, tracesFile.getAbsolutePath(), timeoutSeconds);
        } else if (type == 2) {
            ret = Debug.dumpNativeBacktraceToFileTimeout(pid, tracesFile.getAbsolutePath(), timeoutSeconds);
        }
        if (ret) {
            try {
                long size = tracesFile.length();
                if (size < 100) {
                    Slog.warning(TAG, "Successfully created ANR file is empty!");
                    ret = false;
                    tracesFile.delete();
                }
            } catch (Exception e2) {
                Slog.warning(TAG, "Unable to get ANR file size", e2);
                ret = false;
                tracesFile.delete();
            }
        } else {
            tracesFile.delete();
        }
        if (ret) {
            return tracesFile.getAbsolutePath();
        }
        return null;
    }

    private static String getFilenameFromTimestamp() {
        return new SimpleDateFormat("yyyy-MMdd-HH-mm-ss-SSS", Locale.ENGLISH).format(new Date(System.currentTimeMillis()));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public SharedMemory flushToSharedMemory(MyByteArrayOutputStream os) {
        byte[] content = os.getByteArray();
        int contentLen = os.size();
        if (contentLen <= 0) {
            return null;
        }
        SharedMemory snapshot = null;
        try {
            try {
                snapshot = SharedMemory.create("log_memory_" + getFilenameFromTimestamp(), contentLen);
                ByteBuffer buffer = snapshot.map(OsConstants.PROT_WRITE, 0, snapshot.getSize());
                buffer.put(content, 0, contentLen);
                SharedMemory.unmap(buffer);
                snapshot.setProtect(OsConstants.PROT_READ);
                if (snapshot != null) {
                    this.mHandler.sendMessageDelayed(Message.obtain(this.mHandler, 3, snapshot), 10000L);
                }
                return snapshot;
            } catch (ErrnoException | BufferOverflowException e) {
                Slog.error(TAG, "flushToSharedMemory failed:", e);
                if (snapshot == null) {
                    return null;
                }
                this.mHandler.sendMessageDelayed(Message.obtain(this.mHandler, 3, snapshot), 10000L);
                return null;
            }
        } catch (Throwable th) {
            if (snapshot != null) {
                this.mHandler.sendMessageDelayed(Message.obtain(this.mHandler, 3, snapshot), 10000L);
            }
            throw th;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void removeCallback(String name) {
        synchronized (this.mCallbackList) {
            this.mCallbackList.remove(name);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void checkPermission(String permission) {
        Context context = getContext();
        context.enforceCallingOrSelfPermission(permission, "Must have " + permission + " permission.");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void dumpInternal(PrintWriter pw) {
        pw.printf("session count: %d", Integer.valueOf(this.mFinishedSessions.size()));
        pw.println();
        Iterator<SessionExtend> itr = this.mFinishedSessions.iterator();
        while (itr.hasNext()) {
            SessionExtend session = itr.next();
            dumpSession(pw, session);
            pw.flush();
        }
        pw.flush();
    }

    private void dumpSession(PrintWriter pw, SessionExtend session) {
        pw.println(String.format("session: %s, id: %d, type: %d", session.name, Long.valueOf(session.id), Integer.valueOf(session.type)));
        if (DEBUG && session.json != null && session.json.length() > 0) {
            pw.println(session.json);
        }
        if (session.events == null || session.events.size() == 0) {
            pw.println("----NO EVENT");
            return;
        }
        Iterator it = session.events.iterator();
        while (it.hasNext()) {
            AnalysisEvent event = (AnalysisEvent) it.next();
            pw.println(String.format("----event: %s, value: %s, timebase: %s, flags: %d, time:[%d - %d]", event.name, event.value, event.timebase, Integer.valueOf(event.flags), Long.valueOf(event.timestamp[0]), Long.valueOf(event.timestamp[1])));
        }
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r4v0 */
    /* JADX WARN: Type inference failed for: r4v1 */
    /* JADX WARN: Type inference failed for: r4v10 */
    private void dumpSession(SessionExtend session) {
        ArrayList<AnalysisEvent> events = new ArrayList<>(session.events);
        if (events.size() == 0) {
            Slog.debug(TAG, String.format("session: %s, type: %d", session.name, Integer.valueOf(session.type)));
            Slog.debug(TAG, "----NO EVENT");
            return;
        }
        Collections.sort(events, new Comparator() { // from class: com.android.server.biometrics.sensors.fingerprint.AnalysisService$$ExternalSyntheticLambda0
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                return AnalysisService.lambda$dumpSession$0((AnalysisEvent) obj, (AnalysisEvent) obj2);
            }
        });
        events.size();
        ?? r4 = 0;
        long timeStart = events.get(0).timestamp[0];
        long timeEnd = 0;
        StringBuilder builder = new StringBuilder();
        Iterator<AnalysisEvent> it = events.iterator();
        while (it.hasNext()) {
            AnalysisEvent event = it.next();
            boolean paired = event.timestamp[1] > event.timestamp[r4] ? true : r4;
            long[] jArr = event.timestamp;
            long finishTime = paired ? jArr[1] : jArr[r4];
            timeEnd = Math.max(timeEnd, finishTime);
            builder.append(String.format(" %4d ", Long.valueOf(ns2ms(finishTime - timeStart))));
            builder.append("---- ");
            builder.append(event.name);
            if (paired) {
                builder.append("(");
                long during = ns2ms(event.timestamp[1] - event.timestamp[0]);
                builder.append(during);
                builder.append(")");
            }
            if (!TextUtils.isEmpty(event.value)) {
                builder.append(VivoWmsFoldUiUtil.COLON_SEPARATOR);
                builder.append(event.value);
            }
            if (!TextUtils.isEmpty(event.timebase)) {
                builder.append("|");
                builder.append(event.timebase);
            }
            builder.append(String.format(" flags:0x%04x\n", Integer.valueOf(event.flags)));
            r4 = 0;
        }
        Slog.debug(TAG, String.format("session: %s, type: %d, during:%d", session.name, Integer.valueOf(session.type), Long.valueOf(ns2ms(timeEnd - timeStart))));
        Slog.debug(TAG, builder.toString());
    }

    static /* synthetic */ int lambda$dumpSession$0(AnalysisEvent lhs, AnalysisEvent rhs) {
        long lhsFinishedTime = lhs.timestamp[1] > lhs.timestamp[0] ? lhs.timestamp[1] : lhs.timestamp[0];
        long rhsFinishedTime = rhs.timestamp[1] > rhs.timestamp[0] ? rhs.timestamp[1] : rhs.timestamp[0];
        return Long.compare(lhsFinishedTime, rhsFinishedTime);
    }

    private static long ns2ms(long nano) {
        return nano / 1000000;
    }

    /* renamed from: com.android.server.biometrics.sensors.fingerprint.AnalysisService$1, reason: invalid class name */
    class AnonymousClass1 implements AnalysisHalCallback {
        AnonymousClass1() {
        }

        @Override // com.android.server.biometrics.sensors.fingerprint.AnalysisService.AnalysisHalCallback
        public void onSessionFinished(String jsonData) {
            AnalysisService.this.mReceivedSessionCount++;
            if (AnalysisService.DEBUG) {
                Slog.debug(AnalysisService.TAG, "received session count: " + AnalysisService.this.mReceivedSessionCount);
            }
            Message.obtain(AnalysisService.this.mHandler, 2, jsonData).sendToTarget();
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onSessionEvent$0(int action, String senssionName, String eventName, int flags) {
            AnalysisService.this.handleSessionEvent(action, senssionName, eventName, flags);
        }

        @Override // com.android.server.biometrics.sensors.fingerprint.AnalysisService.AnalysisHalCallback
        public void onSessionEvent(final int action, final String senssionName, final String eventName, final int flags) {
            AnalysisService.this.mHandler.post(new Runnable() { // from class: com.android.server.biometrics.sensors.fingerprint.AnalysisService$1$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onSessionEvent$0(action, senssionName, eventName, flags);
                }
            });
        }
    }

    private final class AnalysisHandler extends Handler {
        AnalysisHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) throws IOException {
            switch (msg.what) {
                case 1:
                    StubReq req = (StubReq) msg.obj;
                    if (req != null) {
                        AnalysisService.this.insertStub(req.timeStamp, req.name, req.value, req.target);
                        break;
                    }
                    break;
                case 2:
                    String jsonData = (String) msg.obj;
                    AnalysisService.this.handleSessionFinished(jsonData);
                    break;
                case 3:
                    SharedMemory snapshot = (SharedMemory) msg.obj;
                    if (snapshot != null) {
                        try {
                            snapshot.close();
                            break;
                        } catch (IllegalStateException e) {
                            Slog.error(AnalysisService.TAG, "sm close issue", e);
                            return;
                        }
                    }
                    break;
                case 4:
                    int type = msg.arg1;
                    IAnalysisLogCallback cb = (IAnalysisLogCallback) msg.obj;
                    try {
                        SharedMemory snapshot2 = AnalysisService.this.mInterface.captureLog(type);
                        if (cb != null && snapshot2 != null) {
                            cb.onLogCapture(snapshot2, type, 0);
                            break;
                        }
                    } catch (RemoteException e2) {
                        Slog.error(AnalysisService.TAG, "captureLog failed:", e2);
                        return;
                    }
                    break;
                case 5:
                    AnalysisService.this.notifyMissedSessionsIfNeeded((String) msg.obj);
                    break;
                default:
                    Slog.warning(AnalysisService.TAG, "Unknown message:" + msg.what);
                    break;
            }
        }
    }

    private final class AnalysisServiceWrapper extends IAnalysisService.Stub {
        private AnalysisServiceWrapper() {
        }

        public void insertStub(long timeStamp, String name, String value, String target) {
            long timeStart = 0;
            if (AnalysisService.DEBUGGABLE) {
                timeStart = SystemClock.uptimeMillis();
            }
            AnalysisService.this.insertStub(timeStamp, name, value, target);
            if (AnalysisService.DEBUGGABLE) {
                long during = SystemClock.uptimeMillis() - timeStart;
                Slog.debug(AnalysisService.TAG, "insertStub cost " + during + " ms");
            }
        }

        public void insertStubAsync(long timeStamp, String name, String value, String target) {
            Message.obtain(AnalysisService.this.mHandler, 1, 0, 0, new StubReq(timeStamp, name, value, target)).sendToTarget();
        }

        public SharedMemory captureLog(int type) throws IOException {
            MyByteArrayOutputStream os;
            AnalysisService.this.checkPermission("android.permission.USE_BIOMETRIC_INTERNAL");
            if (type == 1) {
                os = new MyByteArrayOutputStream(1048576);
                AnalysisService.this.captureKernelLog(os, 10485760L);
            } else if (type == 2) {
                os = new MyByteArrayOutputStream(40960);
                AnalysisService.this.captureFingerprintServiceLog(os);
            } else if (type == 3) {
                os = new MyByteArrayOutputStream(51200);
                AnalysisService.this.captureFrameworkServiceLog(os);
            } else if (type == 4) {
                os = new MyByteArrayOutputStream(1048576);
                AnalysisService.this.dumpStackTraces(os, 1, Binder.getCallingPid(), 2);
            } else {
                Slog.warning(AnalysisService.TAG, "unknown log type " + type);
                return null;
            }
            long contentLen = os.size();
            if (contentLen > 0) {
                Slog.debug(AnalysisService.TAG, "log(" + type + ") content length: " + contentLen);
            } else {
                Slog.warning(AnalysisService.TAG, "no log data captured(type:" + type + ")");
            }
            return AnalysisService.this.flushToSharedMemory(os);
        }

        public boolean captureLogAsync(int type, IAnalysisLogCallback cb) {
            AnalysisService.this.checkPermission("android.permission.USE_BIOMETRIC_INTERNAL");
            if (cb == null) {
                return false;
            }
            Message.obtain(AnalysisService.this.mHandler, 4, type, 0, cb).sendToTarget();
            return true;
        }

        public String dumpStackTraces(int type, int pid, int timeoutSeconds, String dir, String file) {
            AnalysisService.this.checkPermission("android.permission.USE_BIOMETRIC_INTERNAL");
            return AnalysisService.this.dumpStackTraces(type, pid == -1 ? Process.myPid() : pid, timeoutSeconds <= 0 ? 10 : timeoutSeconds, dir, file);
        }

        public SharedMemory dumpStackTracesAsSharedMemory(int type, int pid, int timeoutSeconds) throws IOException {
            AnalysisService.this.checkPermission("android.permission.USE_BIOMETRIC_INTERNAL");
            MyByteArrayOutputStream os = new MyByteArrayOutputStream(524288);
            boolean ret = AnalysisService.this.dumpStackTraces(os, type, pid, timeoutSeconds);
            if (ret) {
                return AnalysisService.this.flushToSharedMemory(os);
            }
            return null;
        }

        public void registerEventCallback(IBinder token, String name, IAnalysisEventCallback cb) {
            AnalysisService.this.checkPermission("android.permission.USE_BIOMETRIC_INTERNAL");
            if (TextUtils.isEmpty(name) || name.length() > 32) {
                throw new IllegalArgumentException("name is null or length longer than 32");
            }
            synchronized (AnalysisService.this.mCallbackList) {
                if (AnalysisService.this.mCallbackList.containsKey(name)) {
                    Slog.warning(AnalysisService.TAG, "JUST support register only one callback for one event, remove previous callback " + name);
                    Callback removedCallback = (Callback) AnalysisService.this.mCallbackList.remove(name);
                    if (removedCallback != null) {
                        removedCallback.destroy();
                    }
                }
                Callback callback = AnalysisService.this.new Callback(token, name, cb);
                AnalysisService.this.mCallbackList.put(name, callback);
            }
            Message.obtain(AnalysisService.this.mHandler, 5, 0, 0, name).sendToTarget();
        }

        public void unregisterEventCallback(IBinder token, String name) {
            AnalysisService.this.checkPermission("android.permission.USE_BIOMETRIC_INTERNAL");
            synchronized (AnalysisService.this.mCallbackList) {
                if (AnalysisService.this.mCallbackList.containsKey(name)) {
                    Callback callback = (Callback) AnalysisService.this.mCallbackList.get(name);
                    callback.destroy();
                    AnalysisService.this.mCallbackList.remove(name);
                }
            }
        }

        public void registerSession(IBinder token, String name, String xmlData, int flags) {
            AnalysisService.this.checkPermission("android.permission.USE_BIOMETRIC_INTERNAL");
            if (AnalysisService.this.mAnalysisHal != null) {
                AnalysisService.this.mAnalysisHal.registerSession(name, xmlData, flags);
            }
        }

        public void unregisterSession(String name) {
            AnalysisService.this.checkPermission("android.permission.USE_BIOMETRIC_INTERNAL");
            if (AnalysisService.this.mAnalysisHal != null) {
                AnalysisService.this.mAnalysisHal.unregisterSession(name);
            }
        }

        public void setSessionEnabled(String name, boolean enabled) {
            AnalysisService.this.checkPermission("android.permission.USE_BIOMETRIC_INTERNAL");
            if (AnalysisService.this.mAnalysisHal != null) {
                AnalysisService.this.mAnalysisHal.setSessionEnabled(name, enabled);
            }
        }

        public boolean isSessionExist(String name) {
            AnalysisService.this.checkPermission("android.permission.USE_BIOMETRIC_INTERNAL");
            return AnalysisService.this.mAnalysisHal != null && AnalysisService.this.mAnalysisHal.isSessionExist(name);
        }

        public boolean isSessionEnabled(String name) {
            AnalysisService.this.checkPermission("android.permission.USE_BIOMETRIC_INTERNAL");
            return AnalysisService.this.mAnalysisHal != null && AnalysisService.this.mAnalysisHal.isSessionEnabled(name);
        }

        protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
            Context context = AnalysisService.this.getContext();
            if (context.checkCallingOrSelfPermission("android.permission.DUMP") != 0) {
                pw.println("Permission Denial: can't dump AnalysisService from from pid=" + Binder.getCallingPid() + ", uid=" + Binder.getCallingUid());
                return;
            }
            long ident = Binder.clearCallingIdentity();
            try {
                AnalysisService.this.dumpInternal(pw);
            } finally {
                Binder.restoreCallingIdentity(ident);
            }
        }
    }

    class Callback implements IBinder.DeathRecipient {
        IAnalysisEventCallback callback;
        String name;
        IBinder token;

        Callback(IBinder token, String name, IAnalysisEventCallback callback) throws RemoteException {
            this.token = token;
            this.name = name;
            this.callback = callback;
            if (token != null) {
                try {
                    token.linkToDeath(this, 0);
                } catch (RemoteException e) {
                    Slog.warning(AnalysisService.TAG, "caught remote exception in linkToDeath: ", e);
                }
            }
        }

        void destroy() {
            if (this.token != null) {
                try {
                    this.token.unlinkToDeath(this, 0);
                } catch (NoSuchElementException e) {
                    Slog.error(AnalysisService.TAG, "destroy(): " + this + VivoWmsFoldUiUtil.COLON_SEPARATOR, new Exception("here"));
                }
                this.token = null;
            }
            this.callback = null;
        }

        @Override // android.os.IBinder.DeathRecipient
        public void binderDied() {
            this.callback = null;
            this.token = null;
            AnalysisService.this.removeCallback(this.name);
        }
    }

    class SessionExtend extends AnalysisSession {
        long id;
        String json;
        boolean notified;

        SessionExtend() {
            this.notified = false;
        }

        SessionExtend(SessionExtend _o) {
            super(_o);
            this.id = _o.id;
            this.notified = _o.notified;
        }

        SessionExtend(int _id, AnalysisSession _session) {
            super(_session);
            this.id = _id;
            this.notified = false;
        }
    }

    private static class StubReq {
        public String name;
        public String target;
        public long timeStamp;
        public String value;

        public StubReq(long time, String n, String v, String t) {
            this.timeStamp = time;
            this.name = n;
            this.value = v;
            this.target = t;
        }
    }

    private static class MyByteArrayOutputStream extends ByteArrayOutputStream {
        MyByteArrayOutputStream(int size) {
            super(size);
        }

        public byte[] getByteArray() {
            return this.buf;
        }
    }
}
