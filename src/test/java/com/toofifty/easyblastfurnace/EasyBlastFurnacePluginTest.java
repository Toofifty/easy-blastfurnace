package com.toofifty.easyblastfurnace;

import com.google.inject.Guice;
import com.google.inject.testing.fieldbinder.BoundFieldModule;
import com.toofifty.easyblastfurnace.config.PotionOverlaySetting;
import com.toofifty.easyblastfurnace.overlays.InstructionOverlay;
import com.toofifty.easyblastfurnace.state.BlastFurnaceState;
import com.toofifty.easyblastfurnace.steps.MethodStep;
import com.toofifty.easyblastfurnace.utils.*;
import net.runelite.api.*;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.GameObjectSpawned;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.gameval.*;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.ObjectID;
import net.runelite.api.events.*;
import net.runelite.api.widgets.Widget;
import net.runelite.client.config.ChatColorConfig;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.RuneLiteConfig;
import net.runelite.client.events.OverlayMenuClicked;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.overlay.OverlayMenuEntry;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import com.google.inject.testing.fieldbinder.Bind;

import javax.inject.Inject;

import java.util.Arrays;

import static net.runelite.api.ChatMessageType.GAMEMESSAGE;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

@RunWith(MockitoJUnitRunner.class)
public class EasyBlastFurnacePluginTest {

	@Inject
    private BlastFurnaceState state;

    @Inject
    EasyBlastFurnacePlugin easyBlastFurnacePlugin;

    @Inject
    private InstructionOverlay instructionOverlay;

    @Inject
    private MethodHandler methodHandler;

    @Inject
    private StaminaHelper staminaHelper;

    @Mock
    @Bind
    private Client client;

    @Mock
    @Bind
    private GameObject patchObject;

    @Mock
    @Bind
    private RuneLiteConfig runeLiteConfig;

    @Mock
    @Bind
    private ChatColorConfig chatColorConfig;

    @Mock
    @Bind
    private ConfigManager configManager;

    @Mock
    @Bind
    private ItemManager itemManager;

    @Mock
    @Bind
    private EasyBlastFurnaceConfig easyBlastFurnaceConfig;

    private final ItemContainer bankContainer = mock(ItemContainer.class);
    private final ItemContainer inventoryContainer = mock(ItemContainer.class);
    private final ItemContainer equipmentContainer = mock(ItemContainer.class);
    private final Player localPlayer = mock(Player.class);
    private final NPC furnaceDwarf = mock(NPC.class);
    private final Widget bankWidget = mock(Widget.class);
    private final VarbitChanged blastFurnaceChange = new VarbitChanged();
	private final ItemContainerChanged event = new ItemContainerChanged(InventoryID.INV, inventoryContainer);

    private final WorldPoint atConveyorBelt = new WorldPoint(1942, 4967, 0);
    private final WorldPoint notAtConveyorBelt = new WorldPoint(1949, 4967, 0);
    private final WorldPoint atBarDispenser = new WorldPoint(1940, 4963, 0);
    private final String coalBagEmptyMessage = "The coal bag is now empty.";
    private final String coalBagFillMessage = "The coal bag contains 27 pieces of coal.";

    private int tickCount = 0;

    @Before
    public void before()
    {
        Guice.createInjector(BoundFieldModule.of(this)).injectMembers(this);

        GameObjectSpawned gameObjectSpawned = new GameObjectSpawned();
        gameObjectSpawned.setGameObject(patchObject);
        when(patchObject.getId()).thenReturn(ObjectID.BLAST_BANK_CHEST);
        easyBlastFurnacePlugin.onGameObjectSpawned(gameObjectSpawned);
        gameObjectSpawned.setGameObject(patchObject);
        when(patchObject.getId()).thenReturn(ObjectID.BLAST_FURNACE_CONVEYER_BELT_CLICKABLE);
        easyBlastFurnacePlugin.onGameObjectSpawned(gameObjectSpawned);
        gameObjectSpawned.setGameObject(patchObject);
        when(patchObject.getId()).thenReturn(ObjectID.BLAST_FURNACE_ORE_DISPENSER_EMPTY);
        easyBlastFurnacePlugin.onGameObjectSpawned(gameObjectSpawned);
        when(furnaceDwarf.getName()).thenReturn("Pumpy");
        easyBlastFurnacePlugin.onNpcSpawned(new NpcSpawned(furnaceDwarf));

        when(client.getItemContainer(InventoryID.BANK)).thenReturn(bankContainer);
        when(client.getItemContainer(InventoryID.INV)).thenReturn(inventoryContainer);
        when(client.getItemContainer(InventoryID.WORN)).thenReturn(equipmentContainer);

        when(client.getWidget(InterfaceID.Bankmain.UNIVERSE)).thenReturn(bankWidget);

        when(client.getLocalPlayer()).thenReturn(localPlayer);
        when(localPlayer.getWorldLocation()).thenReturn(new WorldPoint(1949, 4967, 0));
        when(easyBlastFurnaceConfig.addCoalBuffer()).thenReturn(true);
        when(easyBlastFurnaceConfig.potionOverlayMode()).thenReturn(PotionOverlaySetting.STAMINA);
		when(easyBlastFurnaceConfig.enableSkillCapes()).thenReturn(true);
        assertTrue(easyBlastFurnacePlugin.isEnabled());
    }

	@Test
	public void silverBarMethod()
	{
		silverMethod();
	}

	@Test
	public void silverBarTickPerfectMethod()
	{
		when(easyBlastFurnaceConfig.tickPerfectMethod()).thenReturn(true);
		silverMethodTickPerfect();
	}

    @Test
    public void steelBarMethod()
    {
        metalMethod(
            ItemID.IRON_ORE, BarsOres.IRON_ORE.getVarbit(),
            ItemID.STEEL_BAR, BarsOres.STEEL_BAR.getVarbit(),
            Strings.WITHDRAW_IRON_ORE, Strings.STEEL,
            CoalPer.IRON.getValue()
        );
    }

    @Test
    public void mithrilBarMethod()
    {
        metalMethod(
            ItemID.MITHRIL_ORE, BarsOres.MITHRIL_ORE.getVarbit(),
            ItemID.MITHRIL_BAR, BarsOres.MITHRIL_BAR.getVarbit(),
            Strings.WITHDRAW_MITHRIL_ORE, Strings.MITHRIL,
            CoalPer.MITHRIL.getValue()
        );
    }

    @Test
    public void adamantiteBarMethod()
    {
        metalMethod(
            ItemID.ADAMANTITE_ORE, BarsOres.ADAMANTITE_ORE.getVarbit(),
            ItemID.ADAMANTITE_BAR, BarsOres.ADAMANTITE_BAR.getVarbit(),
            Strings.WITHDRAW_ADAMANTITE_ORE, Strings.ADAMANTITE,
            CoalPer.ADAMANTITE.getValue()
        );
    }

    @Test
    public void runiteBarMethod()
    {
        metalMethod(
            ItemID.RUNITE_ORE, BarsOres.RUNITE_ORE.getVarbit(),
            ItemID.RUNITE_BAR, BarsOres.RUNITE_BAR.getVarbit(),
            Strings.WITHDRAW_RUNITE_ORE, Strings.RUNITE,
            CoalPer.RUNITE.getValue()
        );
    }

	@Test
	public void mithrilGoldHybridMethod() {
		goldHybridMethod(
				ItemID.MITHRIL_ORE, BarsOres.MITHRIL_ORE.getVarbit(),
				ItemID.MITHRIL_BAR, BarsOres.MITHRIL_BAR.getVarbit(),
				Strings.WITHDRAW_MITHRIL_ORE, Strings.MITHRIL_GOLD_HYBRID,
				CoalPer.MITHRIL.getValue(), false
		);
	}

	@Test
	public void adamantiteGoldHybridMethod() {
		goldHybridMethod(
				ItemID.ADAMANTITE_ORE, BarsOres.ADAMANTITE_ORE.getVarbit(),
				ItemID.ADAMANTITE_BAR, BarsOres.ADAMANTITE_BAR.getVarbit(),
				Strings.WITHDRAW_ADAMANTITE_ORE, Strings.ADAMANTITE_GOLD_HYBRID,
				CoalPer.ADAMANTITE.getValue(), false
		);
	}

	@Test
	public void runiteGoldHybridMethod() {
		goldHybridMethod(
				ItemID.RUNITE_ORE, BarsOres.RUNITE_ORE.getVarbit(),
				ItemID.RUNITE_BAR, BarsOres.RUNITE_BAR.getVarbit(),
				Strings.WITHDRAW_RUNITE_ORE, Strings.RUNITE_GOLD_HYBRID,
				CoalPer.RUNITE.getValue(), false
		);
	}

	@Test
	public void runiteGoldHybridTickPerfectMethod() {
		when(easyBlastFurnaceConfig.tickPerfectMethod()).thenReturn(true);
		goldHybridMethod(
				ItemID.RUNITE_ORE, BarsOres.RUNITE_ORE.getVarbit(),
				ItemID.RUNITE_BAR, BarsOres.RUNITE_BAR.getVarbit(),
				Strings.WITHDRAW_RUNITE_ORE, Strings.RUNITE_GOLD_HYBRID,
				CoalPer.RUNITE.getValue(), true
		);
	}

