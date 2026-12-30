package com.waylays.arcanes.rp.horror;

import com.waylays.arcanes.rp.OpCommands;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.waylays.arcanes.rp.RpConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * The game masters' commands of fear: /arcanes horreur (sounds, a whisper in the head, fog, the lights going out, blood,
 * floating, dizziness, the ground shaking, and stop) and /arcanes voix (a changed voice, with Simple Voice Chat).
 */
public final class HorrorCommands {
    private static final String[] TOOLS = {"son", "murmure", "brouillard", "coupure", "sang", "flotter", "vertige", "tremblement", "stop"};

    private HorrorCommands() {}

    private interface Act {
        int run(CommandContext<CommandSourceStack> c, Collection<ServerPlayer> targets) throws CommandSyntaxException;
    }

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        OpCommands.op(d, Commands.literal("horreur").requires(s -> s.hasPermission(RpConfig.get(RpConfig.HORROR_PERMISSION, 2)))
                .executes(HorrorCommands::help)
                .then(Commands.literal("son").then(Commands.argument("joueurs", EntityArgument.players())
                        .then(Commands.argument("son", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(HorrorService.sounds(), b))
                                .executes(c -> sound(c, false))
                                .then(Commands.literal("ici").executes(c -> sound(c, true))))))
                .then(Commands.literal("murmure").then(Commands.argument("joueurs", EntityArgument.players())
                        .then(Commands.argument("texte", StringArgumentType.greedyString()).executes(c -> on(c, (cc, t) -> {
                            String text = StringArgumentType.getString(cc, "texte");
                            HorrorService.show(t, "murmure", 60 + Math.min(400, text.length() * 3), text, null);
                            return done(cc, "murmure", t);
                        })))))
                .then(timed("brouillard", 60, (c, t, s) -> show(c, t, "brouillard", s)))
                .then(timed("coupure", 8, (c, t, s) -> show(c, t, "coupure", s)))
                .then(timed("sang", 8, (c, t, s) -> show(c, t, "sang", s)))
                .then(timed("tremblement", 4, (c, t, s) -> show(c, t, "tremblement", s)))
                .then(timed("flotter", 6, (c, t, s) -> {
                    HorrorService.levitate(t, s * 20);
                    return done(c, "flotter", t);
                }))
                .then(timed("peur", 30, (c, t, s) -> show(c, t, "peur", s)))
                .then(timed("vertige", 15, (c, t, s) -> {
                    HorrorService.dizzy(t, s * 20);
                    return done(c, "vertige", t);
                }))
                .then(Commands.literal("stop").then(Commands.argument("joueurs", EntityArgument.players()).executes(c -> on(c, (cc, t) -> {
                    HorrorService.stop(t);
                    cc.getSource().sendSuccess(() -> Component.translatable("rp.arcanes_oublies.horror.stopped", t.size()).withStyle(ChatFormatting.GRAY), true);
                    return t.size();
                })))));

        // Something divine is near: the sky shut, for so many seconds, for all within so many blocks of here (and how far one still sees)
        for (String name : new String[] {"créaturedivine", "creaturedivine"}) {
            OpCommands.op(d, Commands.literal(name).requires(s -> s.hasPermission(RpConfig.get(RpConfig.HORROR_PERMISSION, 2)))
                    .executes(c -> divine(c, DivineOmen.SECONDS, DivineOmen.DISTANCE, DivineOmen.SIGHT))
                    .then(Commands.literal("stop").executes(HorrorCommands::divineEnds))
                    .then(Commands.argument("secondes", IntegerArgumentType.integer(3, 7200))
                            .executes(c -> divine(c, IntegerArgumentType.getInteger(c, "secondes"), DivineOmen.DISTANCE, DivineOmen.SIGHT))
                            .then(Commands.argument("distance", IntegerArgumentType.integer(5, 5000))
                                    .executes(c -> divine(c, IntegerArgumentType.getInteger(c, "secondes"), IntegerArgumentType.getInteger(c, "distance"), DivineOmen.SIGHT))
                                    .then(Commands.argument("visibilite", IntegerArgumentType.integer(4, 256))
                                            .executes(c -> divine(c, IntegerArgumentType.getInteger(c, "secondes"), IntegerArgumentType.getInteger(c, "distance"),
                                                    IntegerArgumentType.getInteger(c, "visibilite")))))));
        }

