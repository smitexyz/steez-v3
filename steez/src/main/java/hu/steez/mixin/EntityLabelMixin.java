package hu.steez.mixin;

import hu.steez.module.ModuleManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Ugyanez az általános EntityRenderer szinten (ha a pontos metódus nem egyezik, kihagyódik). */
@Mixin(EntityRenderer.class)
public abstract class EntityLabelMixin {
    @Inject(method = "hasLabel(Lnet/minecraft/entity/Entity;D)Z", at = @At("RETURN"), cancellable = true, require = 0)
    private void steez$ownLabel(Entity entity, double d, CallbackInfoReturnable<Boolean> cir) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (entity != mc.player) return;
        if (ModuleManager.myTag == null || !ModuleManager.myTag.enabled || !ModuleManager.myTag.getBool("In-world (3rd person)")) return;
        if (mc.options.getPerspective().isFirstPerson()) return;
        cir.setReturnValue(true);
    }
}
