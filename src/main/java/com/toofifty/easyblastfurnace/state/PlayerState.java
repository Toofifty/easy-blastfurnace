package com.toofifty.easyblastfurnace.state;

import com.toofifty.easyblastfurnace.EasyBlastFurnaceConfig;
import com.toofifty.easyblastfurnace.utils.StaminaHelper;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.NPC;
import net.runelite.api.Player;
import net.runelite.api.coords.WorldPoint;

import javax.inject.Inject;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

@Slf4j
public class PlayerState
{
    private static final WorldPoint LOAD_POSITION = new WorldPoint(1942, 4967, 0);
    private static final WorldPoint COLLECT_POSITION = new WorldPoint(1940, 4962, 0);
    private static final Set<String> FURNACE_DWARVES = new HashSet<>(Arrays.asList(
        "Dumpy", "Stumpy", "Pumpy", "Numpty", "Thumpy"
    ));

    @Accessors(fluent = true)
    @Getter
    @Setter
    private boolean hasOreOnConveyor = false;

    @Accessors(fluent = true)
    @Getter
    @Setter
    private boolean needsToIngest = false;

    @Setter
    private boolean furnaceDwarvesSeen = false;

    @Inject
    private Client client;

    @Inject
    private EasyBlastFurnaceConfig config;

    @Inject
    private StaminaHelper staminaHelper;

    public boolean isAtConveyorBelt()
    {
        Player player = client.getLocalPlayer();
        if (player == null)
		{
			return false;
		}

        WorldPoint location = player.getWorldLocation();
        return location.distanceTo(LOAD_POSITION) < 2;
    }

    public boolean isAtBarDispenser()
    {
        Player player = client.getLocalPlayer();
        if (player == null)
		{
			return false;
		}

        WorldPoint location = player.getWorldLocation();
        return location.distanceTo(COLLECT_POSITION) < 2;
    }

    public boolean hasEnoughEnergy()
    {
        double energyPercentage = client.getEnergy() / 100.0;
        if (!config.staminaPotionEnable()) {
            return true;
        }
        if (energyPercentage < config.requireStaminaThreshold()) {
            return false;
        }
        switch(config.potionOverlayMode()) {
            case STAMINA:
            case EXTENDED_STAMINA:
                return (energyPercentage - staminaHelper.getEnergyNeededForNextRun()) > config.requireStaminaThreshold();
            case STRANGE_FRUIT:
                return (energyPercentage) >= 70;
            case SUPER_ENERGY:
            case SUPER_ENERGY_MIX:
                return (energyPercentage) >= 80;
            case ENERGY:
            case ENERGY_MIX:
                return (energyPercentage) >= 90;
            default:
                return true;
        }
    }

    public boolean isFurnaceDwarf(NPC npc)
    {
        return FURNACE_DWARVES.contains(npc.getName());
    }

    public boolean isOnBlastFurnaceWorld()
    {
        return furnaceDwarvesSeen || config.enableOnAllWorlds();
    }
}
