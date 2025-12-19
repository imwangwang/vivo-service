package com.android.server.net.watchlist.vivonetevolve.netlimit;

/* loaded from: classes.dex */
public class NetLimitAction {
    public static final int ACTION_SCOPE_ALL = 0;
    public static final int ACTION_SCOPE_GLOBAL = 1;
    public static final int ACTION_SCOPE_INVALID = -1;
    public static final int ACTION_SCOPE_MAX = 15;
    public static final int ACTION_SCOPE_MIN = 0;
    public static final int ACTION_SCOPE_OFFSET = 28;
    public static final int ACTION_SCOPE_READ_MASK = 15;
    public static final int ACTION_SCOPE_WRITE_MASK = -268435456;
    public static final int ACTION_TYPE_CONCERN_PID_LIMIT_ALL_OTHER = 5;
    public static final int ACTION_TYPE_CONCERN_UID_LIMIT_ALL_OTHER = 4;
    public static final int ACTION_TYPE_HIGH_PRIO_MARK_FLUXING = 1;
    public static final int ACTION_TYPE_INVALID = -1;
    public static final int ACTION_TYPE_LOW_PRIO_COLLISION_AVOIDANCE = 2;
    public static final int ACTION_TYPE_LOW_PRIO_CONTINUOUS_LIMIT = 3;
    public static final int ACTION_TYPE_MAX = 15;
    public static final int ACTION_TYPE_MIN = 0;
    public static final int ACTION_TYPE_NOT_LIMIT = 0;
    public static final int ACTION_TYPE_OFFSET = 24;
    public static final int ACTION_TYPE_READ_MASK = 15;
    public static final int ACTION_TYPE_WRITE_MASK = 251658240;
    public static final int CONCERN_PID_INVALID = -1;
    public static final int CONCERN_PID_MAX = 16777215;
    public static final int CONCERN_PID_MIN = 1;
    public static final int CONCERN_PID_READ_MASK = 16777215;
    public static final int CONCERN_PID_WRITE_MASK = 16777215;
    public static final int INTERVAL_INVALID = -1;
    public static final int INTERVAL_MAX = 255;
    public static final int INTERVAL_MIN = 1;
    public static final int INTERVEAL_OFFSET = 16;
    public static final int INTERVEAL_READ_MASK = 255;
    public static final int INTERVEAL_WRITE_MASK = 16711680;
    public static final int PERIOD_INVALID = -1;
    public static final int PERIOD_MAX = 65535;
    public static final int PERIOD_MIN = 1;
    public static final int PERIOD_READ_MASK = 65535;
    public static final int PERIOD_WRITE_MASK = 65535;
    private int mPriority = -1;
    private int mUid = -1;
    private int mActionScope = -1;
    private int mActionType = -1;
    private int mInterval = -1;
    private int mPeriod = -1;
    private int mConcernPid = -1;

    public void setPriority(int priority) {
        this.mPriority = priority;
    }

    public int getPriority() {
        return this.mPriority;
    }

    public boolean setUid(int uid) {
        if (uid < 0) {
            return false;
        }
        this.mUid = uid;
        return true;
    }

    public int getUid() {
        return this.mUid;
    }

    public boolean setActionScope(int actionScope) {
        if (actionScope < 0 || actionScope > 15) {
            return false;
        }
        this.mActionScope = actionScope;
        return true;
    }

    public int getActionScope() {
        return this.mActionScope;
    }

    public boolean setActionType(int actionType) {
        if (actionType < 0 || actionType > 15) {
            return false;
        }
        this.mActionType = actionType;
        return true;
    }

    public int getActionType() {
        return this.mActionType;
    }

    public boolean setInterval(int interval) {
        if (interval < 1 || interval > 255) {
            return false;
        }
        this.mInterval = interval;
        return true;
    }

    public int getInterval() {
        return this.mInterval;
    }

    public boolean setPeriod(int period) {
        if (period < 1 || period > 65535) {
            return false;
        }
        this.mPeriod = period;
        return true;
    }

    public int getPeriod() {
        return this.mPeriod;
    }

    public boolean setConcernPid(int concernPid) {
        if (concernPid < 1 || concernPid > 16777215) {
            return false;
        }
        this.mConcernPid = concernPid;
        return true;
    }