	@Test
	public void mithrilSilverHybridMethod()
	{
		silverHybridMethod(
				ItemID.MITHRIL_ORE, BarsOres.MITHRIL_ORE.getVarbit(),
				ItemID.MITHRIL_BAR, BarsOres.MITHRIL_BAR.getVarbit(),
				Strings.WITHDRAW_MITHRIL_ORE, Strings.MITHRIL_SILVER_HYBRID,
				CoalPer.MITHRIL.getValue(), false
		);
	}

	@Test
	public void adamantiteSilverHybridMethod()
	{
		silverHybridMethod(
				ItemID.ADAMANTITE_ORE, BarsOres.ADAMANTITE_ORE.getVarbit(),
				ItemID.ADAMANTITE_BAR, BarsOres.ADAMANTITE_BAR.getVarbit(),
				Strings.WITHDRAW_ADAMANTITE_ORE, Strings.ADAMANTITE_SILVER_HYBRID,
				CoalPer.ADAMANTITE.getValue(), false
		);
	}

	@Test
	public void runiteSilverHybridMethod()
	{
		silverHybridMethod(
				ItemID.RUNITE_ORE, BarsOres.RUNITE_ORE.getVarbit(),
				ItemID.RUNITE_BAR, BarsOres.RUNITE_BAR.getVarbit(),
				Strings.WITHDRAW_RUNITE_ORE, Strings.RUNITE_SILVER_HYBRID,
				CoalPer.RUNITE.getValue(), false
		);
	}

	@Test
	public void runiteSilverHybridTickPerfectMethod()
	{
		when(easyBlastFurnaceConfig.tickPerfectMethod()).thenReturn(true);
		silverHybridMethod(
				ItemID.RUNITE_ORE, BarsOres.RUNITE_ORE.getVarbit(),
				ItemID.RUNITE_BAR, BarsOres.RUNITE_BAR.getVarbit(),
				Strings.WITHDRAW_RUNITE_ORE, Strings.RUNITE_SILVER_HYBRID,
				CoalPer.RUNITE.getValue(), true
		);
	}

    @Test
    public void goldBarMethod()
    {
        goldMethod();
    }

    @Test
    public void goldBarTickPerfectMethod()
    {
        when(easyBlastFurnaceConfig.tickPerfectMethod()).thenReturn(true);
        goldMethodTickPerfect();
    }

    @Test
    public void drinkStaminaMethod()
    {
        prepareEnergyRestoreMethod(PotionOverlaySetting.STAMINA);
        assertPotionDeposit(50, 6400, ItemID.VIAL_EMPTY, Strings.DEPOSIT_STAMINA_POTIONS);
        assertDepositBarsAndOresAndPickUpGold(4900);

        setInventoryItems(new Item[0]);
        assertPotionTransitions(
            Strings.DRINK_STAMINA_POTION,
            transition(ItemID._4DOSESTAMINA, ItemID._1DOSESTAMINA),
            transition(ItemID._1DOSESTAMINA, ItemID._2DOSESTAMINA),
            transition(ItemID._2DOSESTAMINA, ItemID._3DOSESTAMINA),
            transition(ItemID._3DOSESTAMINA, ItemID._4DOSESTAMINA)
        );
        assertPotionTransitions(
            Strings.WITHDRAW_STAMINA_POTION,
            transition(ItemID._4DOSESTAMINA, ItemID._1DOSESTAMINA),
            transition(ItemID._1DOSESTAMINA, ItemID._2DOSESTAMINA),
            transition(ItemID._2DOSESTAMINA, ItemID._3DOSESTAMINA),
            transition(ItemID._3DOSESTAMINA, ItemID._4DOSESTAMINA)
        );

        setBankCount(ItemID._4DOSESTAMINA, 0);
        assertStepTooltip(Strings.GET_MORE_STAMINA_POTIONS);
    }

    @Test
    public void drinkExtendedStaminaMethod()
    {
        prepareEnergyRestoreMethod(PotionOverlaySetting.EXTENDED_STAMINA);
        assertPotionDeposit(50, 6400, ItemID.VIAL_EMPTY, Strings.DEPOSIT_EXTENDED_STAMINA_POTIONS);
        assertDepositBarsAndOresAndPickUpGold(4900);

        setInventoryItems(new Item[0]);
        assertPotionTransitions(
            Strings.DRINK_EXTENDED_STAMINA_POTION,
            transition(ItemID._4DOSE2STAMINA, ItemID._1DOSE2STAMINA),
            transition(ItemID._1DOSE2STAMINA, ItemID._2DOSE2STAMINA),
            transition(ItemID._2DOSE2STAMINA, ItemID._3DOSE2STAMINA),
            transition(ItemID._3DOSE2STAMINA, ItemID._4DOSE2STAMINA)
        );
        assertPotionTransitions(
            Strings.WITHDRAW_EXTENDED_STAMINA_POTION,
            transition(ItemID._4DOSE2STAMINA, ItemID._1DOSE2STAMINA),
            transition(ItemID._1DOSE2STAMINA, ItemID._2DOSE2STAMINA),
            transition(ItemID._2DOSE2STAMINA, ItemID._3DOSE2STAMINA),
            transition(ItemID._3DOSE2STAMINA, ItemID._4DOSE2STAMINA)
        );

        setBankCount(ItemID._4DOSE2STAMINA, 0);
        assertStepTooltip(Strings.GET_MORE_EXTENDED_STAMINA_POTIONS);
    }

    @Test
    public void drinkSuperEnergyMethod()
    {
        prepareEnergyRestoreMethod(PotionOverlaySetting.SUPER_ENERGY);
        assertPotionDeposit(20, 8400, ItemID.VIAL_EMPTY, Strings.DEPOSIT_SUPER_ENERGY_POTIONS);
        assertDepositBarsAndOresAndPickUpGold(1200);

        setInventoryItems(new Item[0]);
        assertPotionTransitions(
            Strings.DRINK_SUPER_ENERGY_POTION,
            transition(ItemID._4DOSE2ENERGY, ItemID._1DOSE2ENERGY),
            transition(ItemID._1DOSE2ENERGY, ItemID._2DOSE2ENERGY),
            transition(ItemID._2DOSE2ENERGY, ItemID._3DOSE2ENERGY),
            transition(ItemID._3DOSE2ENERGY, ItemID._4DOSE2ENERGY)
        );
        assertPotionTransitions(
            Strings.WITHDRAW_SUPER_ENERGY_POTION,
            transition(ItemID._4DOSE2ENERGY, ItemID._1DOSE2ENERGY),
            transition(ItemID._1DOSE2ENERGY, ItemID._2DOSE2ENERGY),
            transition(ItemID._2DOSE2ENERGY, ItemID._3DOSE2ENERGY),
            transition(ItemID._3DOSE2ENERGY, ItemID._4DOSE2ENERGY)
        );

        when(easyBlastFurnaceConfig.potionOverlayMode()).thenReturn(PotionOverlaySetting.SUPER_ENERGY);
        assertWithdrawAcrossBankStates(
            new int[]{ItemID._1DOSE2ENERGY, ItemID._2DOSE2ENERGY, ItemID._3DOSE2ENERGY, ItemID._4DOSE2ENERGY},
            new int[][]{
                {ItemID._3DOSE2ENERGY},
                {ItemID._2DOSE2ENERGY},
                {ItemID._1DOSE2ENERGY},
                {ItemID._1DOSE2ENERGY, ItemID._2DOSE2ENERGY, ItemID._3DOSE2ENERGY, ItemID._4DOSE2ENERGY}
            },
            Strings.WITHDRAW_SUPER_ENERGY_POTION,
            Strings.GET_MORE_SUPER_ENERGY_POTIONS
        );
    }

