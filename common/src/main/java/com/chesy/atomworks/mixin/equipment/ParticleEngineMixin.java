package com.chesy.atomworks.mixin.equipment;

import com.chesy.atomworks.content.equipment.EquipmentContent;
import com.chesy.atomworks.content.equipment.GasParticle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ParticleEngine.class)
public abstract class ParticleEngineMixin {
    @Shadow
    protected abstract <T extends ParticleOptions> void register(ParticleType<T> type, ParticleProvider<T> provider);

    @Inject(method = "registerProviders", at = @At("TAIL"))
    private void atomworks$registerGas(CallbackInfo info) {
        register(EquipmentContent.GAS_PARTICLE.get(), GasParticle::create);
    }
}
