package com.android.storage.table.reader;

import com.android.storage.table.reader.Table;

/* loaded from: classes.dex */
public interface IntValueTable extends Table<TableEntry> {

    public interface IntValueEntryMatcher {
        int compare(int i, int i2);
    }

    TableEntry findEntry(IntValueEntryMatcher intValueEntryMatcher);

    public interface TableEntry extends Table.TableEntry<TableEntry> {
        TableEntry findNearbyEntry(IntValueEntryMatcher intValueEntryMatcher);

        int getValue();

        static boolean equal(TableEntry one, Object two) {
            if (one == null && two == null) {
                return true;
            }
            if (!(two instanceof TableEntry) || one == null || one.getClass() != two.getClass()) {
                return false;
            }
            TableEntry other = (TableEntry) two;
            return one.getKey() == other.getKey() && one.getValue() == other.getValue();
        }

        static String toString(TableEntry entry) {
            return "TableEntry{key=" + entry.getKey() + ", value=" + entry.getValue() + "}";
        }
    }
}
