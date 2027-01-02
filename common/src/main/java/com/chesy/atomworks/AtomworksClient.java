package com.chesy.atomworks;

import com.chesy.atomworks.content.bomb.BombClient;
import com.chesy.atomworks.content.control.ControlClient;
import com.chesy.atomworks.content.accelerator.AcceleratorClient;
import com.chesy.atomworks.content.chemistry.ChemistryClient;
import com.chesy.atomworks.content.decor.DecorClient;
import com.chesy.atomworks.content.equipment.EquipmentClient;
import com.chesy.atomworks.content.fusion.FusionClient;
import com.chesy.atomworks.content.gas.GasClient;
import com.chesy.atomworks.content.heat.HeatClient;
import com.chesy.atomworks.content.knowledge.KnowledgeClient;
import com.chesy.atomworks.content.nuclear.NuclearClient;
import com.chesy.atomworks.content.electric.ElectricClient;
import com.chesy.atomworks.content.power.PowerClient;
import com.chesy.atomworks.event.ClientEvents;
import com.chesy.atomworks.platform.ClientServices;
import com.chesy.atomworks.ponder.AtomworksPonderPlugin;
import com.chesy.atomworks.registry.ModBlocks;
import net.minecraft.client.renderer.RenderType;

public final class AtomworksClient {
    private AtomworksClient() {
    }

    /** Runs during mod construction on the client, before models are loaded. Partial models have to be created here. */
    public static void init() {
        ModBlocks.ORES.forEach(ore -> ClientServices.CLIENT.setRenderLayer(ore, RenderType::cutout));
        GasClient.init();
        ChemistryClient.init();
        HeatClient.init();
        PowerClient.init();
        ElectricClient.init();
        NuclearClient.init();
        ControlClient.init();
        BombClient.init();
        AcceleratorClient.init();
        FusionClient.init();
        EquipmentClient.init();
        DecorClient.init();
        KnowledgeClient.init();
        ClientEvents.SETUP.add(AtomworksPonderPlugin::register);
    }
}
