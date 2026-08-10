package com.example.insurance.evrisk.domain;

/** Coarse taxonomy of EV specific risk signals, used for routing and aggregation weighting. */
public enum RiskSignalCategory {
    BATTERY_HEALTH,
    CHARGING_BEHAVIOR,
    DRIVING_BEHAVIOR,
    THERMAL_EVENT,
    SOFTWARE_OTA,
    REPAIR_COST,
    OTHER
}
