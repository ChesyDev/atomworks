package com.chesy.atomworks.registry;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.platform.Services;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;

public final class ModSounds {
    public static final RegistryHandler<SoundEvent> ELECTROLYZER_HUM = sound("electrolyzer_hum");
    public static final RegistryHandler<SoundEvent> ARC_CRACKLE = sound("arc_crackle");
    public static final RegistryHandler<SoundEvent> CENTRIFUGE_SPIN = sound("centrifuge_spin");
    public static final RegistryHandler<SoundEvent> LASER_ETCH = sound("laser_etch");
    public static final RegistryHandler<SoundEvent> TURBINE_LOOP = sound("turbine_loop");
    public static final RegistryHandler<SoundEvent> CRYO_PUMP = sound("cryo_pump");
    public static final RegistryHandler<SoundEvent> GAS_HISS = sound("gas_hiss");
    public static final RegistryHandler<SoundEvent> CRYSTAL_CHIME = sound("crystal_chime");
    public static final RegistryHandler<SoundEvent> REACTOR_HUM = sound("reactor_hum");
    public static final RegistryHandler<SoundEvent> REACTOR_ALARM = sound("reactor_alarm");
    public static final RegistryHandler<SoundEvent> ALARM_SIREN = sound("alarm_siren");
    public static final RegistryHandler<SoundEvent> NUCLEAR_BLAST = sound("nuclear_blast");
    public static final RegistryHandler<SoundEvent> GEIGER_CLICK = sound("geiger_click");
    public static final RegistryHandler<SoundEvent> ACCELERATOR_PULSE = sound("accelerator_pulse");
    public static final RegistryHandler<SoundEvent> COLLISION = sound("collision");
    public static final RegistryHandler<SoundEvent> FUSION_LOOP = sound("fusion_loop");
    public static final RegistryHandler<SoundEvent> DISCOVER = sound("discover");

    private ModSounds() {
    }

    static void init() {
    }

    private static RegistryHandler<SoundEvent> sound(String id) {
        return Services.REGISTRY.register(Registries.SOUND_EVENT, id, () -> SoundEvent.createVariableRangeEvent(Constants.id(id)));
    }
}
