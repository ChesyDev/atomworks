# Steam turbine

It turns the steam of a [reactor vessel](./reactor-vessel) into rotation. The water goes around in a circle: reactor, turbine, cooling tower, reactor.

## Steam Turbine

<MachineCard id="steam_turbine" tank="Two tanks of 8000 mB" :facts="['256 RPM', 'Shaft on both ends']" />

<RecipeCard id="crafting/steam_turbine" />

Put up to {{ turbine.stages }} stages in a row. They become one machine, and every stage gets more out of the same steam.

| Stages | 1 | 2 | 3 | 4 | 5 | 6 | 7 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| Used energy | 40% | 58% | 72% | 83% | 91% | 96% | 100% |

- One turbine uses up to {{ turbine.flow }} mB of steam per second. With seven stages that gives {{ (turbine.flow * turbine.units).toLocaleString('en-US') }} su.
- Pipes fit on all sides without a shaft.
- A redstone signal stops it.
- A Display Link shows the output and the steam it uses.

## Cooling Tower

<MachineCard id="cooling_tower" tank="Two tanks of 8000 mB" :facts="['Shaft at the back']" />

<div class="aw-recipes">
<RecipeCard id="crafting/cooling_tower" />
<RecipeCard id="condensing/water" />
</div>

Pump the used steam from the turbine into it and the water back into the reactor. You lose 5% each time, so add a little new water. Without a tower the turbine just blows the used steam out.

<script setup>
import { data } from '../.vitepress/theme/atomworks'
const { turbine } = data.rules
</script>
