package com.android.server.clipboard;

import android.R;
import android.app.Dialog;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Insets;
import android.os.Binder;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.FtDeviceInfo;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.ExtractedText;
import android.widget.FrameLayout;
import android.widget.IVigourTierConfig;
import android.window.CompatOnBackInvokedCallback;
import com.android.internal.app.VigourTierWrap;
import com.android.server.LocalServices;
import com.android.server.wm.WindowManagerInternal;
import com.vivo.clipboard.ui.VivoClipboardFosFoldInput;
import com.vivo.clipboard.ui.VivoClipboardFosInput;
import com.vivo.clipboard.ui.VivoClipboardFosPadInput;
import com.vivo.clipboard.ui.VivoClipboardInput;
import com.vivo.clipboard.ui.VivoClipboardInputDataAdapter;
import com.vivo.clipboard.ui.VivoClipboardVosFoldInput;
import com.vivo.clipboard.ui.VivoClipboardVosInput;
import com.vivo.clipboard.ui.VivoRemoteClipboardConnectionInvoker;
import com.vivo.common.utils.VLog;
import com.vivo.services.mediametrics.audio.underrun.VivoUnderrunAnchor;
import vivo.app.clipboard.IVivoRemoteClipboardInput;

/* loaded from: classes.dex */
public class VivoClipboardInputController implements VivoClipboardInput.VivoClipboardInputListener {
    private static final int S_INPUT_DESTROY_DELAY = 1000;
    private static final String TAG = "VivoClipboardInputController";
    private static final boolean mIsTablet = "tablet".equals(FtDeviceInfo.getDeviceType());
    private ClipboardBroadcastReceiver mClipboardBroadcastReceiver;
    private final CompatOnBackInvokedCallback mCompatBackCallback;
    private Context mContext;
    private EditorInfo mEditorInfo;
    private FrameLayout mExtractFrame;
    private boolean mFullscreenMode;
    private IVivoClipboardService mIVivoClipboardService;
    private int mImmHeight;
    private LayoutInflater mInflater;
    private View mInputContent;
    private Dialog mInputDialog;
    private FrameLayout mInputFrame;
    private View mInputRoot;
    private boolean mInputShowing;
    private VivoRemoteClipboardConnectionInvoker mRemoteConnectionInvoker;
    private IBinder mToken;
    private Handler mUI;
    private int mUserId;
    private VivoClipboardInput mVivoClipboardInput;
    private WindowManagerInternal mWindowManagerInternal;
    private Handler mWorkHandler;

    public VivoClipboardInputController(Context context, int userid) {
        this.mContext = null;
        this.mInputRoot = null;
        this.mImmHeight = 0;
        this.mInputShowing = false;
        this.mFullscreenMode = false;
        this.mCompatBackCallback = new CompatOnBackInvokedCallback() { // from class: com.android.server.clipboard.VivoClipboardInputController$$ExternalSyntheticLambda0
            public final void onBackInvoked() {
                this.f$0.compatHandleBack();
            }
        };
        this.mContext = context;
        this.mUserId = userid;
        initiaize();
    }

    public VivoClipboardInputController(Context context, IVivoRemoteClipboardInput remote, EditorInfo editorInfo, int userid) {
        this(context, userid);
        this.mEditorInfo = editorInfo;
        this.mRemoteConnectionInvoker = new VivoRemoteClipboardConnectionInvoker(remote);
    }

