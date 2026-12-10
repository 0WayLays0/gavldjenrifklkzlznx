package com.waylays.arcanes.rp.triggers.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.rp.triggers.Triggers;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;

import java.util.List;

/**
 * The game master's side of the triggers outside their screens: a key that opens the triggers' list (none by default:
 * set it in the controls), and, while the zones are shown to them, a small box in the top left corner saying which zone
 * they stand in and what it does (its mode, how many steps, on or off, spent), or how many zones are around and the
 * nearest. Only the game masters are ever sent the zones, so only they ever see it.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class TriggerHud {
    public static final KeyMapping OPEN = new KeyMapping("key.arcanes_oublies.triggers", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM,
            InputConstants.UNKNOWN.getValue(), "key.categories.arcanes_oublies");
    private static final String P = TriggerUi.P;

    private TriggerHud() {}

    @SubscribeEvent
    public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(OPEN);
    }

    @SubscribeEvent
    public static void onRegisterLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(ArcanesOublies.id("trigger_hud"), TriggerHud::render);
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        while (OPEN.consumeClick()) {
            if (mc.screen == null && mc.player != null) {
                // The server opens it, if this player may set the triggers (it says so otherwise)
                TriggerScreens.openList();
            }
        }
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null || mc.screen instanceof TriggerUi) {
            return;
        }
        List<Triggers.Outline> shown = ZoneOutlines.shown();
        if (shown.isEmpty()) {
            return;
        }
        Vec3 me = mc.player.position();
        Triggers.Outline in = null, nearest = null;
        double best = Double.MAX_VALUE;
        for (Triggers.Outline o : shown) {
            if (me.x >= o.minX() && me.x < o.maxX() && me.y >= o.minY() && me.y < o.maxY() && me.z >= o.minZ() && me.z < o.maxZ()) {
                in = o;
                break;
            }
            double cx = (o.minX() + o.maxX()) / 2, cy = (o.minY() + o.maxY()) / 2, cz = (o.minZ() + o.maxZ()) / 2;
            double d = me.distanceToSqr(cx, cy, cz);
            if (d < best) {
                best = d;
                nearest = o;
            }
        }
        Font font = mc.font;
        Component line1, line2;
        if (in != null) {
            line1 = Component.translatable(P + "hud.in", in.name());
            Component state = Component.translatable(P + (!in.on() ? "hud.off" : in.spent() ? "hud.spent" : "hud.on"));
            line2 = Component.translatable(P + "hud.detail", Component.translatable(P + "mode." + in.mode()), in.steps(), state);
        } else {
            line1 = Component.translatable(P + "hud.around", shown.size());
            line2 = nearest == null ? Component.empty() : Component.translatable(P + "hud.nearest", nearest.name(), (int) Math.round(Math.sqrt(best)));
        }
        Component line3 = Component.translatable(P + "hud.hint");
        int w = Math.max(font.width(line1), Math.max(font.width(line2), font.width(line3))) + 12;
        int x = 6, y = 6;
        g.fill(x, y, x + w, y + 36, 0xB0181024);
        g.renderOutline(x, y, w, 36, in != null ? (in.on() ? 0xC0FF5A4A : 0xC0DEB25C) : 0x80DEB25C);
        g.drawString(font, line1, x + 6, y + 4, in != null ? TriggerUi.GOLD_LIGHT : TriggerUi.TEXT, true);
        g.drawString(font, line2, x + 6, y + 14, TriggerUi.DIM, false);
        g.drawString(font, line3, x + 6, y + 25, TriggerUi.FAINT, false);
    }
}
