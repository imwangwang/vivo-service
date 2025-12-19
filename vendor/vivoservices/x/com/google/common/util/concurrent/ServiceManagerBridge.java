package vendor.vivoservices.x.com.google.common.util.concurrent;

import vendor.vivoservices.x.com.google.common.collect.ImmutableMultimap;
import vendor.vivoservices.x.com.google.common.util.concurrent.Service;

@ElementTypesAreNonnullByDefault
/* loaded from: classes2.dex */
interface ServiceManagerBridge {
    ImmutableMultimap<Service.State, Service> servicesByState();
}
