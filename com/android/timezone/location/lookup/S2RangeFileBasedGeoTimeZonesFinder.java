package com.android.timezone.location.lookup;

import com.android.timezone.location.lookup.GeoTimeZonesFinder;
import com.android.timezone.location.storage.tzs2range.read.TzS2RangeFileReader;
import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import vendor.vivoservices.x.com.google.common.geometry.S2CellId;
import vendor.vivoservices.x.com.google.common.geometry.S2LatLng;

/* loaded from: classes.dex */
final class S2RangeFileBasedGeoTimeZonesFinder extends GeoTimeZonesFinder {
    private final int mS2Level;
    private final TzS2RangeFileReader mTzS2RangeFileReader;

    private S2RangeFileBasedGeoTimeZonesFinder(TzS2RangeFileReader tzS2RangeFileReader, int s2Level) {
        this.mTzS2RangeFileReader = (TzS2RangeFileReader) Objects.requireNonNull(tzS2RangeFileReader);
        this.mS2Level = s2Level;
    }

    public static S2RangeFileBasedGeoTimeZonesFinder create(File file) throws IOException {
        TzS2RangeFileReader reader = TzS2RangeFileReader.open(file);
        int s2Level = reader.getS2Level();
        return new S2RangeFileBasedGeoTimeZonesFinder(reader, s2Level);
    }

    @Override // com.android.timezone.location.lookup.GeoTimeZonesFinder
    public GeoTimeZonesFinder.LocationToken createLocationTokenForLatLng(double latDegrees, double lngDegrees) {
        return new LocationTokenImpl(getS2CellId(latDegrees, lngDegrees).id());
    }

    @Override // com.android.timezone.location.lookup.GeoTimeZonesFinder
    public List<String> findTimeZonesForLatLng(double latDegrees, double lngDegrees) throws IOException {
        S2CellId cellIdAtLevel = getS2CellId(latDegrees, lngDegrees);
        return findTimeZonesForS2CellId(cellIdAtLevel.id());
    }

    @Override // com.android.timezone.location.lookup.GeoTimeZonesFinder
    public List<String> findTimeZonesForLocationToken(GeoTimeZonesFinder.LocationToken locationToken) throws IOException {
        if (!(locationToken instanceof LocationTokenImpl)) {
            throw new IllegalArgumentException("Unknown locationToken=" + locationToken);
        }
        LocationTokenImpl locationTokenImpl = (LocationTokenImpl) locationToken;
        return findTimeZonesForS2CellId(locationTokenImpl.getS2CellId());
    }

    private List<String> findTimeZonesForS2CellId(long s2CellId) throws IOException {
        TzS2RangeFileReader.Entry entry = this.mTzS2RangeFileReader.findEntryByCellId(s2CellId);
        if (entry == null) {
            return Collections.emptyList();
        }
        return entry.getTzS2Range().getTzIdSet();
    }

    private S2CellId getS2CellId(double latDegrees, double lngDegrees) {
        S2CellId cellId = S2CellId.fromLatLng(S2LatLng.fromDegrees(latDegrees, lngDegrees));
        return cellId.parent(this.mS2Level);
    }

    @Override // java.io.Closeable, java.lang.AutoCloseable
    public void close() throws IOException {
        this.mTzS2RangeFileReader.close();
    }

    private static class LocationTokenImpl extends GeoTimeZonesFinder.LocationToken {
        private final long mS2CellId;

        private LocationTokenImpl(long s2CellId) {
            this.mS2CellId = s2CellId;
        }

        long getS2CellId() {
            return this.mS2CellId;
        }

        @Override // com.android.timezone.location.common.PiiLoggable
        public String toString() {
            return "LocationToken{<redacted>}";
        }

        @Override // com.android.timezone.location.common.PiiLoggable
        public String toPiiString() {
            return "LocationToken{mS2CellId=" + this.mS2CellId + '}';
        }

        @Override // com.android.timezone.location.lookup.GeoTimeZonesFinder.LocationToken
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (o == null || getClass() != o.getClass()) {
                return false;
            }
            LocationTokenImpl that = (LocationTokenImpl) o;
            if (this.mS2CellId == that.mS2CellId) {
                return true;
            }
            return false;
        }

        @Override // com.android.timezone.location.lookup.GeoTimeZonesFinder.LocationToken
        public int hashCode() {
            return Objects.hash(Long.valueOf(this.mS2CellId));
        }
    }
}
