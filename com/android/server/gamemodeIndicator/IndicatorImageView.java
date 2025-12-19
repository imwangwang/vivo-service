package com.android.server.gamemodeIndicator;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.widget.ImageView;

/* loaded from: classes.dex */
public class IndicatorImageView extends ImageView {
    private static final String TAG = "GameModeIndicatorImageView";
    private Drawable[] mDrawable;

    public IndicatorImageView(Context context) {
        super(context);
        this.mDrawable = new Drawable[2];
    }

    public IndicatorImageView(Context context, AttributeSet attrs) {
        super(context, attrs);
        this.mDrawable = new Drawable[2];
    }

    public IndicatorImageView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        this.mDrawable = new Drawable[2];
    }

    public void initDrawables(Drawable[] drawable) {
        this.mDrawable = drawable;
    }

    public void setImageDrawable() {
        setImageDrawable(this.mDrawable[1]);
    }

    @Override // android.view.View
    public void onConfigurationChanged(Configuration newConfig) {
        if (newConfig.orientation == 1) {
            setVisibility(4);
        }
        super.onConfigurationChanged(newConfig);
    }
}
