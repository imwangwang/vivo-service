package com.android.timezone.location.common;

/* loaded from: classes.dex */
public interface PiiLoggable {
    String toPiiString();

    String toString();

    static String toPiiString(PiiLoggable value) {
        return value == null ? "null" : value.toPiiString();
    }
}
