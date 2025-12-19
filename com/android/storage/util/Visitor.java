package com.android.storage.util;

/* loaded from: classes.dex */
public interface Visitor {
    default void begin() throws VisitException {
    }

    default void end() throws VisitException {
    }

    public static final class VisitException extends Exception {
        public VisitException(String s) {
            super(s);
        }

        public VisitException(String s, Throwable throwable) {
            super(s, throwable);
        }

        public VisitException(Throwable throwable) {
            super(throwable);
        }
    }
}
