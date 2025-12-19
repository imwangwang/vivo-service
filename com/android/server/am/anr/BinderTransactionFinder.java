package com.android.server.am.anr;

import java.io.BufferedReader;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.IOException;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class BinderTransactionFinder {
    private static final String BINDER_TRANSATION_FILE = "/dev/binderfs/binder_logs/state";
    private static final String REGEX_PATTERN = "\\s+outgoing\\s+transaction.*from\\s+(\\d+):(\\d+)\\s+to\\s+(\\d+):\\d+\\s+.*";
    private static final String TAG = "BinderTransactions";

    public static int getTargetPidsStuckInBinder(int pid) {
        return parseFromFile(pid);
    }

    private static int parseFromFile(int pid) throws IOException {
        Pattern outP = Pattern.compile(REGEX_PATTERN);
        try {
            BufferedReader in = new BufferedReader(new FileReader(BINDER_TRANSATION_FILE));
            while (true) {
                try {
                    String line = in.readLine();
                    if (line != null) {
                        if (line.length() >= 90 && line.trim().startsWith("outgoing")) {
                            Matcher m = outP.matcher(line);
                            if (m.find()) {
                                try {
                                    int parsedSourcePid = Integer.parseInt((String) Objects.requireNonNull(m.group(1)));
                                    int parsedSourceTid = Integer.parseInt((String) Objects.requireNonNull(m.group(2)));
                                    int parsedTargetPid = Integer.parseInt((String) Objects.requireNonNull(m.group(3)));
                                    if (pid == parsedSourcePid && pid == parsedSourceTid && parsedTargetPid != pid) {
                                        in.close();
                                        return parsedTargetPid;
                                    }
                                } catch (NullPointerException | NumberFormatException e) {
                                    VSlog.w(TAG, "Failed to parsing pid, continue");
                                }
                            } else {
                                continue;
                            }
                        }
                    } else {
                        in.close();
                        return -1;
                    }
                } catch (Throwable th) {
                    try {
                        in.close();
                    } catch (Throwable th2) {
                        th.addSuppressed(th2);
                    }
                    throw th;
                }
            }
        } catch (FileNotFoundException e2) {
            VSlog.w(TAG, "Unexpected FileNotFoundException", e2);
            return -1;
        } catch (IOException e3) {
            VSlog.w(TAG, "Unexpected IOException", e3);
            return -1;
        }
    }
}
