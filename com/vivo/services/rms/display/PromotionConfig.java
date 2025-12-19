package com.vivo.services.rms.display;

import android.os.Parcel;

/* loaded from: classes.dex */
public final class PromotionConfig {
    public static final int CHANGES_ALL = 255;
    public static final int CHANGES_TYPE_ENABLED = 1;
    public static final int CHANGES_TYPE_FEATURES = 8;
    public static final int CHANGES_TYPE_NONE = 0;
    public static final int CHANGES_TYPE_SCENE_FLAGS = 4;
    public static final int CHANGES_TYPE_VSYNC_RATE = 2;
    public static final int FEATURES_MEDIA_HIGHT_TE = 1;
    public static final int FEATURES_NONE = 0;
    public static final int SCENE_FLAGS_ANIMATION = 1;
    public static final int SCENE_FLAGS_GAME_MODE = 2;
    public static final int SCENE_FLAGS_MASKS = 3;
    public static final int SCENE_FLAGS_NONE = 0;
    private final long mPhysicalDisplayId;
    private boolean mDisplayStateChanged = false;
    private int mChanges = 0;
    private boolean mEnabled = false;
    private int mVSyncRate = 0;
    private int mVSyncMode = 0;
    private int mSceneFlags = 0;
    private int mSceneMasks = 0;
    private int mFeatures = 0;

    public PromotionConfig(long id) {
        this.mPhysicalDisplayId = id;
    }

    public void setEnabled(boolean enabled) {
        if (this.mEnabled != enabled) {
            this.mChanges |= 1;
            this.mEnabled = enabled;
        }
    }

    public void setVSyncRate(int vsyncRate, int vsyncMode) {
        if (this.mVSyncRate != vsyncRate) {
            this.mChanges |= 2;
            this.mVSyncRate = vsyncRate;
        }
        this.mVSyncMode = vsyncMode;
    }

    public void setFlags(int flags, int masks) {
        if (this.mSceneFlags != flags || this.mSceneMasks != masks) {
            this.mChanges |= 4;
            this.mSceneFlags = flags;
            this.mSceneMasks = masks;
        }
    }

    public void setFeatures(int features) {
        if (this.mFeatures != features) {
            this.mChanges |= 8;
            this.mFeatures = features;
        }
    }

    public void onDisplayStateChanged() {
        this.mDisplayStateChanged = true;
        this.mChanges = 255;
    }

    public void writeToParcel(Parcel dest) {
        dest.writeLong(this.mPhysicalDisplayId);
        dest.writeInt(this.mChanges);
        dest.writeBoolean(this.mEnabled);
        dest.writeInt(this.mVSyncRate);
        dest.writeInt(this.mVSyncMode);
        dest.writeInt(this.mSceneFlags);
        dest.writeInt(this.mSceneMasks);
        dest.writeInt(this.mFeatures);
    }

    public void apply() {
        if (this.mChanges != 0 || this.mDisplayStateChanged) {
            SfUtils.setPromotionConfig(this);
            this.mChanges = 0;
            this.mDisplayStateChanged = false;
        }
    }

    public String toString() {
        return "{enabled=" + this.mEnabled + ",vsyncRate=" + this.mVSyncRate + ",vsyncMode=" + this.mVSyncMode + ",sceneFlags=" + String.format("0x%x", Integer.valueOf(this.mSceneFlags)) + ",sceneMasks=" + String.format("0x%x", Integer.valueOf(this.mSceneMasks)) + ",features=" + String.format("0x%x", Integer.valueOf(this.mFeatures)) + "}";
    }
}