        // The narrator: words over everyone's screen, not in the chat ("/arcanes narration 30 text": only within 30 blocks), or one player's alone
        OpCommands.op(d, Commands.literal("narration").requires(s -> s.hasPermission(RpConfig.get(RpConfig.HORROR_PERMISSION, 2)))
                .then(Commands.argument("texte", StringArgumentType.greedyString())
                        .executes(c -> narrate(c, null))));
        OpCommands.op(d, Commands.literal("narrationalone").requires(s -> s.hasPermission(RpConfig.get(RpConfig.HORROR_PERMISSION, 2)))
                .then(Commands.argument("joueurs", EntityArgument.players()).then(Commands.argument("texte", StringArgumentType.greedyString())
                        .executes(c -> narrate(c, EntityArgument.getPlayers(c, "joueurs"))))));

        // Fear: blurred sight, a pounding heart, for as long as the game master says
        OpCommands.op(d, Commands.literal("peur").requires(s -> s.hasPermission(RpConfig.get(RpConfig.HORROR_PERMISSION, 2)))
                .then(Commands.argument("joueurs", EntityArgument.players())
                        .executes(c -> show(c, EntityArgument.getPlayers(c, "joueurs"), "peur", 30))
                        .then(Commands.argument("secondes", IntegerArgumentType.integer(1, 600))
                                .executes(c -> show(c, EntityArgument.getPlayers(c, "joueurs"), "peur", IntegerArgumentType.getInteger(c, "secondes"))))));

        // Words written on what the game master looks at: /arcanes ecrire <style> [petit|moyen|grand] <texte> ("|" starts a line)
        com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> write = Commands.literal("ecrire")
                .requires(s -> s.hasPermission(RpConfig.get(RpConfig.HORROR_PERMISSION, 2)));
        for (String style : new String[] {"sang", "craie", "peinture", "noir"}) {
            com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> st = Commands.literal(style)
                    .then(Commands.argument("texte", StringArgumentType.greedyString()).executes(c -> write(c, style, .45f)));
            for (String[] size : new String[][] {{"petit", ".25"}, {"moyen", ".45"}, {"grand", ".9"}, {"enorme", "1.6"}}) {
                st.then(Commands.literal(size[0]).then(Commands.argument("texte", StringArgumentType.greedyString())
                        .executes(c -> write(c, style, Float.parseFloat(size[1])))));
            }
            write.then(st);
        }
        write.then(Commands.literal("effacer").executes(c -> rubOut(c, 4)));
        write.then(Commands.literal("effacertout").executes(c -> rubOutAll(c, 48))
                .then(Commands.argument("rayon", IntegerArgumentType.integer(1, 256)).executes(c -> rubOutAll(c, IntegerArgumentType.getInteger(c, "rayon")))));
        OpCommands.op(d, write);

        // The narrator in the chat alone: words, nothing on the screen
        OpCommands.op(d, Commands.literal("narrationchat").requires(s -> s.hasPermission(RpConfig.get(RpConfig.HORROR_PERMISSION, 2)))
                .then(Commands.argument("texte", StringArgumentType.greedyString())
                        .executes(c -> narrateChat(c, null))));
        OpCommands.op(d, Commands.literal("narrationchatalone").requires(s -> s.hasPermission(RpConfig.get(RpConfig.HORROR_PERMISSION, 2)))
                .then(Commands.argument("joueurs", EntityArgument.players()).then(Commands.argument("texte", StringArgumentType.greedyString())
                        .executes(c -> narrateChat(c, EntityArgument.getPlayers(c, "joueurs"))))));