    private void initiaize() {
        Log.d(TAG, "clipboard input initiaize");
        this.mInflater = (LayoutInflater) this.mContext.getSystemService("layout_inflater");
        this.mUI = new Handler(Looper.getMainLooper());
        this.mWindowManagerInternal = (WindowManagerInternal) LocalServices.getService(WindowManagerInternal.class);
        createVivoClipboardInput(this.mContext);
        setUserId(this.mUserId);
        if (this.mWindowManagerInternal != null) {
            this.mImmHeight = this.mWindowManagerInternal.getInputMethodWindowVisibleHeight(0);
        }
        this.mInputDialog = new Dialog(this.mContext, this.mVivoClipboardInput.getTheme());
        this.mInputDialog.setContentView(50528561);
        this.mInputDialog.setWindowSlide(false);
        Window window = this.mInputDialog.getWindow();
        WindowManager.LayoutParams lp = window.getAttributes();
        lp.setTitle("VivoClipboardInput");
        lp.type = VivoUnderrunAnchor.VIVO_AUDIO_MM_EVENTTYPE;
        lp.width = -1;
        lp.height = -2;
        lp.gravity = 80;
        lp.setFitInsetsTypes(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
        lp.setFitInsetsSides(WindowInsets.Side.all() & (-9));
        lp.receiveInsetsIgnoringZOrder = true;
        lp.privateFlags |= 16;
        window.setAttributes(lp);
        window.getAttributes().setFitInsetsIgnoringVisibility(true);
        window.setFlags(-2147483352, -2147483350);
        initWindowLayoutParams(window);
        initViews();
    }

    private void initViews() {
        this.mInputRoot = this.mInputDialog.getWindow().findViewById(51184130);
        this.mExtractFrame = (FrameLayout) this.mInputRoot.findViewById(51183718);
        this.mInputFrame = (FrameLayout) this.mInputRoot.findViewById(51184128);
        VLog.d(TAG, "init views mRootView:" + this.mInputRoot + " mInputFrame:" + this.mInputFrame);
        this.mInputContent = null;
        applyWindowInsets();
    }

    private VivoClipboardInput createVivoClipboardInput(Context context) {
        if (IVigourTierConfig.S_FOS) {
            if (mIsTablet) {
                this.mVivoClipboardInput = new VivoClipboardFosPadInput(context, this);
            } else if (VigourTierWrap.isFoldableAndLanded(context)) {
                this.mVivoClipboardInput = new VivoClipboardFosFoldInput(context, this);
            } else {
                this.mVivoClipboardInput = new VivoClipboardFosInput(context, this);
            }
        } else if (VigourTierWrap.isFoldableAndLanded(context)) {
            this.mVivoClipboardInput = new VivoClipboardVosFoldInput(context, this);
        } else {
            this.mVivoClipboardInput = new VivoClipboardVosInput(context, this);
        }
        VLog.d(TAG, "vivo clipboard input:" + this.mVivoClipboardInput);
        return this.mVivoClipboardInput;
    }

    private void prepareWindow() {
        updateFullscreenMode();
        updateInputView();
        startInputView();
    }

    private void updateInputView() {
        View v;
        if (this.mInputContent == null && (v = createInputView()) != null) {
            setInputView(v);
        }
    }

    private void setInputView(View view) {
        this.mInputFrame.removeAllViews();
        VLog.d(TAG, "Clipboard set input view imm height:" + this.mImmHeight + " fullScreen:" + this.mFullscreenMode);
        this.mInputFrame.addView(view, new FrameLayout.LayoutParams(-1, getImmHeight(this.mImmHeight)));
        this.mInputContent = view;
    }

    private View createInputView() {
        return this.mVivoClipboardInput.createInputView();
    }

    private void startInputView() {
        this.mVivoClipboardInput.startInputView();
    }

    private void finishInputView() {
        this.mVivoClipboardInput.finishInputView();
    }

    private void updateFullscreenMode() {
        View extractView;
        if (evaluateFullscreenMode()) {
            if (this.mExtractFrame != null && (extractView = createExtractedView()) != null) {
                setExtractView(extractView);
                startExtractingText();
                this.mExtractFrame.setVisibility(0);
                this.mFullscreenMode = true;
                this.mVivoClipboardInput.setFullscreenMode(true);
                onConfigureWindow(this.mInputDialog.getWindow(), true);
                return;
            }
            return;
        }
        if (this.mExtractFrame != null) {
            this.mExtractFrame.setVisibility(8);
        }
        this.mVivoClipboardInput.setFullscreenMode(false);
    }

    private boolean evaluateFullscreenMode() {
        return this.mVivoClipboardInput.evaluateFullscreenMode(this.mEditorInfo);
    }

    private View createExtractedView() {
        VLog.d(TAG, "create Extracted View");
        return this.mVivoClipboardInput.createExtractView();
    }

    private void setExtractView(View extractView) {
        this.mExtractFrame.removeAllViews();
        this.mExtractFrame.addView(extractView, new FrameLayout.LayoutParams(-1, -1));
    }

    private void startExtractingText() {
        this.mVivoClipboardInput.startExtractingText(this.mRemoteConnectionInvoker);
    }

    private void onConfigureWindow(Window window, boolean isFullScreen) {
        int i = window.getAttributes().height;
        int newHeight = isFullScreen ? -1 : -2;
        window.setLayout(-1, newHeight);
        if (this.mInputRoot != null) {
            ViewGroup.LayoutParams lp = this.mInputRoot.getLayoutParams();
            lp.height = -1;
            this.mInputRoot.setLayoutParams(lp);
        }
    }

    private void applyWindowInsets() {
        if (this.mVivoClipboardInput.isApplyWondowInsets()) {
            Window window = this.mInputDialog.getWindow();
            window.getDecorView().setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() { // from class: com.android.server.clipboard.VivoClipboardInputController$$ExternalSyntheticLambda2
                @Override // android.view.View.OnApplyWindowInsetsListener
                public final WindowInsets onApplyWindowInsets(View view, WindowInsets windowInsets) {
                    return this.f$0.onApplyWindowInsets(view, windowInsets);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
        Insets systemBars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.systemGestures());
        VLog.d(TAG, "apply window insets fullscreen:" + this.mFullscreenMode + " v:" + v + " systemBars:" + systemBars.toString());
        if (this.mVivoClipboardInput.isThreeNavgationType()) {
            v.setPadding(0, 0, 0, systemBars.bottom);
        }
        return this.mVivoClipboardInput.onApplyWindowInsets(v, insets);
    }

    private void onWindowShown() {
        this.mVivoClipboardInput.windowShown();
        this.mInputShowing = true;
    }

    public void showWindow() {
        Log.d(TAG, "Clipboard input show");
        prepareWindow();
        onWindowShown();
        addWindowToken();
        this.mInputDialog.show();
        registerClipboardBroadcastReceiver();
        registerCompatOnBackInvokedCallback();
    }

    private void onWindowHidden() {
        this.mVivoClipboardInput.windowHidden();
        this.mRemoteConnectionInvoker = null;
        this.mInputShowing = false;
    }

    public void dismissWindow(boolean animateExit) {
        VLog.d(TAG, "Clipboard input hide showing:" + this.mInputShowing + " window:" + this.mInputDialog);
        if (!this.mInputShowing || this.mInputDialog == null) {
            return;
        }
        finishInputView();
        onWindowHidden();
        this.mInputDialog.hide();
        removeWindowToken(animateExit);
        unregisterClipboardBroadcastReceiver();
        unregisterCompatOnBackInvokedCallback();
        destroy();
    }

    private void destroy() {
        this.mUI.postDelayed(new Runnable() { // from class: com.android.server.clipboard.VivoClipboardInputController$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$destroy$0();
            }
        }, 1000L);
    }

    /* JADX INFO: Access modifiers changed from: protected */
    /* renamed from: onDestroy, reason: merged with bridge method [inline-methods] */
    public void lambda$destroy$0() {
        this.mVivoClipboardInput.destroy();
        if (this.mInputDialog != null) {
            this.mInputDialog.getWindow().setWindowAnimations(0);
            this.mInputDialog.dismiss();
        }
        this.mInputDialog = null;
    }

    public void setClipboardDataAdapter(VivoClipboardInputDataAdapter dataAdapter) {
        this.mVivoClipboardInput.setClipboardDataAdapter(dataAdapter);
    }

    public boolean isInputShowing() {
        return this.mInputShowing;
    }

    private void addWindowToken() {
        this.mToken = new Binder();
        this.mWindowManagerInternal.addWindowToken(this.mToken, 2011, 0, (Bundle) null);
        if (this.mInputDialog != null) {
            Window window = this.mInputDialog.getWindow();
            WindowManager.LayoutParams lp = window.getAttributes();
            lp.token = this.mToken;
            window.setAttributes(lp);
        }
        this.mVivoClipboardInput.attachToToken(this.mToken);
    }

    private void removeWindowToken(boolean animateExit) {
        if (this.mToken != null) {
            this.mWindowManagerInternal.removeWindowToken(this.mToken, true, animateExit, 0);
        }
        this.mVivoClipboardInput.deattachToToken();
        this.mToken = null;
    }

    private void registerCompatOnBackInvokedCallback() {
        if (this.mInputDialog != null) {
            VLog.d(TAG, "register compat back invoked");
            this.mInputDialog.getOnBackInvokedDispatcher().registerOnBackInvokedCallback(0, this.mCompatBackCallback);
        }
    }

    private void unregisterCompatOnBackInvokedCallback() {
        if (this.mInputDialog != null) {
            VLog.d(TAG, "unregister compat back invoked");
            this.mInputDialog.getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(this.mCompatBackCallback);
        }
    }

    private void registerClipboardBroadcastReceiver() {
        this.mClipboardBroadcastReceiver = new ClipboardBroadcastReceiver();
        IntentFilter filter = new IntentFilter();
        filter.addAction("android.intent.action.CONFIGURATION_CHANGED");
        this.mContext.registerReceiver(this.mClipboardBroadcastReceiver, filter, 2);
    }

    private void unregisterClipboardBroadcastReceiver() {
        if (this.mClipboardBroadcastReceiver != null) {
            try {
                this.mContext.unregisterReceiver(this.mClipboardBroadcastReceiver);
            } catch (IllegalArgumentException e) {
                VLog.v(TAG, "unregister clipboard receiver error:" + e.getMessage());
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void compatHandleBack() {
        VLog.d(TAG, "compat handle back key");
        onClose();
    }

    private int getImmHeight(int immHeight) {
        int realImmHeight = this.mVivoClipboardInput.getImmHeight(immHeight);
        VLog.d(TAG, "Imm " + realImmHeight);
        return realImmHeight;
    }

    private void initWindowLayoutParams(Window window) {
        this.mVivoClipboardInput.initWindowLayoutParams(window);
    }

    public VivoClipboardInputDataAdapter createInputAdapter(Context context, int userId) {
        return this.mVivoClipboardInput.createInputAdapter(context, userId);
    }

    public void setRemoteClipboardInput(IVivoRemoteClipboardInput remote) {
        VLog.d(TAG, "SET clipboard input remote:" + remote);
        this.mRemoteConnectionInvoker.setRemoteClipboardInput(remote);
    }

    public VivoRemoteClipboardConnectionInvoker getRemoteClipboardConnection() {
        return this.mRemoteConnectionInvoker;
    }

    public void setEditorInfo(EditorInfo editorInfo) {
        this.mEditorInfo = editorInfo;
    }

    public EditorInfo getCurEditorInfo() {
        return this.mEditorInfo;
    }

    public void updateExtractedText(ExtractedText extractedText) {
        this.mVivoClipboardInput.updateExtractedText(extractedText);
    }

    public void setWorkHandler(Handler work) {
        this.mWorkHandler = work;
        if (this.mVivoClipboardInput != null) {
            this.mVivoClipboardInput.setWorkHandler(work);
        }
    }

    public Handler getWorkHandler() {
        return this.mWorkHandler;
    }

    public void setUserId(int userId) {
        if (this.mVivoClipboardInput != null) {
            this.mVivoClipboardInput.setUserId(userId);
        }
    }

    public int getUserId() {
        return this.mUserId;
    }

    public void setVivoClipboardService(IVivoClipboardService vivoClipboardService) {
        this.mIVivoClipboardService = vivoClipboardService;
    }

    class ClipboardBroadcastReceiver extends BroadcastReceiver {
        ClipboardBroadcastReceiver() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if ("android.intent.action.CONFIGURATION_CHANGED".equals(action)) {
                VLog.v(VivoClipboardInputController.TAG, "ACTION_CONFIGURATION_CHANGED");
                VivoClipboardInputController.this.clearClipboardInputConect();
                VivoClipboardInputController.this.dismissWindow(true);
            }
        }
    }

    public void onCommit(CharSequence text, int newCursorPosition) {
        VLog.d(TAG, "clipboard input commit text:" + ((Object) text) + " newCursorPosition:" + newCursorPosition);
        if (this.mRemoteConnectionInvoker != null) {
            this.mRemoteConnectionInvoker.commitText(text, newCursorPosition);
        }
    }

    public void onCommit(ClipData clipData, int flags) {
        VLog.d(TAG, "clipboard input commit clipData:" + clipData.toString() + " flags:" + flags);
        if (this.mRemoteConnectionInvoker != null) {
            this.mRemoteConnectionInvoker.commitContent(clipData, flags);
        }
    }

    public void onClose() {
        clearClipboardInputConect();
        dismissWindow(true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void clearClipboardInputConect() {
        VLog.d(TAG, "clipboard input close remote:" + this.mRemoteConnectionInvoker);
        if (this.mRemoteConnectionInvoker != null) {
            this.mRemoteConnectionInvoker.closeClipboardInput();
        }
    }

    public void onDelete() {
    }

    public void onSwitch() {
    }

    public void dispatchClipboardAction(ClipData clipData) {
        if (this.mIVivoClipboardService != null) {
            this.mIVivoClipboardService.dispatchClipAction("vivoClipBoard", clipData, R.id.paste);
        }
    }
}