    @Test
    public void drinkEnergyMethod()
    {
        prepareEnergyRestoreMethod(PotionOverlaySetting.ENERGY);
        assertPotionDeposit(20, 9400, ItemID.VIAL_EMPTY, Strings.DEPOSIT_ENERGY_POTIONS);
        assertDepositBarsAndOresAndPickUpGold(1200);

        setInventoryItems(new Item[0]);
        assertPotionTransitions(
            Strings.DRINK_ENERGY_POTION,
            transition(ItemID._1DOSE1ENERGY, ItemID._1DOSE1ENERGY),
            transition(ItemID._1DOSE1ENERGY, ItemID._2DOSE1ENERGY),
            transition(ItemID._2DOSE1ENERGY, ItemID._3DOSE1ENERGY),
            transition(ItemID._3DOSE1ENERGY, ItemID._4DOSE1ENERGY)
        );
        assertPotionTransitions(
            Strings.WITHDRAW_ENERGY_POTION,
            transition(ItemID._4DOSE1ENERGY, ItemID._1DOSE1ENERGY),
            transition(ItemID._1DOSE1ENERGY, ItemID._2DOSE1ENERGY),
            transition(ItemID._2DOSE1ENERGY, ItemID._3DOSE1ENERGY),
            transition(ItemID._3DOSE1ENERGY, ItemID._4DOSE1ENERGY)
        );

        when(easyBlastFurnaceConfig.potionOverlayMode()).thenReturn(PotionOverlaySetting.ENERGY);
        assertWithdrawAcrossBankStates(
            new int[]{ItemID._1DOSE1ENERGY, ItemID._2DOSE1ENERGY, ItemID._3DOSE1ENERGY, ItemID._4DOSE1ENERGY},
            new int[][]{
                {ItemID._3DOSE1ENERGY},
                {ItemID._2DOSE1ENERGY},
                {ItemID._1DOSE1ENERGY},
                {ItemID._1DOSE1ENERGY, ItemID._2DOSE1ENERGY, ItemID._3DOSE1ENERGY, ItemID._4DOSE1ENERGY}
            },
            Strings.WITHDRAW_ENERGY_POTION,
            Strings.GET_MORE_ENERGY_POTIONS
        );
    }

    @Test
    public void drinkEnergyMixMethod()
    {
        prepareEnergyRestoreMethod(PotionOverlaySetting.ENERGY_MIX);
        assertPotionDeposit(20, 9400, ItemID.VIAL_EMPTY, Strings.DEPOSIT_ENERGY_MIXES);
        assertDepositBarsAndOresAndPickUpGold(1200);

        setInventoryItems(new Item[0]);
        assertPotionTransitions(
            Strings.DRINK_ENERGY_MIX,
            transition(ItemID.BRUTAL_1DOSE1ENERGY, ItemID.BRUTAL_1DOSE1ENERGY),
            transition(ItemID.BRUTAL_1DOSE1ENERGY, ItemID.BRUTAL_2DOSE1ENERGY)
        );

        when(easyBlastFurnaceConfig.potionOverlayMode()).thenReturn(PotionOverlaySetting.ENERGY_MIX);
        setInventoryCount(ItemID.BRUTAL_2DOSE1ENERGY, 0);
        assertWithdrawAcrossBankStates(
            new int[]{ItemID.BRUTAL_1DOSE1ENERGY, ItemID.BRUTAL_2DOSE1ENERGY},
            new int[][]{
                {ItemID.BRUTAL_1DOSE1ENERGY},
                {ItemID.BRUTAL_2DOSE1ENERGY},
                {ItemID.BRUTAL_2DOSE1ENERGY},
                {ItemID.BRUTAL_1DOSE1ENERGY, ItemID.BRUTAL_2DOSE1ENERGY}
            },
            Strings.WITHDRAW_ENERGY_MIX,
            Strings.GET_MORE_ENERGY_MIXES
        );
    }

    @Test
    public void drinkSuperEnergyMixMethod()
    {
        prepareEnergyRestoreMethod(PotionOverlaySetting.SUPER_ENERGY_MIX);
        assertPotionDeposit(20, 9400, ItemID.VIAL_EMPTY, Strings.DEPOSIT_SUPER_ENERGY_MIXES);
        assertDepositBarsAndOresAndPickUpGold(1200);

        setInventoryItems(new Item[0]);
        assertPotionTransitions(
            Strings.DRINK_SUPER_ENERGY_MIX,
            transition(ItemID.BRUTAL_1DOSE2ENERGY, ItemID.BRUTAL_1DOSE2ENERGY),
            transition(ItemID.BRUTAL_1DOSE2ENERGY, ItemID.BRUTAL_2DOSE2ENERGY)
        );

        when(easyBlastFurnaceConfig.potionOverlayMode()).thenReturn(PotionOverlaySetting.SUPER_ENERGY_MIX);
        setInventoryCount(ItemID.BRUTAL_2DOSE2ENERGY, 0);
        assertWithdrawAcrossBankStates(
            new int[]{ItemID.BRUTAL_1DOSE2ENERGY, ItemID.BRUTAL_2DOSE2ENERGY},
            new int[][]{
                {ItemID.BRUTAL_1DOSE2ENERGY},
                {ItemID.BRUTAL_2DOSE2ENERGY},
                {ItemID.BRUTAL_2DOSE2ENERGY},
                {ItemID.BRUTAL_1DOSE2ENERGY, ItemID.BRUTAL_2DOSE2ENERGY}
            },
            Strings.WITHDRAW_SUPER_ENERGY_MIX,
            Strings.GET_MORE_SUPER_ENERGY_MIXES
        );
    }

    @Test
    public void eatStrangeFruitMethod()
    {
        prepareEnergyRestoreMethod(PotionOverlaySetting.STRANGE_FRUIT);
        assertPotionDeposit(90, 9100, ItemID.MACRO_TRIFFIDFRUIT, Strings.DEPOSIT_STRANGE_FRUIT);

        setInventoryCount(ItemID.MACRO_TRIFFIDFRUIT, 0);
        assertDepositBarsAndOresAndPickUpGold(1200);

        setInventoryItems(new Item[0]);
        assertPotionTransitions(
            Strings.EAT_STRANGE_FRUIT,
            transition(ItemID.MACRO_TRIFFIDFRUIT, ItemID.MACRO_TRIFFIDFRUIT)
        );
        setInventoryCount(ItemID.MACRO_TRIFFIDFRUIT, 0);
        assertWithdrawAcrossBankStates(
            new int[]{ItemID.MACRO_TRIFFIDFRUIT},
            new int[][]{{ItemID.MACRO_TRIFFIDFRUIT}},
            Strings.WITHDRAW_STRANGE_FRUIT,
            Strings.GET_MORE_STRANGE_FRUIT
        );
    }

    @Test
    public void noStepsOnWorldWithoutFurnaceDwarves()
    {
        hopToWorldWithoutFurnaceDwarves();
        withdrawSilverOre();

        assertFalse(state.getPlayer().isOnBlastFurnaceWorld());
        assertEquals(Strings.SILVER, methodHandler.getMethod().getName());
        assertNull(methodHandler.getSteps());
    }

    @Test
    public void stepsAppearWhenFurnaceDwarvesSpawn()
    {
        hopToWorldWithoutFurnaceDwarves();
        withdrawSilverOre();
        assertNull(methodHandler.getSteps());

        easyBlastFurnacePlugin.onNpcSpawned(new NpcSpawned(furnaceDwarf));
        assertTrue(state.getPlayer().isOnBlastFurnaceWorld());
        assertStepTooltip(Strings.DEPOSIT_BARS_AND_ORES);
    }

    @Test
    public void enableOnAllWorldsWorksWithoutFurnaceDwarves()
    {
        hopToWorldWithoutFurnaceDwarves();
        when(easyBlastFurnaceConfig.enableOnAllWorlds()).thenReturn(true);
        withdrawSilverOre();

        assertTrue(state.getPlayer().isOnBlastFurnaceWorld());
        assertStepTooltip(Strings.DEPOSIT_BARS_AND_ORES);
    }

    @Test
    public void otherNpcsAreNotFurnaceDwarves()
    {
        hopToWorldWithoutFurnaceDwarves();

        NPC ordan = mock(NPC.class);
        when(ordan.getName()).thenReturn("Ordan");
        easyBlastFurnacePlugin.onNpcSpawned(new NpcSpawned(ordan));

        assertFalse(state.getPlayer().isOnBlastFurnaceWorld());
    }

