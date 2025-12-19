package com.vivo.services.freezer;

import android.os.FileObserver;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import android.text.TextUtils;
import android.util.ArraySet;
import com.android.server.wm.VivoWmsFoldUiUtil;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class EventPoller {
    private static final int CMD_COMMAND_INDEX = 0;
    private static final int CMD_SEQUENCE_INDEX = 2;
    private static final int CMD_VERSION_INDEX = 1;
    private static final int COMMAND_LENGTH = 3;
    private static final int PRIMARY_KEY_SIZE = 3;
    private EventParsingHandler mH;
    private final EventFileObserver mObserver;
    private final String path;
    private final ArraySet<EventListener> mListeners = new ArraySet<>(1);
    private boolean mWatching = false;

    public interface EventListener {
        void onEvent(String str, int i, int i2, String[] strArr);
    }

    public EventPoller(String path) {
        this.path = path;
        this.mObserver = new EventFileObserver(new File(path));
    }

    private void startThreadIfNeeded() {
        if (this.mH != null) {
            return;
        }
        synchronized (this) {
            if (this.mH == null) {
                HandlerThread ht = new HandlerThread("FreezerManager_event");
                ht.start();
                this.mH = new EventParsingHandler(ht.getLooper());
            }
        }
    }

    public boolean start() {
        synchronized (this) {
            if (!this.mWatching) {
                try {
                    this.mObserver.startWatching();
                    this.mWatching = true;
                } catch (Exception e) {
                    return false;
                }
            }
        }
        return true;
    }

    public boolean stop() {
        synchronized (this) {
            if (this.mWatching) {
                try {
                    this.mObserver.stopWatching();
                    this.mWatching = false;
                } catch (Exception e) {
                    return false;
                }
            }
        }
        return true;
    }

    private class EventFileObserver extends FileObserver {
        public EventFileObserver(File file) {
            super(file);
        }

        @Override // android.os.FileObserver
        public void onEvent(int event, String path) {
            if ((event & 2) != 0) {
                EventPoller.this.notifyParse();
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void notifyParse() {
        startThreadIfNeeded();
        this.mH.removeMessages(1);
        this.mH.obtainMessage(1).sendToTarget();
    }

    private class EventParsingHandler extends Handler {
        private static final int WHAT_PARSE_EVENT = 1;

        public EventParsingHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    if (parseEvent(Utils.readPath(EventPoller.this.path, 128))) {
                        sendEmptyMessage(1);
                        break;
                    }
                    break;
            }
        }

        private boolean parseEvent(ArrayList<String> lines) {
            String[] cmds;
            int[] primaryKey;
            if (lines == null || lines.size() <= 0) {
                VSlog.e(FreezerManager.TAG, "null lines");
                return false;
            }
            Iterator<String> it = lines.iterator();
            while (it.hasNext()) {
                String line = it.next();
                if (!TextUtils.isEmpty(line) && (primaryKey = checkCmdAndReturnVersion((cmds = line.trim().split(VivoWmsFoldUiUtil.COMMA_SEPARATOR)))) != null && primaryKey.length == 2) {
                    EventPoller.this.onEvent(cmds[0], primaryKey[0], primaryKey[1], getArgs(cmds));
                }
            }
            return true;
        }

        private int[] checkCmdAndReturnVersion(String[] cmds) throws NumberFormatException {
            if (cmds == null || cmds.length < 3 || cmds[0] == null || cmds[0].length() != 3) {
                VSlog.e(FreezerManager.TAG, "invalid command, cmd=" + Arrays.toString(cmds));
                return null;
            }
            try {
                int v = Integer.parseInt(cmds[1]);
                int s = Integer.parseInt(cmds[2]);
                return new int[]{v, s};
            } catch (NumberFormatException e) {
                VSlog.e(FreezerManager.TAG, "invalid command, cmd=" + Arrays.toString(cmds));
                return null;
            }
        }

        private String[] getArgs(String[] args) {
            int size = args.length;
            if (size <= 3) {
                return new String[0];
            }
            String[] ret = new String[size - 3];
            for (int i = 0; i < size - 3; i++) {
                ret[i] = args[i + 3];
            }
            return ret;
        }
    }

    public void onEvent(String cmd, int version, int seq, String[] args) {
        synchronized (this.mListeners) {
            Iterator<EventListener> it = this.mListeners.iterator();
            while (it.hasNext()) {
                EventListener l = it.next();
                l.onEvent(cmd, version, seq, args);
            }
        }
    }

    public void setEventListener(EventListener listener) {
        if (listener == null) {
            return;
        }
        synchronized (this.mListeners) {
            this.mListeners.add(listener);
        }
    }
}
