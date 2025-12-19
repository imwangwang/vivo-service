package com.android.timezone.location.lookup;

import com.android.timezone.location.common.PiiLoggable;
import java.io.Closeable;
import java.io.File;
import java.io.IOException;
import java.util.List;

/* loaded from: classes.dex */
public abstract class GeoTimeZonesFinder implements Closeable {

    public static abstract class LocationToken implements PiiLoggable {
        public abstract boolean equals(Object obj);

        public abstract int hashCode();
    }

    public abstract LocationToken createLocationTokenForLatLng(double d, double d2) throws IOException;

    public abstract List<String> findTimeZonesForLatLng(double d, double d2) throws IOException;

    public abstract List<String> findTimeZonesForLocationToken(LocationToken locationToken) throws IOException;

    public static GeoTimeZonesFinder create(File file) throws IOException {
        return S2RangeFileBasedGeoTimeZonesFinder.create(file);
    }
}