    private void goldMethodTickPerfect()
    {
		setInventoryItems(new Item[]{new Item(ItemID.GOLD_ORE, 1)});
		setInventoryCount(ItemID.GOLD_ORE, 1);
		assertEquals(Strings.GOLD, methodHandler.getMethod().getName());

		setFurnaceCount(BarsOres.GOLD_BAR.getVarbit(), 0);
		setFurnaceCount(BarsOres.GOLD_ORE.getVarbit(), 0);
		assertStepTooltip(Strings.WITHDRAW_ICE_OR_SMITHS_GLOVES);

		setInventoryCount(Equipment.ICE_GLOVES.items[0], 1);
		setBankCount(Equipment.SMITHING_CAPE.items[0], 1);
		assertStepTooltip(Strings.WITHDRAW_SKILLING_CAPE);

		setInventoryCount(Equipment.SMITHING_CAPE.items[0], 1);
		setBankCount(Equipment.SMITHING_CAPE.items[0], 0);
		assertStepTooltip(Strings.EQUIP_SKILLING_CAPE);

		setInventoryCount(Equipment.SMITHING_CAPE.items[0], 0);
		setBankCount(Equipment.MAX_CAPE.items[0], 1);
		assertStepTooltip(Strings.WITHDRAW_SKILLING_CAPE);

		setInventoryCount(Equipment.MAX_CAPE.items[0], 1);
		setBankCount(Equipment.MAX_CAPE.items[0], 0);
		assertStepTooltip(Strings.EQUIP_SKILLING_CAPE);

		setInventoryCount(Equipment.MAX_CAPE.items[0], 0);
		setBankCount(Equipment.GOLDSMITH.items[0], 1);
		assertStepTooltip(Strings.WITHDRAW_GOLDSMITH_GAUNTLETS);

		setInventoryCount(Equipment.GOLDSMITH.items[0], 1);
		setBankCount(Equipment.GOLDSMITH.items[0], 0);
		assertStepTooltip(Strings.DEPOSIT_BARS_AND_ORES);

		setInventoryCount(ItemID.GOLD_ORE, 0);
		assertStepTooltip(Strings.ADD_DUMMY_ITEM);

		setInventoryCount(ItemID.SPADE, 1);
		setInventoryItems(new Item[]{new Item(ItemID.GOLD_ORE, 1), new Item(ItemID.SPADE, 1)});
		assertStepTooltip(Strings.EQUIP_GOLDSMITH_GAUNTLETS);

		setFurnaceCount(BarsOres.GOLD_BAR.getVarbit(), 28);
		setFurnaceCount(BarsOres.GOLD_ORE.getVarbit(), 26);
		setInventoryCount(ItemID.GOLD_ORE, 1);
		assertStepTooltip(Strings.DEPOSIT_BARS_AND_ORES);

		setInventoryCount(ItemID.GOLD_ORE, 0);
		assertStepTooltip(Strings.COLLECT_BARS);

		setFurnaceCount(BarsOres.GOLD_BAR.getVarbit(), 0);
		setFurnaceCount(BarsOres.GOLD_ORE.getVarbit(), 0);
		setInventoryCount(Equipment.GOLDSMITH.items[0], 0);
		setEquipmentCount(Equipment.GOLDSMITH.items[0], 1);
		assertStepTooltip(Strings.WITHDRAW_GOLD_ORE);

		setInventoryCount(ItemID.GOLD_ORE, 27);
        setWorldPoint(atConveyorBelt);
        setInventoryCount(ItemID.GOLD_ORE, 0);
        setFurnaceCount(BarsOres.GOLD_BAR.getVarbit(), 27);
        assertStepTooltip(Strings.WITHDRAW_GOLD_ORE);

        setWorldPoint(notAtConveyorBelt);
        setInventoryCount(ItemID.GOLD_ORE, 27);
        setWorldPoint(atConveyorBelt);
        goToAndLoadConveyorBelt(ItemID.GOLD_ORE);
        assertStepTooltip(Strings.GO_TO_DISPENSER);

        setWorldPoint(notAtConveyorBelt);
        assertStepTooltip(Strings.EQUIP_ICE_OR_SMITHS_GLOVES);


        setWorldPoint(atBarDispenser);
        setFurnaceCount(BarsOres.GOLD_BAR.getVarbit(), 28);
        setFurnaceCount(BarsOres.GOLD_ORE.getVarbit(), 26);
        assertStepTooltip(Strings.EQUIP_GOLDSMITH_GAUNTLETS_AFTER_COLLECT_BARS);
    }

    private void goldMethod()
    {
		setInventoryItems(new Item[]{new Item(ItemID.GOLD_ORE, 1)});
		setInventoryCount(ItemID.GOLD_ORE, 1);
		assertEquals(Strings.GOLD, methodHandler.getMethod().getName());

		setFurnaceCount(BarsOres.GOLD_BAR.getVarbit(), 0);
		setFurnaceCount(BarsOres.GOLD_ORE.getVarbit(), 0);
		assertStepTooltip(Strings.WITHDRAW_ICE_OR_SMITHS_GLOVES);

		setInventoryCount(Equipment.ICE_GLOVES.items[0], 1);
		setBankCount(Equipment.SMITHING_CAPE.items[0], 1);
		assertStepTooltip(Strings.WITHDRAW_SKILLING_CAPE);

		setInventoryCount(Equipment.SKILLING_CAPE.items[0], 1);
		setBankCount(Equipment.SMITHING_CAPE.items[0], 0);
		assertStepTooltip(Strings.EQUIP_SKILLING_CAPE);

		setInventoryCount(Equipment.SMITHING_CAPE.items[0], 0);
		setBankCount(Equipment.MAX_CAPE.items[0], 1);
		assertStepTooltip(Strings.WITHDRAW_SKILLING_CAPE);

		setInventoryCount(Equipment.MAX_CAPE.items[0], 1);
		setBankCount(Equipment.MAX_CAPE.items[0], 0);
		assertStepTooltip(Strings.EQUIP_SKILLING_CAPE);

		setInventoryCount(Equipment.MAX_CAPE.items[0], 0);
		setBankCount(Equipment.GOLDSMITH.items[0], 1);
		assertStepTooltip(Strings.WITHDRAW_GOLDSMITH_GAUNTLETS);

		setInventoryCount(Equipment.GOLDSMITH.items[0], 1);
		setBankCount(Equipment.GOLDSMITH.items[0], 0);
		assertStepTooltip(Strings.EQUIP_GOLDSMITH_GAUNTLETS);

		setFurnaceCount(BarsOres.GOLD_BAR.getVarbit(), 28);
		setFurnaceCount(BarsOres.GOLD_ORE.getVarbit(), 26);
		assertStepTooltip(Strings.DEPOSIT_BARS_AND_ORES);

		setInventoryCount(ItemID.GOLD_ORE, 0);
		assertStepTooltip(Strings.COLLECT_BARS);

		setFurnaceCount(BarsOres.GOLD_BAR.getVarbit(), 0);
		setFurnaceCount(BarsOres.GOLD_ORE.getVarbit(), 0);
		setInventoryCount(Equipment.GOLDSMITH.items[0], 0);
		setEquipmentCount(Equipment.GOLDSMITH.items[0], 1);
		assertStepTooltip(Strings.WITHDRAW_GOLD_ORE);

		setInventoryCount(ItemID.GOLD_ORE, 27);
        assertStepTooltip(Strings.PUT_ORE_ONTO_CONVEYOR_BELT);

        setAtBank(false);
        equipGloves(true);
        assertStepTooltip(Strings.EQUIP_GOLDSMITH_GAUNTLETS);


        equipGloves(false);
        goToAndLoadConveyorBelt(ItemID.GOLD_ORE);
        assertStepTooltip(Strings.WAIT_FOR_BARS);

        setWorldPoint(atBarDispenser);
        setFurnaceCount(BarsOres.GOLD_ORE.getVarbit(), 27);
        setFurnaceCount(BarsOres.GOLD_ORE.getVarbit(), 0);
        setFurnaceCount(BarsOres.GOLD_BAR.getVarbit(), 27);
        assertStepTooltip(Strings.EQUIP_ICE_OR_SMITHS_GLOVES);

        equipGloves(true);
        assertStepTooltip(Strings.COLLECT_BARS);

        setInventoryCount(ItemID.GOLD_BAR, 27);
        setFurnaceCount(BarsOres.GOLD_BAR.getVarbit(), 0);

        assertStepTooltip(Strings.OPEN_BANK);

        setAtBank(true);
        assertStepTooltip(Strings.DEPOSIT_BARS_AND_ORES);

        setInventoryCount(ItemID.GOLD_BAR, 0);
        assertStepTooltip(Strings.EQUIP_GOLDSMITH_GAUNTLETS);

        equipGloves(false);
        assertStepTooltip(Strings.WITHDRAW_GOLD_ORE);
    }

    private void prepareEnergyRestoreMethod(PotionOverlaySetting potionOverlaySetting)
    {
        when(easyBlastFurnaceConfig.staminaPotionEnable()).thenReturn(false);
        assertTrue(state.getPlayer().hasEnoughEnergy());

        when(easyBlastFurnaceConfig.staminaPotionEnable()).thenReturn(true);
        when(client.getWeight()).thenReturn(54);
        when(client.getBoostedSkillLevel(Skill.AGILITY)).thenReturn(35);
        when(easyBlastFurnaceConfig.potionOverlayMode()).thenReturn(potionOverlaySetting);
        setInventoryItems(new Item[0]);
        setEquipmentCount(Equipment.SMITHING_CAPE.items[0], 1);

        checkStaminaHelper();
    }

    private void assertPotionDeposit(int threshold, int energy, int itemID, String expectedStep)
    {
        when(easyBlastFurnaceConfig.requireStaminaThreshold()).thenReturn(threshold);
        when(client.getEnergy()).thenReturn(energy);
        setInventoryCount(itemID, 1);
        assertStepTooltip(expectedStep);
    }

    private void assertDepositBarsAndOresAndPickUpGold(int energy)
    {
        when(client.getEnergy()).thenReturn(energy);
        setInventoryItems(fullInventoryOfGold());
        assertStepTooltip(Strings.DEPOSIT_BARS_AND_ORES);
    }

    private Item[] fullInventoryOfGold()
    {
        Item[] items = new Item[28];
		Arrays.fill(items, new Item(ItemID.GOLD_ORE, 1));
        return items;
    }

    private int[] transition(int fromItemID, int toItemID)
    {
        return new int[]{fromItemID, toItemID};
    }

