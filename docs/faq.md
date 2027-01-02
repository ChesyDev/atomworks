# FAQ

### My machine does nothing

Wear Engineer's Goggles and look at it. It tells you what it is waiting for: more speed, heat from below, a catalyst or room for the results. See [how machines work](/machines/).

### Does it need RF or FE?

No. Everything runs on Create rotation. The electric machines have their own dynamo inside.

### Where do I get argon?

From liquid air. Collect air with an [Atmospheric Intake](/machines/atmospheric-intake), cool it with a [Cryocooler](/machines/cryocooler) and split it in a [Distillation Column](/machines/distillation-column) with four trays.

### Where do I get helium?

Natural gas and noble gas mix both have some. The air of the End has the most.

### I get normal water instead of seawater

The water has to be in an ocean or at a beach. The biome counts, not the size of the lake.

### My distillation column stopped

One of the trays is full, or it holds another fluid than the one that wants to come in. Take every product out of its tray. The column also waits when the mixture needs more trays than you have.

### The accelerator beam is too weak

Turn the Ion Injector faster, make the ring longer or add cold magnets. The [calculator](/machines/particle-accelerator#how-strong-is-my-ring) shows what your ring can do.

### Can I stop a meltdown?

Yes. At {{ data.rules.reactor.melting }} °C you have {{ data.rules.reactor.countdown }} seconds. Lower the control rods with a full redstone signal or bring in water. See [fission reactor](/power/fission).

### Is there a version for Fabric or Minecraft 1.20.1?

Version 1.1.2 is the last one for Fabric and for 1.20.1. Newer versions are only for NeoForge 1.21.1, so they can work together with Sable and Create Aeronautics.

### Where is NEI?

NEI has no version for 1.21.1. Use JEI, EMI or REI.

<script setup>
import { data } from './.vitepress/theme/atomworks'
</script>
