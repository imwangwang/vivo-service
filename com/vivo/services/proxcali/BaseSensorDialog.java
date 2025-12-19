package com.vivo.services.proxcali;

import android.R;
import android.app.AlertDialog;
import android.content.Context;
import android.os.Handler;
import android.os.Message;
import android.view.KeyEvent;
import android.view.WindowManager;
import android.widget.Button;
import com.vivo.services.mediametrics.audio.adspcmd.VivoAdspCmdAnchor;
import vivo.util.VivoThemeUtil;

/* loaded from: classes.dex */
class BaseSensorDialog extends AlertDialog {
    private static final int DISABLE_BUTTONS = 1;
    private static final int ENABLE_BUTTONS = 0;
    private boolean mConsuming;
    private Handler mHandler;

    public BaseSensorDialog(Context context) {
        super(context, VivoThemeUtil.getSystemThemeStyle(VivoThemeUtil.ThemeType.DIALOG_ALERT));
        this.mConsuming = true;
        this.mHandler = new Handler() { // from class: com.vivo.services.proxcali.BaseSensorDialog.1
            @Override // android.os.Handler
            public void handleMessage(Message msg) {
                if (msg.what == 0) {
                    BaseSensorDialog.this.mConsuming = false;
                    BaseSensorDialog.this.setEnabled(true);
                } else if (msg.what == 1) {
                    BaseSensorDialog.this.setEnabled(false);
                }
            }
        };
        getWindow().setType(VivoAdspCmdAnchor.VIVO_AUDIO_MM_EVENTTYPE);
        getWindow().setFlags(131072, 131072);
        WindowManager.LayoutParams attrs = getWindow().getAttributes();
        attrs.setTitle("Error Dialog");
        getWindow().setAttributes(attrs);
    }

    @Override // android.app.Dialog
    public void onStart() {
        super.onStart();
    }

    @Override // android.app.Dialog, android.view.Window.Callback
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (this.mConsuming) {
            return true;
        }
        return super.dispatchKeyEvent(event);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setEnabled(boolean enabled) {
        Button b = (Button) findViewById(R.id.button1);
        if (b != null) {
            b.setEnabled(enabled);
        }
        Button b2 = (Button) findViewById(R.id.button2);
        if (b2 != null) {
            b2.setEnabled(enabled);
        }
        Button b3 = (Button) findViewById(R.id.button3);
        if (b3 != null) {
            b3.setEnabled(enabled);
        }
    }
}
