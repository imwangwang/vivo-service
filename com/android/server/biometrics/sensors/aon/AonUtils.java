package com.android.server.biometrics.sensors.aon;

import android.hardware.common.NativeHandle;
import android.hardware.face.Face;
import android.os.ParcelFileDescriptor;
import java.io.FileDescriptor;
import java.io.IOException;
import java.util.List;

/* loaded from: classes.dex */
public class AonUtils {
    private static final String TAG = "AonUtils";
    public static final int UNKNOW = -1;

    public static String getAonTaskString(int aonType) {
        if (aonType == 1) {
            return "AonAuthenticate";
        }
        if (aonType == 2) {
            return "Gesture";
        }
        if (aonType == 8) {
            return "GazeDetect";
        }
        return Integer.toString(aonType);
    }

    public static NativeHandle dup(android.os.NativeHandle handle) throws IOException {
        if (handle == null) {
            return null;
        }
        NativeHandle res = new NativeHandle();
        FileDescriptor[] fds = handle.getFileDescriptors();
        res.ints = (int[]) handle.getInts().clone();
        res.fds = new ParcelFileDescriptor[fds.length];
        for (int i = 0; i < fds.length; i++) {
            res.fds[i] = ParcelFileDescriptor.dup(fds[i]);
        }
        return res;
    }

    public static int containsFaceId(List<Face> faces, int faceId) {
        int index = -1;
        for (int i = 0; i < faces.size(); i++) {
            if (faces.get(i).getBiometricId() == faceId) {
                index = i;
            }
        }
        return index;
    }
}
