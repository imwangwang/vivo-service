package com.android.storage.table.reader;

import com.android.storage.table.reader.Table;

/* loaded from: classes.dex */
public interface LongValueTable extends Table<TableEntry> {

    public interface LongValueEntryMatcher {
        int compare(int i, long j);
    }

    TableEntry findEntry(LongValueEntryMatcher longValueEntryMatcher);

    public interface TableEntry extends Table.TableEntry<TableEntry> {
        TableEntry findNearbyEntry(LongValueEntryMatcher longValueEntryMatcher);

        long getValue();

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