    private void assertPotionTransitions(String methodStep, int[]... transitions)
    {
        for (int[] transition : transitions)
        {
            checkStaminaPotion(transition[0], transition[1], methodStep);
        }
    }

    private void assertWithdrawAcrossBankStates(int[] trackedItems, int[][] bankStates, String withdrawStep, String getMoreStep)
    {
        for (int[] bankState : bankStates)
        {
            clearBankCounts(trackedItems);
            for (int itemID : bankState)
            {
                setBankCount(itemID, 1);
            }
            assertStepTooltip(withdrawStep);
        }

        clearBankCounts(trackedItems);
        assertStepTooltip(getMoreStep);
    }

    private void clearBankCounts(int[] itemIDs)
    {
        for (int itemID : itemIDs)
        {
            setBankCount(itemID, 0);
        }
    }

    private void checkStaminaPotion(int staminaPotionA, int staminaPotionB, String methodStep)
    {
        setInventoryCount(staminaPotionA, 0);
        setBankCount(staminaPotionA, 0);
        if (methodStep.toLowerCase().contains("withdraw")) setBankCount(staminaPotionB, 1);
        else setInventoryCount(staminaPotionB, 1);
        assertStepTooltip(methodStep);
    }

    private void checkStaminaHelper()
    {
        when(client.getVarbitValue(BarsOres.COAL.getVarbit())).thenReturn(254);
        when(configManager.getRSProfileConfiguration("runenergy", "ringOfEnduranceCharges", Integer.class)).thenReturn(500);
        setEquipmentCount(ItemID.RING_OF_ENDURANCE, 1);
        runThroughBarMethods();
        assertFalse(state.getFurnace().isCoalRunNext(CoalPer.getValueFromString(methodHandler.getMethod().toString())));
        assertEquals(14, (int) staminaHelper.getEnergyNeededForNextRun());

        when(client.getVarbitValue(VarbitID.STAMINA_DURATION)).thenReturn(1);
        when(client.getVarbitValue(BarsOres.COAL.getVarbit())).thenReturn(0);
        runThroughBarMethods();
        assertTrue(state.getFurnace().isCoalRunNext(CoalPer.getValueFromString(methodHandler.getMethod().toString())));
        assertEquals(10, (int) staminaHelper.getEnergyNeededForNextRun());
    }

    private void runThroughBarMethods()
    {
        for (int i = 0; i < new int[]{ItemID.IRON_ORE, ItemID.MITHRIL_ORE, ItemID.ADAMANTITE_ORE, ItemID.RUNITE_ORE}.length; i++) {
            resetMethod();
            setInventoryCount(new int[]{ItemID.IRON_ORE, ItemID.MITHRIL_ORE, ItemID.ADAMANTITE_ORE, ItemID.RUNITE_ORE}[i], 1);
            setInventoryCount(ItemID.GOLD_ORE, 1);
            if (i != 0) setInventoryCount(new int[]{ItemID.IRON_ORE, ItemID.MITHRIL_ORE, ItemID.ADAMANTITE_ORE, ItemID.RUNITE_ORE}[i - 1], 0);
            resetMethod();
            setInventoryCount(ItemID.GOLD_ORE, 0);
        }
    }

    private void resetMethod()
    {
        OverlayMenuEntry entry = new OverlayMenuEntry(MenuAction.RUNELITE_OVERLAY, InstructionOverlay.RESET_ACTION, null);
        OverlayMenuClicked overlayMenuClickedEvent = new OverlayMenuClicked(entry, instructionOverlay);
        easyBlastFurnacePlugin.onOverlayMenuClicked(overlayMenuClickedEvent);
    }

    private void hopToWorldWithoutFurnaceDwarves()
    {
        GameStateChanged hopping = new GameStateChanged();
        hopping.setGameState(GameState.HOPPING);
        easyBlastFurnacePlugin.onGameStateChanged(hopping);
        assertFalse(state.getPlayer().isOnBlastFurnaceWorld());

        GameObjectSpawned conveyorBelt = new GameObjectSpawned();
        conveyorBelt.setGameObject(patchObject);
        when(patchObject.getId()).thenReturn(ObjectID.BLAST_FURNACE_CONVEYER_BELT_CLICKABLE);
        easyBlastFurnacePlugin.onGameObjectSpawned(conveyorBelt);
        assertTrue(easyBlastFurnacePlugin.isEnabled());
    }

    private void withdrawSilverOre()
    {
        setInventoryItems(new Item[]{new Item(ItemID.SILVER_ORE, 1)});
        setInventoryCount(ItemID.SILVER_ORE, 1);
    }

	private void silverMethodTickPerfect()
	{
		setInventoryItems(new Item[]{new Item(ItemID.SILVER_ORE, 1)});
		setInventoryCount(ItemID.SILVER_ORE, 1);
		assertEquals(Strings.SILVER, methodHandler.getMethod().getName());
		assertStepTooltip(Strings.DEPOSIT_BARS_AND_ORES);

		setInventoryCount(ItemID.SILVER_ORE, 0);

		assertStepTooltip(Strings.WITHDRAW_ICE_OR_SMITHS_GLOVES);

		setInventoryCount(Equipment.ICE_GLOVES.items[0], 1);
		assertStepTooltip(Strings.EQUIP_ICE_OR_SMITHS_GLOVES);

		setInventoryCount(Equipment.ICE_GLOVES.items[0], 0);
		setEquipmentCount(Equipment.ICE_GLOVES.items[0], 1);
		assertStepTooltip(Strings.ADD_DUMMY_ITEM);

		setInventoryItems(new Item[]{new Item(ItemID.SILVER_ORE, 1), new Item(ItemID.SPADE,1)});
		setInventoryCount(ItemID.SPADE, 1);
		setInventoryCount(ItemID.SILVER_BAR, 1);
		assertStepTooltip(Strings.DEPOSIT_BARS_AND_ORES);

		setFurnaceCount(BarsOres.SILVER_ORE.getVarbit(), 1);
		setFurnaceCount(BarsOres.SILVER_BAR.getVarbit(), 1);
		setInventoryCount(ItemID.SILVER_BAR, 0);
		setInventoryCount(ItemID.SILVER_ORE, 1);
		assertStepTooltip(Strings.DEPOSIT_BARS_AND_ORES);

		setInventoryCount(ItemID.SILVER_ORE, 0);
		assertStepTooltip(Strings.COLLECT_BARS);

		setFurnaceCount(BarsOres.SILVER_ORE.getVarbit(), 0);
		setFurnaceCount(BarsOres.SILVER_BAR.getVarbit(), 0);
		assertStepTooltip(Strings.WITHDRAW_SILVER_ORE);

		setInventoryCount(ItemID.SILVER_ORE, 27);
		assertStepTooltip(Strings.PUT_ORE_ONTO_CONVEYOR_BELT);

		goToAndLoadConveyorBelt(ItemID.SILVER_ORE);


		setFurnaceCount(BarsOres.SILVER_ORE.getVarbit(), 27);
		setFurnaceCount(BarsOres.SILVER_BAR.getVarbit(), 27);
		assertStepTooltip(Strings.GO_TO_DISPENSER);

		setWorldPoint(atBarDispenser);
		assertStepTooltip(Strings.COLLECT_BARS);
		setWorldPoint(notAtConveyorBelt);
		setFurnaceCount(BarsOres.SILVER_ORE.getVarbit(), 27);
		setFurnaceCount(BarsOres.SILVER_ORE.getVarbit(), 0);
		setFurnaceCount(BarsOres.SILVER_BAR.getVarbit(), 27);
		assertStepTooltip(Strings.COLLECT_BARS);

		collectBars(ItemID.SILVER_BAR, BarsOres.SILVER_BAR.getVarbit());
		assertStepTooltip(Strings.OPEN_BANK);

		setInventoryCount(ItemID.SILVER_BAR, 0);
		setInventoryCount(ItemID.SILVER_ORE, 27);
		goToAndLoadConveyorBelt(ItemID.SILVER_ORE);
		setFurnaceCount(BarsOres.SILVER_ORE.getVarbit(), 27);
		setFurnaceCount(BarsOres.SILVER_BAR.getVarbit(), 0);
		assertStepTooltip(Strings.OPEN_BANK);

		setAtBank(true);
		assertStepTooltip(Strings.WITHDRAW_SILVER_ORE);
		setInventoryCount(ItemID.SILVER_ORE, 27);

		goToAndLoadConveyorBelt(ItemID.SILVER_ORE);
		setFurnaceCount(BarsOres.SILVER_BAR.getVarbit(), 27);
		assertStepTooltip(Strings.GO_TO_DISPENSER);

		setWorldPoint(atBarDispenser);
		setFurnaceCount(BarsOres.SILVER_BAR.getVarbit(), 27);
		setFurnaceCount(BarsOres.SILVER_ORE.getVarbit(), 27);
		assertStepTooltip(Strings.COLLECT_BARS);
	}

