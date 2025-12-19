package vendor.vivo.hardware.bbkts.V1_0;

import java.util.ArrayList;

/* loaded from: classes.dex */
public final class Retval {
    public static final int FAIL = 0;
    public static final int SUCCESS = 1;

    public static final String toString(int o) {
        if (o == 0) {
            return "FAIL";
        }
        if (o == 1) {
            return "SUCCESS";
        }
        return "0x" + Integer.toHexString(o);
    }

    public static final String dumpBitfield(int o) {
        ArrayList<String> list = new ArrayList<>();
        int flipped = 0;
        list.add("FAIL");
        if ((o & 1) == 1) {
            list.add("SUCCESS");
            flipped = 0 | 1;
        }
        if (o != flipped) {
            list.add("0x" + Integer.toHexString((~flipped) & o));
        }
        return String.join(" | ", list);
    }
}
