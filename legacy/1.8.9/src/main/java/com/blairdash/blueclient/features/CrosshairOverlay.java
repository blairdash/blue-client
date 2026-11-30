package com.blairdash.blueclient.features;

import com.blairdash.blueclient.ModConfig;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBow;
import net.minecraft.util.MovingObjectPosition;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;

/**
 * Draws the custom crosshair (shapes, outline, dot, pixel crosshair, Friendly / Enemy profiles, bow and swing
 * spread) and cancels vanilla's own crosshair first. There is no attack-cooldown indicator in 1.8.9: that is part
 * of the 1.9+ combat rewrite, so it is left out here.
 */
public class CrosshairOverlay {

    @SubscribeEvent
    public void onRenderPre(RenderGameOverlayEvent.Pre event) {
        if (event.type != RenderGameOverlayEvent.ElementType.CROSSHAIRS) return;
        if (!ModConfig.customCrosshairEnabled) return;

        Minecraft mc = Minecraft.getMinecraft();
        if (mc.gameSettings.hideGUI || mc.thePlayer == null) return;
        if (mc.gameSettings.thirdPersonView != 0 && !CrosshairData.b("show_f5")) return;

        event.setCanceled(true); // suppress vanilla's crosshair; we draw our own below
        CrosshairRenderer.guiScale = event.resolution.getScaleFactor();
        CrosshairRenderer.hearts = mc.thePlayer.getHealth() / 2f;
        draw(mc, event.resolution.getScaledWidth(), event.resolution.getScaledHeight(), event.partialTicks);
    }

    /** 0 Normal, 1 Friendly (teammate in sight), 2 Enemy (hostile mob or other player in sight). */
    private static int pickProfile(Minecraft mc) {
        MovingObjectPosition t = mc.objectMouseOver;
        if (t == null || t.typeOfHit != MovingObjectPosition.MovingObjectType.ENTITY || t.entityHit == null) return 0;
        Entity e = t.entityHit;
        boolean friend = (e instanceof EntityPlayer && sameTeam(mc, e)) || (e instanceof EntityLivingBase && !(e instanceof EntityPlayer) && !(e instanceof IMob));
        if (friend && CrosshairData.b("friendly")) return 1;
        if (CrosshairData.b("enemy") && (e instanceof IMob || (e instanceof EntityPlayer && !sameTeam(mc, e) && !e.isInvisibleToPlayer(mc.thePlayer)))) return 2;
        return 0;
    }

    private static boolean sameTeam(Minecraft mc, Entity e) {
        net.minecraft.scoreboard.Team mine = mc.thePlayer.getTeam();
        return mine != null && e instanceof EntityPlayer && mine.isSameTeam(((EntityPlayer) e).getTeam());
    }

    private static void draw(Minecraft mc, int screenWidth, int screenHeight, float partialTicks) {
        boolean bow = mc.thePlayer.isUsingItem() && mc.thePlayer.getItemInUse() != null && mc.thePlayer.getItemInUse().getItem() instanceof ItemBow;
        double dyn = CrosshairRenderer.dynamic(bow, bow ? mc.thePlayer.getItemInUseDuration() : 0, mc.thePlayer.getSwingProgress(partialTicks));
        List<int[]> rects = CrosshairRenderer.build(screenWidth / 2, screenHeight / 2, pickProfile(mc), dyn);

        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        int mode = -1; // 0 plain alpha blend, 1 vanilla inverting blend
        for (int[] r : rects) {
            int want = r.length > 5 && r[5] == 1 ? 1 : 0;
            if (want != mode) {
                mode = want;
                if (want == 1) GlStateManager.tryBlendFuncSeparate(GL11.GL_ONE_MINUS_DST_COLOR, GL11.GL_ONE_MINUS_SRC_COLOR, 1, 0);
                else GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);
            }
            fill(r[0], r[1], r[2], r[3], r.length > 4 ? r[4] : 0xFFFFFFFF);
        }
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F); // Gui.drawRect leaves the crosshair colour bound; it tinted the hotbar/hearts
    }

    private static void fill(int x1, int y1, int x2, int y2, int argb) {
        GlStateManager.color(((argb >> 16) & 255) / 255f, ((argb >> 8) & 255) / 255f, (argb & 255) / 255f, ((argb >>> 24) & 255) / 255f);
        Tessellator tess = Tessellator.getInstance();
        WorldRenderer wr = tess.getWorldRenderer();
        wr.begin(7, DefaultVertexFormats.POSITION);
        wr.pos(x1, y2, 0).endVertex();
        wr.pos(x2, y2, 0).endVertex();
        wr.pos(x2, y1, 0).endVertex();
        wr.pos(x1, y1, 0).endVertex();
        tess.draw();
    }}
