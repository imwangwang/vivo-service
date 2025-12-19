package com.android.server.usb;

import org.xmlpull.v1.XmlPullParser;

/* loaded from: classes.dex */
interface HostEyeParameter {
    void analysisXmlFileInputStream(XmlPullParser xmlPullParser);

    void updateEyeParameter();
}
