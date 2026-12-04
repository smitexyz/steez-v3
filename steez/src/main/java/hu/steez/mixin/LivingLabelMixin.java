package hu.steez.mixin;

import hu.steez.module.ModuleManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Harmadik személyű nézetben a saját nametag is látszik. (A teljes leírás megadva: ha a metódus nem egyezik, a mixin kihagyódik.) */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingLabelMixin {
    @Inject(method = "hasLabel(Lnet/minecraft/entity/LivingEntity;D)Z", at = @At("RETURN"), cancellable = true, require = 0)
    private void steez$ownLabel(LivingEntity entity, double d, CallbackInfoReturnable<Boolean> cir) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (entity != mc.player) return;
        if (ModuleManager.myTag == null || !ModuleManager.myTag.enabled || !ModuleManager.myTag.getBool("In-world (3rd person)")) return;
        if (mc.options.getPerspective().isFirstPerson()) return;
        cir.setReturnValue(true);
    }
}
