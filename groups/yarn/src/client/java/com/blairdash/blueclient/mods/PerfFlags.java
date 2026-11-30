package com.blairdash.blueclient.mods;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.BlockTags;

import java.util.HashSet;
import java.util.Set;

/** Cached FPS Boost values read by the performance mixins (cheap static reads on the render thread). */
public final class PerfFlags {
    private PerfFlags() { }

    public static volatile boolean hideFoliage, hidePortals, budget, behindCull;
    public static volatile double labelSq, detailSq, crowdRadiusSq;
    public static volatile int particleBudget;
    public static volatile Set<Block> foliage = Set.of();

    private static int particlesThisTick, crowdSeen, crowdMax;
    private static double crowdRadius = 64, crowdRadiusCap = 64;
    private static boolean lastFoliage;

    /** Called every client tick from the FPS Boost mod. */
    static void update(BlueMod m, MinecraftClient c) {
        boolean on = m.enabled;
        labelSq = on && m.setting("label_dist").n > 0 ? sq(m.setting("label_dist").n) : 0;
        detailSq = on && m.setting("detail_dist").n > 0 ? sq(m.setting("detail_dist").n) : 0;
        particleBudget = on ? (int) m.setting("particle_budget").n : 0;
        behindCull = on && m.setting("particle_behind").b;
        hidePortals = on && m.setting("hide_portals").b;
        budget = on && m.setting("budget").b;
        crowdMax = (int) m.setting("budget_max").n;
        crowdRadiusCap = m.setting("cull").b ? m.setting("cull_items").n : 64;
        if (!budget) { crowdRadius = crowdRadiusCap; crowdRadiusSq = sq(crowdRadius); }
        boolean f = on && m.setting("hide_foliage").b;
        if (f && foliage.isEmpty()) foliage = buildFoliage();
        hideFoliage = f;
        if (f != lastFoliage) {
            lastFoliage = f;
            if (c.worldRenderer != null && c.world != null) c.worldRenderer.reload();   // re-mesh chunks with/without foliage
        }
        particlesThisTick = 0;
    }

    /** Called once per rendered frame (HUD callback): shrinks or grows the crowd radius to stay within the entity budget. */
    public static void frame() {
        if (budget) {
            if (crowdSeen > crowdMax) crowdRadius = Math.max(6, crowdRadius * 0.92);
            else if (crowdSeen < crowdMax * 0.7) crowdRadius = Math.min(crowdRadiusCap, crowdRadius * 1.04);
            crowdRadius = Math.min(crowdRadius, crowdRadiusCap);
            crowdRadiusSq = sq(crowdRadius);
        }
        crowdSeen = 0;
    }

    public static void crowdSeen() { crowdSeen++; }

    /** True when this tick's particle budget is used up. */
    public static boolean particleOverBudget() { return particleBudget > 0 && ++particlesThisTick > particleBudget; }

    private static double sq(double v) { return v * v; }

    private static Set<Block> buildFoliage() {
        Set<Block> s = new HashSet<>();
        for (Block b : Registries.BLOCK) {
            var st = b.getDefaultState();
            if (st.isIn(BlockTags.LEAVES) || st.isIn(BlockTags.FLOWERS) || st.isIn(BlockTags.SMALL_FLOWERS)) s.add(b);
        }
        s.add(Blocks.SHORT_GRASS); s.add(Blocks.TALL_GRASS); s.add(Blocks.FERN); s.add(Blocks.LARGE_FERN);
        s.add(Blocks.DEAD_BUSH); s.add(Blocks.VINE);
        return s;
    }
}

