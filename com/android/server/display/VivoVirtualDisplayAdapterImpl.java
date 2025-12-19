package com.android.server.display;

import com.android.server.display.VirtualDisplayAdapter;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoVirtualDisplayAdapterImpl implements IVivoVirtualDisplayAdapter {
    private static final String TAG = "VivoVirtualDisplayAdapterImpl";
    private VirtualDisplayAdapter mVirtualDisplayAdapter;

    public VivoVirtualDisplayAdapterImpl(VirtualDisplayAdapter vda) {
        if (vda == null) {
            VSlog.i(TAG, "container is " + vda);
        }
        this.mVirtualDisplayAdapter = vda;
    }

    public void dummy() {
        VSlog.i(TAG, "dummy, this=" + this);
    }

    public boolean hasVirtualDisplayLocked(String packageName) {
        if (packageName == null || packageName.isEmpty() || this.mVirtualDisplayAdapter == null || this.mVirtualDisplayAdapter.mVirtualDisplayDevices == null || this.mVirtualDisplayAdapter.mVirtualDisplayDevices.isEmpty()) {
            return false;
        }
        for (VirtualDisplayAdapter.VirtualDisplayDevice device : this.mVirtualDisplayAdapter.mVirtualDisplayDevices.values()) {
            if (packageName.equals(device.mOwnerPackageName)) {
                return true;
            }
        }
        return false;
    }
}
