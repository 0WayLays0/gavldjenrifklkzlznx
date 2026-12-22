package com.waylays.arcanes.client.render.illusion;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.illusion.Figment;
import com.waylays.arcanes.entity.illusion.IllusionScene;
import com.waylays.arcanes.rp.client.RpClient;
import com.waylays.arcanes.spells.mixin.LivingEntityRendererInvoker;
import com.waylays.arcanes.spells.mixin.PlayerRendererInvoker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Someone's look on another's body: a stand-in that is in no world, that moves as the body does and is drawn in its place.
 * A figment has that of its caster, one in disguise that of whoever they chose.
 * <p>
 * A player's skin is asked of the game anew at each frame, by the very ways the game asks it for them: whatever they are
 * seen with (a skin put on by another mod such as Quick Skin, however fine, its slim or wide arms, its cape), their images
 * are seen with too.
 */
final class Likeness {
    /** By the body they are on (render thread only). */
    private static final Map<Integer, Likeness> ALL = new HashMap<>();
    /** What could not be drawn on a stand-in, once: not tried again. */
    private static final Set<Class<?>> REFUSED = new HashSet<>();
    private static final EquipmentSlot[] WORN = {EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD};
    private static final int KEPT = 100;

    private final LivingEntity body, as;
    /** Which figment, which mask: another one is another look. */
    private final int of;
    /** What is in hand, and worn, is the body's (a figment's own is its caster's; a mask has its own armour). */
    private final boolean hands, worn;
    private int synced = Integer.MIN_VALUE;
    private long used;

    private Likeness(LivingEntity body, LivingEntity as, int of, boolean hands, boolean worn) {
        this.body = body;
        this.as = as;
        this.of = of;
        this.hands = hands;
        this.worn = worn;
    }

    // ---------------------------------------------------------------- whose

    /** The look of a figment. */
    @Nullable
    static Likeness of(Figment f) {
        Likeness known = known(f, f.getId());
        if (known != null) {
            return known;
        }
        if (!(f.level() instanceof ClientLevel level) || f.likeness() == null) {
            return null;
        }
        LivingEntity original = f.original(), as = null;
        if (original != null && !(original instanceof Player) && f.role() != Figment.Role.GUARD) {
            as = creature(level, original.getType(), new CompoundTag());
        }
        if (as == null) {
            as = new Stand(level, new GameProfile(f.likeness(), "Figment"), f);
        }
        return keep(new Likeness(f, as, f.getId(), true, true));
    }

    /** The look {@code mask} gives to {@code body}. */
    @Nullable
    static Likeness of(LivingEntity body, IllusionScene mask) {
        Likeness known = known(body, mask.getId());
        if (known != null) {
            return known;
        }
        CompoundTag look = mask.look();
        if (!(body.level() instanceof ClientLevel level) || look.isEmpty()) {
            return null;
        }
        if (look.hasUUID("who")) {
            String name = look.getString("name");
            Stand as = new Stand(level, new GameProfile(look.getUUID("who"), name.isEmpty() ? "Someone" : name), body);
            ListTag armour = look.getList("ArmorItems", Tag.TAG_COMPOUND);
            for (int i = 0; i < Math.min(WORN.length, armour.size()); i++) {
                as.setItemSlot(WORN[i], ItemStack.parseOptional(level.registryAccess(), armour.getCompound(i)));
            }
            return keep(new Likeness(body, as, mask.getId(), true, false));
        }
        EntityType<?> type = EntityType.byString(look.getString("id")).orElse(null);
        LivingEntity as = type == null ? null : creature(level, type, look.getCompound("shows"));
        return as == null ? null : keep(new Likeness(body, as, mask.getId(), false, false));
    }

    @Nullable
    private static LivingEntity creature(ClientLevel level, EntityType<?> type, CompoundTag shows) {
        try {
            Entity made = type.create(level);
            if (!(made instanceof LivingEntity as)) {
                return null;
            }
            if (!shows.isEmpty()) {
                as.load(shows.copy());
            }
            return as;
        } catch (RuntimeException e) {
            ArcanesOublies.LOGGER.warn("No look could be made of {}", type, e);
            return null;
        }
    }

