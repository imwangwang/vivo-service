package vendor.vivoservices.x.com.google.common.eventbus;

import com.vivo.services.qos.QoSConstants;
import vendor.vivoservices.x.com.google.common.base.MoreObjects;
import vendor.vivoservices.x.com.google.common.base.Preconditions;

@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
public class DeadEvent {
    private final Object event;
    private final Object source;

    public DeadEvent(Object source, Object event) {
        this.source = Preconditions.checkNotNull(source);
        this.event = Preconditions.checkNotNull(event);
    }

    public Object getSource() {
        return this.source;
    }

    public Object getEvent() {
        return this.event;
    }

    public String toString() {
        return MoreObjects.toStringHelper(this).add(QoSConstants.BUNDLE_KEY_COMPILE_SOURCE, this.source).add("event", this.event).toString();
    }
}