	private void silverMethod()
	{
		setInventoryItems(new Item[]{new Item(ItemID.SILVER_ORE, 1)});
		setInventoryCount(ItemID.SILVER_ORE, 1);
		assertEquals(Strings.SILVER, methodHandler.getMethod().getName());
		assertStepTooltip(Strings.DEPOSIT_BARS_AND_ORES);

		setInventoryCount(ItemID.SILVER_ORE, 0);

		assertStepTooltip(Strings.WITHDRAW_ICE_OR_SMITHS_GLOVES);

		setInventoryCount(Equipment.ICE_GLOVES.items[0], 1);
		assertStepTooltip(Strings.EQUIP_ICE_OR_SMITHS_GLOVES);

		setInventoryCount(Equipment.ICE_GLOVES.items[0], 0);
		setEquipmentCount(Equipment.ICE_GLOVES.items[0], 1);
		setInventoryCount(ItemID.SILVER_BAR, 1);
		assertStepTooltip(Strings.DEPOSIT_BARS_AND_ORES);

		setFurnaceCount(BarsOres.SILVER_ORE.getVarbit(), 1);
		setFurnaceCount(BarsOres.SILVER_BAR.getVarbit(), 1);
		setInventoryCount(ItemID.SILVER_BAR, 0);
		setInventoryCount(ItemID.SILVER_ORE, 1);
		assertStepTooltip(Strings.DEPOSIT_BARS_AND_ORES);

		setInventoryCount(ItemID.SILVER_ORE, 0);
		assertStepTooltip(Strings.COLLECT_BARS);

		setFurnaceCount(BarsOres.SILVER_ORE.getVarbit(), 0);
		setFurnaceCount(BarsOres.SILVER_BAR.getVarbit(), 0);
		assertStepTooltip(Strings.WITHDRAW_SILVER_ORE);

		setInventoryCount(ItemID.SILVER_ORE, 27);
		assertStepTooltip(Strings.PUT_ORE_ONTO_CONVEYOR_BELT);

		goToAndLoadConveyorBelt(ItemID.SILVER_ORE);
		assertStepTooltip(Strings.WAIT_FOR_BARS);

		setWorldPoint(notAtConveyorBelt);
		setFurnaceCount(BarsOres.SILVER_ORE.getVarbit(), 27);
		setFurnaceCount(BarsOres.SILVER_ORE.getVarbit(), 0);
		setFurnaceCount(BarsOres.SILVER_BAR.getVarbit(), 27);
		assertStepTooltip(Strings.COLLECT_BARS);

		collectBars(ItemID.SILVER_BAR, BarsOres.SILVER_BAR.getVarbit());
		assertStepTooltip(Strings.OPEN_BANK);

		setAtBank(false);
		equipGloves(true);
		goToAndLoadConveyorBelt(ItemID.SILVER_ORE);
		assertStepTooltip(Strings.WAIT_FOR_BARS);

		setWorldPoint(atBarDispenser);
		setFurnaceCount(BarsOres.SILVER_ORE.getVarbit(), 27);
		setFurnaceCount(BarsOres.SILVER_ORE.getVarbit(), 0);
		setFurnaceCount(BarsOres.SILVER_BAR.getVarbit(), 27);
		equipGloves(false);
		assertStepTooltip(Strings.EQUIP_ICE_OR_SMITHS_GLOVES);

		equipGloves(true);
		assertStepTooltip(Strings.COLLECT_BARS);

		setInventoryCount(ItemID.SILVER_BAR, 27);
		setFurnaceCount(BarsOres.SILVER_BAR.getVarbit(), 0);

		assertStepTooltip(Strings.OPEN_BANK);

		setAtBank(true);
		assertStepTooltip(Strings.DEPOSIT_BARS_AND_ORES);

		setInventoryCount(ItemID.SILVER_BAR, 0);
		assertStepTooltip(Strings.WITHDRAW_SILVER_ORE);
	}

    private void metalMethod(
        int oreID, int oreVarbit, int barID, int barVarbit, String withdrawOreText, String methodName, int coalPer
    ) {
        setInventoryItems(new Item[]{new Item(oreID, 1)});
        setInventoryCount(oreID, 1);
        setBankCount(Equipment.COAL_BAG.items[0], 1);
        assertEquals(methodName, methodHandler.getMethod().getName());
        assertStepTooltip(Strings.DEPOSIT_BARS_AND_ORES);

        setInventoryCount(oreID, 0);
        assertStepTooltip(Strings.WITHDRAW_COAL_BAG);

        setInventoryCount(Equipment.COAL_BAG.items[0], 1);
        assertStepTooltip(Strings.WITHDRAW_ICE_OR_SMITHS_GLOVES);

        setInventoryCount(Equipment.ICE_GLOVES.items[0], 1);
        assertStepTooltip(Strings.EQUIP_ICE_OR_SMITHS_GLOVES);

        setInventoryCount(Equipment.ICE_GLOVES.items[0], 0);
        setEquipmentCount(Equipment.ICE_GLOVES.items[0], 1);

        setInventoryCount(barID, 1);
        assertStepTooltip(Strings.DEPOSIT_BARS_AND_ORES);

        setFurnaceCount(oreVarbit, 1);
        setFurnaceCount(barVarbit, 1);
        setFurnaceCount(BarsOres.COAL.getVarbit(), 27 * (coalPer - state.getFurnace().getCoalOffset()));
        setInventoryCount(barID, 0);
        setInventoryCount(oreID, 1);
        assertStepTooltip(Strings.DEPOSIT_BARS_AND_ORES);

        setInventoryCount(oreID, 0);
        assertStepTooltip(Strings.COLLECT_BARS);

        setFurnaceCount(oreVarbit, 0);
        setFurnaceCount(barVarbit, 0);
        setFurnaceCount(BarsOres.COAL.getVarbit(), 0);
        assertStepTooltip(Strings.FILL_COAL_BAG);
        setCoalBag(coalBagFillMessage);

		assertStepTooltip(Strings.WITHDRAW_COAL);
		setFurnaceCount(BarsOres.COAL.getVarbit(), 27 * (coalPer - state.getFurnace().getCoalOffset()));
		assertStepTooltip(withdrawOreText);

		setInventoryCount(oreID, 27);

		assertEquals(state.getCoalBag().getMaxCoal(), state.getCoalBag().getCoal());

        assertStepTooltip(Strings.PUT_ORE_ONTO_CONVEYOR_BELT);

        goToAndLoadConveyorBelt(oreID);
        assertStepTooltip(Strings.EMPTY_COAL_BAG);

        setCoalBag(coalBagEmptyMessage);
        assertEquals(0, state.getCoalBag().getCoal());

        setFurnaceCount(oreVarbit, 26);
        setFurnaceCount(barVarbit, 28);
        setInventoryCount(ItemID.COAL, 27);
        assertStepTooltip(Strings.FILL_COAL_BAG);

        setCoalBag(coalBagFillMessage);
        assertStepTooltip(Strings.DEPOSIT_BARS_AND_ORES);

        setCoalBag(coalBagEmptyMessage);
        setFurnaceCount(oreVarbit, 0);
        setFurnaceCount(barVarbit, 0);
        setInventoryCount(ItemID.COAL, 0);
        setFurnaceCount(BarsOres.COAL.getVarbit(), state.getCoalBag().getCoal());
        assertStepTooltip(Strings.WAIT_FOR_BARS);

        setWorldPoint(notAtConveyorBelt);
        setFurnaceCount(oreVarbit, 27);
        setFurnaceCount(oreVarbit, 0);
        setFurnaceCount(barVarbit, 27);
        assertStepTooltip(Strings.COLLECT_BARS);

        collectBars(barID, barVarbit);
        assertStepTooltip(Strings.OPEN_BANK);
    }

