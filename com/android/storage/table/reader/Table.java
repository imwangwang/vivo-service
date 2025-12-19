package com.android.storage.table.reader;

import com.android.storage.table.reader.Table.TableEntry;

/* loaded from: classes.dex */
public interface Table<E extends TableEntry> {

    public interface TableEntry<T extends TableEntry<T>> {
        int getIndex();

        int getKey();

        T getNext();

        T getPrevious();
    }

    E getEntry(int i);

    E getEntryByIndex(int i);

    int getEntryCount();

    byte[] getSharedData();
}
