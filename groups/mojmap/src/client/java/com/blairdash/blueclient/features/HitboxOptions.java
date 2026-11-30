package com.blairdash.blueclient.features;

import com.blairdash.blueclient.mods.LegacyOptions;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;

/** Shared classification for the hitbox renderer; uncategorized entities retain vanilla boxes. */
public final class HitboxOptions {
    private HitboxOptions() { }

    private static String category(Entity entity) {
        if (entity instanceof Player) return "players";
        if (entity instanceof Enemy) return "hostile";
        if (entity instanceof LivingEntity) return "passive";
        if (entity instanceof ItemEntity) return "items";
        if (entity instanceof Projectile) return "projectiles";
        return null;
    }

    public static boolean visible(Entity entity) {
        String category = category(entity);
        return category == null || LegacyOptions.s("hitbox_opts", category).b;
    }

    public static int color(Entity entity) {
        String category = category(entity);
        if (canHit(entity)) return LegacyOptions.s("hitbox_opts", "hit_color").color;
        return category == null ? 0xFFFFFFFF : LegacyOptions.s("hitbox_opts", category + "_color").color;
    }

    /** True for an enemy (player or hostile mob) that is under the crosshair, i.e. one you can hit right now. */
    private static boolean canHit(Entity entity) {
        if (!(entity instanceof Player) && !(entity instanceof Enemy)) return false;
        if (!LegacyOptions.s("hitbox_opts", "hit_tint").b) return false;
        net.minecraft.client.Minecraft c = net.minecraft.client.Minecraft.getInstance();
        return c.hitResult instanceof net.minecraft.world.phys.EntityHitResult h && h.getEntity() == entity;
    }

    public static float thickness() { return (float) LegacyOptions.s("hitbox_opts", "thickness").n; }
    public static boolean eyeLine() { return LegacyOptions.s("hitbox_opts", "eye_line").b; }
    public static boolean lookVector() { return LegacyOptions.s("hitbox_opts", "look_vector").b; }
}