        OpCommands.op(d, Commands.literal("voix").requires(s -> s.hasPermission(RpConfig.get(RpConfig.VOICE_PERMISSION, 2)))
                .executes(HorrorCommands::voices)
                .then(Commands.literal("ecoute").executes(HorrorCommands::listen))
                .then(Commands.literal("dose").then(Commands.argument("pourcent", IntegerArgumentType.integer(10, 100))
                        .executes(c -> dose(c, List.of(c.getSource().getPlayerOrException())))
                        .then(Commands.argument("joueurs", EntityArgument.players()).executes(c -> dose(c, EntityArgument.getPlayers(c, "joueurs"))))))
                .then(Commands.argument("voix", StringArgumentType.word())
                        .suggests((c, b) -> {
                            List<String> all = new ArrayList<>(List.of(VoiceFx.VOICES));
                            all.add("normale");
                            return SharedSuggestionProvider.suggest(all, b);
                        })
                        .executes(c -> voice(c, List.of(c.getSource().getPlayerOrException())))
                        .then(Commands.argument("joueurs", EntityArgument.players()).executes(c -> voice(c, EntityArgument.getPlayers(c, "joueurs"))))));
    }

    private static int divine(CommandContext<CommandSourceStack> c, int seconds, int distance, int sight) {
        int n = DivineOmen.begin(c.getSource().getLevel(), c.getSource().getPosition(), seconds, distance, sight);
        c.getSource().sendSuccess(() -> Component.translatable("rp.arcanes_oublies.divine.begun", seconds, distance, n).withStyle(ChatFormatting.GRAY), true);
        return Math.max(1, n);
    }

    private static int divineEnds(CommandContext<CommandSourceStack> c) {
        int n = DivineOmen.end(c.getSource().getServer(), c.getSource().getLevel(), c.getSource().getPosition());
        if (n == 0) {
            c.getSource().sendFailure(Component.translatable("rp.arcanes_oublies.divine.none"));
        } else {
            c.getSource().sendSuccess(() -> Component.translatable("rp.arcanes_oublies.divine.ended").withStyle(ChatFormatting.GRAY), true);
        }
        return n;
    }

    /** A narration in the chat: "[NARRATION] : the text", gold and parchment, so that it reads as the narrator's. */
    public static Component narrationLine(String text) {
        return Component.empty()
                .append(Component.literal("✦ ").withStyle(s -> s.withColor(0xC9A24A)))
                .append(Component.literal("[").withStyle(s -> s.withColor(0x8C7442)))
                .append(Component.translatable("rp.arcanes_oublies.narration.tag").withStyle(s -> s.withColor(0xE8C677).withBold(true)))
                .append(Component.literal("]").withStyle(s -> s.withColor(0x8C7442)))
                .append(Component.literal(" : ").withStyle(s -> s.withColor(0x9A9AA8)))
                .append(Component.literal(text).withStyle(s -> s.withColor(0xF2E6C8).withItalic(true)));
    }

    /**
     * The narration's text and who reads it: the players given, else everyone, or, if the text starts with a range
     * ("30 the text"), the players within that many blocks of where the command is run.
     */
    private record Narration(String text, Collection<ServerPlayer> targets) {}

    private static Narration narration(CommandContext<CommandSourceStack> c, Collection<ServerPlayer> given) {
        String text = StringArgumentType.getString(c, "texte").strip();
        if (given != null) {
            return new Narration(text, given);
        }
        java.util.regex.Matcher m = com.waylays.arcanes.rp.RpCommands.ranged(text);
        if (m == null) {
            return new Narration(text, c.getSource().getServer().getPlayerList().getPlayers());
        }
        double range = Math.max(1, Integer.parseInt(m.group(1)));
        Vec3 at = c.getSource().getPosition();
        net.minecraft.server.level.ServerLevel level = c.getSource().getLevel();
        List<ServerPlayer> near = new ArrayList<>();
        for (ServerPlayer p : c.getSource().getServer().getPlayerList().getPlayers()) {
            if (p.level() == level && p.position().distanceTo(at) <= range) {
                near.add(p);
            }
        }
        return new Narration(m.group(2).strip(), near);
    }

    /**
     * The narration on the screens only (black bands, the words written out), nothing in the chat: that is
     * /arcanes narrationchat's. A game master who reads it on their own screen is told nothing more; one who does not (it went
     * to others alone, or to nobody) is told how many saw it above the hotbar, not in the chat.
     */
    private static int narrate(CommandContext<CommandSourceStack> c, Collection<ServerPlayer> given) {
        Narration n = narration(c, given);
        return narrateOnScreens(c.getSource(), n.targets(), n.text());
    }

    /** /arcanes narration's work, once its readers are known: {@code text} over the screens of {@code targets}. */
    public static int narrateOnScreens(CommandSourceStack source, Collection<ServerPlayer> targets, String text) {
        HorrorService.show(targets, "narration", 80 + Math.min(500, text.length() * 4), text, null);
        int count = targets.size();
        Component told = Component.translatable("rp.arcanes_oublies.narration.sent", count).withStyle(ChatFormatting.GRAY);
        if (source.getEntity() instanceof ServerPlayer gm) {
            if (!targets.contains(gm)) {
                gm.displayClientMessage(told, true);
            }
        } else {
            source.sendSuccess(() -> told, false);
        }
        return count;
    }

    private static int narrateChat(CommandContext<CommandSourceStack> c, Collection<ServerPlayer> given) {
        Narration n = narration(c, given);
        return narrateInChat(c.getSource(), n.targets(), n.text());
    }

    /** /arcanes narrationchat's work, once its readers are known: "[NARRATION] : text" in the chat of {@code targets}. */
    public static int narrateInChat(CommandSourceStack source, Collection<ServerPlayer> targets, String text) {
        Component line = narrationLine(text);
        for (ServerPlayer p : targets) {
            p.sendSystemMessage(line);
        }
        int count = targets.size();
        source.sendSuccess(() -> Component.translatable("rp.arcanes_oublies.narration.sent", count).withStyle(ChatFormatting.DARK_GRAY), false);
        return count;
    }

    /** What the game master looks at, within 32 blocks: the face hit, or null. */
    private static net.minecraft.world.phys.BlockHitResult looked(ServerPlayer p) {
        Vec3 eye = p.getEyePosition();
        net.minecraft.world.phys.BlockHitResult hit = p.level().clip(new net.minecraft.world.level.ClipContext(eye, eye.add(p.getLookAngle().scale(32)),
                net.minecraft.world.level.ClipContext.Block.OUTLINE, net.minecraft.world.level.ClipContext.Fluid.NONE, p));
        return hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? null : hit;
    }

    private static int write(CommandContext<CommandSourceStack> c, String style, float size) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        net.minecraft.world.phys.BlockHitResult hit = looked(p);
        if (hit == null) {
            c.getSource().sendFailure(Component.translatable("rp.arcanes_oublies.writing.nowhere"));
            return 0;
        }
        String text = StringArgumentType.getString(c, "texte").replace("\\n", "|");
        net.minecraft.core.Direction face = hit.getDirection();
        Vec3 at = hit.getLocation().add(Vec3.atLowerCornerOf(face.getNormal()).scale(.012));
        WallWriting w = new WallWriting(com.waylays.arcanes.rp.RpRegistry.WRITING.get(), p.level());
        w.setPos(at.x, at.y, at.z);
        w.setup(text.length() > 200 ? text.substring(0, 200) : text, style, face.get3DDataValue(), size, p.getYRot() + 180);
        p.level().addFreshEntity(w);
        c.getSource().sendSuccess(() -> Component.translatable("rp.arcanes_oublies.writing.written").withStyle(ChatFormatting.GRAY), false);
        return 1;
    }

    private static int rubOut(CommandContext<CommandSourceStack> c, double reach) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        net.minecraft.world.phys.BlockHitResult hit = looked(p);
        Vec3 at = hit == null ? p.getEyePosition().add(p.getLookAngle().scale(3)) : hit.getLocation();
        int n = 0;
        for (WallWriting w : p.level().getEntitiesOfClass(WallWriting.class, new net.minecraft.world.phys.AABB(at, at).inflate(reach))) {
            w.rubOut();
            n++;
        }
        int count = n;
        c.getSource().sendSuccess(() -> Component.translatable("rp.arcanes_oublies.writing.erased", count).withStyle(ChatFormatting.GRAY), false);
        return n;
    }

    private static int rubOutAll(CommandContext<CommandSourceStack> c, int radius) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        int n = 0;
        for (WallWriting w : p.level().getEntitiesOfClass(WallWriting.class, p.getBoundingBox().inflate(radius))) {
            w.rubOut();
            n++;
        }
        int count = n;
        c.getSource().sendSuccess(() -> Component.translatable("rp.arcanes_oublies.writing.erased", count).withStyle(ChatFormatting.GRAY), false);
        return n;
    }

    private interface Timed {
        int run(CommandContext<CommandSourceStack> c, Collection<ServerPlayer> targets, int seconds) throws CommandSyntaxException;
    }

    /** /arcanes horreur {@code name} players [seconds]. */
    private static ArgumentBuilder<CommandSourceStack, ?> timed(String name, int seconds, Timed act) {
        return Commands.literal(name).then(Commands.argument("joueurs", EntityArgument.players())
                .executes(c -> act.run(c, EntityArgument.getPlayers(c, "joueurs"), seconds))
                .then(Commands.argument("secondes", IntegerArgumentType.integer(1, 600))
                        .executes(c -> act.run(c, EntityArgument.getPlayers(c, "joueurs"), IntegerArgumentType.getInteger(c, "secondes")))));
    }

    private static int on(CommandContext<CommandSourceStack> c, Act act) throws CommandSyntaxException {
        return act.run(c, EntityArgument.getPlayers(c, "joueurs"));
    }

    private static int show(CommandContext<CommandSourceStack> c, Collection<ServerPlayer> t, String kind, int seconds) {
        HorrorService.show(t, kind, seconds * 20, "", null);
        return done(c, kind, t);
    }

    private static int sound(CommandContext<CommandSourceStack> c, boolean here) throws CommandSyntaxException {
        Collection<ServerPlayer> t = EntityArgument.getPlayers(c, "joueurs");
        String name = StringArgumentType.getString(c, "son");
        if (!HorrorService.sound(t, name, here ? c.getSource().getPosition().add(0, 1.6, 0) : null)) {
            c.getSource().sendFailure(Component.translatable("rp.arcanes_oublies.horror.unknown_sound", name, String.join(", ", HorrorService.sounds())));
            return 0;
        }
        return done(c, name, t);
    }

    private static int done(CommandContext<CommandSourceStack> c, String what, Collection<ServerPlayer> t) {
        c.getSource().sendSuccess(() -> Component.translatable("rp.arcanes_oublies.horror.sent", what, t.size()).withStyle(ChatFormatting.GRAY), false);
        return t.size();
    }

    private static int help(CommandContext<CommandSourceStack> c) {
        for (String tool : TOOLS) {
            c.getSource().sendSuccess(() -> Component.literal("/arcanes horreur " + tool + " ").withStyle(ChatFormatting.DARK_RED)
                    .append(Component.translatable("rp.arcanes_oublies.horror.help." + tool).withStyle(ChatFormatting.GRAY)), false);
        }
        c.getSource().sendSuccess(() -> Component.translatable("rp.arcanes_oublies.horror.sounds", String.join(", ", HorrorService.sounds()))
                .withStyle(ChatFormatting.DARK_GRAY), false);
        c.getSource().sendSuccess(() -> Component.literal("/arcanes voix ").withStyle(ChatFormatting.DARK_RED)
                .append(Component.translatable("rp.arcanes_oublies.horror.help.voix").withStyle(ChatFormatting.GRAY)), false);
        return TOOLS.length;
    }

    // ---------------------------------------------------------------- /arcanes voix

    private static Component voiceName(String id) {
        return Component.translatable("rp.arcanes_oublies.voice.name." + (id == null ? "normale" : id));
    }

    private static int voices(CommandContext<CommandSourceStack> c) {
        if (!Voices.available()) {
            c.getSource().sendFailure(Component.translatable("rp.arcanes_oublies.voice.missing"));
        }
        if (c.getSource().getEntity() instanceof ServerPlayer p) {
            c.getSource().sendSuccess(() -> Component.translatable("rp.arcanes_oublies.voice.current", voiceName(Voices.of(p.getUUID()))).withStyle(ChatFormatting.GRAY), false);
        }
        for (String v : VoiceFx.VOICES) {
            c.getSource().sendSuccess(() -> Component.literal("  " + v + "  ").withStyle(ChatFormatting.DARK_RED)
                    .append(Component.translatable("rp.arcanes_oublies.voice.desc." + v).withStyle(ChatFormatting.GRAY)), false);
        }
        c.getSource().sendSuccess(() -> Component.translatable("rp.arcanes_oublies.voice.usage").withStyle(ChatFormatting.DARK_GRAY), false);
        return VoiceFx.VOICES.length;
    }

    private static int voice(CommandContext<CommandSourceStack> c, Collection<ServerPlayer> targets) {
        String id = StringArgumentType.getString(c, "voix");
        String voice = id.equals("normale") ? null : id;
        if (voice != null && !VoiceFx.exists(voice)) {
            c.getSource().sendFailure(Component.translatable("rp.arcanes_oublies.voice.unknown", id, String.join(", ", VoiceFx.VOICES)));
            return 0;
        }
        if (!Voices.available()) {
            c.getSource().sendFailure(Component.translatable("rp.arcanes_oublies.voice.missing"));
        }
        for (ServerPlayer p : targets) {
            Voices.set(p.getUUID(), voice);
            c.getSource().sendSuccess(() -> Component.translatable(voice == null ? "rp.arcanes_oublies.voice.normal" : "rp.arcanes_oublies.voice.set",
                    p.getDisplayName(), voiceName(voice)).withStyle(ChatFormatting.GRAY), false);
        }
        return targets.size();
    }

    private static int dose(CommandContext<CommandSourceStack> c, Collection<ServerPlayer> targets) {
        int percent = IntegerArgumentType.getInteger(c, "pourcent");
        for (ServerPlayer p : targets) {
            Voices.setStrength(p.getUUID(), percent);
            c.getSource().sendSuccess(() -> Component.translatable("rp.arcanes_oublies.voice.dose_set", p.getDisplayName(), percent).withStyle(ChatFormatting.GRAY), false);
        }
        return targets.size();
    }

    private static int listen(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        boolean on = Voices.toggleListening(p.getUUID());
        c.getSource().sendSuccess(() -> Component.translatable(on ? "rp.arcanes_oublies.voice.listen_on" : "rp.arcanes_oublies.voice.listen_off").withStyle(ChatFormatting.GRAY), false);
        return 1;
    }
}
