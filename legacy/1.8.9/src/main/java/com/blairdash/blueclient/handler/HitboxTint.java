package com.blairdash.blueclient.handler;

import com.blairdash.blueclient.ModConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;

/** With Hitboxes on, redraws the hitbox of the enemy (player or hostile mob) under the crosshair in red: the one you can hit. */
public class HitboxTint {
    @SubscribeEvent
    public void onWorldLast(RenderWorldLastEvent event) {
        if (!ModConfig.hitboxesEnabled) return;
        Minecraft mc = Minecraft.getMinecraft();
        MovingObjectPosition t = mc.objectMouseOver;
        if (mc.thePlayer == null || t == null || t.typeOfHit != MovingObjectPosition.MovingObjectType.ENTITY || t.entityHit == null) return;
        Entity e = t.entityHit;
        if (e == mc.thePlayer || !(e instanceof EntityPlayer || e instanceof IMob)) return;
        float pt = event.partialTicks;
        double dx = e.lastTickPosX + (e.posX - e.lastTickPosX) * pt - e.posX;
        double dy = e.lastTickPosY + (e.posY - e.lastTickPosY) * pt - e.posY;
        double dz = e.lastTickPosZ + (e.posZ - e.lastTickPosZ) * pt - e.posZ;
        AxisAlignedBB bb = e.getEntityBoundingBox().offset(dx - mc.getRenderManager().viewerPosX, dy - mc.getRenderManager().viewerPosY, dz - mc.getRenderManager().viewerPosZ).expand(0.002, 0.002, 0.002);
        GlStateManager.pushMatrix();
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);
        GL11.glLineWidth(2.0F);
        RenderGlobal.drawOutlinedBoundingBox(bb, 255, 85, 85, 255);
        GlStateManager.enableTexture2D();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.popMatrix();
    }
}