package com.vivo.services.touchscreen.touchvcd;

import java.util.ArrayList;

/* loaded from: classes.dex */
public class VtsVcdTouchList<E> extends ArrayList<E> {
    private final long mMaxSize;

    public VtsVcdTouchList(int maxSize) {
        this.mMaxSize = maxSize;
    }

    public synchronized boolean isFull() {
        return ((long) super.size()) == this.mMaxSize;
    }

    @Override // java.util.ArrayList, java.util.AbstractList, java.util.AbstractCollection, java.util.Collection, java.util.List
    public synchronized boolean add(E e) {
        return super.add(e);
    }

    @Override // java.util.ArrayList, java.util.AbstractList, java.util.List
    public synchronized E remove(int i) {
        return (E) super.remove(i);
    }

    @Override // java.util.ArrayList, java.util.AbstractList, java.util.AbstractCollection, java.util.Collection, java.util.List
    public synchronized void clear() {
        super.clear();
    }

    @Override // java.util.ArrayList, java.util.AbstractList, java.util.List
    public synchronized E get(int i) {
        if (i < 0) {
            i += super.size();
        }
        return (E) super.get(i);
    }

    @Override // java.util.ArrayList, java.util.AbstractCollection, java.util.Collection, java.util.List
    public synchronized int size() {
        return super.size();
    }
}