    private void goldHybridMethod(
        int oreID, int oreVarbit, int barID, int barVarbit, String withdrawOreText, String methodName, int coalPer,
        boolean tickPerfect
    ) {
        setInventoryItems(new Item[]{ new Item(Equipment.COAL_BAG.items[0], 1), new Item(oreID, 1) });
        setInventoryCount(oreID, 1);
        setInventoryCount(ItemID.GOLD_ORE, 1);
        setBankCount(Equipment.COAL_BAG.items[0], 1);
        assertEquals(methodName, methodHandler.getMethod().getName());
        assertStepTooltip(Strings.DEPOSIT_BARS_AND_ORES);

        setAtBank(true);
        setInventoryCount(oreID, 0);
        setInventoryCount(ItemID.GOLD_ORE, 0);
        assertStepTooltip(Strings.WITHDRAW_COAL_BAG);

        setInventoryCount(Equipment.COAL_BAG.items[0], 1);
        assertStepTooltip(Strings.WITHDRAW_ICE_OR_SMITHS_GLOVES);

        setInventoryCount(Equipment.ICE_GLOVES.items[0], 1);
        setBankCount(Equipment.SMITHING_CAPE.items[0], 1);
        assertStepTooltip(Strings.WITHDRAW_SKILLING_CAPE);

        setInventoryCount(Equipment.SMITHING_CAPE.items[0], 1);
        setBankCount(Equipment.SMITHING_CAPE.items[0], 0);
        assertStepTooltip(Strings.EQUIP_SKILLING_CAPE);

        setInventoryCount(Equipment.SMITHING_CAPE.items[0], 0);
        setBankCount(Equipment.MAX_CAPE.items[0], 1);
        assertStepTooltip(Strings.WITHDRAW_SKILLING_CAPE);

        setInventoryCount(Equipment.MAX_CAPE.items[0], 1);
        setBankCount(Equipment.MAX_CAPE.items[0], 0);
        assertStepTooltip(Strings.EQUIP_SKILLING_CAPE);

        setInventoryCount(Equipment.MAX_CAPE.items[0], 0);
        setBankCount(Equipment.GOLDSMITH.items[0], 1);
        assertStepTooltip(Strings.WITHDRAW_GOLDSMITH_GAUNTLETS);

        setInventoryCount(Equipment.GOLDSMITH.items[0], 1);
        assertStepTooltip(Strings.EQUIP_GOLDSMITH_GAUNTLETS);
		setInventoryCount(Equipment.GOLDSMITH.items[0], 0);
		setEquipmentCount(Equipment.GOLDSMITH.items[0], 1);

        setFurnaceCount(BarsOres.GOLD_BAR.getVarbit(), 28);
        setFurnaceCount(BarsOres.GOLD_ORE.getVarbit(), 26);
        setInventoryCount(ItemID.GOLD_ORE, 1);
        assertStepTooltip(Strings.DEPOSIT_BARS_AND_ORES);

        setInventoryCount(ItemID.GOLD_ORE, 0);
        assertStepTooltip(Strings.COLLECT_BARS);

        setFurnaceCount(BarsOres.GOLD_BAR.getVarbit(), 0);
        setFurnaceCount(BarsOres.GOLD_ORE.getVarbit(), 0);

		assertStepTooltip(Strings.FILL_COAL_BAG);
		setCoalBag(coalBagFillMessage);
		assertEquals(state.getCoalBag().getMaxCoal(), state.getCoalBag().getCoal());

        setFurnaceCount(BarsOres.COAL.getVarbit(), 27 * (coalPer - state.getFurnace().getCoalOffset()));
		assertStepTooltip(withdrawOreText);

        setInventoryCount(oreID, 26);
        when(easyBlastFurnaceConfig.useDepositInventory()).thenReturn(true);
        setCoalBag(coalBagEmptyMessage);
        assertStepTooltip(Strings.FILL_COAL_BAG);

        when(easyBlastFurnaceConfig.useDepositInventory()).thenReturn(false);
        setCoalBag(coalBagFillMessage);
        setInventoryCount(oreID, 0);
        setInventoryCount(ItemID.GOLD_ORE, 1);
        equipGloves(true);
        setAtBank(false);
        assertStepTooltip(Strings.EQUIP_GOLDSMITH_GAUNTLETS);

        equipGloves(false);
        setInventoryCount(ItemID.GOLD_ORE, 0);
        setInventoryCount(oreID, 26);
        assertStepTooltip(Strings.PUT_ORE_ONTO_CONVEYOR_BELT);

        goToAndLoadConveyorBelt(oreID);
        assertStepTooltip(Strings.EMPTY_COAL_BAG);
        setCoalBag(coalBagEmptyMessage);

        setFurnaceCount(barVarbit, 1);
        setFurnaceCount(BarsOres.GOLD_BAR.getVarbit(), 1);
        setInventoryCount(ItemID.COAL, 1);
        assertStepTooltip(Strings.FILL_COAL_BAG);

        setFurnaceCount(barVarbit, 0);
        setFurnaceCount(BarsOres.GOLD_BAR.getVarbit(), 0);
        setInventoryCount(ItemID.COAL, 0);
        assertEquals(1, state.getCoalBag().getCoal());
        setFurnaceCount(BarsOres.COAL.getVarbit(), state.getCoalBag().getCoal());

        if (tickPerfect) {
            goldHybridTickPerfect(oreID, barVarbit, coalPer);
        } else {
            goldHybridNonTickPerfect(oreVarbit, barID, barVarbit);
        }
    }

    private void goldHybridNonTickPerfect(int oreVarbit, int barID, int barVarbit)
    {
        setWorldPoint(atBarDispenser);
        setFurnaceCount(oreVarbit, 26);
        assertStepTooltip(Strings.WAIT_FOR_BARS);

        setFurnaceCount(oreVarbit, 0);
        setFurnaceCount(barVarbit, 26);
        assertStepTooltip(Strings.EQUIP_ICE_OR_SMITHS_GLOVES);

        equipGloves(true);
        assertStepTooltip(Strings.COLLECT_BARS);

        collectBars(barID, barVarbit);
        assertStepTooltip(Strings.OPEN_BANK);

        setAtBank(true);
        assertStepTooltip(Strings.DEPOSIT_BARS_AND_ORES);

        setInventoryCount(barID, 0);
        assertStepTooltip(Strings.REFILL_COAL_BAG);

        setCoalBag(coalBagFillMessage);
        assertStepTooltip(Strings.EQUIP_GOLDSMITH_GAUNTLETS);

        equipGloves(false);
        assertStepTooltip(Strings.WITHDRAW_GOLD_ORE);

        setInventoryCount(ItemID.GOLD_ORE, 1);
        assertStepTooltip(Strings.PUT_ORE_ONTO_CONVEYOR_BELT);

        setAtBank(false);
    }

    private void goldHybridTickPerfect(int oreID, int barVarbit, int coalPer)
    {
        setFurnaceCount(BarsOres.COAL.getVarbit(), 27 * (coalPer - state.getFurnace().getCoalOffset()));
        setInventoryCount(oreID, 1);
        setWorldPoint(atConveyorBelt);
        setInventoryCount(oreID, 0);
        setFurnaceCount(barVarbit, 1);
        assertStepTooltip(Strings.GO_TO_DISPENSER);

        setWorldPoint(notAtConveyorBelt);
        assertStepTooltip(Strings.EQUIP_ICE_OR_SMITHS_GLOVES);

        setWorldPoint(atBarDispenser);
        setFurnaceCount(barVarbit, 1);
        assertStepTooltip(Strings.COLLECT_BARS);

        setFurnaceCount(barVarbit, 0);
        setFurnaceCount(BarsOres.COAL.getVarbit(), 0);
        setAtBank(true);
        setCoalBag(coalBagFillMessage);
        setInventoryCount(ItemID.GOLD_ORE, 26);
        setAtBank(false);
        setWorldPoint(atConveyorBelt);
        setCoalBag(coalBagEmptyMessage);
        setInventoryCount(ItemID.GOLD_ORE, 0);
        setFurnaceCount(BarsOres.GOLD_BAR.getVarbit(), 28);
        setFurnaceCount(BarsOres.GOLD_ORE.getVarbit(), 26);
        setWorldPoint(atBarDispenser);
        equipGloves(true);
        assertStepTooltip(Strings.EQUIP_GOLDSMITH_GAUNTLETS_AFTER_COLLECT_BARS);

        setFurnaceCount(BarsOres.GOLD_BAR.getVarbit(), 0);
        setFurnaceCount(barVarbit, 27);
        assertStepTooltip(Strings.WAIT_FOR_BARS);
    }

