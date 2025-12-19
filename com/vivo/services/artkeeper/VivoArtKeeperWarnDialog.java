package com.vivo.services.artkeeper;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.os.FtBuild;
import android.os.Handler;
import android.os.SystemProperties;
import android.provider.Settings;
import android.util.FtFeature;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import com.vivo.services.mediametrics.audio.adspcmd.VivoAdspCmdAnchor;
import vivo.util.VSlog;
import vivo.util.VivoThemeUtil;

/* loaded from: classes.dex */
final class VivoArtKeeperWarnDialog implements DialogInterface.OnCancelListener {
    private static final String TAG = "VivoArtKeeperService.Dialog";
    private Context mContext;
    private Handler mHandler;
    private static VivoArtKeeperWarnDialog sInstance = null;
    public static boolean SERIES_IQOO = SystemProperties.get("ro.vivo.product.series", "").equals("IQOO");
    private AlertDialog mAlertDialog = null;
    private final Object mSyncDialog = new Object();
    private Boolean checkBoxStatus = false;
    final String artAppEnable = "artpp_enabled";

    private VivoArtKeeperWarnDialog(Context context, Handler handler) {
        this.mContext = context;
        this.mHandler = handler;
    }

    public static synchronized VivoArtKeeperWarnDialog getInstance(Context context, Handler handler) {
        if (sInstance == null) {
            sInstance = new VivoArtKeeperWarnDialog(context, handler);
        }
        return sInstance;
    }

    private boolean isSupportVirtualGraphicsCard() {
        return FtFeature.isFeatureSupport("vivo.software.asyncanimboost");
    }

    private boolean isAboveOS4() {
        try {
            if (Float.parseFloat(FtBuild.getOsVersion()) < 14.0f) {
                return false;
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public void ShowArtKeeperWarnDialog() {
        View layout;
        synchronized (this.mSyncDialog) {
            if (this.mAlertDialog != null) {
                VSlog.d(TAG, "already show dialog exit");
                return;
            }
            try {
                ConfirmDialogListener listener = new ConfirmDialogListener();
                LayoutInflater inflater = (LayoutInflater) this.mContext.getSystemService("layout_inflater");
                if (isAboveOS4()) {
                    if (isSupportVirtualGraphicsCard()) {
                        layout = inflater.inflate(50528425, (ViewGroup) null);
                    } else {
                        layout = inflater.inflate(50528424, (ViewGroup) null);
                    }
                } else if (SERIES_IQOO) {
                    layout = inflater.inflate(50528423, (ViewGroup) null);
                } else {
                    layout = inflater.inflate(50528422, (ViewGroup) null);
                }
                CheckBox rememberCB = (CheckBox) layout.findViewById(51183939);
                rememberCB.setOnCheckedChangeListener(listener);
                this.mAlertDialog = new AlertDialog.Builder(this.mContext, VivoThemeUtil.getSystemThemeStyle(VivoThemeUtil.ThemeType.DIALOG_SLIDE)).setTitle(51250089).setView(layout).setNegativeButton(51250082, listener).setPositiveButton(51250087, listener).setOnCancelListener(this).setOnKeyListener(new DialogInterface.OnKeyListener() { // from class: com.vivo.services.artkeeper.VivoArtKeeperWarnDialog.1
                    @Override // android.content.DialogInterface.OnKeyListener
                    public boolean onKey(DialogInterface dialog, int keyCode, KeyEvent event) {
                        if (keyCode == 3 || keyCode == 4) {
                            VSlog.d(VivoArtKeeperWarnDialog.TAG, "disable keyCode:" + keyCode);
                            return true;
                        }
                        return true;
                    }
                }).create();
                this.mAlertDialog.getWindow().setType(VivoAdspCmdAnchor.VIVO_AUDIO_MM_EVENTTYPE);
                this.mAlertDialog.show();
            } catch (Exception e) {
                VSlog.e(TAG, "Failed show dialog");
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public synchronized void dismiss() {
        synchronized (this.mSyncDialog) {
            try {
                if (this.mAlertDialog != null) {
                    this.mAlertDialog.dismiss();
                }
                this.mAlertDialog = null;
            } finally {
                th = th;
                while (true) {
                    try {
                    } catch (Throwable th) {
                        th = th;
                    }
                }
            }
        }
    }

    @Override // android.content.DialogInterface.OnCancelListener
    public void onCancel(DialogInterface dialog) {
    }

    private final class ConfirmDialogListener implements DialogInterface.OnClickListener, CompoundButton.OnCheckedChangeListener {
        ConfirmDialogListener() {
        }

        @Override // android.content.DialogInterface.OnClickListener
        public void onClick(DialogInterface dialog, int which) {
            if (which == -1) {
                try {
                    Settings.Global.putInt(VivoArtKeeperWarnDialog.this.mContext.getContentResolver(), "artpp_enabled", 1);
                } catch (Exception e) {
                    VSlog.d(VivoArtKeeperWarnDialog.TAG, "Failed to write artAppEnable:" + e);
                }
            } else if (which == -2) {
                try {
                    if (VivoArtKeeperWarnDialog.this.checkBoxStatus.booleanValue()) {
                        Settings.Global.putInt(VivoArtKeeperWarnDialog.this.mContext.getContentResolver(), "artpp_enabled", -1);
                    }
                } catch (Exception e2) {
                    VSlog.d(VivoArtKeeperWarnDialog.TAG, " Failed to write artAppEnable:" + e2);
                }
            }
            VivoArtKeeperWarnDialog.this.dismiss();
            VSlog.d(VivoArtKeeperWarnDialog.TAG, " which = " + which);
        }

        @Override // android.widget.CompoundButton.OnCheckedChangeListener
        public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
            VSlog.e(VivoArtKeeperWarnDialog.TAG, "onCheckedChanged + " + buttonView + " isChecked " + isChecked);
            VivoArtKeeperWarnDialog.this.checkBoxStatus = Boolean.valueOf(isChecked);
        }
    }
}
