package com.waylays.arcanes.spells.mixin;

import com.waylays.arcanes.merge.MergedAddon;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.item.UniqueSpellBook;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The spellbooks of the merged addon's schools are books to fill, as the mod's own: new, they have twelve empty places, for any scroll. One that was made when they came
 * with their spells keeps those, and is given the places it lacks.
 */
@Mixin(value = UniqueSpellBook.class, remap = false)
public abstract class UniqueSpellBookMixin {
    @Unique
    private static final int ARCANES$PLACES = 12;

    @Unique
    private boolean arcanes$merged() {
        return BuiltInRegistries.ITEM.getKey((Item) (Object) this).getNamespace().equals(MergedAddon.MAGIC);
    }

    @Inject(method = "initializeSpellContainer", at = @At("HEAD"), cancellable = true)
    private void arcanes$emptyPlaces(ItemStack stack, CallbackInfo ci) {
        if (stack == null || !arcanes$merged()) {
            return;
        }
        ci.cancel();
        if (!ISpellContainer.isSpellContainer(stack)) {
            ISpellContainer.set(stack, ISpellContainer.create(ARCANES$PLACES, true, true));
        } else if (ISpellContainer.get(stack).getMaxSpellCount() < ARCANES$PLACES) {
            var book = ISpellContainer.get(stack).mutableCopy();
            book.setMaxSpellCount(ARCANES$PLACES);
            ISpellContainer.set(stack, book.toImmutable());
        }
    }

    /** Not one that says it is unique, which is what one that cannot be changed says. */
    @Inject(method = "isUnique", at = @At("HEAD"), cancellable = true)
    private void arcanes$notUnique(CallbackInfoReturnable<Boolean> cir) {
        if (arcanes$merged()) {
            cir.setReturnValue(false);
        }
    }
}