    public int getConcernPid() {
        return this.mConcernPid;
    }

    public boolean isValid() {
        if (this.mPriority < 0 || this.mUid < 0 || this.mActionScope < 0 || this.mActionType > 15 || this.mActionType < 0 || this.mActionType > 15) {
            return false;
        }
        if (3 == this.mActionType) {
            if (this.mInterval < 1 || this.mInterval > 255 || this.mPeriod < 1 || this.mPeriod > 65535) {
                return false;
            }
        } else if (2 == this.mActionType) {
            if (this.mPeriod < 1 || this.mPeriod > 65535) {
                return false;
            }
        } else if (5 == this.mActionType && (this.mConcernPid < 1 || this.mConcernPid > 16777215)) {
            return false;
        }
        return true;
    }

    public void readFromActionConfValue(int actionConfValue) {
        this.mActionScope = (actionConfValue >> 28) & 15;
        this.mActionType = (actionConfValue >> 24) & 15;
        if (2 == this.mActionType) {
            this.mPeriod = actionConfValue & 65535;
            return;
        }
        if (3 == this.mActionType) {
            this.mPeriod = actionConfValue & 65535;
            this.mInterval = (actionConfValue >> 16) & 255;
        } else if (5 == this.mActionType) {
            this.mConcernPid = 16777215 & actionConfValue;
        }
    }

    public int writeToActionConfValue() {
        if (!isValid()) {
            return 0;
        }
        int actionScopeValue = (this.mActionScope << 28) & ACTION_SCOPE_WRITE_MASK;
        int actionTypeValue = (this.mActionType << 24) & ACTION_TYPE_WRITE_MASK;
        int actionInfoValue = 0;
        if (2 == this.mActionType) {
            actionInfoValue = 0 | (this.mPeriod & 65535);
        } else if (3 == this.mActionType) {
            int actionInfoValue2 = 0 | (this.mPeriod & 65535);
            actionInfoValue = actionInfoValue2 | ((this.mInterval << 16) & INTERVEAL_WRITE_MASK);
        } else if (5 == this.mActionType) {
            actionInfoValue = 0 | (this.mConcernPid & 16777215);
        }
        return actionScopeValue | actionTypeValue | actionInfoValue;
    }

    /* renamed from: clone, reason: merged with bridge method [inline-methods] */
    public NetLimitAction m2860clone() {
        NetLimitAction netLimitAction = new NetLimitAction();
        netLimitAction.setPriority(this.mPriority);
        netLimitAction.setUid(this.mUid);
        netLimitAction.setActionScope(this.mActionScope);
        netLimitAction.setActionType(this.mActionType);
        netLimitAction.setInterval(this.mInterval);
        netLimitAction.setPeriod(this.mPeriod);
        netLimitAction.setConcernPid(this.mConcernPid);
        return netLimitAction;
    }

    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("uid[").append(this.mUid).append("]:").append("[Priority:").append(this.mPriority).append("], ").append("[Action:").append(this.mActionType).append(", ").append("Scope:").append(this.mActionScope).append(", ");
        if (2 == this.mActionType) {
            sb.append("Period:").append(this.mPeriod);
        } else if (3 == this.mActionType) {
            sb.append("Period:").append(this.mPeriod).append(", ");
            sb.append("Interval:").append(this.mInterval);
        } else if (5 == this.mActionType) {
            sb.append("ConcernPid:").append(this.mConcernPid);
        }
        sb.append("]");
        return sb.toString();
    }

    public boolean equals(Object obj) {
        if (obj == null || !(obj instanceof NetLimitAction)) {
            return false;
        }
        NetLimitAction otherAction = (NetLimitAction) obj;
        if (this.mUid != otherAction.mUid || this.mPriority != otherAction.mPriority || this.mActionType != otherAction.mActionType || this.mActionScope != otherAction.mActionScope) {
            return false;
        }
        if (2 == this.mActionType) {
            if (this.mPeriod != otherAction.mPeriod) {
                return false;
            }
            return true;
        }
        if (3 == this.mActionType) {
            if (this.mPeriod != otherAction.mPeriod || this.mInterval != otherAction.mInterval) {
                return false;
            }
            return true;
        }
        if (5 == this.mActionType && this.mConcernPid != otherAction.mConcernPid) {
            return false;
        }
        return true;
    }
}