    @Nullable
    private static Likeness known(LivingEntity body, int of) {
        Likeness l = ALL.get(body.getId());
        return l != null && l.body == body && l.of == of ? l : null;
    }

    private static Likeness keep(Likeness l) {
        ALL.put(l.body.getId(), l);
        l.used = l.body.level().getGameTime();
        return l;
    }

    /** Those not seen for a while are let go. */
    static void prune(long now) {
        if (!ALL.isEmpty()) {
            ALL.values().removeIf(l -> l.body.isRemoved() || Math.abs(now - l.used) > KEPT);
        }
    }

    static void clear() {
        ALL.clear();
    }

    /** The stand-in itself, as it is now. */
    LivingEntity as() {
        sync();
        return as;
    }

    /** The name over its head: that of whoever it looks like. */
    Component name() {
        return as instanceof Stand stand && stand.original() != null ? stand.original().getDisplayName() : body instanceof Figment ? body.getDisplayName()
                : Component.literal(as instanceof Player p ? p.getGameProfile().getName() : "");
    }

    // ---------------------------------------------------------------- as its body does

    private void sync() {
        used = body.level().getGameTime();
        if (synced == body.tickCount) {
            return;
        }
        synced = body.tickCount;
        as.tickCount = body.tickCount;
        as.setPos(body.getX(), body.getY(), body.getZ());
        as.xo = body.xo;
        as.yo = body.yo;
        as.zo = body.zo;
        as.xOld = body.xOld;
        as.yOld = body.yOld;
        as.zOld = body.zOld;
        as.setYRot(body.getYRot());
        as.setXRot(body.getXRot());
        as.yRotO = body.yRotO;
        as.xRotO = body.xRotO;
        as.yBodyRot = body.yBodyRot;
        as.yBodyRotO = body.yBodyRotO;
        as.yHeadRot = body.yHeadRot;
        as.yHeadRotO = body.yHeadRotO;
        as.setDeltaMovement(body.getDeltaMovement());
        as.setOnGround(body.onGround());
        as.swinging = body.swinging;
        as.swingTime = body.swingTime;
        as.swingingArm = body.swingingArm;
        as.attackAnim = body.attackAnim;
        as.oAttackAnim = body.oAttackAnim;
        as.hurtTime = body.hurtTime;
        as.hurtDuration = body.hurtDuration;
        as.walkAnimation.update(body.walkAnimation.speed(), 1);
        if (as instanceof Stand stand) {
            stand.setPose(body.getPose());
            stand.setShiftKeyDown(body.isShiftKeyDown());
            stand.setMainArm(body.getMainArm());
            stand.cloak();
        }
        if (worn) {
            for (EquipmentSlot slot : WORN) {
                as.setItemSlot(slot, body.getItemBySlot(slot));
            }
        }
        if (hands) {
            as.setItemSlot(EquipmentSlot.MAINHAND, body.getMainHandItem());
            as.setItemSlot(EquipmentSlot.OFFHAND, body.getOffhandItem());
        }
    }

    /** A player who is not there, in all points like one who may be. */
    private static final class Stand extends RemotePlayer {
        /** Null while it is being made (the game asks it things already). */
        @Nullable
        private final LivingEntity body;

        Stand(ClientLevel level, GameProfile who, LivingEntity body) {
            super(level, who);
            this.body = body;
        }

        /** The one it looks like, if they are here to be seen. */
        @Nullable
        AbstractClientPlayer original() {
            return level().getPlayerByUUID(getUUID()) instanceof AbstractClientPlayer p ? p : null;
        }

        /** The one whose hands do what its own are seen to do. */
        @Nullable
        private LivingEntity doing() {
            if (body instanceof Figment f) {
                return f.role() == Figment.Role.REFLECTION || f.role() == Figment.Role.PROJECTION ? f.original() : null;
            }
            return body;
        }

