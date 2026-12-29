package com.waylays.arcanes.client.model;

import com.waylays.arcanes.entity.creature.CreatureMob;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.KeyframeAnimations;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.AnimationState;
import org.joml.Vector3f;

import java.util.Map;

/**
 * The model of one of the addon's creatures ({@link CreatureMob}), played from its keyframe clips by name: its idle
 * (its guard while it fights, "CALM" at ease, mixed by how far its guard is up), its steps chosen by the way it moves
 * ("WALK", "WALK_BACK", "STRAFE_LEFT", "STRAFE_RIGHT", "RUN", "AIR"), the clip of its move's phase (stretched to the
 * phase's length when a game master changed it), "DODGE", "HURT", "DEATH"; and, in the /arcanes creature viewer, any one clip
 * looping on its own. A creature without one of the clips simply does without it. Subclasses add what hangs and flaps
 * ({@link #follow}).
 */
public abstract class CreatureModel<T extends CreatureMob> extends HierarchicalModel<T> {
    private static final float MAX_HEAD_YAW = 45;
    private static final float MAX_HEAD_PITCH = 30;

    private final Vector3f cache = new Vector3f();
    private final ModelPart root;
    private final ModelPart head;
    private final Map<String, AnimationDefinition> clips;
    private final float walkSpeed, walkScale, runSpeed, runScale;

    protected CreatureModel(ModelPart root, ModelPart head, Map<String, AnimationDefinition> clips, float walkSpeed, float walkScale,
                            float runSpeed, float runScale) {
        this.root = root;
        this.head = head;
        this.clips = clips;
        this.walkSpeed = walkSpeed;
        this.walkScale = walkScale;
        this.runSpeed = runSpeed;
        this.runScale = runScale;
    }

    /** Every clip of this creature, by name (for the viewer's list). */
    public Map<String, AnimationDefinition> clips() {
        return clips;
    }

    @Override
    public ModelPart root() {
        return root;
    }

    private void play(String name, long ms, float weight) {
        AnimationDefinition def = clips.get(name);
        if (def != null && weight > .01f) {
            KeyframeAnimations.animate(this, def, ms, Math.min(1, weight), cache);
        }
    }

    @Override
    public void setupAnim(T mob, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root().getAllParts().forEach(ModelPart::resetPose);
        shown(mob);
        String preview = mob.previewClip();
        if (preview != null) {
            AnimationDefinition def = clips.get(preview);
            if (def != null) {
                long length = (long) (def.lengthInSeconds() * 1000);
                // A clip that loops plays on; one that does not plays, holds a moment, and starts again
                long ms = (long) (ageInTicks * 50);
                KeyframeAnimations.animate(this, def, def.looping() ? ms : ms % (length + 700), 1, cache);
            }
            return;
        }
        if (mob.isDeadOrDying()) {
            AnimationDefinition death = clips.get("DEATH");
            if (death != null) {
                animate(mob.state("DEATH"), death, ageInTicks);
            }
            return;
        }
        float partial = Mth.clamp(ageInTicks - mob.tickCount, 0, 1);
        float ahead = mob.ahead(partial), aside = mob.aside(partial), rise = mob.rise(partial), air = mob.inAir(partial);
        boolean free = !mob.busy() || mob.getPhase() == CreatureMob.Phase.RECOVER;
        float guard = free ? (clips.containsKey("CALM") ? mob.guard(partial) : 1) : 1;
        float run = 0;
        // A creature whose idle lies under its moves keeps its steps under them too
        if (free || mob.keepsIdle()) {
            float stepping = Math.min(limbSwingAmount * walkScale, 1) * (1 - air);
            float back = Math.max(0, -ahead), fore = Math.max(0, ahead), side = Math.abs(aside);
            float sum = back + fore + side + 1.0E-4f;
            if (mob.isRunning() && clips.containsKey("RUN")) {
                run = Math.min(limbSwingAmount * runScale, 1) * (1 - air);
                play("RUN", (long) (limbSwing * 50 * runSpeed), run);
            } else {
                long ms = (long) (limbSwing * 50 * walkSpeed);
                boolean hasBack = clips.containsKey("WALK_BACK"), hasSide = clips.containsKey("STRAFE_LEFT");
                play("WALK", ms, stepping * (fore + (hasBack ? 0 : back) + (hasSide ? 0 : side)) / sum);
                play("WALK_BACK", ms, stepping * back / sum);
                play(aside > 0 ? "STRAFE_LEFT" : "STRAFE_RIGHT", ms, stepping * side / sum);
                play("CALM_ARMS", ms, stepping * (1 - guard) * (fore + back) / sum);
            }
            play("AIR", (long) (ageInTicks * 50), air);
            play("CALM", (long) (ageInTicks * 50), 1 - guard);
        }
        String phaseClip = mob.phaseClip();
        for (Map.Entry<String, AnimationState> e : mob.states().entrySet()) {
            String name = e.getKey();
            AnimationDefinition def = clips.get(name);
            if (def == null || name.equals("DEATH")) {
                continue;
            }
            AnimationState state = e.getValue();
            if (name.equals("IDLE")) {
                state.updateTime(ageInTicks, 1);
                if (state.isStarted()) {
                    play(name, state.getAccumulatedTime(), mob.keepsIdle() ? 1 : guard * (1 - run * .8f));
                }
                continue;
            }
            // A phase lasting longer (or shorter) than its clip, as a game master set it: the clip stretched to fit
            float speed = 1;
            if (name.equals(phaseClip) && mob.phaseLength() > 0) {
                speed = Mth.clamp(def.lengthInSeconds() * 20 / mob.phaseLength(), .25f, 4);
            }
            animate(state, def, ageInTicks, speed);
        }
        head.yRot += Mth.clamp(netHeadYaw, -MAX_HEAD_YAW, MAX_HEAD_YAW) * Mth.DEG_TO_RAD;
        head.xRot += Mth.clamp(headPitch, -MAX_HEAD_PITCH, MAX_HEAD_PITCH) * Mth.DEG_TO_RAD;
        follow(mob, ahead, aside, rise, ageInTicks);
    }

    /** What hangs and flaps follows how it moves (ahead, aside, up: smoothed, per tick times 4). Small. */
    protected void follow(T mob, float ahead, float aside, float rise, float age) {}

    /** Which parts show now (a knife drawn for a throw...), every frame, in the /arcanes creature viewer too. */
    protected void shown(T mob) {}
}