	private void silverHybridMethod(
			int oreID, int oreVarbit, int barID, int barVarbit, String withdrawOreText, String methodName, int coalPer,
			boolean tickPerfect
	)
	{
		setInventoryItems(new Item[]{ new Item(Equipment.COAL_BAG.items[0], 1), new Item(oreID, 1) });
		setInventoryCount(oreID, 1);
		setInventoryCount(ItemID.SILVER_ORE, 1);
		setBankCount(Equipment.COAL_BAG.items[0], 1);
		assertEquals(methodName, methodHandler.getMethod().getName());
		assertStepTooltip(Strings.DEPOSIT_BARS_AND_ORES);

		setAtBank(true);
		setInventoryCount(oreID, 0);
		setInventoryCount(ItemID.SILVER_ORE, 0);
		assertStepTooltip(Strings.WITHDRAW_COAL_BAG);

		setInventoryCount(Equipment.COAL_BAG.items[0], 1);
		assertStepTooltip(Strings.WITHDRAW_ICE_OR_SMITHS_GLOVES);

		setInventoryCount(Equipment.ICE_GLOVES.items[0], 1);
		setBankCount(Equipment.SMITHING_CAPE.items[0], 1);
		assertStepTooltip(Strings.EQUIP_ICE_OR_SMITHS_GLOVES);
		setInventoryCount(Equipment.ICE_GLOVES.items[0], 0);

		equipGloves(true);
		assertStepTooltip(Strings.WITHDRAW_SKILLING_CAPE);

		setInventoryCount(Equipment.SMITHING_CAPE.items[0], 1);
		setBankCount(Equipment.SMITHING_CAPE.items[0], 0);
		assertStepTooltip(Strings.EQUIP_SKILLING_CAPE);

		setInventoryCount(Equipment.SMITHING_CAPE.items[0], 0);
		setBankCount(Equipment.MAX_CAPE.items[0], 1);
		assertStepTooltip(Strings.WITHDRAW_SKILLING_CAPE);

		setInventoryCount(Equipment.MAX_CAPE.items[0], 1);
		setBankCount(Equipment.MAX_CAPE.items[0], 0);
		assertStepTooltip(Strings.EQUIP_SKILLING_CAPE);

		setInventoryCount(Equipment.MAX_CAPE.items[0], 0);

		setFurnaceCount(BarsOres.SILVER_BAR.getVarbit(), 28);
		setFurnaceCount(BarsOres.SILVER_ORE.getVarbit(), 26);
		setInventoryCount(ItemID.SILVER_ORE, 1);
		assertStepTooltip(Strings.DEPOSIT_BARS_AND_ORES);

		setInventoryCount(ItemID.SILVER_ORE, 0);
		assertStepTooltip(Strings.COLLECT_BARS);

		setFurnaceCount(BarsOres.SILVER_BAR.getVarbit(), 0);
		setFurnaceCount(BarsOres.SILVER_ORE.getVarbit(), 0);

		assertStepTooltip(Strings.FILL_COAL_BAG);
		setCoalBag(coalBagFillMessage);
		assertEquals(state.getCoalBag().getMaxCoal(), state.getCoalBag().getCoal());

		setFurnaceCount(BarsOres.COAL.getVarbit(), 27 * (coalPer - state.getFurnace().getCoalOffset()));
		assertStepTooltip(withdrawOreText);

		setInventoryCount(oreID, 26);
		when(easyBlastFurnaceConfig.useDepositInventory()).thenReturn(true);
		setCoalBag(coalBagEmptyMessage);
		assertStepTooltip(Strings.FILL_COAL_BAG);

		when(easyBlastFurnaceConfig.useDepositInventory()).thenReturn(false);
		setCoalBag(coalBagFillMessage);
		setInventoryCount(oreID, 0);
		setInventoryCount(ItemID.SILVER_ORE, 1);
		equipGloves(true);
		setAtBank(false);

		setInventoryCount(ItemID.SILVER_ORE, 0);
		setInventoryCount(oreID, 26);
		assertStepTooltip(Strings.PUT_ORE_ONTO_CONVEYOR_BELT);

		goToAndLoadConveyorBelt(oreID);
		assertStepTooltip(Strings.EMPTY_COAL_BAG);
		setCoalBag(coalBagEmptyMessage);

		setFurnaceCount(barVarbit, 1);
		setFurnaceCount(BarsOres.SILVER_BAR.getVarbit(), 1);
		setInventoryCount(ItemID.COAL, 1);
		assertStepTooltip(Strings.FILL_COAL_BAG);

		setFurnaceCount(barVarbit, 0);
		setFurnaceCount(BarsOres.SILVER_BAR.getVarbit(), 0);
		setInventoryCount(ItemID.COAL, 0);
		assertEquals(1, state.getCoalBag().getCoal());
		setFurnaceCount(BarsOres.COAL.getVarbit(), state.getCoalBag().getCoal());

		if (tickPerfect) {
			silverHybridTickPerfect(oreID, barVarbit, coalPer);
		} else {
			silverHybridNonTickPerfect(oreVarbit, barID, barVarbit);
		}
	}

	private void silverHybridNonTickPerfect(int oreVarbit, int barID, int barVarbit)
	{
		setWorldPoint(atBarDispenser);
		setFurnaceCount(oreVarbit, 26);
		assertStepTooltip(Strings.WAIT_FOR_BARS);

		setFurnaceCount(oreVarbit, 0);
		setFurnaceCount(barVarbit, 26);
		equipGloves(false);
		assertStepTooltip(Strings.EQUIP_ICE_OR_SMITHS_GLOVES);

		equipGloves(true);
		assertStepTooltip(Strings.COLLECT_BARS);

		collectBars(barID, barVarbit);
		assertStepTooltip(Strings.OPEN_BANK);

		setAtBank(true);
		assertStepTooltip(Strings.DEPOSIT_BARS_AND_ORES);

		setInventoryCount(barID, 0);
		assertStepTooltip(Strings.REFILL_COAL_BAG);

		setCoalBag(coalBagFillMessage);
		assertStepTooltip(Strings.WITHDRAW_SILVER_ORE);

		setInventoryCount(ItemID.SILVER_ORE, 1);
		assertStepTooltip(Strings.PUT_ORE_ONTO_CONVEYOR_BELT);

		setAtBank(false);
	}

	private void silverHybridTickPerfect(int oreID, int barVarbit, int coalPer)
	{
		setFurnaceCount(BarsOres.COAL.getVarbit(), 27 * (coalPer - state.getFurnace().getCoalOffset()));
		setInventoryCount(oreID, 1);
		setWorldPoint(atConveyorBelt);
		setInventoryCount(oreID, 0);
		setFurnaceCount(barVarbit, 1);
		assertStepTooltip(Strings.GO_TO_DISPENSER);

		setWorldPoint(notAtConveyorBelt);
		assertStepTooltip(Strings.EQUIP_ICE_OR_SMITHS_GLOVES);

		setWorldPoint(atBarDispenser);
		setFurnaceCount(barVarbit, 1);
		assertStepTooltip(Strings.COLLECT_BARS);

		setFurnaceCount(barVarbit, 0);
		setFurnaceCount(BarsOres.COAL.getVarbit(), 0);
		setAtBank(true);
		setCoalBag(coalBagFillMessage);
		setInventoryCount(ItemID.SILVER_ORE, 26);
		setAtBank(false);
		setWorldPoint(atConveyorBelt);
		setCoalBag(coalBagEmptyMessage);
		setInventoryCount(ItemID.SILVER_ORE, 0);
		setFurnaceCount(BarsOres.SILVER_BAR.getVarbit(), 28);
		setFurnaceCount(BarsOres.SILVER_ORE.getVarbit(), 26);
		setWorldPoint(atBarDispenser);
		equipGloves(true);

		setFurnaceCount(BarsOres.SILVER_BAR.getVarbit(), 0);
		setFurnaceCount(barVarbit, 27);
		assertStepTooltip(Strings.WAIT_FOR_BARS);
	}

    private void collectBars(int barID, int barVarbit)
    {
        setWorldPoint(notAtConveyorBelt);
        setInventoryCount(barID, 1);
        setFurnaceCount(barVarbit, 0);
    }

    private void goToAndLoadConveyorBelt(int oreID)
    {
        setAtBank(false);
        setWorldPoint(atConveyorBelt);
        setInventoryCount(oreID, 0);
    }

    private void setInventoryCount(int itemID, int count)
    {
        when(inventoryContainer.count(itemID)).thenReturn(count);
        easyBlastFurnacePlugin.onItemContainerChanged(event);
    }

    private void setEquipmentCount(int itemID, int count)
    {
        when(equipmentContainer.count(itemID)).thenReturn(count);
        easyBlastFurnacePlugin.onItemContainerChanged(event);
    }

    private void setBankCount(int itemID, int count)
    {
        when(bankContainer.count(itemID)).thenReturn(count);
        easyBlastFurnacePlugin.onItemContainerChanged(event);
    }

    private void setFurnaceCount(int varbit, int count)
    {
        when(client.getVarbitValue(varbit)).thenReturn(count);
        easyBlastFurnacePlugin.onVarbitChanged(blastFurnaceChange);
    }

    private void setWorldPoint(WorldPoint worldPoint)
    {
        when(localPlayer.getWorldLocation()).thenReturn(worldPoint);
        easyBlastFurnacePlugin.onItemContainerChanged(event);
    }

    private void setAtBank(boolean atBank) {
        when(bankWidget.isHidden()).thenReturn(!atBank);
        easyBlastFurnacePlugin.onItemContainerChanged(event);
    }

    private void assertStepTooltip(String expectedStrings)
    {
        MethodStep[] steps = methodHandler.getSteps();
        assertEquals(expectedStrings, steps[0].getTooltip());

    }

    private void setCoalBag(String emptyOrFillText)
    {
        tickCount = tickCount + 1;
        when(client.getTickCount()).thenReturn(tickCount);
        ChatMessage chatMessageEvent = new ChatMessage(null, GAMEMESSAGE, "Bob", emptyOrFillText, null, 0);
        easyBlastFurnacePlugin.onChatMessage(chatMessageEvent);
    }

    private void setInventoryItems(Item[] items)
    {
        when(inventoryContainer.getItems()).thenReturn(items);
        easyBlastFurnacePlugin.onItemContainerChanged(event);
    }

    private void equipGloves(boolean iceGloves)
    {
        setInventoryCount(Equipment.ICE_GLOVES.items[0], iceGloves ? 0 : 1);
        setEquipmentCount(Equipment.ICE_GLOVES.items[0], iceGloves ? 1 : 0);
        setInventoryCount(Equipment.GOLDSMITH.items[0], iceGloves ? 1 : 0);
        setEquipmentCount(Equipment.GOLDSMITH.items[0], iceGloves ? 0 : 1);
    }
}
