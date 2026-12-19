package com.quanta.donglinyin.auth;

public enum Role {
    STUDENT,
    EQUIPMENT_ADMIN,
    ADMIN;

    public boolean canManageEquipment() {
        return this == EQUIPMENT_ADMIN || this == ADMIN;
    }
}
