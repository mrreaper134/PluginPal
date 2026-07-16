package com.example.landclaim.war;

public enum WarState {
    PENDING_CONSENT, // declared, waiting on defender ACCEPT/DECLINE
    DECLINED,        // terminal
    PREPARING,       // accepted, warmup countdown running
    ACTIVE,          // combat phase open
    ATTACKER_WON,    // terminal
    DEFENDER_WON,    // terminal
    CANCELLED        // terminal (admin cancel / timeout)
}
