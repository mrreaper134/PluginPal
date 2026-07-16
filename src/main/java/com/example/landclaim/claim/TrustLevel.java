package com.example.landclaim.claim;

/** Ordered from least to most access. ordinal() is used for >= comparisons. */
public enum TrustLevel {
    NONE,
    ACCESS,     // open doors, trapdoors, buttons, levers
    CONTAINER,  // + open chests/furnaces/barrels etc, no block break/place
    BUILD       // + break/place blocks
}
