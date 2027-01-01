package com.waylays.arcanes.compat.epicfight;

import com.waylays.arcanes.ArcanesOublies;
import fr.eclipse.magies.registry.GeminiItems;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import yesman.epicfight.api.animation.AnimationManager;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.capabilities.item.CapabilityItem;

import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** The blows of the weapons that came with the merged addon, for the client test: that Epic Fight has them, and how they look. Only loaded when Epic Fight is there. */
public final class EfWeapons {
    private static final Map<String, Supplier<? extends Item>> WEAPONS = Map.of("brise_ciel", GeminiItems.BRISE_CIEL, "selene", GeminiItems.SELENE);
    private static final Map<String, String> MOVES = Map.of("brise_ciel", "eclipse_magies:foudre/", "selene", "eclipse_magies:lune/");

    private EfWeapons() {}

    /** The blows {@code held} is fought with, as Epic Fight has them. */
    public static List<? extends AssetAccessor<? extends AttackAnimation>> blows(ServerPlayer player, ItemStack held) {
        PlayerPatch<?> patch = EpicFightCapabilities.getEntityPatch(player, PlayerPatch.class);
        CapabilityItem cap = EpicFightCapabilities.getItemStackCapability(held);
        return patch == null || cap == null ? null : cap.getAutoAttackMotion(patch);
    }

    public static void tour(BiConsumer<Integer, Consumer<Minecraft>> step, BiConsumer<Minecraft, Consumer<ServerPlayer>> server, BiConsumer<Minecraft, String> shot, Consumer<String> fail) {
        for (String name : new String[] {"brise_ciel", "selene"}) {
            step.accept(5, mc -> server.accept(mc, p -> {
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WEAPONS.get(name).get()));
                EpicFightCapabilities.getEntityPatch(p, PlayerPatch.class).toEpicFightMode(true);
            }));
            step.accept(25, mc -> {
                shot.accept(mc, "weapon_" + name + "_held");
                server.accept(mc, p -> {
                    var blows = blows(p, p.getMainHandItem());
                    ArcanesOublies.LOGGER.info("[SmokeTest] {}: a {}, its blows {}", name, EpicFightCapabilities.getItemStackCapability(p.getMainHandItem()).getWeaponCategory(), blows);
                    if (blows == null || blows.size() < 3 || blows.stream().anyMatch(b -> !String.valueOf(b.registryName()).startsWith(MOVES.get(name)))) {
                        fail.accept("Epic Fight does not fight with the blows of " + name + ": " + blows);
                    }
                });
            });
            for (int i = 0; i < 6; i++) {
                int n = i;
                step.accept(24, mc -> server.accept(mc, p -> {
                    var blows = blows(p, p.getMainHandItem());
                    if (blows != null && n < blows.size()) {
                        EpicFightCapabilities.getEntityPatch(p, PlayerPatch.class).playAnimationSynchronized(blows.get(n), 0);
                    }
                }));
                step.accept(7, mc -> shot.accept(mc, "weapon_" + name + "_" + n + "a"));
                step.accept(4, mc -> shot.accept(mc, "weapon_" + name + "_" + n + "b"));
            }
        }
        step.accept(20, mc -> server.accept(mc, p -> p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY)));
    }
}
