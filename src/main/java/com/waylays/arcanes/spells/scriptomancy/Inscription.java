package com.waylays.arcanes.spells.scriptomancy;

import com.mojang.serialization.Codec;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.registry.ModItems;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredHolder;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Scriptomancy's inscription: a sentence of up to four magic words written in the Codex of Scriptomancy (right-click it),
 * kept with the codex, read when its spells are cast (while it is equipped or held). Each word gives the spells a
 * property, stronger for each time it is written; two words written next to each other fuse into something more.
 * Each word makes the spells dearer. "Everything that can be written can be made real."
 */
public record Inscription(List<Word> words, Map<Word, Integer> counts, Set<Fusion> fusions) {
    public static final int MAX_WORDS = 4;
    /** How much dearer each word makes the spells. */
    public static final float MANA_PER_WORD = .1f;
    public static final Inscription NONE = new Inscription(List.of(), new EnumMap<>(Word.class), EnumSet.noneOf(Fusion.class));

    /** The magic words (and what they mean). */
    public enum Word { CREARE, RUPTURA, VINCULUM, MUTATIO, PROTEGERE, MOVERE, LUMEN, UMBRA, FLUXUS, FINIS }

    /** Two words written next to each other. */
    public enum Fusion {
        ECLIPSE(Word.LUMEN, Word.UMBRA),
        PROLIFERATION(Word.RUPTURA, Word.CREARE),
        ATTRACTION(Word.VINCULUM, Word.MOVERE),
        LIVING_RAMPART(Word.PROTEGERE, Word.FLUXUS),
        ERASURE(Word.MUTATIO, Word.FINIS);

        public final Word a, b;

        Fusion(Word a, Word b) {
            this.a = a;
            this.b = b;
        }
    }

