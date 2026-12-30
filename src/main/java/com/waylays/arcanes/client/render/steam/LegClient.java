package com.waylays.arcanes.client.render.steam;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.steam.LegScene;
import com.waylays.arcanes.network.LegPackets;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;

/** The Galvanic Leg on this side: what its bearer asks of it, how their own springs move them, how they turn over, and their own leg put away. */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class LegClient {
    public static final KeyMapping DASH = key("dash", GLFW.GLFW_KEY_C), KICK = key("kick", GLFW.GLFW_KEY_X);
    /** How far they have just fallen, to be given back next tick; whether they have sprung in the air since they last stood; the jump key as it was. */
    private static float fell;
    private static boolean sprung, held;
    private static int pressed = -100;
    /** Which living creature's pose has been turned over, to be put back once it is drawn; what was hidden of it. */
    private static boolean turned;
    private static ModelPart leg, pants;

    private LegClient() {}

    private static KeyMapping key(String name, int key) {
        return new KeyMapping("key.arcanes_oublies.leg_" + name, KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, key, "key.categories.arcanes_oublies");
    }

    @EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        private Setup() {}

        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent event) {
            event.register(DASH);
            event.register(KICK);
        }
    }

    // ---------------------------------------------------------------- what they ask of it

    @Nullable
    private static LegScene mine() {
        LocalPlayer p = Minecraft.getInstance().player;
        LegScene s = p == null || p.isSpectator() || !p.isAlive() || p.isPassenger() ? null : LegScene.worn(p);
        return s == null || s.ending() || s.there(0) < 1 ? null : s;
    }

    private static void order(int what, float yaw, float pitch) {
        PacketDistributor.sendToServer(new LegPackets.Order(what, yaw, pitch));
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        LegScene s = mine();
        if (p == null || s == null) {
            fell = 0;
            sprung = false;
            return;
        }
        boolean down = mc.screen == null && mc.options.keyJump.isDown();
        if (fell > 0) {
            // What the ground was given, it gives back
            if (!p.isShiftKeyDown() && !p.getAbilities().flying && !p.isInWater()) {
                Vec3 v = p.getDeltaMovement();
                p.setDeltaMovement(v.x * 1.15, LegScene.speedFor(LegScene.springsBack(fell, down)), v.z * 1.15);
                p.hasImpulse = true;
            }
            fell = 0;
            sprung = false;
        } else if (p.onGround() || p.isInWater() || p.onClimbable()) {
            sprung = false;
        } else if (down && !held && !sprung && !p.getAbilities().flying && !p.isFallFlying() && (!p.getAbilities().mayfly || p.tickCount - pressed > 8)) {
            // Once more, off nothing
            sprung = true;
            Vec3 go = p.input.getMoveVector().lengthSquared() > 0 ? Vec3.directionFromRotation(0, heading(p)).scale(.26) : Vec3.ZERO, v = p.getDeltaMovement();
            p.setDeltaMovement(v.x * .7 + go.x, LegScene.speedFor(LegScene.AIR), v.z * .7 + go.z);
            p.resetFallDistance();
            order(LegPackets.Order.IN_AIR, 0, 0);
        }
        if (down && !held) {
            pressed = p.tickCount;
        }
        held = down;
        while (mc.screen == null && KICK.consumeClick()) {
            if (s.sinceKick(0) >= LegScene.KICK_EVERY) {
                order(LegPackets.Order.KICK, 0, 0);
            }
        }
        while (mc.screen == null && DASH.consumeClick()) {
            if (s.sinceDash(0) >= LegScene.DASH_EVERY) {
                // In the air, the way they look; on the ground, along it
                order(LegPackets.Order.DASH, heading(p), p.onGround() || p.input.getMoveVector().y <= 0 ? 0 : p.getXRot());
            }
        }
    }

    /** The way they steer (the way they look, if they do not). */
    private static float heading(LocalPlayer p) {
        float ahead = p.input.getMoveVector().y, side = p.input.getMoveVector().x;
        return p.getYRot() - (ahead == 0 && side == 0 ? 0 : (float) (Mth.atan2(side, ahead) * Mth.RAD_TO_DEG));
    }

    /** Crouched, a jump is a leap. */
    @SubscribeEvent
    public static void leap(LivingEvent.LivingJumpEvent event) {
        if (event.getEntity() instanceof LocalPlayer p && p == Minecraft.getInstance().player && p.isShiftKeyDown() && mine() != null) {
            Vec3 v = p.getDeltaMovement(), go = p.input.getMoveVector().lengthSquared() > 0 ? Vec3.directionFromRotation(0, heading(p)).scale(.45) : Vec3.ZERO;
            p.setDeltaMovement(v.x + go.x, LegScene.speedFor(LegScene.LEAP), v.z + go.z);
            order(LegPackets.Order.LEAPT, 0, 0);
        }
    }

    @SubscribeEvent
    public static void fall(LivingFallEvent event) {
        if (event.getEntity() instanceof LocalPlayer p && p == Minecraft.getInstance().player && event.getDistance() >= LegScene.SPRINGS_FROM && mine() != null) {
            fell = event.getDistance();
        }
    }

    // ---------------------------------------------------------------- how they are drawn

    /** How far over they are (radians; over backwards: more than 0), {@code t} ticks after they kicked. */
    static float over(LegScene s, float t) {
        if (t < 0 || t > LegScene.KICK_TIME) {
            return 0;
        }
        float k = t / LegScene.KICK_TIME;
        return Mth.TWO_PI * k * k * (3 - 2 * k) * (s.dives() ? -1 : 1);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void before(RenderLivingEvent.Pre<?, ?> event) {
        restore();
        LivingEntity e = event.getEntity();
        LegScene s = event.getRenderer().getModel() instanceof HumanoidModel<?> ? LegScene.worn(e) : null;
        if (s == null) {
            return;
        }
        if (s.there(event.getPartialTick()) > .12f) {
            away((HumanoidModel<?>) event.getRenderer().getModel());
        }
        float a = over(s, s.sinceKick(event.getPartialTick()));
        if (a != 0) {
            // About their middle, over the way they face
            PoseStack ps = event.getPoseStack();
            float yaw = Mth.rotLerp(event.getPartialTick(), e.yBodyRotO, e.yBodyRot) * Mth.DEG_TO_RAD, h = e.getBbHeight() * .5f;
            ps.pushPose();
            ps.translate(0, h, 0);
            ps.mulPose(Axis.YP.rotation(-yaw));
            ps.mulPose(Axis.XP.rotation(-a));
            ps.mulPose(Axis.YP.rotation(yaw));
            ps.translate(0, -h, 0);
            turned = true;
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void after(RenderLivingEvent.Post<?, ?> event) {
        if (turned) {
            event.getPoseStack().popPose();
            turned = false;
        }
        restore();
    }

    private static void restore() {
        if (leg != null) {
            leg.visible = true;
        }
        if (pants != null) {
            pants.visible = true;
        }
        leg = pants = null;
    }

    private static void away(HumanoidModel<?> m) {
        if (m.rightLeg.visible) {
            m.rightLeg.visible = false;
            leg = m.rightLeg;
        }
        if (m instanceof PlayerModel<?> p && p.rightPants.visible) {
            p.rightPants.visible = false;
            pants = p.rightPants;
        }
    }

    /** Whether the leg is in the place of {@code e}'s own. */
    public static boolean worn(LivingEntity e) {
        LegScene s = LegScene.worn(e);
        return s != null && s.there(1) > .12f;
    }

    /** As much for whoever draws {@code player} (Epic Fight): the game shows it all again before each time. */
    public static void covered(PlayerModel<?> model, LivingEntity player) {
        LegScene s = LegScene.worn(player);
        if (s != null && s.there(1) > .12f) {
            model.rightLeg.visible = false;
            model.rightPants.visible = false;
        }
    }

    /** No legging nor boot over it on the one being drawn. */
    public static void noLegging(HumanoidModel<?> armour) {
        if (leg != null) {
            armour.rightLeg.visible = false;
        }
    }

    /** Once the model has its usual pose: turned over, the leg that kicks is thrown out straight, the other drawn up. */
    static void pose(HumanoidModel<?> m, LivingEntity e, float pt) {
        LegScene s = LegScene.worn(e);
        float t = s == null ? -1 : s.sinceKick(pt);
        if (t < 0 || t > LegScene.KICK_TIME + 2) {
            return;
        }
        float in = Mth.clamp(t / 3, 0, 1) * (1 - Mth.clamp((t - LegScene.KICK_TIME + 2) / 4, 0, 1)), out = Mth.clamp((t - 1) / 3, 0, 1) * (1 - Mth.clamp((t - 7) / 4, 0, 1));
        m.rightLeg.xRot = Mth.lerp(in, m.rightLeg.xRot, Mth.lerp(out, .5f, -1.75f));
        m.leftLeg.xRot = Mth.lerp(in, m.leftLeg.xRot, -.85f);
        m.rightArm.xRot = Mth.lerp(in, m.rightArm.xRot, .7f);
        m.leftArm.xRot = Mth.lerp(in, m.leftArm.xRot, .7f);
        m.rightArm.zRot = Mth.lerp(in, m.rightArm.zRot, .65f);
        m.leftArm.zRot = Mth.lerp(in, m.leftArm.zRot, -.65f);
    }

    /** How the leg stands, hung from a hip swung {@code swing} (radians; back: more than 0). */
    static LegRig.Stance stance(LegScene s, LivingEntity e, float swing, float pt) {
        float kick = s.sinceKick(pt), spring = s.sinceSpring(pt), dash = s.sinceDash(pt), age = e.tickCount + pt;
        boolean kicks = kick >= 0 && kick < LegScene.KICK_TIME;
        float bend = .10f + Math.max(0, swing) * .75f + (e.isCrouching() ? .45f : 0) + (e.onGround() ? 0 : .30f);
        if (kicks) {
            bend *= 1 - Mth.clamp(kick / 3, 0, 1);
        }
        // Driven in as it takes a fall, thrown out as it gives it back
        float squeezed = spring >= 0 && spring < 5 && s.how() != LegScene.IN_AIR ? Mth.sin(spring / 5 * Mth.PI) : e.isCrouching() ? .6f : 0;
        float loaded = Mth.clamp(dash / LegScene.DASH_EVERY, .15f, 1), lit = Math.max(.25f + .55f * loaded + .10f * Mth.sin(age * .13f), kicks ? 1 : 0);
        return new LegRig.Stance(s.there(pt), bend, kicks ? .75f : -bend * .55f - .05f, squeezed, Math.max(lit, 1 - Math.max(0, dash) / 10), age, s.seed());
    }
}
