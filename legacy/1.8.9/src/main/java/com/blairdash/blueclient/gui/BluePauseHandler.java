package com.blairdash.blueclient.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiIngameMenu;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.ArrayList;
import java.util.List;

/** Blue-styled pause menu: re-lays out the vanilla buttons (Disconnect last), adds custom buttons and a "+" editor. */
public final class BluePauseHandler {
    private static final int CUSTOM_ID = 9000, API_ID = 9500, EDIT_ID = 9100, BW = 200, BH = 22, GAP = 6;

    private static List<GuiButton> current;

    private static boolean on(Object gui) { return gui instanceof GuiIngameMenu && BlueMenuConfig.blueMenu(); }

    @SubscribeEvent
    @SuppressWarnings("unchecked")
    public void onInit(GuiScreenEvent.InitGuiEvent.Post e) {
        if (!on(e.gui)) return;
        List<GuiButton> list = e.buttonList;
        current = list;
        List<GuiButton> vanilla = new ArrayList<GuiButton>();
        GuiButton disconnect = null;
        for (GuiButton b : list) { if (b.id == 1) disconnect = b; else vanilla.add(b); }
        list.removeAll(vanilla);
        if (disconnect != null) list.remove(disconnect);
        List<GuiButton> ordered = new ArrayList<GuiButton>(vanilla);
        List<PauseButtons.Custom> custom = PauseButtons.list();
        for (int i = 0; i < custom.size(); i++) ordered.add(new GuiButton(CUSTOM_ID + i, 0, 0, BW, BH, custom.get(i).label));
        for (int i = 0; i < PauseButtons.apiLabels().size(); i++) ordered.add(new GuiButton(API_ID + i, 0, 0, BW, BH, PauseButtons.apiLabels().get(i)));
        if (disconnect != null) ordered.add(disconnect);

        int w = e.gui.width, h = e.gui.height;
        int half = (BW - GAP) / 2;
        int total = 0, i = 0;
        // rows: the first button (Back to Game) and Disconnect span the full width, the rest go in pairs
        List<int[]> rows = new ArrayList<int[]>();
        while (i < ordered.size()) {
            boolean full = i == 0 || i == ordered.size() - 1 || i + 1 == ordered.size() - 1;
            if (full) { rows.add(new int[] { i }); i++; } else { rows.add(new int[] { i, i + 1 }); i += 2; }
        }
        total = rows.size() * (BH + GAP) - GAP;
        int y = Math.max(58, (h - total) / 2 + 10), x0 = (w - BW) / 2;
        for (int[] r : rows) {
            for (int k = 0; k < r.length; k++) {
                GuiButton b = ordered.get(r[k]);
                b.width = r.length == 1 ? BW : half;
                b.height = BH;
                b.xPosition = x0 + (r.length == 1 ? 0 : k * (half + GAP));
                b.yPosition = y;
                list.add(b);
            }
            y += BH + GAP;
        }
        list.add(new GuiButton(EDIT_ID, w - 26, 6, 20, 20, "+"));
    }

    @SubscribeEvent
    @SuppressWarnings("unchecked")
    public void onDraw(GuiScreenEvent.DrawScreenEvent.Pre e) {
        if (!on(e.gui)) return;
        e.setCanceled(true);
        Ui.res = 1;
        Minecraft mc = Minecraft.getMinecraft();
        Ui.gradient(0, 0, e.gui.width, e.gui.height, 0xCC0A0D15, 0xEE070A12);
        net.minecraft.client.renderer.GlStateManager.enableBlend(); net.minecraft.client.renderer.GlStateManager.color(1f, 1f, 1f, 1f);
        mc.getTextureManager().bindTexture(new net.minecraft.util.ResourceLocation("blueclient", "textures/gui/logo.png"));
        net.minecraft.client.gui.Gui.drawScaledCustomSizeModalRect(e.gui.width / 2 - 14, 6, 20f, 20f, 216, 216, 28, 28, 256, 256);
        Ui.centered(mc.fontRendererObj, "BLUE CLIENT", e.gui.width / 2, 38, Ui.TEXT);
        if (current == null) return;
        for (Object o : current) {
            GuiButton b = (GuiButton) o;
            if (!b.visible) continue;
            boolean hv = b.enabled && e.mouseX >= b.xPosition && e.mouseY >= b.yPosition && e.mouseX < b.xPosition + b.width && e.mouseY < b.yPosition + b.height;
            boolean danger = b.id == 1;
            int fill = !b.enabled ? Ui.CARD : hv ? (danger ? Ui.BAD : Ui.CARD_HOVER) : (danger ? 0xFF3A1C24 : Ui.CARD);
            Ui.card(b.xPosition, b.yPosition, b.width, b.height, 8, fill, hv ? Ui.ACCENT : Ui.PANEL_EDGE);
            Ui.label(mc.fontRendererObj, b.displayString, b.xPosition, b.yPosition, b.width, b.height, b.enabled ? Ui.TEXT : Ui.DISABLED_TEXT);
        }
    }

    @SubscribeEvent
    public void onAction(GuiScreenEvent.ActionPerformedEvent.Pre e) {
        if (!on(e.gui)) return;
        Minecraft mc = Minecraft.getMinecraft();
        int id = e.button.id;
        if (id == EDIT_ID) { e.setCanceled(true); mc.displayGuiScreen(new PauseButtonsScreen(e.gui)); return; }
        if (id >= API_ID && id < API_ID + 200) { e.setCanceled(true); mc.displayGuiScreen(null); PauseButtons.apiAction(id - API_ID).run(); return; }
        if (id >= CUSTOM_ID && id < CUSTOM_ID + 200) {
            e.setCanceled(true);
            List<PauseButtons.Custom> l = PauseButtons.list();
            if (id - CUSTOM_ID >= l.size()) return;
            PauseButtons.Custom c = l.get(id - CUSTOM_ID);
            mc.displayGuiScreen(null);
            if (c.type == 0) {
                try { java.awt.Desktop.getDesktop().browse(new java.net.URI(c.value)); } catch (Exception ignored) { }
            } else if (mc.thePlayer != null) {
                mc.thePlayer.sendChatMessage(c.type == 1 && !c.value.startsWith("/") ? "/" + c.value : c.value);
            }
        }
    }
}




