package com.waylays.arcanes.compat.epicfight;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.RingBracersLayer;
import com.waylays.arcanes.client.render.magnet.IronArmorLayer;
import com.waylays.arcanes.client.render.terra.StoneArmorLayer;
import com.waylays.arcanes.entity.rings.RingBracers;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import yesman.epicfight.api.animation.Joint;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.utils.math.MathUtils;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.client.renderer.patched.layer.PatchedLayer;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Proxy;
import java.util.function.Consumer;

/**
 * The Rings' eight rings on the forearms of a player Epic Fight draws. Epic Fight draws a player's body itself, from
 * its own skeleton, and a layer it does not know is either left out or drawn on the plain arms it does not move: the
 * rings stayed where the arms would be standing still while the arms swung and struck. This layer takes the place of
 * {@link RingBracersLayer} in Epic Fight's player renderer and puts the four rings of each arm on its forearm bone
 * (Hand_R, Hand_L: from the elbow down to the hand), so that they go wherever the arm goes.
 * <p>
 * Epic Fight is told about it through the hook it calls when it builds its renderers. That hook moved between its
 * versions (a NeoForge event in 21.12, a hook of its own in 21.17), so both are looked for by what they carry rather
 * than by name; if neither is found the game goes on, with the rings as before. Client only; only loaded when Epic
 * Fight is there.
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public final class EfRingBracers extends PatchedLayer<LivingEntity, LivingEntityPatch<LivingEntity>, HumanoidModel<LivingEntity>,
        RenderLayer<LivingEntity, HumanoidModel<LivingEntity>>> {
    /** The forearm bones, right then left: each runs down its local Y from the elbow (0) to the hand (about .27). */
    private static final String[] FOREARMS = {"Hand_R", "Hand_L"};
    /** Where the four rings sit down the forearm, and how wide they are, in Epic Fight's units (blocks, before its 15/16). */
    private static final float FIRST = .035f, STEP = .065f, RADIUS = .17f;
    /** How many of Epic Fight's player renderers were given these rings (one at each build of its renderers). */
    private static int installs;

    @Override
    protected void renderLayer(LivingEntityPatch<LivingEntity> patch, LivingEntity entity, RenderLayer<LivingEntity, HumanoidModel<LivingEntity>> vanillaLayer,
            PoseStack poseStack, MultiBufferSource buffer, int packedLight, OpenMatrix4f[] poses, float bob, float yRot, float xRot, float partialTicks) {
        if (entity == null || entity.isInvisible() || poses == null) {
            return;
        }
        float shown = RingBracers.shown(entity.getId(), entity.level().getGameTime());
        if (shown <= .01f) {
            return;
        }
        Armature armature = patch.getArmature();
        if (armature == null) {
            return;
        }
        float age = entity.tickCount + partialTicks;
        for (int arm = 0; arm < FOREARMS.length; arm++) {
            String name = FOREARMS[arm];
            Joint joint = armature.searchJointByName(name);
            int id = joint == null ? -1 : joint.getId();
            if (id < 0 || id >= poses.length || poses[id] == null) {
                continue;
            }
            poseStack.pushPose();
            MathUtils.mulStack(poseStack, poses[id]);
            RingBracersLayer.forearm(poseStack, buffer, packedLight, shown, RingBracers.gone(entity.getId(), entity.level().getGameTime(), arm), age, 0, FIRST, STEP, RADIUS);
            poseStack.popPose();
        }
    }

    /** How many times Epic Fight's player renderer was given these rings, for the client test (debug/ClientSmokeTest). */
    public static int installs() {
        return installs;
    }

    /** Asks Epic Fight to draw the rings with this layer on its player renderer, once it builds it. Client only. */
    public static void register(IEventBus modBus) {
        try {
            // Epic Fight 21.17 and later: a hook of its own, the one that carries the renderers to modify
            Class<?> registry = Class.forName("yesman.epicfight.api.client.event.EpicFightClientEventHooks$Registry");
            for (Field f : registry.getFields()) {
                if (Modifier.isStatic(f.getModifiers()) && f.getGenericType().getTypeName().contains("ModifyEntity")) {
                    Object hook = f.get(null);
                    for (Method m : hook.getClass().getMethods()) {
                        if (m.getName().equals("registerEvent") && m.getParameterCount() == 1 && m.getParameterTypes()[0].isInterface()) {
                            call(m, hook, listener(m.getParameterTypes()[0]));
                            ArcanesOublies.LOGGER.info("The Rings' rings follow Epic Fight's arms (through its hook {})", f.getName());
                            return;
                        }
                    }
                }
            }
        } catch (ClassNotFoundException e) {
            // An older Epic Fight: its NeoForge event, below
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            ArcanesOublies.LOGGER.warn("The Rings' rings could not be put on Epic Fight's arms: {}", e.toString());
            return;
        }
        try {
            // Epic Fight 21.12: an event on the mod's bus
            Class<? extends Event> modify = (Class<? extends Event>) Class.forName("yesman.epicfight.api.client.neoevent.PatchedRenderersEvent$Modify");
            modBus.addListener(EventPriority.NORMAL, false, modify, (Consumer) (Consumer<Object>) EfRingBracers::modify);
            ArcanesOublies.LOGGER.info("The Rings' rings follow Epic Fight's arms (through its renderers' event)");
        } catch (ClassNotFoundException e) {
            ArcanesOublies.LOGGER.warn("The Rings' rings could not be put on Epic Fight's arms: no hook for its renderers was found");
        } catch (RuntimeException | LinkageError e) {
            ArcanesOublies.LOGGER.warn("The Rings' rings could not be put on Epic Fight's arms: {}", e.toString());
        }
    }

    /** {@code m} called on {@code target}, even when the class declaring it is not public (a hook's own kind). */
    private static Object call(Method m, Object target, Object... args) throws ReflectiveOperationException {
        try {
            m.setAccessible(true);
        } catch (RuntimeException e) {
            // Called as it is, then
        }
        return m.invoke(target, args);
    }

    /** A listener for Epic Fight's hook, of the kind it asks for: it hands each event it is given to {@link #modify}. */
    private static Object listener(Class<?> kind) {
        return Proxy.newProxyInstance(kind.getClassLoader(), new Class<?>[] {kind}, (proxy, method, args) -> {
            if (method.getDeclaringClass() == Object.class) {
                return switch (method.getName()) {
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> args != null && args.length == 1 && proxy == args[0];
                    default -> "Eclipse: the Rings' rings on Epic Fight's arms";
                };
            }
            if (method.isDefault()) {
                return java.lang.reflect.InvocationHandler.invokeDefault(proxy, method, args);
            }
            if (args != null && args.length >= 1) {
                modify(args[0]);
            }
            return null;
        });
    }

    /**
     * Epic Fight's renderers, being built (again at each reload of the resources): this layer put in place of
     * RingBracersLayer on the player's.
     */
    private static void modify(Object event) {
        if (event == null) {
            return;
        }
        try {
            Object renderer = null;
            // The event's getter for an entity type's renderer: one that gives a patched renderer, else any
            for (int pass = 0; pass < 2 && renderer == null; pass++) {
                for (Method m : event.getClass().getMethods()) {
                    if (m.getParameterCount() == 1 && m.getParameterTypes()[0] == EntityType.class && m.getReturnType() != void.class
                            && (pass == 1 || m.getReturnType().getSimpleName().contains("Renderer"))) {
                        renderer = call(m, event, EntityType.PLAYER);
                        if (renderer != null) {
                            break;
                        }
                    }
                }
            }
            if (renderer == null) {
                ArcanesOublies.LOGGER.warn("The Rings' rings could not be put on Epic Fight's arms: it gave no renderer for players");
                return;
            }
            // In place of the layer Epic Fight gave RingBracersLayer when it built the renderer (its own way of drawing a
            // layer it does not know, on the plain arms): its addPatchedLayer keeps a layer already there (21.17), its
            // addPatchedLayerAlways replaces it
            Method add;
            try {
                add = renderer.getClass().getMethod("addPatchedLayerAlways", Class.class, PatchedLayer.class);
            } catch (NoSuchMethodException e) {
                add = renderer.getClass().getMethod("addPatchedLayer", Class.class, PatchedLayer.class);
            }
            EfRingBracers layer = new EfRingBracers();
            call(add, renderer, RingBracersLayer.class, layer);
            // Earth and Stone's plates the same way
            call(add, renderer, StoneArmorLayer.class, new EfStoneArmor());
            // Magnetomancy's too
            call(add, renderer, IronArmorLayer.class, new EfIronArmor());
            // Arcane Steampunk's leg
            call(add, renderer, com.waylays.arcanes.client.render.steam.LegLayer.class, new EfLeg());
            // Its arm
            call(add, renderer, com.waylays.arcanes.client.render.steam.SteamArmLayer.class, new EfArm());
            // And Nightmare's blades of blood
            call(add, renderer, com.waylays.arcanes.client.render.nightmare.FangLayer.class, new EfFangs());
            // The staff's bracer
            call(add, renderer, com.waylays.arcanes.rp.holo.client.BracerLayer.class, new EfBracer());
            Object held = layerFor(renderer, RingBracersLayer.class);
            if (held == null || held == layer) {
                installs++;
            } else {
                ArcanesOublies.LOGGER.warn("The Rings' rings could not be put on Epic Fight's arms: it kept its own layer for them ({})",
                        held.getClass().getName());
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            ArcanesOublies.LOGGER.warn("The Rings' rings could not be put on Epic Fight's arms: {}", e.toString());
        }
    }

    /**
     * The layer {@code renderer} (Epic Fight's) holds for {@code layerClass}, read from its map of layers, or null if
     * that map cannot be read (then the layer put there is taken as held).
     */
    private static Object layerFor(Object renderer, Class<?> layerClass) {
        for (Class<?> c = renderer.getClass(); c != null; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField("patchedLayers");
                f.setAccessible(true);
                return f.get(renderer) instanceof java.util.Map<?, ?> m ? m.get(layerClass) : null;
            } catch (NoSuchFieldException e) {
                // Further up
            } catch (ReflectiveOperationException | RuntimeException e) {
                return null;
            }
        }
        return null;
    }
}
