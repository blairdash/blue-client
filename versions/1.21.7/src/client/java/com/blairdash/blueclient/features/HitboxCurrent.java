package com.blairdash.blueclient.features;

/** The entity whose hitbox is being drawn right now (1.21.7 only; set by HitboxEntityTrackMixin). */
public final class HitboxCurrent {
    private HitboxCurrent() { }
    public static net.minecraft.entity.Entity entity;
}