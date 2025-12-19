package com.android.server.pm;

import android.os.FileUtils;
import android.os.SystemClock;
import com.vivo.dmgen.Dmgen;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import libcore.io.IoUtils;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoPmsABUpgradeUtil {
    public static final String INSTRUCTIONS_ADD = "add";
    private static final String INSTRUCTIONS_PATH = "/data/vivo-common/temps_app/instructions";
    public static final String INSTRUCTIONS_REMOVE = "remove";
    public static final String INSTRUCTIONS_UPDATE = "update";
    private static final String TAG = "VivoPmsABUpgradeUtil";
    private static final String TEMP_APPS_DIR = "/data/vivo-common/temps_app/";

    public static void updateBuiltInThirdApps() {
        StringBuilder sb;
        File instructions = new File(INSTRUCTIONS_PATH);
        if (!instructions.exists()) {
            VSlog.d(TAG, "It do not need updat 3rd app");
            return;
        }
        BufferedReader reader = null;
        long start = SystemClock.elapsedRealtime();
        try {
            try {
                reader = new BufferedReader(new FileReader(instructions));
                while (true) {
                    String lineInstruction = reader.readLine();
                    if (lineInstruction == null) {
                        break;
                    }
                    if (PackageManagerService.DEBUG) {
                        VSlog.d(TAG, "lineInstruction:" + lineInstruction);
                    }
                    try {
                        String[] operate = lineInstruction.split("\\s+");
                        if (operate != null && operate.length > 0) {
                            if (operate.length == 2 && "remove".equals(operate[0]) && operate[1] != null) {
                                File removeDir = new File(operate[1]);
                                if (removeDir.exists()) {
                                    FileUtils.deleteContentsAndDir(removeDir);
                                }
                            } else if (operate.length == 3 && operate[1] != null && operate[2] != null && ("add".equals(operate[0]) || INSTRUCTIONS_UPDATE.equals(operate[0]))) {
                                File sourceFile = new File(operate[1]);
                                File targetFile = new File(operate[2]);
                                if (operate[1].endsWith(Dmgen.APK_FILE_EXTENSION)) {
                                    File targetDir = targetFile.getParentFile();
                                    boolean crearted = FileUtils.createDir(targetDir);
                                    if (crearted && targetDir != null && targetDir.exists()) {
                                        FileUtils.deleteContents(targetDir);
                                        FileUtils.copy(sourceFile, targetFile);
                                        FileUtils.copyPermissions(sourceFile.getParentFile(), targetDir);
                                        FileUtils.copyPermissions(sourceFile, targetFile);
                                    }
                                } else {
                                    FileUtils.copy(sourceFile, targetFile);
                                    FileUtils.copyPermissions(sourceFile, targetFile);
                                }
                            }
                        }
                    } catch (Exception e1) {
                        VSlog.e(TAG, "updateBuiltInThirdApps failed", e1);
                    }
                }
                FileUtils.deleteContents(new File(TEMP_APPS_DIR));
                IoUtils.closeQuietly(reader);
                sb = new StringBuilder();
            } catch (Exception e) {
                VSlog.e(TAG, "Failed to read updateBuiltInThirdApps INSTRUCTIONS", e);
                IoUtils.closeQuietly(reader);
                sb = new StringBuilder();
            }
            VSlog.d(TAG, sb.append("updateBuiltInThirdApps time:").append(SystemClock.elapsedRealtime() - start).toString());
        } catch (Throwable th) {
            IoUtils.closeQuietly(reader);
            VSlog.d(TAG, "updateBuiltInThirdApps time:" + (SystemClock.elapsedRealtime() - start));
            throw th;
        }
    }
}
