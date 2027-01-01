package fr.eclipse.magies.mixin;

import com.waylays.arcanes.ArcanesOublies;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import yesman.epicfight.api.asset.JsonAssetLoader;

/**
 * Epic Fight looks for the movements of a name's animations in the mod of that name: those of the merged addon's two names are in this one. (In the place of the addon's own
 * class, that sent it to the mod the addon was: nothing was found there any more, and its weapons had no blows.)
 */
@Pseudo
@Mixin(value = JsonAssetLoader.class, remap = false)
abstract class EpicFilesMixin {
    @ModifyArg(method = "<init>(Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/resources/ResourceLocation;)V", at = @At(value = "INVOKE",
            target = "Lnet/neoforged/fml/ModList;getModContainerById(Ljava/lang/String;)Ljava/util/Optional;"))
    private String eclipse$home(String mod) {
        return mod.equals("eclipse_magies") || mod.equals("eclipse_creatures") ? ArcanesOublies.MODID : mod;
    }
}