        /** Asked each time: whatever skin they are seen with now, by whichever mod it was put on. */
        @Override
        public PlayerSkin getSkin() {
            AbstractClientPlayer original = body == null ? null : original();
            return original != null ? original.getSkin() : super.getSkin();
        }

        @Override
        public boolean isModelPartShown(PlayerModelPart part) {
            AbstractClientPlayer original = body == null ? null : original();
            return original == null || original.isModelPartShown(part);
        }

        @Override
        public boolean isSpectator() {
            return false;
        }

        @Override
        public float getSwimAmount(float partialTicks) {
            return body == null ? 0 : body.getSwimAmount(partialTicks);
        }

        @Override
        public boolean isFallFlying() {
            return body != null && body.isFallFlying();
        }

        @Override
        public int getFallFlyingTicks() {
            return body == null ? 0 : body.getFallFlyingTicks();
        }

        @Override
        public boolean isUsingItem() {
            LivingEntity e = doing();
            return e != null && e.isUsingItem();
        }

        @Override
        public InteractionHand getUsedItemHand() {
            LivingEntity e = doing();
            return e == null ? InteractionHand.MAIN_HAND : e.getUsedItemHand();
        }

        @Override
        public ItemStack getUseItem() {
            LivingEntity e = doing();
            return e == null ? ItemStack.EMPTY : e.getUseItem();
        }

        @Override
        public int getUseItemRemainingTicks() {
            LivingEntity e = doing();
            return e == null ? 0 : e.getUseItemRemainingTicks();
        }

        @Override
        public int getTicksUsingItem() {
            LivingEntity e = doing();
            return e == null ? 0 : e.getTicksUsingItem();
        }

        /** The cape hangs behind, as the game has it. */
        void cloak() {
            xCloakO = xCloak;
            yCloakO = yCloak;
            zCloakO = zCloak;
            double x = getX() - xCloak, y = getY() - yCloak, z = getZ() - zCloak;
            if (x * x + y * y + z * z > 100) {
                xCloak = xCloakO = getX();
                yCloak = yCloakO = getY();
                zCloak = zCloakO = getZ();
            } else {
                xCloak += x * .25;
                yCloak += y * .25;
                zCloak += z * .25;
            }
            oBob = bob;
            bob += ((onGround() ? Math.min(.1f, (float) getDeltaMovement().horizontalDistance()) : 0) - bob) * .4f;
        }
    }

    // ---------------------------------------------------------------- drawing

    /** Drawn just as the one it looks like would be, the pose at the body's feet. */
    void draw(float pt, PoseStack ps, MultiBufferSource buffer, int light) {
        sync();
        draw(as, body, as instanceof Stand stand ? stand.original() : null, pt, ps, buffer, light);
    }

