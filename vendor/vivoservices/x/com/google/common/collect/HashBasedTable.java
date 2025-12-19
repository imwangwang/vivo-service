package vendor.vivoservices.x.com.google.common.collect;

import java.io.Serializable;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import vendor.vivoservices.x.com.google.common.base.Supplier;
import vendor.vivoservices.x.javax.annotation.CheckForNull;

@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
public class HashBasedTable<R, C, V> extends StandardTable<R, C, V> {
    private static final long serialVersionUID = 0;

    @Override // vendor.vivoservices.x.com.google.common.collect.StandardTable, vendor.vivoservices.x.com.google.common.collect.AbstractTable, vendor.vivoservices.x.com.google.common.collect.Table
    public /* bridge */ /* synthetic */ Set cellSet() {
        return super.cellSet();
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.StandardTable, vendor.vivoservices.x.com.google.common.collect.AbstractTable, vendor.vivoservices.x.com.google.common.collect.Table
    public /* bridge */ /* synthetic */ void clear() {
        super.clear();
    }

    /* JADX WARN: Multi-variable type inference failed */
    @Override // vendor.vivoservices.x.com.google.common.collect.StandardTable, vendor.vivoservices.x.com.google.common.collect.Table
    public /* bridge */ /* synthetic */ Map column(Object obj) {
        return super.column(obj);
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.StandardTable, vendor.vivoservices.x.com.google.common.collect.AbstractTable, vendor.vivoservices.x.com.google.common.collect.Table
    public /* bridge */ /* synthetic */ Set columnKeySet() {
        return super.columnKeySet();
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.StandardTable, vendor.vivoservices.x.com.google.common.collect.Table
    public /* bridge */ /* synthetic */ Map columnMap() {
        return super.columnMap();
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.StandardTable, vendor.vivoservices.x.com.google.common.collect.AbstractTable, vendor.vivoservices.x.com.google.common.collect.Table
    public /* bridge */ /* synthetic */ boolean contains(@CheckForNull Object obj, @CheckForNull Object obj2) {
        return super.contains(obj, obj2);
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.StandardTable, vendor.vivoservices.x.com.google.common.collect.AbstractTable, vendor.vivoservices.x.com.google.common.collect.Table
    public /* bridge */ /* synthetic */ boolean containsColumn(@CheckForNull Object obj) {
        return super.containsColumn(obj);
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.StandardTable, vendor.vivoservices.x.com.google.common.collect.AbstractTable, vendor.vivoservices.x.com.google.common.collect.Table
    public /* bridge */ /* synthetic */ boolean containsRow(@CheckForNull Object obj) {
        return super.containsRow(obj);
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.StandardTable, vendor.vivoservices.x.com.google.common.collect.AbstractTable, vendor.vivoservices.x.com.google.common.collect.Table
    public /* bridge */ /* synthetic */ boolean containsValue(@CheckForNull Object obj) {
        return super.containsValue(obj);
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.AbstractTable, vendor.vivoservices.x.com.google.common.collect.Table
    public /* bridge */ /* synthetic */ boolean equals(@CheckForNull Object obj) {
        return super.equals(obj);
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.StandardTable, vendor.vivoservices.x.com.google.common.collect.AbstractTable, vendor.vivoservices.x.com.google.common.collect.Table
    @CheckForNull
    public /* bridge */ /* synthetic */ Object get(@CheckForNull Object obj, @CheckForNull Object obj2) {
        return super.get(obj, obj2);
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.AbstractTable, vendor.vivoservices.x.com.google.common.collect.Table
    public /* bridge */ /* synthetic */ int hashCode() {
        return super.hashCode();
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.StandardTable, vendor.vivoservices.x.com.google.common.collect.AbstractTable, vendor.vivoservices.x.com.google.common.collect.Table
    public /* bridge */ /* synthetic */ boolean isEmpty() {
        return super.isEmpty();
    }

    /* JADX WARN: Multi-variable type inference failed */
    @Override // vendor.vivoservices.x.com.google.common.collect.StandardTable, vendor.vivoservices.x.com.google.common.collect.AbstractTable, vendor.vivoservices.x.com.google.common.collect.Table
    @CheckForNull
    public /* bridge */ /* synthetic */ Object put(Object obj, Object obj2, Object obj3) {
        return super.put(obj, obj2, obj3);
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.AbstractTable, vendor.vivoservices.x.com.google.common.collect.Table
    public /* bridge */ /* synthetic */ void putAll(Table table) {
        super.putAll(table);
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.StandardTable, vendor.vivoservices.x.com.google.common.collect.AbstractTable, vendor.vivoservices.x.com.google.common.collect.Table
    @CheckForNull
    public /* bridge */ /* synthetic */ Object remove(@CheckForNull Object obj, @CheckForNull Object obj2) {
        return super.remove(obj, obj2);
    }

    /* JADX WARN: Multi-variable type inference failed */
    @Override // vendor.vivoservices.x.com.google.common.collect.StandardTable, vendor.vivoservices.x.com.google.common.collect.Table
    public /* bridge */ /* synthetic */ Map row(Object obj) {
        return super.row(obj);
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.StandardTable, vendor.vivoservices.x.com.google.common.collect.AbstractTable, vendor.vivoservices.x.com.google.common.collect.Table
    public /* bridge */ /* synthetic */ Set rowKeySet() {
        return super.rowKeySet();
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.StandardTable, vendor.vivoservices.x.com.google.common.collect.Table
    public /* bridge */ /* synthetic */ Map rowMap() {
        return super.rowMap();
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.StandardTable, vendor.vivoservices.x.com.google.common.collect.Table
    public /* bridge */ /* synthetic */ int size() {
        return super.size();
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.AbstractTable
    public /* bridge */ /* synthetic */ String toString() {
        return super.toString();
    }

    @Override // vendor.vivoservices.x.com.google.common.collect.StandardTable, vendor.vivoservices.x.com.google.common.collect.AbstractTable, vendor.vivoservices.x.com.google.common.collect.Table
    public /* bridge */ /* synthetic */ Collection values() {
        return super.values();
    }

    private static class Factory<C, V> implements Supplier<Map<C, V>>, Serializable {
        private static final long serialVersionUID = 0;
        final int expectedSize;

        Factory(int expectedSize) {
            this.expectedSize = expectedSize;
        }

        @Override // vendor.vivoservices.x.com.google.common.base.Supplier
        public Map<C, V> get() {
            return Maps.newLinkedHashMapWithExpectedSize(this.expectedSize);
        }
    }

    public static <R, C, V> HashBasedTable<R, C, V> create() {
        return new HashBasedTable<>(new LinkedHashMap(), new Factory(0));
    }

    public static <R, C, V> HashBasedTable<R, C, V> create(int expectedRows, int expectedCellsPerRow) {
        CollectPreconditions.checkNonnegative(expectedCellsPerRow, "expectedCellsPerRow");
        Map<R, Map<C, V>> backingMap = Maps.newLinkedHashMapWithExpectedSize(expectedRows);
        return new HashBasedTable<>(backingMap, new Factory(expectedCellsPerRow));
    }

    public static <R, C, V> HashBasedTable<R, C, V> create(Table<? extends R, ? extends C, ? extends V> table) {
        HashBasedTable<R, C, V> result = create();
        result.putAll(table);
        return result;
    }

    HashBasedTable(Map<R, Map<C, V>> backingMap, Factory<C, V> factory) {
        super(backingMap, factory);
    }
}
