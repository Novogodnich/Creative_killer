package ru.rootpoint.creative_ciller;

import com.google.gson.annotations.SerializedName;

import java.util.Objects;
import java.util.Set;

public record Config(
        @SerializedName("active_all_mode") Boolean activeAllMode,
        @SerializedName("permissions_for_ops_needed_categories") Set<OperationType> permissionsForOpsNeededCategories
) {
        public Config {
                activeAllMode = Objects.requireNonNullElse(activeAllMode, false);
                permissionsForOpsNeededCategories = Objects.requireNonNullElseGet(permissionsForOpsNeededCategories, () -> Set.of(OperationType.KILL_ANY_ITEM));
        }
}
