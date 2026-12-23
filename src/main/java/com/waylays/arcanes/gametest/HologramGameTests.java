package com.waylays.arcanes.gametest;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.rp.holo.Holo;
import com.waylays.arcanes.rp.holo.Holograms;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** Holograms: kept, bounded, read. */
@GameTestHolder(ArcanesOublies.MODID)
@PrefixGameTestTemplate(false)
public final class HologramGameTests {
    private HologramGameTests() {}

    @GameTest(template = "platform")
    public static void hologramsAreKeptAndTakenAway(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        Holograms d = Holograms.get(server);
        int before = d.count();
        Holo h = new Holo();
        h.name = "essai_gametest";
        h.lines = List.of("&aUn", Holo.PAGE, "Deux", "Trois");
        h.kind = Holo.Kind.TEXT;
        h.size = 2.5f;
        d.put(server, h.name, h);
        Holo back = d.named("ESSAI_gametest");
        helper.assertTrue(d.count() == before + 1 && back != null, "it was not kept, or not found whatever its capitals");
        Holo read = Holo.read(back.write());
        helper.assertTrue(read.write().equals(h.write()), "written and read again, it is not the same");
        helper.assertTrue(read.pages().size() == 2 && read.pages().get(1).size() == 2, "its pages: " + read.pages());
        Holo renamed = Holo.read(h.write());
        renamed.name = "essai_gametest_2";
        d.put(server, h.name, renamed);
        helper.assertTrue(d.named("essai_gametest") == null && d.count() == before + 1, "renamed, the old one is still there");
        helper.assertTrue(d.remove(server, "essai_gametest_2") && d.count() == before, "it was not taken away");
        helper.succeed();
    }

    @GameTest(template = "platform")
    public static void hologramsStayInBounds(GameTestHelper helper) {
        CompoundTag t = new Holo().write();
        t.putFloat("size", 1.0E9f);
        t.putDouble("x", Double.NaN);
        t.putInt("kind", 99);
        t.putInt("range", -5);
        t.putFloat("alpha", Float.NaN);
        t.putInt("turn", -3);
        Holo h = Holo.read(t);
        helper.assertTrue(h.size == 12 && h.x == 0 && h.kind == Holo.Kind.PLAYER && h.range == 4 && h.alpha == 1 && h.turn == 0, "a setting is out of bounds");
        helper.assertTrue(!Holo.named("") && !Holo.named("a b") && !Holo.named("x".repeat(33)) && Holo.named("Entrée-1_b"), "names are not told apart");
        helper.succeed();
    }

    @GameTest(template = "platform")
    public static void bracerIsForTheStaffOnly(GameTestHelper helper) {
        var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        var stack = new net.minecraft.world.item.ItemStack(com.waylays.arcanes.registry.ModItems.OVERSEER_BRACER.get());
        helper.assertTrue(stack.is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("curios", "bracelet"))),
                "it does not go on a forearm");
        var item = (com.waylays.arcanes.rp.bracer.BracerItem) stack.getItem();
        helper.assertTrue(!item.canEquip(new top.theillusivec4.curios.api.SlotContext("bracelet", player, 0, false, true), stack), "a player who is not of the staff can put it on");
        helper.assertTrue(com.waylays.arcanes.rp.bracer.Bracer.since(stack) < 0, "it is open before anyone opened it");
        helper.succeed();
    }

    @GameTest(template = "platform")
    public static void hologramLinesAreStyled(GameTestHelper helper) {
        Component c = Holo.styled("&aVert &lgras &#FF8800orange && {joueur}", s -> s.replace("{joueur}", "Moi"));
        helper.assertTrue(c.getString().equals("Vert gras orange & Moi"), "it reads: " + c.getString());
        var parts = c.toFlatList();
        helper.assertTrue(parts.size() == 3 && parts.get(1).getStyle().isBold() && parts.get(2).getStyle().getColor() != null
                && parts.get(2).getStyle().getColor().getValue() == 0xFF8800, "its styles: " + parts);
        helper.succeed();
    }
}
