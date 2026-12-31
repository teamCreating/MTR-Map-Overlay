package io.github.teamcreating.mtrmap.navigation.network;

import io.github.teamcreating.mtrmap.navigation.core.Model.VehicleCondition;
import java.util.Objects;

/** Additive capability: older servers never receive this envelope. */
public final class QueryV3 {
    private QueryV3() {}
    public record Request(QueryV2.Request query, VehicleCondition vehicles) {
        public Request { Objects.requireNonNull(query); Objects.requireNonNull(vehicles); }
    }
}
