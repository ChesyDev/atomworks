package com.chesy.atomworks;

import com.chesy.atomworks.content.bomb.BombContent;
import com.chesy.atomworks.content.control.ControlContent;
import com.chesy.atomworks.content.reaction.ReactionContent;
import com.chesy.atomworks.content.accelerator.AcceleratorContent;
import com.chesy.atomworks.content.chemistry.ChemistryContent;
import com.chesy.atomworks.content.decor.DecorContent;
import com.chesy.atomworks.content.equipment.EquipmentContent;
import com.chesy.atomworks.content.fusion.FusionContent;
import com.chesy.atomworks.content.gas.GasContent;
import com.chesy.atomworks.content.heat.HeatContent;
import com.chesy.atomworks.content.knowledge.KnowledgeContent;
import com.chesy.atomworks.content.nuclear.NuclearContent;
import com.chesy.atomworks.content.electric.ElectricContent;
import com.chesy.atomworks.content.power.PowerContent;
import com.chesy.atomworks.gametest.WorldgenTests;
import com.chesy.atomworks.machine.UpperHalfBlockEntity;
import com.chesy.atomworks.registry.ModRegistries;

public final class Atomworks {
    private Atomworks() {
    }

    /** Runs during mod construction on both sides. */
    public static void init() {
        ModRegistries.init();
        GasContent.init();
        ChemistryContent.init();
        HeatContent.init();
        PowerContent.init();
        ElectricContent.init();
        NuclearContent.init();
        ControlContent.init();
        BombContent.init();
        AcceleratorContent.init();
        FusionContent.init();
        EquipmentContent.init();
        ReactionContent.init();
        DecorContent.init();
        KnowledgeContent.init();
        UpperHalfBlockEntity.register();
        ModRegistries.initTabs();
        WorldgenTests.register();
    }
}
