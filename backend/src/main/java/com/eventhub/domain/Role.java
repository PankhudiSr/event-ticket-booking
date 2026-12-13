package com.eventhub.domain;

/** Authorization roles. Registration always creates {@link #USER}; admins are seeded. */
public enum Role {
    USER,
    ADMIN
}
