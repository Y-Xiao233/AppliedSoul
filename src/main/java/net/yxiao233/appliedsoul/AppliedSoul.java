package net.yxiao233.appliedsoul;

import appeng.api.AECapabilities;
import appeng.api.behaviors.StackExportStrategy;
import appeng.api.behaviors.StackImportStrategy;
import appeng.api.storage.StorageCells;
import appeng.api.upgrades.Upgrades;
import appeng.blockentity.AEBaseBlockEntity;
import appeng.client.InitScreens;
import appeng.client.gui.AEBaseScreen;
import appeng.menu.AEBaseMenu;
import com.buuz135.soulplied_energistics.applied.SoulAEKeyType;
import com.hrznstudio.titanium.module.ModuleController;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.common.tooltip.TooltipLocation;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.event.RegisterTooltipAppendersEvent;
import net.yxiao233.appliedsoul.client.screen.SoulBroadcastScreen;
import net.yxiao233.appliedsoul.client.screen.SoulCollectorScreen;
import net.yxiao233.appliedsoul.common.item.BroadcastConnectToolItem;
import net.yxiao233.appliedsoul.common.item.SoulCellItem;
import net.yxiao233.appliedsoul.common.me.cell.SoulCellHandler;
import net.yxiao233.appliedsoul.common.me.strategy.SoulStorageExportStrategy;
import net.yxiao233.appliedsoul.common.me.strategy.SoulStorageImportStrategy;
import net.yxiao233.appliedsoul.common.registry.*;
import net.yxiao233.appliedsoul.data.*;

@Mod(AppliedSoul.MODID)
public class AppliedSoul extends ModuleController {
    public static final String MODID = "appliedsoul";
    @SuppressWarnings("UnstableApiUsage")
    public AppliedSoul(IEventBus modEventBus, ModContainer modContainer) {
        super(modContainer);
        SoulComponents.COMPONENTS.register(modEventBus);
        SoulItems.ITEMS.register(modEventBus);
        SoulCreativeModeTab.CREATIVE_MODE_TAB.register(modEventBus);
        SoulBlocks.DR.register(modEventBus);
        SoulBlockEntities.DR.register(modEventBus);
        SoulMenus.DR.register(modEventBus);

        StorageCells.addCellHandler(SoulCellHandler.INSTANCE);

        StackImportStrategy.register(SoulAEKeyType.TYPE, SoulStorageImportStrategy::new);
        StackExportStrategy.register(SoulAEKeyType.TYPE, SoulStorageExportStrategy::new);

        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(this::onRegisterCapabilities);
        modEventBus.addListener(this::registerTooltips);
    }

    public void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            Upgrades.add(SoulItems.RANGE_CARD, SoulBlocks.SOUL_COLLECTOR, 2);
            Upgrades.add(SoulItems.RANGE_CARD, SoulBlocks.SOUL_BROADCAST, 2);
            AEBaseBlockEntity.registerBlockEntityItem(SoulBlocks.SOUL_COLLECTOR.block().getBlockEntityType(), SoulBlocks.SOUL_COLLECTOR.asItem());
            AEBaseBlockEntity.registerBlockEntityItem(SoulBlocks.SOUL_BROADCAST.block().getBlockEntityType(), SoulBlocks.SOUL_BROADCAST.asItem());
        });
    }

    private void registerTooltips(RegisterTooltipAppendersEvent event) {
        event.registerAppender(TooltipLocation.POST_CUSTOM, (stack, context, display, player, flags, lines) -> {
            if (stack.getItem() instanceof SoulCellItem) {
                SoulCellHandler.INSTANCE.addCellInformationToTooltip(stack, lines);
            } else if (stack.getItem() instanceof BroadcastConnectToolItem) {
                BroadcastConnectToolItem.appendConnectionTooltip(stack, lines);
            }
        });
    }

    public static Identifier makeId(String id){
        return Identifier.fromNamespaceAndPath(MODID, id);
    }

    @Override
    protected void initModules() {
    }

    @Override
    public void addDataProvider(GatherDataEvent event) {
        super.addDataProvider(event);
        event.createProvider(ModRecipeProvider.Runner::new);
        if (event instanceof GatherDataEvent.Client) {
            event.createProvider(ModItemModelProvider::new);
        }
        event.createProvider(SoulLootTablesProvider::create);
        event.createProvider(SoulBlockTagProvider::new);
    }

    @EventBusSubscriber(modid = MODID, value = Dist.CLIENT)
    public static class ClientModEvents {
        @SubscribeEvent
        public static void onRegisterMenuScreens(RegisterMenuScreensEvent event) {
            registerMenu(event,SoulIds.SOUL_COLLECTOR,SoulMenus.SOUL_COLLECTOR.get(),SoulCollectorScreen::new);
            registerMenu(event,SoulIds.SOUL_BROADCAST,SoulMenus.SOUL_BROADCAST.get(), SoulBroadcastScreen::new);
        }

        private static <M extends AEBaseMenu, U extends AEBaseScreen<M>> void registerMenu(RegisterMenuScreensEvent event, EntryIds entry, MenuType<M> type, InitScreens.StyledScreenFactory<M, U> factory){
            InitScreens.register(event,type,factory,"/screens/" + entry.getShortId() + ".json");
        }
    }

    public void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                AECapabilities.IN_WORLD_GRID_NODE_HOST,
                SoulBlockEntities.SOUL_COLLECTOR.get(),
                (be, ctx) -> be
        );
        event.registerBlockEntity(
                AECapabilities.IN_WORLD_GRID_NODE_HOST,
                SoulBlockEntities.SOUL_BROADCAST.get(),
                (be, ctx) -> be
        );
    }
}