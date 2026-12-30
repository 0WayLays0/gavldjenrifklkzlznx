package com.waylays.arcanes.merge;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.registry.ModCreativeTabs;
import fr.eclipse.creatures.EclipseCreatures;
import fr.eclipse.magies.EclipseMagies;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.IModBusEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforgespi.language.ModFileScanData;

import java.lang.annotation.ElementType;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * « Eclipse : Addon », merged into the mod (its classes, unchanged, are taken from addon/ by the build; see build.gradle): its schools, creatures, blocks and artefacts
 * keep the names they had, so that worlds and configurations made with it go on. It was a mod of its own, that the game started: here this one starts it, and gives it
 * its events. What it had of creative pages is laid out in the mod's own (see {@link ModCreativeTabs}); /eveil and its screens are as they were.
 */
public final class MergedAddon {
    /** The mod it was, and the two names its things go by. */
    private static final String OLD = "eclipse";
    public static final String MAGIC = EclipseMagies.MODID, CREATURES = EclipseCreatures.MODID;

    private MergedAddon() {}

    public static void start(IEventBus modBus, ModContainer container) {
        EclipseMagies.start(modBus, container);
        EclipseCreatures.start(modBus, container);
        subscribe(modBus);
        modBus.addListener(MergedAddon::emptyOldTabs);
    }

    /** What the game does for a mod's classes that listen to events: it only looks for those that bear the name of a mod there is. */
    private static void subscribe(IEventBus modBus) {
        String type = "L" + EventBusSubscriber.class.getName().replace('.', '/') + ";", dist = FMLEnvironment.dist.name();
        int found = 0;
        for (ModFileScanData.AnnotationData a : ModList.get().getModFileById(ArcanesOublies.MODID).getFile().getScanResult().getAnnotations()) {
            if (a.targetType() != ElementType.TYPE || !a.annotationType().getDescriptor().equals(type)) {
                continue;
            }
            Map<String, Object> said = a.annotationData();
            Object sides = said.get("value");
            if (!OLD.equals(said.get("modid")) || sides != null && !String.valueOf(sides).contains(dist)) {
                continue;
            }
            try {
                listen(Class.forName(a.clazz().getClassName(), true, MergedAddon.class.getClassLoader()), modBus);
                found++;
            } catch (ClassNotFoundException | IllegalAccessException e) {
                throw new IllegalStateException("The merged addon is not whole", e);
            }
        }
        ArcanesOublies.LOGGER.info("The merged addon listens with {} classes", found);
        if (found == 0) {
            throw new IllegalStateException("None of the merged addon's listeners were found");
        }
    }

    /** Each of a class's listeners goes by what it listens to, whatever bus the class says: some have both kinds. */
    private static void listen(Class<?> of, IEventBus modBus) throws IllegalAccessException {
        List<Method> all = Arrays.stream(of.getDeclaredMethods()).filter(m -> Modifier.isStatic(m.getModifiers()) && m.isAnnotationPresent(SubscribeEvent.class)).toList();
        long mods = all.stream().filter(MergedAddon::ofTheModBus).count();
        if (mods == 0 || mods == all.size()) {
            if (!all.isEmpty()) {
                (mods == 0 ? NeoForge.EVENT_BUS : modBus).register(of);
            }
            return;
        }
        for (Method m : all) {
            m.setAccessible(true);
            listen(m, MethodHandles.lookup().unreflect(m).asType(MethodType.methodType(void.class, Event.class)), ofTheModBus(m) ? modBus : NeoForge.EVENT_BUS);
        }
    }

    private static boolean ofTheModBus(Method m) {
        return IModBusEvent.class.isAssignableFrom(m.getParameterTypes()[0]);
    }

    @SuppressWarnings("unchecked")
    private static void listen(Method m, MethodHandle call, IEventBus bus) {
        SubscribeEvent how = m.getAnnotation(SubscribeEvent.class);
        bus.addListener(how.priority(), how.receiveCanceled(), (Class<Event>) m.getParameterTypes()[0], event -> {
            try {
                call.invokeExact(event);
            } catch (RuntimeException | Error e) {
                throw e;
            } catch (Throwable e) {
                throw new IllegalStateException("In " + m, e);
            }
        });
    }

    /** Its own creative pages are left empty, so that the game does not show them: all of it is in the mod's. */
    private static void emptyOldTabs(BuildCreativeModeTabContentsEvent event) {
        String of = event.getTabKey().location().getNamespace();
        if (of.equals(MAGIC) || of.equals(CREATURES)) {
            for (ItemStack stack : List.copyOf(event.getParentEntries())) {
                event.remove(stack, CreativeModeTab.TabVisibility.PARENT_TAB_ONLY);
            }
            for (ItemStack stack : List.copyOf(event.getSearchEntries())) {
                event.remove(stack, CreativeModeTab.TabVisibility.SEARCH_TAB_ONLY);
            }
        }
    }

    /** Every spell it brought, in the order it adds them. */
    public static List<AbstractSpell> spells() {
        return SpellRegistry.REGISTRY.stream().filter(s -> s.getSpellResource().getNamespace().equals(MAGIC)).toList();
    }
}
