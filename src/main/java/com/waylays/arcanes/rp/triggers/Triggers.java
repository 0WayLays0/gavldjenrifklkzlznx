package com.waylays.arcanes.rp.triggers;

import com.waylays.arcanes.rp.OpCommands;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.rp.RpConfig;
import com.waylays.arcanes.rp.RpService;
import com.waylays.arcanes.rp.horror.HorrorService;
import com.waylays.arcanes.rp.screen.ScreenFilter;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Zone triggers, for game masters: an invisible box in the world; when a player walks into it, what was set for it
 * happens by itself, step by step (a sound behind them, their own music, a title on the screen, the fog, the lights out,
 * a whisper, a potion effect, a teleport, lightning, a door slamming, any command...), with pauses in between if wanted;
 * once only, once for each player, or every time; for whom, by day or by night, only when they are alone, by chance.
 *
 * <p>Most of it is set on a screen (the zones' list, a zone's page, a form for each step: see client/TriggerScreens),
 * opened with /arcanes declencheur or its key; the server checks everything the screen sends ({@link TriggerActions#sanitize},
 * {@link #saveZone}). The commands of the first version still work: /arcanes declencheur pos1|pos2 [x y z], creer &lt;nom&gt;,
 * action &lt;nom&gt; &lt;what&gt; ..., mode, actif, tester, reset, vider, supprimer, info, liste, moi, montrer, editer,
 * aide. Kept with the world; a world saved by the first version loads as it was ({@link TriggerZone#load}).
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public final class Triggers extends SavedData {
    public static final List<String> MODES = TriggerZone.MODES;
    /** The kinds of the first version's "/arcanes declencheur action" with a number of seconds after them. */
    private static final String[] TIMED = {"brouillard", "coupure", "sang", "peur", "tremblement", "flotter"};
    private static final String[] TEXTS = {"murmure", "narration", "commande"};
    /** The most zones there may be. */
    public static final int MAX_ZONES = 512;

    final Map<String, TriggerZone> zones = new LinkedHashMap<>();
    /** The music files the staff sent for the triggers, by the SHA-1 of their bytes (the files are in the world's folder). */
    final Map<String, TriggerNet.Track> music = new LinkedHashMap<>();

    // Not kept: the corners each game master picked, who is in which zone, what waits to happen, who sees the zones
    private static final Map<UUID, BlockPos> POS1 = new HashMap<>(), POS2 = new HashMap<>();
    private static final Map<String, Set<UUID>> INSIDE = new HashMap<>();
    private static final List<Pending> PENDING = new ArrayList<>();
    private static final Map<UUID, Long> SHOWING = new HashMap<>();
    /** The game masters who set the zones off themselves (even in creative), to try them. */
    private static final Set<UUID> TESTERS = new HashSet<>();

    /**
     * The rest of a zone's steps, waiting out a pause: from step {@code from}, at game time {@code at}. A saved zone is
     * looked up again by its name when the time comes (edited meanwhile: its new steps; deleted: nothing more); a zone
     * tried from the screen without being saved runs as it was sent.
     */
    private record Pending(TriggerZone zone, boolean saved, UUID player, int from, long at) {}

    public static Triggers get(MinecraftServer server) {
        return com.waylays.arcanes.rp.Legacy.data(server, "declencheurs", Triggers::new, Triggers::load);
    }

    // ---------------------------------------------------------------- kept with the world

    private static Triggers load(CompoundTag tag, HolderLookup.Provider registries) {
        Triggers t = new Triggers();
        for (Tag e : tag.getList("Zones", Tag.TAG_COMPOUND)) {
            TriggerZone zone = TriggerZone.load((CompoundTag) e);
            if (!zone.name.isEmpty()) {
                t.zones.put(zone.name, zone);
            }
        }
        for (Tag e : tag.getList("Music", Tag.TAG_COMPOUND)) {
            CompoundTag m = (CompoundTag) e;
            String hash = m.getString("Hash");
            if (hash.matches("[0-9a-f]{40}") && TriggerMusic.KINDS.contains(m.getString("Ext"))) {
                t.music.put(hash, new TriggerNet.Track(hash, m.getString("Title"), m.getString("Ext"), m.getInt("Size")));
            }
        }
        return t;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (TriggerZone zone : zones.values()) {
            list.add(zone.save());
        }
        tag.put("Zones", list);
        ListTag tracks = new ListTag();
        for (TriggerNet.Track tr : music.values()) {
            CompoundTag m = new CompoundTag();
            m.putString("Hash", tr.hash());
            m.putString("Title", tr.title());
            m.putString("Ext", tr.ext());
            m.putInt("Size", tr.size());
            tracks.add(m);
        }
        tag.put("Music", tracks);
        return tag;
    }

    /** The zone called {@code name}, or null. */
    @Nullable
    public TriggerZone zone(String name) {
        return zones.get(name);
    }

    public Collection<TriggerZone> zones() {
        return zones.values();
    }

    // ---------------------------------------------------------------- watching the zones

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        long now = server.overworld().getGameTime();
        Triggers t = get(server);
        if (!PENDING.isEmpty()) {
            List<Pending> due = new ArrayList<>();
            PENDING.removeIf(p -> {
                if (p.at <= now) {
                    due.add(p);
                    return true;
                }
                return false;
            });
            for (Pending p : due) {
                TriggerZone z = p.saved ? t.zones.get(p.zone.name) : p.zone;
                ServerPlayer pl = server.getPlayerList().getPlayer(p.player);
                if (z != null && pl != null) {
                    t.run(z, pl, p.from, now, p.saved);
                }
            }
        }
        if (now % 5 != 0) {
            return;
        }
        for (TriggerZone z : new ArrayList<>(t.zones.values())) {
            ServerLevel level = server.getLevel(z.dim);
            Set<UUID> inside = INSIDE.computeIfAbsent(z.name, k -> new HashSet<>());
            if (level == null || !z.enabled) {
                inside.clear();
                continue;
            }
            AABB box = z.box();
            Set<UUID> nowIn = new HashSet<>();
            for (ServerPlayer p : level.players()) {
                if (!counts(z, p) || !box.contains(p.position())) {
                    continue;
                }
                nowIn.add(p.getUUID());
                if (!inside.contains(p.getUUID())) {
                    t.fire(z, p, now, false);
                }
            }
            for (UUID gone : inside) {
                if (!nowIn.contains(gone)) {
                    ServerPlayer left = server.getPlayerList().getPlayer(gone);
                    if (left != null) {
                        TriggerMusic.left(left, z.name);
                    }
                }
            }
            inside.clear();
            inside.addAll(nowIn);
        }
        if (now % 20 == 0 && !SHOWING.isEmpty()) {
            show(server, t, now);
        }
    }

    /**
     * Whether {@code p} is one of those who set {@code z} off: never a spectator; "joueurs" (as in the first version)
     * nobody in creative, unless they asked to (/arcanes declencheur moi); "tous" anyone; "joueur" the one player named;
     * "staff" the game masters only (to try a zone without the players setting it off).
     */
    static boolean counts(TriggerZone z, ServerPlayer p) {
        if (p.isSpectator()) {
            return false;
        }
        return switch (z.who) {
            case "tous" -> true;
            case "joueur" -> !z.whoName.isEmpty() && p.getGameProfile().getName().equalsIgnoreCase(z.whoName);
            case "staff" -> allowed(p);
            default -> !p.isCreative() || TESTERS.contains(p.getUUID());
        };
    }

    /** Whether the zone's conditions let it go off for {@code p} now: the time of day, being alone, its chance. */
    private static boolean conditions(TriggerZone z, ServerPlayer p) {
        if (!z.when.equals("toujours")) {
            long time = p.serverLevel().getDayTime() % 24000;
            boolean day = time < 12000;
            if (z.when.equals("jour") != day) {
                return false;
            }
        }
        if (z.alone > 0) {
            double r2 = (double) z.alone * z.alone;
            for (ServerPlayer other : p.serverLevel().players()) {
                if (other != p && !other.isSpectator() && !other.isCreative() && other.distanceToSqr(p) <= r2) {
                    return false;
                }
            }
        }
        return z.chance >= 100 || p.getRandom().nextInt(100) < z.chance;
    }

    /** {@code p} walked into {@code z}: what is set for it happens, if its mode and conditions let it (always, when tried). */
    private void fire(TriggerZone z, ServerPlayer p, long now, boolean test) {
        if (!test) {
            if (!conditions(z, p)) {
                return;
            }
            switch (z.mode) {
                case "chaque_joueur" -> {
                    if (!z.firedFor.add(p.getUUID())) {
                        return;
                    }
                }
                case "toujours" -> {
                    Long last = z.last.get(p.getUUID());
                    if (last != null && now - last < z.every * 20L) {
                        return;
                    }
                    z.last.put(p.getUUID(), now);
                }
                default -> {
                    if (z.fired) {
                        return;
                    }
                    z.fired = true;
                }
            }
            setDirty();
        }
        run(z, p, 0, now, true);
        if (z.notify) {
            // The game masters see it go off, above their hotbar
            Component note = Component.translatable("event.arcanes_oublies.trigger.fired", z.name, p.getGameProfile().getName()).withStyle(ChatFormatting.GOLD);
            for (ServerPlayer gm : p.server.getPlayerList().getPlayers()) {
                if (allowed(gm)) {
                    gm.displayClientMessage(note, true);
                }
            }
        }
    }

    /** Does the zone's steps from {@code from} on, until a pause (the rest waits for it). */
    private void run(TriggerZone z, ServerPlayer p, int from, long now, boolean saved) {
        for (int i = from; i < z.actions.size(); i++) {
            TriggerAction a = z.actions.get(i);
            int wait = TriggerActions.waitTicks(a);
            if (wait > 0) {
                PENDING.add(new Pending(z, saved, p.getUUID(), i + 1, now + wait));
                return;
            }
            try {
                act(z, p, a);
            } catch (RuntimeException e) {
                ArcanesOublies.LOGGER.warn("Trigger {}: step {} ({}) failed: {}", z.name, i + 1, a, e.toString());
            }
        }
    }

    // ---------------------------------------------------------------- what each step does

    /** Who a step is done to: the one who set it off, everyone in the zone, the players around them, or everyone in that world. */
    static List<ServerPlayer> who(TriggerZone z, ServerPlayer p, TriggerAction a) {
        return switch (a.get("cible")) {
            case "zone" -> {
                ServerLevel level = p.server.getLevel(z.dim);
                List<ServerPlayer> in = new ArrayList<>();
                if (level != null) {
                    AABB box = z.box();
                    for (ServerPlayer o : level.players()) {
                        if (!o.isSpectator() && box.contains(o.position())) {
                            in.add(o);
                        }
                    }
                }
                if (!in.contains(p)) {
                    in.add(p);
                }
                yield in;
            }
            case "proches" -> {
                double r = Math.max(1, a.number("rayon", 16));
                List<ServerPlayer> near = new ArrayList<>();
                for (ServerPlayer o : p.serverLevel().players()) {
                    if (!o.isSpectator() && o.distanceToSqr(p) <= r * r) {
                        near.add(o);
                    }
                }
                yield near;
            }
            case "tous" -> new ArrayList<>(p.serverLevel().players());
            default -> List.of(p);
        };
    }

    private static ChatFormatting colour(String word) {
        return switch (word) {
            case "gris" -> ChatFormatting.GRAY;
            case "or" -> ChatFormatting.GOLD;
            case "jaune" -> ChatFormatting.YELLOW;
            case "rouge" -> ChatFormatting.RED;
            case "rouge_fonce" -> ChatFormatting.DARK_RED;
            case "aqua" -> ChatFormatting.AQUA;
            case "violet" -> ChatFormatting.LIGHT_PURPLE;
            case "vert" -> ChatFormatting.GREEN;
            default -> ChatFormatting.WHITE;
        };
    }

    private static int seconds(TriggerAction a, String key, double fallback) {
        return (int) Math.round(Math.max(0, a.number(key, fallback)) * 20);
    }

    /** Where a step done "somewhere" happens: at the player, in the zone's middle, or at the position set. */
    @Nullable
    private static Vec3 place(TriggerZone z, ServerPlayer p, TriggerAction a) {
        return switch (a.get("lieu")) {
            case "zone" -> z.box().getCenter();
            case "position" -> {
                BlockPos at = TriggerActions.pos(a.get("position"));
                yield at == null ? null : Vec3.atBottomCenterOf(at);
            }
            default -> p.position();
        };
    }

    static void act(TriggerZone z, ServerPlayer p, TriggerAction a) {
        MinecraftServer server = p.server;
        ServerLevel level = p.serverLevel();
        switch (a.kind) {
            case "musique" -> {
                if (!TriggerMusic.play(z, who(z, p, a), a)) {
                    ArcanesOublies.LOGGER.warn("Trigger {}: its music {} is not on the server", z.name, a.get("piste"));
                }
            }
            case "musique_stop" -> TriggerMusic.stop(who(z, p, a), seconds(a, "fondu", 2));
            case "son_jeu" -> {
                ResourceLocation id = ResourceLocation.tryParse(a.get("son_jeu"));
                SoundEvent sound = id == null ? null : BuiltInRegistries.SOUND_EVENT.get(id);
                if (sound == null) {
                    return;
                }
                float volume = (float) (a.number("volume_son", 100) / 100), pitch = (float) (a.number("hauteur", 100) / 100);
                switch (a.get("lieu_son")) {
                    case "monde" -> level.playSound(null, p.getX(), p.getY(), p.getZ(), sound, SoundSource.AMBIENT, volume, pitch);
                    case "zone" -> {
                        Vec3 c = z.box().getCenter();
                        ServerLevel zl = server.getLevel(z.dim);
                        (zl == null ? level : zl).playSound(null, c.x, c.y, c.z, sound, SoundSource.AMBIENT, volume, pitch);
                    }
                    default -> p.playNotifySound(sound, SoundSource.AMBIENT, volume, pitch);
                }
            }
            case "son" -> HorrorService.sound(who(z, p, a), a.get("son"), null);
            case "titre" -> {
                ChatFormatting c = colour(a.get("couleur"));
                Component title = Component.literal(a.get("titre")).withStyle(c);
                String sub = a.get("sous_titre");
                for (ServerPlayer o : who(z, p, a)) {
                    o.connection.send(new ClientboundSetTitlesAnimationPacket(seconds(a, "entree", .5), Math.max(10, seconds(a, "tenue", 3)),
                            seconds(a, "sortie", 1)));
                    if (!sub.isBlank()) {
                        o.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(sub).withStyle(c)));
                    }
                    o.connection.send(new ClientboundSetTitleTextPacket(title));
                }
            }
            case "barre" -> {
                Component line = Component.literal(a.get("texte")).withStyle(colour(a.get("couleur")));
                for (ServerPlayer o : who(z, p, a)) {
                    o.displayClientMessage(line, true);
                }
            }
            case "chat" -> {
                MutableComponent line = Component.literal(a.get("texte")).withStyle(colour(a.get("couleur")));
                if (a.flag("italique")) {
                    line = line.withStyle(ChatFormatting.ITALIC);
                }
                for (ServerPlayer o : who(z, p, a)) {
                    o.sendSystemMessage(line);
                }
            }
            case "narration" -> {
                String text = a.get("texte");
                List<ServerPlayer> to = who(z, p, a);
                HorrorService.show(to, "narration", 80 + Math.min(500, text.length() * 4), text, null);
                if (a.flag("dans_chat")) {
                    for (ServerPlayer o : to) {
                        o.sendSystemMessage(Component.literal("✦ " + text).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
                    }
                }
            }
            case "murmure" -> {
                String text = a.get("texte");
                HorrorService.show(who(z, p, a), "murmure", 60 + Math.min(400, text.length() * 3), text, null);
            }
            case "ecran" -> {
                List<ServerPlayer> to = who(z, p, a);
                ScreenFilter.Look look = ScreenFilter.Look.byId(a.get("filtre"));
                if (look == null) {
                    ScreenFilter.clear(to);
                } else {
                    int rgb = look == ScreenFilter.Look.COULEUR ? Math.max(0, ScreenFilter.parseRgb(a.get("rgb"))) : 0;
                    ScreenFilter.set(to, look, rgb, (int) a.number("force", 100), (int) Math.round(a.number("duree_ecran", 30)));
                }
            }
            case "brouillard", "coupure", "sang", "peur", "tremblement" -> HorrorService.show(who(z, p, a), a.kind, seconds(a, "duree", 8), "", null);
            case "flotter" -> HorrorService.levitate(who(z, p, a), seconds(a, "duree", 6));
            case "vertige" -> HorrorService.dizzy(who(z, p, a), seconds(a, "duree", 10));
            case "yeux" -> HorrorService.show(who(z, p, a), "yeux", RpService.EYES_TICKS, "", null);
            case "stop_effets" -> {
                List<ServerPlayer> to = who(z, p, a);
                HorrorService.stop(to);
                ScreenFilter.clear(to);
            }
            case "effet" -> {
                ResourceLocation id = ResourceLocation.tryParse(a.get("effet"));
                if (id == null) {
                    return;
                }
                Holder<MobEffect> effect = BuiltInRegistries.MOB_EFFECT.getHolder(ResourceKey.create(Registries.MOB_EFFECT, id)).orElse(null);
                if (effect == null) {
                    return;
                }
                int ticks = Math.max(20, seconds(a, "duree", 10));
                int amp = Math.max(0, (int) a.number("niveau", 1) - 1);
                for (ServerPlayer o : who(z, p, a)) {
                    // No particles from an effect given from a screen: its icon only
                    o.addEffect(new MobEffectInstance(effect, ticks, amp, false, false, true));
                }
            }
            case "teleporter" -> {
                BlockPos at = TriggerActions.pos(a.get("position"));
                ServerLevel to = server.getLevel(z.dim);
                if (at == null || to == null) {
                    return;
                }
                for (ServerPlayer o : who(z, p, a)) {
                    o.teleportTo(to, at.getX() + .5, at.getY(), at.getZ() + .5, o.getYRot(), o.getXRot());
                }
            }
            case "objet" -> {
                ResourceLocation id = ResourceLocation.tryParse(a.get("objet"));
                Item item = id == null ? Items.AIR : BuiltInRegistries.ITEM.get(id);
                if (item == Items.AIR) {
                    return;
                }
                int count = Math.max(1, Math.min(64, (int) a.number("nombre", 1)));
                for (ServerPlayer o : who(z, p, a)) {
                    ItemStack stack = new ItemStack(item, Math.min(count, item.getDefaultMaxStackSize()));
                    if (!o.getInventory().add(stack)) {
                        o.drop(stack, false);
                    }
                }
            }
            case "eclair" -> {
                Vec3 at = place(z, p, a);
                LightningBolt bolt = at == null ? null : EntityType.LIGHTNING_BOLT.create(level);
                if (bolt != null) {
                    bolt.moveTo(at);
                    bolt.setVisualOnly(a.flag("visuel"));
                    level.addFreshEntity(bolt);
                }
            }
            case "particules" -> {
                Vec3 at = place(z, p, a);
                ResourceLocation id = ResourceLocation.tryParse(a.get("particule"));
                ParticleType<?> type = id == null ? null : BuiltInRegistries.PARTICLE_TYPE.get(id);
                if (at != null && type instanceof SimpleParticleType simple) {
                    double spread = a.number("etendue", 1);
                    level.sendParticles(simple, at.x, at.y + 1, at.z, Math.max(1, Math.min(500, (int) a.number("nombre", 40))), spread, spread, spread,
                            a.number("vitesse", .05));
                }
            }
            case "heure" -> {
                Integer time = TriggerActions.TIMES.get(a.get("moment"));
                if (time != null) {
                    for (ServerLevel l : server.getAllLevels()) {
                        long day = l.getDayTime() - l.getDayTime() % 24000;
                        l.setDayTime(day + time);
                    }
                }
            }
            case "meteo" -> {
                int ticks = Math.max(200, seconds(a, "duree_meteo", 300));
                switch (a.get("temps")) {
                    case "clair" -> server.overworld().setWeatherParameters(ticks, 0, false, false);
                    case "orage" -> server.overworld().setWeatherParameters(0, ticks, true, true);
                    default -> server.overworld().setWeatherParameters(0, ticks, true, false);
                }
            }
            case "bloc" -> block(server.getLevel(z.dim), TriggerActions.pos(a.get("position")), a.get("faire"));
            // With Époque RP: its power cuts, flashlights and phones, through its commands
            case "panne" -> epoque(p, z.box().getCenter(), "panne " + (a.flag("clignote") ? "clignote " : "") + (int) a.number("rayon_panne", 24) + " "
                    + (int) a.number("duree", 60));
            case "lampe" -> {
                for (ServerPlayer o : who(z, p, a)) {
                    epoque(o, o.position(), "epoquerp lampe_casser " + o.getGameProfile().getName());
                }
            }
            case "sms" -> {
                String from = a.get("de").replace(' ', '_'), text = a.get("texte");
                if (!text.isBlank()) {
                    for (ServerPlayer o : who(z, p, a)) {
                        epoque(o, o.position(), "epoquerp sms " + o.getGameProfile().getName() + " " + (from.isBlank() ? "inconnu" : from) + " " + text);
                    }
                }
            }
            case "commande" -> {
                String command = a.get("commande");
                if (command.isBlank()) {
                    return;
                }
                for (ServerPlayer o : who(z, p, a)) {
                    CommandSourceStack src = server.createCommandSourceStack().withEntity(o).withPosition(o.position())
                            .withRotation(o.getRotationVector()).withLevel(o.serverLevel()).withPermission(2).withSuppressedOutput();
                    server.getCommands().performPrefixedCommand(src, OpCommands.current(server, command).replace("{joueur}", o.getGameProfile().getName()));
                }
            }
            default -> {
                // "attendre" is handled by run(); an unknown kind does nothing
            }
        }
    }

    /**
     * A block at {@code pos}: a door, trapdoor or gate opened or shut, a lamp, candle or campfire lit or put out, a lever
     * pulled; or ("courant") a block of redstone put there or taken away, to power a contraption: only where there is
     * nothing or that redstone block already, so that a step never breaks a block of the map.
     */
    private static void block(@Nullable ServerLevel level, @Nullable BlockPos pos, String what) {
        if (level == null || pos == null || !level.isLoaded(pos)) {
            return;
        }
        BlockState state = level.getBlockState(pos);
        switch (what) {
            case "courant_on" -> {
                if (state.isAir() || state.is(Blocks.REDSTONE_BLOCK)) {
                    level.setBlockAndUpdate(pos, Blocks.REDSTONE_BLOCK.defaultBlockState());
                }
                return;
            }
            case "courant_off" -> {
                if (state.is(Blocks.REDSTONE_BLOCK)) {
                    level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                }
                return;
            }
            default -> {
            }
        }
        BooleanProperty prop = state.hasProperty(BlockStateProperties.OPEN) ? BlockStateProperties.OPEN
                : state.hasProperty(BlockStateProperties.LIT) ? BlockStateProperties.LIT
                : state.hasProperty(BlockStateProperties.POWERED) ? BlockStateProperties.POWERED : null;
        if (prop == null) {
            return;
        }
        boolean on = switch (what) {
            case "on" -> true;
            case "off" -> false;
            default -> !state.getValue(prop);
        };
        if (state.getBlock() instanceof DoorBlock door) {
            door.setOpen(null, level, state, pos, on);
            return;
        }
        level.setBlock(pos, state.setValue(prop, on), 3);
        level.updateNeighborsAt(pos, state.getBlock());
        if (prop == BlockStateProperties.OPEN) {
            level.levelEvent(null, on ? 1007 : 1013, pos, 0);
        }
    }

    /** Runs one of Époque RP's commands at {@code at}, if that mod is there (nothing otherwise). */
    private static void epoque(ServerPlayer p, Vec3 at, String command) {
        MinecraftServer server = p.server;
        if (server.getCommands().getDispatcher().getRoot().getChild(command.substring(0, command.indexOf(' '))) == null) {
            return;
        }
        CommandSourceStack src = server.createCommandSourceStack().withPosition(at).withLevel(p.serverLevel()).withPermission(4).withSuppressedOutput();
        server.getCommands().performPrefixedCommand(src, command);
    }

    // ---------------------------------------------------------------- the zones drawn for the game masters

    /**
     * The zones shown to the game masters who asked to see them: once a second, one small packet with the boxes of the
     * zones within {@link #SHOW_RANGE} blocks (their names too, for the game master's corner of the screen), which their
     * game draws as lines (red, yellow if off) and forgets after two seconds without news. When the time is up, an empty
     * list wipes them at once.
     */
    private static void show(MinecraftServer server, Triggers t, long now) {
        SHOWING.entrySet().removeIf(e -> {
            ServerPlayer gm = server.getPlayerList().getPlayer(e.getKey());
            if (gm == null) {
                return true;
            }
            if (e.getValue() < now) {
                PacketDistributor.sendToPlayer(gm, new Outlines(List.of()));
                return true;
            }
            return false;
        });
        for (UUID id : SHOWING.keySet()) {
            ServerPlayer gm = server.getPlayerList().getPlayer(id);
            if (gm != null) {
                PacketDistributor.sendToPlayer(gm, new Outlines(outlinesFor(t, gm)));
            }
        }
    }

    /** Starts (or stops, with 0) showing the zones to {@code gm} for {@code seconds}. */
    static void showZones(ServerPlayer gm, int seconds) {
        if (seconds <= 0) {
            SHOWING.remove(gm.getUUID());
            PacketDistributor.sendToPlayer(gm, new Outlines(List.of()));
        } else {
            SHOWING.put(gm.getUUID(), gm.level().getGameTime() + seconds * 20L);
            PacketDistributor.sendToPlayer(gm, new Outlines(outlinesFor(get(gm.server), gm)));
        }
    }

    /** How far from a game master the zones shown to them may be, and how many at most. */
    static final int SHOW_RANGE = 96, SHOW_MAX = 256;

    /** The zones within {@link #SHOW_RANGE} blocks of {@code gm}, in their world, the nearest first. */
    public static List<Outline> outlinesFor(Triggers t, ServerPlayer gm) {
        List<TriggerZone> near = new ArrayList<>();
        for (TriggerZone z : t.zones.values()) {
            if (z.dim.equals(gm.level().dimension()) && z.center().distSqr(gm.blockPosition()) <= SHOW_RANGE * SHOW_RANGE) {
                near.add(z);
            }
        }
        near.sort(java.util.Comparator.comparingDouble(z -> z.center().distSqr(gm.blockPosition())));
        List<Outline> out = new ArrayList<>();
        for (TriggerZone z : near.subList(0, Math.min(SHOW_MAX, near.size()))) {
            AABB b = z.box();
            out.add(new Outline(b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ, z.enabled, z.name, z.mode, z.actions.size(), z.spent()));
        }
        return out;
    }

    /** One zone's box as the game master's game draws it, whether it is on, and what the corner of their screen says of it. */
    public record Outline(double minX, double minY, double minZ, double maxX, double maxY, double maxZ, boolean on, String name, String mode,
                          int steps, boolean spent) {}

    /** The zones to draw for a game master (an empty list: none any more). */
    public record Outlines(List<Outline> boxes) implements CustomPacketPayload {
        public static final Type<Outlines> TYPE = new Type<>(ArcanesOublies.id("trigger_outlines"));
        public static final StreamCodec<FriendlyByteBuf, Outlines> CODEC = CustomPacketPayload.codec((p, b) -> {
            int n = Math.min(SHOW_MAX, p.boxes.size());
            b.writeVarInt(n);
            for (int i = 0; i < n; i++) {
                Outline o = p.boxes.get(i);
                b.writeDouble(o.minX());
                b.writeDouble(o.minY());
                b.writeDouble(o.minZ());
                b.writeDouble(o.maxX());
                b.writeDouble(o.maxY());
                b.writeDouble(o.maxZ());
                b.writeBoolean(o.on());
                b.writeUtf(o.name(), TriggerZone.NAME_MAX);
                b.writeUtf(o.mode(), 16);
                b.writeVarInt(o.steps());
                b.writeBoolean(o.spent());
            }
        }, b -> {
            int n = Math.min(SHOW_MAX, b.readVarInt());
            List<Outline> boxes = new ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                boxes.add(new Outline(b.readDouble(), b.readDouble(), b.readDouble(), b.readDouble(), b.readDouble(), b.readDouble(), b.readBoolean(),
                        b.readUtf(TriggerZone.NAME_MAX), b.readUtf(16), b.readVarInt(), b.readBoolean()));
            }
            return new Outlines(boxes);
        });

        @Override
        public Type<Outlines> type() {
            return TYPE;
        }
    }

    public static void payloads(PayloadRegistrar r) {
        r.playToClient(Outlines.TYPE, Outlines.CODEC, (p, c) -> com.waylays.arcanes.rp.triggers.client.ZoneOutlines.set(p));
        TriggerNet.register(r);
    }

    // ---------------------------------------------------------------- the screen's requests

    /** Whether {@code p} may set the triggers: the permission of /arcanes declencheur (that of /arcanes horreur). */
    public static boolean allowed(ServerPlayer p) {
        return p.hasPermissions(RpConfig.get(RpConfig.HORROR_PERMISSION, 2));
    }

    /** A word for the game master's screen (the key under the triggers' prefix). */
    static void notice(ServerPlayer p, String key, String arg, boolean ok) {
        PacketDistributor.sendToPlayer(p, new TriggerNet.Notice(TriggerActions.P + key, arg, ok));
    }

    /** The zones in short and the music files, to open the list ({@code open}) or bring an open screen up to date. */
    static void sendState(ServerPlayer p, boolean open) {
        Triggers t = get(p.server);
        List<TriggerNet.Summary> list = new ArrayList<>();
        for (TriggerZone z : t.zones.values()) {
            list.add(TriggerNet.Summary.of(z));
        }
        PacketDistributor.sendToPlayer(p, new TriggerNet.State(list, new ArrayList<>(t.music.values()), open, SHOWING.containsKey(p.getUUID()),
                TESTERS.contains(p.getUUID())));
    }

    /** Opens the triggers' screen for {@code p} on the list, or on the page of the zone {@code zone}. */
    public static void open(ServerPlayer p, @Nullable String zone) {
        if (zone == null) {
            sendState(p, true);
            return;
        }
        TriggerZone z = get(p.server).zones.get(zone);
        if (z != null) {
            sendState(p, false);
            PacketDistributor.sendToPlayer(p, new TriggerNet.Detail(z));
        }
    }

    static void ask(ServerPlayer p, TriggerNet.Ask m) {
        if (!allowed(p)) {
            notice(p, "notice.refused", "", false);
            return;
        }
        if (m.zone().isEmpty()) {
            sendState(p, true);
            return;
        }
        TriggerZone z = get(p.server).zones.get(m.zone());
        if (z == null) {
            notice(p, "notice.unknown", m.zone(), false);
            sendState(p, false);
        } else {
            PacketDistributor.sendToPlayer(p, new TriggerNet.Detail(z));
        }
    }

    /** A zone as the game master set it on the screen: checked setting by setting, then kept (replacing the one it was). */
    public static void saveZone(ServerPlayer p, TriggerNet.Save m) {
        if (!allowed(p)) {
            notice(p, "notice.refused", "", false);
            return;
        }
        Triggers t = get(p.server);
        TriggerZone in = m.zone();
        String name = TriggerZone.cleanName(in.name);
        String original = m.original();
        TriggerZone old = original.isEmpty() ? null : t.zones.get(original);
        if (name.isEmpty()) {
            notice(p, "notice.bad_name", "", false);
            return;
        }
        if (!name.equals(original) && t.zones.containsKey(name)) {
            notice(p, "notice.name_taken", name, false);
            return;
        }
        if (old == null && t.zones.size() >= MAX_ZONES) {
            notice(p, "notice.too_many", String.valueOf(MAX_ZONES), false);
            return;
        }
        if (p.server.getLevel(in.dim) == null) {
            notice(p, "notice.bad_world", in.dim.location().toString(), false);
            return;
        }
        TriggerZone z = clean(in, name);
        int[] size = z.size();
        if (size[0] > TriggerZone.MAX_SIDE || size[1] > TriggerZone.MAX_SIDE || size[2] > TriggerZone.MAX_SIDE) {
            notice(p, "notice.too_big", String.valueOf(TriggerZone.MAX_SIDE), false);
            return;
        }
        if (old != null) {
            z.keepHistory(old);
            if (!original.equals(name)) {
                t.zones.remove(original);
                INSIDE.remove(original);
            }
        }
        t.zones.put(name, z);
        t.setDirty();
        notice(p, "notice.saved", name, true);
        sendState(p, false);
        PacketDistributor.sendToPlayer(p, new TriggerNet.Detail(z));
    }

    /** A zone sent by a screen, as it may be kept: every setting within what the screen offers, every step checked. */
    static TriggerZone clean(TriggerZone in, String name) {
        TriggerZone z = new TriggerZone();
        z.name = name;
        z.dim = in.dim;
        z.corners(in.min, in.max);
        z.mode = TriggerZone.MODES.contains(in.mode) ? in.mode : "une_fois";
        z.every = Math.max(0, Math.min(TriggerZone.MAX_COOLDOWN, in.every));
        z.enabled = in.enabled;
        z.who = TriggerZone.WHO.contains(in.who) ? in.who : "joueurs";
        z.whoName = in.whoName.replaceAll("[^A-Za-z0-9_]", "");
        if (z.whoName.length() > 16) {
            z.whoName = z.whoName.substring(0, 16);
        }
        z.when = TriggerZone.WHEN.contains(in.when) ? in.when : "toujours";
        z.alone = Math.max(0, Math.min(TriggerZone.MAX_ALONE, in.alone));
        z.chance = Math.max(0, Math.min(100, in.chance));
        z.notify = in.notify;
        for (TriggerAction a : in.actions) {
            if (z.actions.size() >= TriggerZone.MAX_ACTIONS) {
                break;
            }
            TriggerAction ok = TriggerActions.sanitize(a);
            if (ok != null) {
                z.actions.add(ok);
            }
        }
        return z;
    }

    /** A small order from the screen on a zone, or on the triggers as a whole. */
    static void op(ServerPlayer p, TriggerNet.Op m) {
        if (!allowed(p)) {
            notice(p, "notice.refused", "", false);
            return;
        }
        Triggers t = get(p.server);
        long now = p.server.overworld().getGameTime();
        switch (m.op()) {
            case "create" -> {
                if (t.zones.size() >= MAX_ZONES) {
                    notice(p, "notice.too_many", String.valueOf(MAX_ZONES), false);
                    return;
                }
                TriggerZone z = new TriggerZone();
                z.name = unique(t, "zone");
                z.dim = p.level().dimension();
                BlockPos at = p.blockPosition();
                z.corners(at.offset(-2, 0, -2), at.offset(2, 2, 2));
                t.zones.put(z.name, z);
                t.setDirty();
                showZones(p, 600);
                notice(p, "notice.created", z.name, true);
                sendState(p, false);
                PacketDistributor.sendToPlayer(p, new TriggerNet.Detail(z));
                return;
            }
            case "show" -> {
                showZones(p, Math.max(0, Math.min(3600, m.arg())));
                sendState(p, false);
                return;
            }
            case "me" -> {
                if (!TESTERS.add(p.getUUID())) {
                    TESTERS.remove(p.getUUID());
                }
                INSIDE.values().forEach(set -> set.remove(p.getUUID()));
                notice(p, TESTERS.contains(p.getUUID()) ? "notice.me_on" : "notice.me_off", "", true);
                sendState(p, false);
                return;
            }
            case "stopall" -> {
                PENDING.clear();
                List<ServerPlayer> everyone = p.server.getPlayerList().getPlayers();
                HorrorService.stop(everyone);
                TriggerMusic.stop(everyone, 20);
                notice(p, "notice.stopped", "", true);
                return;
            }
            case "music_delete" -> {
                String hash = m.zone();
                for (TriggerZone z : t.zones.values()) {
                    for (TriggerAction a : z.actions) {
                        if (a.kind.equals("musique") && a.get("piste").equals(hash)) {
                            notice(p, "notice.music_in_use", z.name, false);
                            return;
                        }
                    }
                }
                TriggerMusic.delete(p.server, hash);
                notice(p, "notice.music_deleted", "", true);
                sendState(p, false);
                return;
            }
            default -> {
            }
        }
        TriggerZone z = t.zones.get(m.zone());
        if (z == null) {
            notice(p, "notice.unknown", m.zone(), false);
            sendState(p, false);
            return;
        }
        switch (m.op()) {
            case "toggle" -> {
                z.enabled = !z.enabled;
                INSIDE.remove(z.name);
                notice(p, z.enabled ? "notice.on" : "notice.off", z.name, true);
            }
            case "duplicate" -> {
                if (t.zones.size() >= MAX_ZONES) {
                    notice(p, "notice.too_many", String.valueOf(MAX_ZONES), false);
                    return;
                }
                TriggerZone copy = z.copy();
                copy.name = unique(t, z.name);
                t.zones.put(copy.name, copy);
                notice(p, "notice.duplicated", copy.name, true);
            }
            case "delete" -> {
                t.zones.remove(z.name);
                INSIDE.remove(z.name);
                notice(p, "notice.deleted", z.name, true);
            }
            case "teleport" -> {
                ServerLevel level = p.server.getLevel(z.dim);
                if (level != null) {
                    Vec3 c = z.box().getCenter();
                    p.teleportTo(level, c.x, z.min.getY(), c.z, p.getYRot(), p.getXRot());
                }
            }
            case "reset" -> {
                z.rearm();
                INSIDE.remove(z.name);
                notice(p, "notice.rearmed", z.name, true);
            }
            case "test" -> {
                t.fire(z, p, now, true);
                notice(p, "notice.tested", z.name, true);
            }
            default -> {
                return;
            }
        }
        t.setDirty();
        sendState(p, false);
    }

    /** A name not taken yet: {@code base}, else base_2, base_3... */
    static String unique(Triggers t, String base) {
        String b = TriggerZone.cleanName(base);
        if (b.isEmpty()) {
            b = "zone";
        }
        if (!t.zones.containsKey(b) && !b.equals("zone")) {
            return b;
        }
        String root = b.replaceAll("_\\d+$", "");
        for (int i = 2; ; i++) {
            String suffix = "_" + i;
            String name = (root.length() + suffix.length() > TriggerZone.NAME_MAX ? root.substring(0, TriggerZone.NAME_MAX - suffix.length()) : root) + suffix;
            if (!t.zones.containsKey(name)) {
                return name;
            }
        }
    }

    /** A zone's steps as set on the screen (saved or not), tried at once on the one who asks: all of them, or one. */
    static void test(ServerPlayer p, TriggerNet.Test m) {
        if (!allowed(p)) {
            notice(p, "notice.refused", "", false);
            return;
        }
        TriggerZone z = clean(m.zone(), TriggerZone.cleanName(m.zone().name).isEmpty() ? "essai" : TriggerZone.cleanName(m.zone().name));
        if (p.server.getLevel(z.dim) == null) {
            z.dim = p.level().dimension();
        }
        Triggers t = get(p.server);
        long now = p.server.overworld().getGameTime();
        if (m.only() >= 0) {
            if (m.only() < z.actions.size()) {
                TriggerAction a = z.actions.get(m.only());
                if (TriggerActions.waitTicks(a) == 0) {
                    act(z, p, a);
                }
            }
        } else {
            t.run(z, p, 0, now, false);
        }
        notice(p, "notice.tried", z.name, true);
    }

    // ---------------------------------------------------------------- for the tests

    /** For the tests: a zone from {@code min} to {@code max} doing {@code action} (written the first version's way) each time anyone walks in. */
    public static void putForTest(ServerLevel level, String name, BlockPos min, BlockPos max, String action) {
        TriggerZone z = new TriggerZone();
        z.name = name;
        z.dim = level.dimension();
        z.corners(min, max);
        z.mode = "toujours";
        TriggerAction a = TriggerActions.fromLegacy(action);
        if (a != null) {
            z.actions.add(a);
        }
        putForTest(level, z);
    }

    /** For the tests: keeps {@code z} as it is. */
    public static void putForTest(ServerLevel level, TriggerZone z) {
        get(level.getServer()).zones.put(z.name, z);
        INSIDE.remove(z.name);
    }

    /** For the tests: what the server's watch does for one player now (walking into a zone sets it off). */
    public static void watchForTest(ServerPlayer p) {
        Triggers t = get(p.server);
        long now = p.server.overworld().getGameTime();
        for (TriggerZone z : new ArrayList<>(t.zones.values())) {
            if (!z.enabled || !z.dim.equals(p.level().dimension()) || !counts(z, p)) {
                continue;
            }
            Set<UUID> inside = INSIDE.computeIfAbsent(z.name, k -> new HashSet<>());
            if (z.box().contains(p.position()) && inside.add(p.getUUID())) {
                t.fire(z, p, now, false);
            }
        }
    }

    /** For the tests: as if {@code p} walked out of every zone (they may set them off again). */
    public static void leaveForTest(ServerPlayer p) {
        INSIDE.values().forEach(set -> set.remove(p.getUUID()));
    }

    public static void removeForTest(MinecraftServer server, String name) {
        get(server).zones.remove(name);
        INSIDE.remove(name);
    }

    /** For the tests: a world's save read back (the first version's save included). */
    public static Triggers loadForTest(CompoundTag tag, HolderLookup.Provider registries) {
        return load(tag, registries);
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        POS1.clear();
        POS2.clear();
        TESTERS.clear();
        INSIDE.clear();
        PENDING.clear();
        SHOWING.clear();
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        SHOWING.remove(id);
        PENDING.removeIf(p -> p.player.equals(id));
    }

    // ---------------------------------------------------------------- /arcanes declencheur

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    private static ArgumentBuilder<CommandSourceStack, ?> named() {
        return Commands.argument("nom", StringArgumentType.word()).suggests((c, b) ->
                SharedSuggestionProvider.suggest(get(c.getSource().getServer()).zones.keySet(), b));
    }

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("declencheur")
                .requires(s -> s.hasPermission(RpConfig.get(RpConfig.HORROR_PERMISSION, 2)))
                .executes(c -> {
                    // With no word after it: the screen, for a player; the help, for the console
                    if (c.getSource().getPlayer() != null) {
                        open(c.getSource().getPlayer(), null);
                        return 1;
                    }
                    return help(c);
                });
        root.then(Commands.literal("aide").executes(Triggers::help));
        root.then(Commands.literal("editer").then(named().executes(c -> {
            ServerPlayer gm = c.getSource().getPlayerOrException();
            String name = StringArgumentType.getString(c, "nom");
            if (get(gm.server).zones.get(name) == null) {
                c.getSource().sendFailure(Component.translatable("event.arcanes_oublies.trigger.unknown", name));
                return 0;
            }
            open(gm, name);
            return 1;
        })));
        root.then(corner("pos1", POS1)).then(corner("pos2", POS2));
        root.then(Commands.literal("creer").then(named().executes(Triggers::create)));
        root.then(Commands.literal("supprimer").then(named().executes(c -> edit(c, (t, z) -> {
            t.zones.remove(z.name);
            INSIDE.remove(z.name);
            return "event.arcanes_oublies.trigger.deleted";
        }))));
        root.then(Commands.literal("vider").then(named().executes(c -> edit(c, (t, z) -> {
            z.actions.clear();
            return "event.arcanes_oublies.trigger.cleared";
        }))));
        root.then(Commands.literal("reset").then(named().executes(c -> edit(c, (t, z) -> {
            z.rearm();
            return "event.arcanes_oublies.trigger.reset";
        }))));
        root.then(Commands.literal("actif").then(named().then(Commands.argument("oui", BoolArgumentType.bool()).executes(c -> edit(c, (t, z) -> {
            z.enabled = BoolArgumentType.getBool(c, "oui");
            return z.enabled ? "event.arcanes_oublies.trigger.on" : "event.arcanes_oublies.trigger.off";
        })))));
        LiteralArgumentBuilder<CommandSourceStack> mode = Commands.literal("mode");
        ArgumentBuilder<CommandSourceStack, ?> modeNamed = named();
        for (String m : MODES) {
            ArgumentBuilder<CommandSourceStack, ?> lit = Commands.literal(m).executes(c -> setMode(c, m, 0));
            if (m.equals("toujours")) {
                lit.then(Commands.argument("secondes", IntegerArgumentType.integer(0, 86400))
                        .executes(c -> setMode(c, m, IntegerArgumentType.getInteger(c, "secondes"))));
            }
            modeNamed.then(lit);
        }
        root.then(mode.then(modeNamed));
        root.then(Commands.literal("action").then(actions(named())));
        root.then(Commands.literal("tester").then(named()
                .executes(c -> test(c, List.of(c.getSource().getPlayerOrException())))
                .then(Commands.argument("joueur", EntityArgument.players()).executes(c -> test(c, EntityArgument.getPlayers(c, "joueur"))))));
        root.then(Commands.literal("info").then(named().executes(Triggers::info)));
        root.then(Commands.literal("liste").executes(Triggers::list));
        root.then(Commands.literal("moi").executes(c -> {
            ServerPlayer gm = c.getSource().getPlayerOrException();
            boolean on = TESTERS.add(gm.getUUID());
            if (!on) {
                TESTERS.remove(gm.getUUID());
            }
            INSIDE.values().forEach(set -> set.remove(gm.getUUID()));
            c.getSource().sendSuccess(() -> Component.translatable(on ? "event.arcanes_oublies.trigger.me_on" : "event.arcanes_oublies.trigger.me_off")
                    .withStyle(ChatFormatting.GOLD), false);
            return 1;
        }));
        root.then(Commands.literal("montrer").executes(c -> showZones(c, 60))
                .then(Commands.argument("secondes", IntegerArgumentType.integer(0, 3600)).executes(c -> showZones(c, IntegerArgumentType.getInteger(c, "secondes")))));
        OpCommands.op(d, root);
    }

    private static ArgumentBuilder<CommandSourceStack, ?> corner(String which, Map<UUID, BlockPos> into) {
        return Commands.literal(which).executes(c -> corner(c, into, c.getSource().getPlayerOrException().blockPosition(), which))
                .then(Commands.argument("pos", BlockPosArgument.blockPos()).executes(c -> corner(c, into, BlockPosArgument.getBlockPos(c, "pos"), which)));
    }

    private static int corner(CommandContext<CommandSourceStack> c, Map<UUID, BlockPos> into, BlockPos pos, String which) throws CommandSyntaxException {
        into.put(c.getSource().getPlayerOrException().getUUID(), pos);
        c.getSource().sendSuccess(() -> Component.translatable("event.arcanes_oublies.trigger.corner", which, pos.getX(), pos.getY(), pos.getZ())
                .withStyle(ChatFormatting.GRAY), false);
        return 1;
    }

    private static int create(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer gm = c.getSource().getPlayerOrException();
        String name = TriggerZone.cleanName(StringArgumentType.getString(c, "nom"));
        BlockPos a = POS1.get(gm.getUUID()), b = POS2.get(gm.getUUID());
        if (a == null || b == null) {
            c.getSource().sendFailure(Component.translatable("event.arcanes_oublies.trigger.no_corners"));
            return 0;
        }
        if (name.isEmpty()) {
            c.getSource().sendFailure(Component.translatable(TriggerActions.P + "notice.bad_name"));
            return 0;
        }
        Triggers t = get(c.getSource().getServer());
        TriggerZone z = t.zones.get(name);
        if (z == null) {
            if (t.zones.size() >= MAX_ZONES) {
                c.getSource().sendFailure(Component.translatable(TriggerActions.P + "notice.too_many", MAX_ZONES));
                return 0;
            }
            z = new TriggerZone();
            z.name = name;
        }
        z.dim = gm.level().dimension();
        z.corners(a, b);
        t.zones.put(name, z);
        t.setDirty();
        int[] size = z.size();
        c.getSource().sendSuccess(() -> Component.translatable("event.arcanes_oublies.trigger.created", name, size[0], size[1], size[2])
                .withStyle(ChatFormatting.GOLD), true);
        SHOWING.put(gm.getUUID(), gm.level().getGameTime() + 200);
        if (gm.isCreative() && !TESTERS.contains(gm.getUUID())) {
            c.getSource().sendSuccess(() -> Component.translatable("event.arcanes_oublies.trigger.creative_hint").withStyle(ChatFormatting.YELLOW), false);
        }
        return 1;
    }

    private interface Edit {
        String apply(Triggers t, TriggerZone z) throws CommandSyntaxException;
    }

    private static int edit(CommandContext<CommandSourceStack> c, Edit e) throws CommandSyntaxException {
        Triggers t = get(c.getSource().getServer());
        String name = StringArgumentType.getString(c, "nom");
        TriggerZone z = t.zones.get(name);
        if (z == null) {
            c.getSource().sendFailure(Component.translatable("event.arcanes_oublies.trigger.unknown", name));
            return 0;
        }
        String key = e.apply(t, z);
        t.setDirty();
        c.getSource().sendSuccess(() -> Component.translatable(key, name).withStyle(ChatFormatting.GRAY), true);
        return 1;
    }

    private static int setMode(CommandContext<CommandSourceStack> c, String mode, int seconds) throws CommandSyntaxException {
        return edit(c, (t, z) -> {
            z.mode = mode;
            z.every = seconds;
            z.rearm();
            return "event.arcanes_oublies.trigger.mode." + mode;
        });
    }

    /** /arcanes declencheur action &lt;nom&gt; ... : each kind of action of the first version, with what it needs. */
    private static ArgumentBuilder<CommandSourceStack, ?> actions(ArgumentBuilder<CommandSourceStack, ?> zone) {
        zone.then(Commands.literal("son").then(Commands.argument("son", StringArgumentType.word())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(HorrorService.sounds(), b))
                .executes(c -> add(c, "son " + StringArgumentType.getString(c, "son")))));
        for (String simple : new String[] {"yeux", "lampe"}) {
            zone.then(Commands.literal(simple).executes(c -> add(c, simple)));
        }
        for (String timed : TIMED) {
            zone.then(Commands.literal(timed).executes(c -> add(c, timed + " 8"))
                    .then(Commands.argument("secondes", IntegerArgumentType.integer(1, 600))
                            .executes(c -> add(c, timed + " " + IntegerArgumentType.getInteger(c, "secondes")))));
        }
        for (String text : TEXTS) {
            zone.then(Commands.literal(text).then(Commands.argument("texte", StringArgumentType.greedyString())
                    .executes(c -> add(c, text + " " + StringArgumentType.getString(c, "texte")))));
        }
        for (String cut : new String[] {"panne", "clignote"}) {
            zone.then(Commands.literal(cut).then(Commands.argument("rayon", IntegerArgumentType.integer(1, 256))
                    .then(Commands.argument("secondes", IntegerArgumentType.integer(1, 3600)).executes(c -> add(c, cut + " "
                            + IntegerArgumentType.getInteger(c, "rayon") + " " + IntegerArgumentType.getInteger(c, "secondes"))))));
        }
        zone.then(Commands.literal("sms").then(Commands.argument("de", StringArgumentType.word())
                .then(Commands.argument("texte", StringArgumentType.greedyString())
                        .executes(c -> add(c, "sms " + StringArgumentType.getString(c, "de") + " " + StringArgumentType.getString(c, "texte"))))));
        zone.then(Commands.literal("attendre").then(Commands.argument("secondes", IntegerArgumentType.integer(1, 3600))
                .executes(c -> add(c, "attendre " + IntegerArgumentType.getInteger(c, "secondes")))));
        return zone;
    }

    private static int add(CommandContext<CommandSourceStack> c, String action) {
        Triggers t = get(c.getSource().getServer());
        String name = StringArgumentType.getString(c, "nom");
        TriggerZone z = t.zones.get(name);
        if (z == null) {
            c.getSource().sendFailure(Component.translatable("event.arcanes_oublies.trigger.unknown", name));
            return 0;
        }
        TriggerAction a = TriggerActions.fromLegacy(action);
        if (a == null || z.actions.size() >= TriggerZone.MAX_ACTIONS) {
            c.getSource().sendFailure(Component.translatable(TriggerActions.P + "notice.bad_step"));
            return 0;
        }
        z.actions.add(a);
        t.setDirty();
        int n = z.actions.size();
        c.getSource().sendSuccess(() -> Component.translatable("event.arcanes_oublies.trigger.added", n, TriggerActions.summary(a), name)
                .withStyle(ChatFormatting.GRAY), false);
        return n;
    }

    private static int test(CommandContext<CommandSourceStack> c, Collection<ServerPlayer> who) {
        Triggers t = get(c.getSource().getServer());
        String name = StringArgumentType.getString(c, "nom");
        TriggerZone z = t.zones.get(name);
        if (z == null) {
            c.getSource().sendFailure(Component.translatable("event.arcanes_oublies.trigger.unknown", name));
            return 0;
        }
        for (ServerPlayer p : who) {
            t.fire(z, p, c.getSource().getServer().overworld().getGameTime(), true);
        }
        c.getSource().sendSuccess(() -> Component.translatable("event.arcanes_oublies.trigger.tested", name, who.size()).withStyle(ChatFormatting.GRAY), false);
        return who.size();
    }

    private static int info(CommandContext<CommandSourceStack> c) {
        Triggers t = get(c.getSource().getServer());
        String name = StringArgumentType.getString(c, "nom");
        TriggerZone z = t.zones.get(name);
        if (z == null) {
            c.getSource().sendFailure(Component.translatable("event.arcanes_oublies.trigger.unknown", name));
            return 0;
        }
        c.getSource().sendSuccess(() -> Component.translatable("event.arcanes_oublies.trigger.info", z.name, z.min.toShortString(), z.max.toShortString(),
                Component.translatable("event.arcanes_oublies.trigger.mode_name." + z.mode), Component.translatable(z.enabled
                        ? "event.arcanes_oublies.trigger.state_on" : "event.arcanes_oublies.trigger.state_off")).withStyle(ChatFormatting.GOLD), false);
        for (int i = 0; i < z.actions.size(); i++) {
            int n = i + 1;
            Component line = TriggerActions.summary(z.actions.get(i));
            c.getSource().sendSuccess(() -> Component.literal("  " + n + ". ").append(line).withStyle(ChatFormatting.GRAY), false);
        }
        if (z.actions.isEmpty()) {
            c.getSource().sendSuccess(() -> Component.translatable("event.arcanes_oublies.trigger.no_actions").withStyle(ChatFormatting.DARK_GRAY), false);
        }
        if (z.spent()) {
            c.getSource().sendSuccess(() -> Component.translatable("event.arcanes_oublies.trigger.spent", z.name).withStyle(ChatFormatting.YELLOW), false);
        }
        return z.actions.size();
    }

    private static int list(CommandContext<CommandSourceStack> c) {
        Triggers t = get(c.getSource().getServer());
        if (t.zones.isEmpty()) {
            c.getSource().sendSuccess(() -> Component.translatable("event.arcanes_oublies.trigger.none").withStyle(ChatFormatting.GRAY), false);
        }
        for (TriggerZone z : t.zones.values()) {
            c.getSource().sendSuccess(() -> Component.literal((z.enabled ? "● " : "○ ") + z.name + "  ").withStyle(z.enabled
                    ? ChatFormatting.GOLD : ChatFormatting.DARK_GRAY).append(Component.literal(z.center().toShortString() + "  · " + z.actions.size() + "  · ")
                    .withStyle(ChatFormatting.GRAY)).append(Component.translatable("event.arcanes_oublies.trigger.mode_name." + z.mode).withStyle(ChatFormatting.GRAY)),
                    false);
        }
        return t.zones.size();
    }

    private static int showZones(CommandContext<CommandSourceStack> c, int seconds) throws CommandSyntaxException {
        ServerPlayer gm = c.getSource().getPlayerOrException();
        showZones(gm, seconds);
        c.getSource().sendSuccess(() -> Component.translatable(seconds == 0 ? "event.arcanes_oublies.trigger.hidden" : "event.arcanes_oublies.trigger.shown", seconds)
                .withStyle(ChatFormatting.GRAY), false);
        return 1;
    }

    private static int help(CommandContext<CommandSourceStack> c) {
        for (String line : new String[] {"ecran", "pos", "creer", "action", "attendre", "mode", "tester", "moi", "gerer"}) {
            c.getSource().sendSuccess(() -> Component.translatable("event.arcanes_oublies.trigger.help." + line).withStyle(ChatFormatting.GRAY), false);
        }
        return 1;
    }
}
