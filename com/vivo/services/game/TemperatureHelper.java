package com.vivo.services.game;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.text.TextUtils;
import android.util.ArraySet;
import com.android.server.wm.VivoWmsFoldUiUtil;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileFilter;
import java.io.FileReader;
import java.io.IOException;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public final class TemperatureHelper {
    private static final String BOARD_TYPE_REGEX = "case_therm|board_therm|quiet_therm|mtktsAP|quiet-therm-adc|skin-therm|ap_ntc|board-thmzone";
    public static final double LIMIT_TEMPERATURE_OF_IC_MEMC = 47.0d;
    private static final long READ_TEMPERATURE_INTERVAL_IN_MILLIS = 10000;
    public static final double RESTORE_TEMPERATURE_OF_IC_MEMC = 43.0d;
    private static final String SHELL_GAME_PATH = "/sys/class/tshell/tshell_game";
    private static final String SHELL_PATH = "/sys/class/tshell/tshell_shell";
    private static final String TAG = "TemperatureHelper";
    private static final int TEMP_DELTA;
    private static final String THERMAL_DIRECTORY = "/sys/class/thermal/";
    private static final boolean USE_BOARD_TEMP;
    private Context mContext;
    private double mCurTemperature;
    private Handler mH;
    private String mShellOrBoardPath;
    private boolean mStartObserveTemperature;
    private final ArraySet<TemperatureListener> mTemperatureListeners;

    public interface TemperatureListener {
        void onTemperatureChanged(String str, double d);
    }

    static {
        Map<String, Integer> maps = new HashMap<>();
        maps.put("DPD2429", 0);
        Integer tempDelta = maps.get(CommonConfig.MODEL);
        USE_BOARD_TEMP = tempDelta != null;
        TEMP_DELTA = tempDelta != null ? tempDelta.intValue() : 0;
    }

    private static class Instance {
        private static final TemperatureHelper INSTANCE = new TemperatureHelper();

        private Instance() {
        }
    }

    public static TemperatureHelper getInstance() {
        return Instance.INSTANCE;
    }

    private TemperatureHelper() {
        this.mContext = null;
        this.mH = null;
        this.mStartObserveTemperature = false;
        this.mShellOrBoardPath = null;
        this.mCurTemperature = 0.0d;
        this.mTemperatureListeners = new ArraySet<>();
    }

    public void init(Context context, Looper looper) {
        this.mContext = context;
        this.mH = new H(looper);
    }

    /* JADX WARN: Removed duplicated region for block: B:11:0x0019  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void registerTemperatureListener(final com.vivo.services.game.TemperatureHelper.TemperatureListener r6) {
        /*
            r5 = this;
            if (r6 != 0) goto L3
            return
        L3:
            android.util.ArraySet<com.vivo.services.game.TemperatureHelper$TemperatureListener> r0 = r5.mTemperatureListeners
            monitor-enter(r0)
            android.util.ArraySet<com.vivo.services.game.TemperatureHelper$TemperatureListener> r1 = r5.mTemperatureListeners     // Catch: java.lang.Throwable -> L3a
            boolean r1 = r1.add(r6)     // Catch: java.lang.Throwable -> L3a
            r2 = 0
            if (r1 == 0) goto L19
            android.util.ArraySet<com.vivo.services.game.TemperatureHelper$TemperatureListener> r3 = r5.mTemperatureListeners     // Catch: java.lang.Throwable -> L3a
            int r3 = r3.size()     // Catch: java.lang.Throwable -> L3a
            r4 = 1
            if (r3 != r4) goto L19
            goto L1a
        L19:
            r4 = r2
        L1a:
            r3 = r4
            monitor-exit(r0)     // Catch: java.lang.Throwable -> L3a
            if (r1 == 0) goto L39
            android.os.Handler r0 = r5.mH
            if (r0 == 0) goto L39
            if (r3 == 0) goto L2f
            android.os.Handler r0 = r5.mH
            r0.removeMessages(r2)
            android.os.Handler r0 = r5.mH
            r0.sendEmptyMessage(r2)
            goto L39
        L2f:
            android.os.Handler r0 = r5.mH
            com.vivo.services.game.TemperatureHelper$$ExternalSyntheticLambda0 r2 = new com.vivo.services.game.TemperatureHelper$$ExternalSyntheticLambda0
            r2.<init>()
            r0.post(r2)
        L39:
            return
        L3a:
            r1 = move-exception
            monitor-exit(r0)     // Catch: java.lang.Throwable -> L3a
            throw r1
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.game.TemperatureHelper.registerTemperatureListener(com.vivo.services.game.TemperatureHelper$TemperatureListener):void");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$registerTemperatureListener$0(TemperatureListener listener) {
        if (this.mStartObserveTemperature && !TextUtils.isEmpty(this.mShellOrBoardPath)) {
            listener.onTemperatureChanged(this.mShellOrBoardPath, this.mCurTemperature);
        }
    }

    public void unregisterTemperatureListener(TemperatureListener listener) {
        boolean removed;
        boolean last;
        if (listener == null) {
            return;
        }
        synchronized (this.mTemperatureListeners) {
            removed = this.mTemperatureListeners.remove(listener);
            last = false;
            if (removed && this.mTemperatureListeners.size() == 0) {
                last = true;
            }
        }
        if (removed && this.mH != null && last) {
            this.mH.removeMessages(1);
            this.mH.sendEmptyMessage(1);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void startObserveTemperature() throws IOException, NumberFormatException {
        if (this.mStartObserveTemperature) {
            return;
        }
        this.mStartObserveTemperature = true;
        this.mShellOrBoardPath = getShellOrBoardPath();
        VSlog.i(TAG, "startObserveTemperature: mShellOrBoardPath=" + this.mShellOrBoardPath);
        if (TextUtils.isEmpty(this.mShellOrBoardPath)) {
            return;
        }
        readShellOrBoardTemperature();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void stopObserveTemperature() {
        if (!this.mStartObserveTemperature) {
            return;
        }
        this.mStartObserveTemperature = false;
        this.mCurTemperature = 0.0d;
        VSlog.i(TAG, "stopObserveTemperature: ");
        if (this.mH != null) {
            this.mH.removeMessages(2);
        }
    }

    private String getShellOrBoardPath() {
        return USE_BOARD_TEMP ? getBoardPath() : getShellPath();
    }

    private String getBoardPath() throws IOException {
        File[] dirs;
        File thermalDir = new File(THERMAL_DIRECTORY);
        if (!thermalDir.isDirectory() || (dirs = thermalDir.listFiles(new FileFilter() { // from class: com.vivo.services.game.TemperatureHelper$$ExternalSyntheticLambda1
            @Override // java.io.FileFilter
            public final boolean accept(File file) {
                return file.isDirectory();
            }
        })) == null || dirs.length == 0) {
            return null;
        }
        for (File dir : dirs) {
            if (dir != null) {
                String path = dir.getAbsolutePath();
                if (TextUtils.isEmpty(path)) {
                    continue;
                } else {
                    String typePath = String.format(Locale.US, "%s/type", path);
                    String typeValue = readOneLine(typePath);
                    if (!TextUtils.isEmpty(typeValue) && typeValue.matches(BOARD_TYPE_REGEX)) {
                        return String.format(Locale.US, "%s/temp", path);
                    }
                }
            }
        }
        return null;
    }

    private static String readOneLine(String path) throws IOException {
        if (TextUtils.isEmpty(path)) {
            return null;
        }
        BufferedReader br = null;
        try {
            try {
                br = new BufferedReader(new FileReader(path));
                String line = br.readLine();
                try {
                    br.close();
                } catch (Exception ex) {
                    VSlog.e(TAG, "readOneLine: path=" + path, ex);
                }
                return line;
            } catch (Exception ex2) {
                VSlog.e(TAG, "readOneLine: path=" + path, ex2);
                if (br != null) {
                    try {
                        br.close();
                    } catch (Exception ex3) {
                        VSlog.e(TAG, "readOneLine: path=" + path, ex3);
                    }
                }
                return null;
            }
        } catch (Throwable th) {
            if (br != null) {
                try {
                    br.close();
                } catch (Exception ex4) {
                    VSlog.e(TAG, "readOneLine: path=" + path, ex4);
                }
            }
            throw th;
        }
    }

    private String getShellPath() {
        String[] candidatePaths = {SHELL_GAME_PATH, SHELL_PATH};
        for (String candidatePath : candidatePaths) {
            if (!TextUtils.isEmpty(candidatePath) && new File(candidatePath).exists()) {
                return candidatePath;
            }
        }
        return null;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void readShellOrBoardTemperature() throws IOException, NumberFormatException {
        String[] temperatures;
        String line = readOneLine(this.mShellOrBoardPath);
        double maxTemperature = 0.0d;
        boolean success = false;
        if (!TextUtils.isEmpty(line) && (temperatures = line.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR)) != null && temperatures.length > 0) {
            for (String temperature : temperatures) {
                if (!TextUtils.isEmpty(temperature)) {
                    try {
                        double temperatureDouble = Double.parseDouble(temperature);
                        if (temperatureDouble > maxTemperature) {
                            maxTemperature = temperatureDouble;
                            success = true;
                        }
                    } catch (Exception e) {
                    }
                }
            }
        }
        if (success) {
            if (USE_BOARD_TEMP) {
                maxTemperature -= TEMP_DELTA;
                if (maxTemperature < 0.0d) {
                    maxTemperature = 0.0d;
                }
            }
            double maxTemperature2 = maxTemperature / 1000.0d;
            if (this.mCurTemperature != maxTemperature2) {
                this.mCurTemperature = maxTemperature2;
                notifyTemperatureChanged();
            }
        }
        if (this.mH != null) {
            this.mH.removeMessages(2);
            this.mH.sendEmptyMessageDelayed(2, 10000L);
        }
    }

    private void notifyTemperatureChanged() {
        ArraySet<TemperatureListener> listeners = new ArraySet<>();
        synchronized (this.mTemperatureListeners) {
            listeners.addAll(this.mTemperatureListeners);
        }
        Iterator<TemperatureListener> it = listeners.iterator();
        while (it.hasNext()) {
            TemperatureListener listener = it.next();
            if (listener != null) {
                listener.onTemperatureChanged(this.mShellOrBoardPath, this.mCurTemperature);
            }
        }
    }

    private final class H extends Handler {
        private static final int MSG_READ_SHELL_OR_BOARD_TEMPERATURE = 2;
        private static final int MSG_START_OBSERVE_TEMPERATURE = 0;
        private static final int MSG_STOP_OBSERVE_TEMPERATURE = 1;

        private H(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) throws IOException, NumberFormatException {
            switch (msg.what) {
                case 0:
                    TemperatureHelper.this.startObserveTemperature();
                    break;
                case 1:
                    TemperatureHelper.this.stopObserveTemperature();
                    break;
                case 2:
                    TemperatureHelper.this.readShellOrBoardTemperature();
                    break;
            }
        }
    }
}
