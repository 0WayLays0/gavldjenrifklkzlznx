package com.waylays.arcanes.compat.epicnpc;

import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.ConcurrentModificationException;
import java.util.HashSet;
import java.util.Set;

/**
 * What Arcanes reads of a Custom NPCs NPC, by reflection (Custom NPCs is not needed to build Arcanes): the mob it is
 * disguised as, the size set in its menu, whether "Basic Limited Renderer" is on, the body parts hidden in its model
 * menu, and the armour layer of its renderer. Every read gives up quietly (null, 5, false, nothing hidden) if Custom NPCs
 * changes.
 */
public final class Cnpc {
    private static boolean failed;
    private static Field modelData;
    private static Method getEntity;
    private static Field simpleRender;
    private static Field display;
    private static Method getSize;
    private static Field hiddenParts;
    private static boolean hiddenFailed;

    private Cnpc() {}

    /** The mob the NPC is disguised as in Custom NPCs' model menu, or null (it looks like a person). */
    public static LivingEntity disguise(Entity npc) {
        Object data = modelData(npc);
        if (data == null) {
            return null;
        }
        try {
            if (getEntity == null) {
                for (Method m : data.getClass().getMethods()) {
                    if (m.getName().equals("getEntity") && m.getParameterCount() == 1) {
                        getEntity = m;
                        break;
                    }
                }
                if (getEntity == null) {
                    return give("ModelData.getEntity");
                }
            }
            return getEntity.invoke(data, npc) instanceof LivingEntity e ? e : null;
        } catch (ReflectiveOperationException | RuntimeException ex) {
            return give(ex.toString());
        }
    }

    /** Whether "Basic Limited Renderer" is on in the NPC's model menu. */
    public static boolean simpleRender(Entity npc) {
        Object data = modelData(npc);
        if (data == null) {
            return false;
        }
        try {
            if (simpleRender == null) {
                simpleRender = data.getClass().getField("simpleRender");
            }
            return simpleRender.getBoolean(data);
        } catch (ReflectiveOperationException | RuntimeException ex) {
            give(ex.toString());
            return false;
        }
    }

    /**
     * The body parts hidden in the NPC's model menu, by the names of Custom NPCs' {@code BodyPart}s (HEAD, BODY,
     * LEFT_ARM, RIGHT_ARM, LEFT_LEG, RIGHT_LEG...), or none. Custom NPCs hides the layer of the skin over a part with
     * it (the hat with the head, the jacket with the body, a sleeve with its arm, a trouser leg with its leg) and never
     * alone.
     */
    public static Set<String> hiddenParts(Entity npc) {
        if (hiddenFailed) {
            return Set.of();
        }
        Object data = modelData(npc);
        if (data == null) {
            return Set.of();
        }
        try {
            if (hiddenParts == null) {
                hiddenParts = data.getClass().getField("hiddenParts");
            }
            if (!(hiddenParts.get(data) instanceof Collection<?> parts) || parts.isEmpty()) {
                return Set.of();
            }
            Set<String> out = new HashSet<>();
            for (Object part : parts) {
                if (part instanceof Enum<?> e) {
                    out.add(e.name());
                } else if (part != null) {
                    out.add(part.toString());
                }
            }
            return out;
        } catch (ConcurrentModificationException ex) {
            // Changed in its menu while being read: as it was, until the next frame
            return Set.of();
        } catch (ReflectiveOperationException | RuntimeException ex) {
            hiddenFailed = true;
            ArcanesOublies.LOGGER.warn("Custom NPCs' hidden body parts could not be read ({}): its NPCs show all of theirs under Epic Fight",
                    ex.toString());
            return Set.of();
        }
    }

    /**
     * Dresses the NPC in the skin at {@code texture} (a resource, as typed in Custom NPCs' display menu), before it is
     * added to the world (for the client test). Whether it could.
     */
    public static boolean setSkin(Entity npc, String texture) {
        try {
            Field f = field(npc.getClass(), "display");
            Object d = f == null ? null : f.get(npc);
            if (d == null) {
                return false;
            }
            for (Method m : d.getClass().getMethods()) {
                if (m.getName().equals("setSkinTexture") && m.getParameterCount() == 1 && m.getParameterTypes()[0] == String.class) {
                    m.invoke(d, texture);
                    return true;
                }
            }
            Field t = field(d.getClass(), "texture");
            if (t == null || t.getType() != String.class) {
                return false;
            }
            t.set(d, texture);
            return true;
        } catch (ReflectiveOperationException | RuntimeException ex) {
            ArcanesOublies.LOGGER.warn("Could not dress a Custom NPCs NPC in {}: {}", texture, ex.toString());
            return false;
        }
    }

    /** A class of Custom NPCs by name (one of its renderers' layers, for one), or null. */
    public static Class<?> type(String name) {
        try {
            return Class.forName(name, false, Cnpc.class.getClassLoader());
        } catch (ClassNotFoundException | LinkageError ex) {
            return null;
        }
    }

    /** The NPC's size in its display menu (5 is a person's size). */
    public static int size(Entity npc) {
        if (failed) {
            return 5;
        }
        try {
            if (display == null) {
                display = field(npc.getClass(), "display");
            }
            Object d = display == null ? null : display.get(npc);
            if (d == null) {
                return 5;
            }
            if (getSize == null) {
                getSize = d.getClass().getMethod("getSize");
            }
            return getSize.invoke(d) instanceof Integer i ? i : 5;
        } catch (ReflectiveOperationException | RuntimeException ex) {
            give(ex.toString());
            return 5;
        }
    }

    /** A public field of a Custom NPCs object (its renderer's armour layer, for one), or null. */
    public static Object publicField(Object owner, String name) {
        if (owner == null || failed) {
            return null;
        }
        try {
            return owner.getClass().getField(name).get(owner);
        } catch (ReflectiveOperationException | RuntimeException ex) {
            return null;
        }
    }

    private static Object modelData(Entity npc) {
        if (failed || npc == null) {
            return null;
        }
        try {
            if (modelData == null) {
                modelData = field(npc.getClass(), "modelData");
                if (modelData == null) {
                    return null;
                }
            }
            return modelData.getDeclaringClass().isInstance(npc) ? modelData.get(npc) : null;
        } catch (ReflectiveOperationException | RuntimeException ex) {
            give(ex.toString());
            return null;
        }
    }

    private static Field field(Class<?> type, String name) {
        for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException ignored) {
                // keep looking in the parent class
            }
        }
        return null;
    }

    private static <T> T give(String why) {
        if (!failed) {
            failed = true;
            ArcanesOublies.LOGGER.warn("Custom NPCs could not be read ({}): its NPCs keep Epic Fight's plain human body", why);
        }
        return null;
    }
}