    /**
     * {@code as} drawn in the place of {@code body} (which may be itself), with all it wears and holds, in
     * LivingEntityRenderer's own words: as the game would, but asking no one (a mod that draws bodies its own way would
     * draw the wrong one). {@code original}: whose charms and trinkets it is seen with.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    static void draw(LivingEntity as, LivingEntity body, @Nullable LivingEntity original, float pt, PoseStack from, MultiBufferSource buffer, int light) {
        EntityRenderer found = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(as);
        // Whatever happens in it, the pose given is left as it was
        PoseStack ps = copy(from);
        float turned = Mth.rotLerp(pt, body.yBodyRotO, body.yBodyRot);
        if (!(found instanceof LivingEntityRenderer renderer)) {
            if (!REFUSED.contains(found.getClass())) {
                try {
                    found.render(as, turned, pt, ps, buffer, light);
                } catch (RuntimeException e) {
                    refuse(found.getClass(), e);
                }
            }
            return;
        }
        EntityModel model = renderer.getModel();
        LivingEntityRendererInvoker invoker = (LivingEntityRendererInvoker) renderer;
        if (found instanceof PlayerRenderer && as instanceof AbstractClientPlayer player) {
            ((PlayerRendererInvoker) found).arcanes$setModelProperties(player);
        }
        boolean sits = body.isPassenger() && body.getVehicle() != null && body.getVehicle().shouldRiderSit();
        model.attackTime = as.getAttackAnim(pt);
        model.riding = sits;
        model.young = as.isBaby();
        float head = Mth.wrapDegrees(Mth.rotLerp(pt, body.yHeadRotO, body.yHeadRot) - turned), pitch = Mth.lerp(pt, body.xRotO, body.getXRot());
        float size = body.getScale(), bob = as.tickCount + pt, speed = 0, swing = 0;
        ps.scale(size, size, size);
        invoker.arcanes$setupRotations(as, ps, bob, turned, pt, size);
        ps.scale(-1, -1, 1);
        invoker.arcanes$scale(as, ps, pt);
        ps.translate(0, -1.501f, 0);
        if (!sits) {
            speed = Math.min(1, as.walkAnimation.speed(pt));
            swing = as.walkAnimation.position(pt) * (as.isBaby() ? 3 : 1);
        }
        model.prepareMobModel(as, swing, speed, pt);
        model.setupAnim(as, swing, speed, bob, head, pitch);
        model.renderToBuffer(ps, buffer.getBuffer(model.renderType(renderer.getTextureLocation(as))), light, LivingEntityRenderer.getOverlayCoords(body, 0), -1);
        for (RenderLayer layer : invoker.arcanes$layers()) {
            Class<?> kind = layer.getClass();
            if (REFUSED.contains(kind)) {
                continue;
            }
            // What hangs at a belt or round a neck is known of the true one only
            LivingEntity bearer = kind.getName().contains("curios") ? original : as;
            if (bearer == null) {
                continue;
            }
            try {
                layer.render(copy(ps), buffer, light, bearer, swing, speed, pt, bob, head, pitch);
            } catch (RuntimeException e) {
                refuse(kind, e);
            }
        }
    }

    private static void refuse(Class<?> kind, RuntimeException e) {
        REFUSED.add(kind);
        ArcanesOublies.LOGGER.warn("{} cannot be drawn on an illusion; illusions go without it", kind.getName(), e);
    }

    private static PoseStack copy(PoseStack from) {
        PoseStack ps = new PoseStack();
        ps.last().pose().set(from.last().pose());
        ps.last().normal().set(from.last().normal());
        ps.last().trustedNormals = from.last().trustedNormals;
        return ps;
    }

    // ---------------------------------------------------------------- the name

    /** Whether the name of {@code body} is to be read over it, as for any player. */
    static boolean named(LivingEntity body) {
        Minecraft mc = Minecraft.getInstance();
        double far = body.isDiscrete() ? 32 : 64;
        return Minecraft.renderNames() && RpClient.nameplates() && mc.getCameraEntity() != body && mc.getEntityRenderDispatcher().distanceToSqr(body) < far * far;
    }

    /** {@code name}, {@code high} over the pose given, as the game writes it over a player. */
    static void name(Component name, float high, boolean discrete, PoseStack ps, MultiBufferSource buffer, int light) {
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        ps.pushPose();
        ps.translate(0, high + .5f, 0);
        ps.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
        ps.scale(.025f, -.025f, .025f);
        Matrix4f at = ps.last().pose();
        float x = -font.width(name) / 2f;
        int back = (int) (mc.options.getBackgroundOpacity(.25f) * 255) << 24;
        font.drawInBatch(name, x, 0, 0x20FFFFFF, false, at, buffer, discrete ? Font.DisplayMode.NORMAL : Font.DisplayMode.SEE_THROUGH, back, light);
        if (!discrete) {
            font.drawInBatch(name, x, 0, -1, false, at, buffer, Font.DisplayMode.NORMAL, 0, light);
        }
        ps.popPose();
    }

    /** Whose skin {@code who} is, for those who ask (the arm one sees of oneself in disguise). */
    @Nullable
    AbstractClientPlayer player() {
        return as() instanceof AbstractClientPlayer p ? p : null;
    }
}
