package ru.rootpoint.creative_ciller;

import java.util.Set;

import com.google.gson.annotations.SerializedName;

public record Config(
        @SerializedName("active_all_mode")
        boolean activeAllMode,
        @SerializedName("permissions_for_ops_needed_categories")
        Set<OperationType> permissionsForOpsNeededCategories
) {
}