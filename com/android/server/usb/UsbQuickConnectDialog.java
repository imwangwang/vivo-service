package com.android.server.usb;

import android.content.Context;
import android.content.res.Configuration;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import org.json.JSONObject;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class UsbQuickConnectDialog extends LinearLayout {
    private static final String TAG = "UsbQuickConnectDialog";
    private TextView mContentTips;
    private Context mContext;
    private String mDeviceName;
    private ImageView mImageView;
    private ScrollView mScrollView;
    private TextView mTextViewAccountName;
    private TextView mTextViewDeviceName;
    private TextView mTextViewTitle;
    private IUsbQuickConnectButtonCallback mUsbQuickConnectButtonCallback;

    public UsbQuickConnectDialog(Context context, String deviceName) {
        super(context);
        this.mContext = context;
        this.mDeviceName = deviceName;
        View.inflate(this.mContext, 50528271, this);
        init();
    }

    private void init() {
        this.mImageView = (ImageView) findViewById(51183770);
        this.mScrollView = (ScrollView) findViewById(51183771);
        this.mTextViewTitle = (TextView) findViewById(51183772);
        this.mTextViewDeviceName = (TextView) findViewById(51184045);
        this.mTextViewAccountName = (TextView) findViewById(51184037);
        this.mContentTips = (TextView) findViewById(51184039);
        this.mDeviceName = getJsonString(this.mDeviceName);
        if (this.mDeviceName == null) {
            return;
        }
        try {
            JSONObject jsonObject = new JSONObject(this.mDeviceName);
            this.mTextViewDeviceName.setText((String) jsonObject.get("deviceName"));
            this.mTextViewAccountName.setText((String) jsonObject.get("accountName"));
        } catch (Exception e) {
            VSlog.e(TAG, "prase error " + this.mDeviceName);
        }
        changeLayout(this.mContext);
        updateImageRes(this.mContext.getResources().getConfiguration());
    }

    private String getJsonString(String jsonString) {
        if (jsonString != null) {
            String[] jsonArr = jsonString.split("#####");
            if (jsonArr.length > 0) {
                return jsonArr[0];
            }
            return null;
        }
        return null;
    }

    private int dip2px(Context context, float dp) {
        float scale = context.getResources().getDisplayMetrics().density;
        return (int) ((dp * scale) + 0.5f);
    }

    private boolean isLandSpace(Context context) {
        return context.getResources().getConfiguration().orientation == 2;
    }

    @Override // android.view.View
    protected void onConfigurationChanged(Configuration newConfig) {
        updateImageRes(newConfig);
        changeLayout(this.mContext);
    }

    private boolean isNightMode(Configuration config) {
        return config.isNightModeActive();
    }

    private void updateImageRes(Configuration config) {
        if (this.mImageView != null) {
            this.mImageView.setImageResource(isNightMode(config) ? 50464202 : 50464201);
        }
    }

    private void changeLayout(Context context) {
        boolean isLandSpace = isLandSpace(context);
        LinearLayout.LayoutParams connectLayoutParams = (LinearLayout.LayoutParams) this.mContentTips.getLayoutParams();
        connectLayoutParams.bottomMargin = dip2px(this.mContext, isLandSpace ? 0.0f : 32.0f);
        this.mContentTips.setLayoutParams(connectLayoutParams);
    }
}