    /** The sentence kept with the codex. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<List<String>>> COMPONENT = com.waylays.arcanes.rp.RpRegistry.COMPONENTS
            .register("inscription", () -> DataComponentType.<List<String>>builder().persistent(Codec.STRING.listOf())
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list())).build());

    public static void init() {
        // Loads the component's registration with the class
    }

    // ---------------------------------------------------------------- reading a sentence

    /** The words of {@code text} (spaces between them, any case), and those it does not know (kept aside). */
    public static Inscription parse(String text, List<String> unknown) {
        List<Word> words = new ArrayList<>();
        for (String raw : text.trim().split("[\\s,;]+")) {
            if (raw.isEmpty()) {
                continue;
            }
            try {
                words.add(Word.valueOf(raw.toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException e) {
                unknown.add(raw);
            }
        }
        return of(words.size() > MAX_WORDS ? words.subList(0, MAX_WORDS) : words);
    }

    public static Inscription of(List<Word> words) {
        Map<Word, Integer> counts = new EnumMap<>(Word.class);
        for (Word w : words) {
            counts.merge(w, 1, Integer::sum);
        }
        Set<Fusion> fusions = EnumSet.noneOf(Fusion.class);
        for (int i = 0; i + 1 < words.size(); i++) {
            for (Fusion f : Fusion.values()) {
                Word x = words.get(i), y = words.get(i + 1);
                if (x == f.a && y == f.b || x == f.b && y == f.a) {
                    fusions.add(f);
                }
            }
        }
        return new Inscription(List.copyOf(words), counts, fusions);
    }

    /** The sentence written in a codex. */
    public static Inscription of(ItemStack codex) {
        List<String> saved = codex.get(COMPONENT.get());
        if (saved == null || saved.isEmpty()) {
            return NONE;
        }
        List<Word> words = new ArrayList<>();
        for (String s : saved) {
            try {
                words.add(Word.valueOf(s));
            } catch (IllegalArgumentException ignored) {
                // a word no longer known
            }
        }
        return of(words.size() > MAX_WORDS ? words.subList(0, MAX_WORDS) : words);
    }

    /** The sentence {@code e}'s spells are cast with: the one in their Codex of Scriptomancy, held or equipped (none without it). */
    public static Inscription of(LivingEntity e) {
        return codex(e).map(Inscription::of).orElse(NONE);
    }

    public static Optional<ItemStack> codex(LivingEntity e) {
        Item codex = ModItems.SCRIPTOMANCY_CODEX.get();
        if (e.getMainHandItem().is(codex)) {
            return Optional.of(e.getMainHandItem());
        }
        if (e.getOffhandItem().is(codex)) {
            return Optional.of(e.getOffhandItem());
        }
        return CuriosApi.getCuriosInventory(e).flatMap(h -> h.findFirstCurio(codex)).map(SlotResult::stack);
    }

    public int n(Word w) {
        return counts.getOrDefault(w, 0);
    }

    public boolean has(Fusion f) {
        return fusions.contains(f);
    }

    public String text() {
        StringBuilder b = new StringBuilder();
        for (Word w : words) {
            b.append(b.isEmpty() ? "" : " ").append(w.name());
        }
        return b.toString();
    }

    // ---------------------------------------------------------------- what the words do

    /** RUPTURA: the spells strike harder (+20 % a word). */
    public float damage() {
        return 1 + .2f * n(Word.RUPTURA);
    }

    /** CREARE: more is made (one more blade, a wider burst, ...), a word each. */
    public int more() {
        return n(Word.CREARE);
    }

    /** How much dearer the spells are with it. */
    public float mana() {
        return 1 + MANA_PER_WORD * words.size();
    }

    /** At the cast: PROTEGERE shields the caster, UMBRA hides them a moment. */
    public void onCast(LivingEntity caster) {
        if (n(Word.PROTEGERE) > 0) {
            caster.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, n(Word.PROTEGERE) - 1, false, true, true));
        }
        if (n(Word.UMBRA) > 0) {
            caster.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 30 * n(Word.UMBRA), 0, false, false, true));
        }
    }

    /** A foe struck by a Scriptomancy spell: what the words do to it (and to the caster). */
    public void onHit(LivingEntity caster, LivingEntity foe, float damage, Runnable extraBurst) {
        if (n(Word.VINCULUM) > 0) {
            foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30 * n(Word.VINCULUM), 5, false, true, true));
        }
        if (n(Word.MUTATIO) > 0) {
            foe.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, n(Word.MUTATIO) - 1, false, true, true));
        }
        if (n(Word.LUMEN) > 0) {
            foe.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0, false, false, true));
        }
        if (n(Word.UMBRA) > 0) {
            foe.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60 * n(Word.UMBRA), 0, false, true, true));
        }
        if (n(Word.FINIS) > 0 || has(Fusion.ERASURE)) {
            int strip = n(Word.FINIS) >= 2 || has(Fusion.ERASURE) ? 99 : 1;
            for (var effect : new ArrayList<>(foe.getActiveEffects())) {
                if (strip-- <= 0) {
                    break;
                }
                if (effect.getEffect().value().isBeneficial()) {
                    foe.removeEffect(effect.getEffect());
                }
            }
        }
        if (has(Fusion.ERASURE)) {
            foe.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 1, false, true, true));
        }
        if (has(Fusion.ECLIPSE)) {
            foe.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0, false, true, true));
        }
        Vec3 away = foe.position().subtract(caster.position()).multiply(1, 0, 1);
        away = away.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : away.normalize();
        if (has(Fusion.ATTRACTION)) {
            foe.setDeltaMovement(away.scale(-.9).add(0, .25, 0));
            foe.hurtMarked = true;
        } else if (n(Word.MOVERE) > 0) {
            foe.setDeltaMovement(foe.getDeltaMovement().add(away.scale(.6 * n(Word.MOVERE))).add(0, .2, 0));
            foe.hurtMarked = true;
        }
        if (caster instanceof Player p && (n(Word.FLUXUS) > 0 || has(Fusion.LIVING_RAMPART)) && p instanceof ServerPlayer sp) {
            MagicData data = MagicData.getPlayerMagicData(sp);
            data.addMana(3 * Math.max(1, n(Word.FLUXUS)));
        }
        if (has(Fusion.LIVING_RAMPART)) {
            caster.setAbsorptionAmount(Math.min(20, caster.getAbsorptionAmount() + 2));
        }
        if (has(Fusion.PROLIFERATION)) {
            extraBurst.run();
        }
    }

    /** LUMEN: more against the undead (+30 % a word). */
    public float against(LivingEntity foe) {
        return n(Word.LUMEN) > 0 && foe.getType().is(EntityTypeTags.UNDEAD) ? 1 + .3f * n(Word.LUMEN) : 1;
    }

    // ---------------------------------------------------------------- writing it (from the codex's page)

    /** From the client: the sentence written in the codex held in {@code hand}. */
    public record Inscribe(boolean offhand, String text) implements CustomPacketPayload {
        public static final Type<Inscribe> TYPE = new Type<>(ArcanesOublies.id("scriptomancy_inscribe"));
        public static final StreamCodec<FriendlyByteBuf, Inscribe> CODEC = CustomPacketPayload.codec((i, b) -> {
            b.writeBoolean(i.offhand);
            b.writeUtf(i.text, 256);
        }, b -> new Inscribe(b.readBoolean(), b.readUtf(256)));

        static void handle(Inscribe i, IPayloadContext ctx) {
            ctx.enqueueWork(() -> {
                if (!(ctx.player() instanceof ServerPlayer p)) {
                    return;
                }
                ItemStack codex = p.getItemInHand(i.offhand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
                if (!codex.is(ModItems.SCRIPTOMANCY_CODEX.get())) {
                    return;
                }
                write(codex, parse(i.text, new ArrayList<>()));
                p.displayClientMessage(Component.translatable("gui.arcanes_oublies.scriptomancy.inscribed").withStyle(ChatFormatting.GOLD), true);
            });
        }

        @Override
        public Type<Inscribe> type() {
            return TYPE;
        }
    }

    /** Writes the sentence in the codex (none: wipes it). */
    public static void write(ItemStack codex, Inscription ins) {
        if (ins.words.isEmpty()) {
            codex.remove(COMPONENT.get());
        } else {
            codex.set(COMPONENT.get(), ins.words.stream().map(Word::name).toList());
        }
    }

    public static void register(PayloadRegistrar r) {
        r.playToServer(Inscribe.TYPE, Inscribe.CODEC, Inscribe::handle);
    }
}
