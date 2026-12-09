package net.yxiao233.appliedsoul.common.me.logic;

import appeng.api.config.Actionable;
import appeng.api.networking.GridFlags;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridNode;
import appeng.api.networking.IManagedGridNode;
import appeng.api.networking.security.IActionSource;
import appeng.api.networking.ticking.IGridTickable;
import appeng.api.networking.ticking.TickRateModulation;
import appeng.api.networking.ticking.TickingRequest;
import appeng.api.storage.MEStorage;
import appeng.api.upgrades.IUpgradeInventory;
import appeng.api.upgrades.UpgradeInventories;
import appeng.api.util.AECableType;
import com.buuz135.industrialforegoingsouls.config.ConfigSoulSurge;
import com.buuz135.soulplied_energistics.applied.SoulKey;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.yxiao233.appliedsoul.common.block.entity.SoulBroadcastBlockEntity;
import net.yxiao233.appliedsoul.util.CompoundTagHelper;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import net.minecraft.server.level.ServerLevel;
import java.util.List;
import java.util.Objects;

public class SoulBroadcastLogic {
    protected final SoulBroadcastHost host;
    protected final IManagedGridNode mainNode;
    private @Nullable MEStorage networkStorage;
    private final IUpgradeInventory upgrades;
    private ArrayList<BlockPos> connectMachines = new ArrayList<>();
    private int tickingTime;
    public SoulBroadcastLogic(IManagedGridNode gridNode, SoulBroadcastHost host, Item is) {
        this.host = host;
        this.mainNode = gridNode.setFlags(new GridFlags[]{GridFlags.REQUIRE_CHANNEL}).addService(IGridTickable.class, new SoulBroadcastLogic.Ticker());
        this.upgrades = UpgradeInventories.forMachine(is, 2, this::onUpgradesChanged);
    }

    private void onUpgradesChanged() {
        this.host.saveChanges();
    }

    public void writeToNBT(CompoundTag tag, HolderLookup.Provider registries) {
        CompoundTagHelper.writePosListToTag(connectMachines,tag,"connect_machines");
        this.upgrades.writeToNBT(tag, "upgrades", registries);
        tag.putInt("tickingTime",tickingTime);
    }

    public void readFromNBT(CompoundTag tag, HolderLookup.Provider registries) {
        this.connectMachines = CompoundTagHelper.readPosListFromTag(tag,"connect_machines");
        this.upgrades.readFromNBT(tag, "upgrades", registries);
        this.tickingTime = tag.getInt("tickingTime");
    }

    public void addDrops(List<ItemStack> drops) {
        for (ItemStack is : this.upgrades) {
            if (!is.isEmpty()) {
                drops.add(is);
            }
        }
    }


    public void clearContent() {
        this.upgrades.clear();
    }
    public void gridChanged() {
        this.networkStorage = Objects.requireNonNull(this.mainNode.getGrid()).getStorageService().getInventory();
        this.notifyNeighbors();
    }

    public IUpgradeInventory getUpgrades() {
        return this.upgrades;
    }

    public ArrayList<BlockPos> getConnectMachines(){
        return this.connectMachines;
    }

    public MEStorage getInventory() {
        return this.networkStorage;
    }

    public void notifyNeighbors() {
        if (this.mainNode.isActive()) {
            this.mainNode.ifPresent((grid, node) -> {
                grid.getTickManager().wakeDevice(node);
            });
        }

        this.host.getBlockEntity().invalidateCapabilities();
    }

    public AECableType getCableConnectionType(Direction dir) {
        return AECableType.SMART;
    }

    public boolean tick(){
        IGrid grid = this.mainNode.getGrid();
        if(grid == null){
            return false;
        }else{
            MEStorage networkInv = grid.getStorageService().getInventory();
            Level level = host.getBlockEntity().getLevel();
            if(!(level instanceof ServerLevel server)){
                return false;
            }
            updateConnectMachines(level);
            if (this.connectMachines.isEmpty()) return false;
            if (this.tickingTime <= 0) {
                boolean canExtract = networkInv.extract(SoulKey.INSTANCE, 10, Actionable.SIMULATE, IActionSource.empty()) > 0;
                if (canExtract) {
                    networkInv.extract(SoulKey.INSTANCE, 10, Actionable.MODULATE, IActionSource.empty());
                    this.tickingTime = ConfigSoulSurge.SOUL_TIME * 10;
                }else{
                    return false;
                }
            }
            applyAccelerate(server);
        }
        return true;
    }

    @SuppressWarnings("unchecked")
    private void applyAccelerate(ServerLevel level) {
        for (BlockPos pos : List.copyOf(connectMachines)) {
            if(!level.shouldTickBlocksAt(pos)){
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if(state.is(com.buuz135.industrialforegoingsouls.tag.SoulTags.Blocks.CANT_ACCELERATE) || state.is(com.buuz135.industrialforegoingsouls.tag.SoulTags.Blocks.FORGE_CANT_ACCELERATE)){
                continue;
            }

            BlockEntity machine = level.getBlockEntity(pos);
            if(machine == null){
                continue;
            }
            BlockEntityTicker<BlockEntity> ticker;
            boolean accelerated = false;
            for (int i = 0; i < ConfigSoulSurge.ACCELERATION_TICK * 6; i++) {
                if(machine.isRemoved() || level.getBlockEntity(pos) != machine){
                    break;
                }
                state = machine.getBlockState();
                ticker = state.getTicker(level, (BlockEntityType<BlockEntity>) machine.getType());
                if (ticker == null) {
                    break;
                }
                ticker.tick(level, pos, state, machine);
                accelerated = true;
            }
            if (!accelerated && !machine.isRemoved() && state.isRandomlyTicking()
                    && level.random.nextDouble() < ConfigSoulSurge.RANDOM_TICK_ACCELERATION_CHANCE) {
                for (int i = 0; i < ConfigSoulSurge.BLOCK_ACCELERATION_TICK * 6; i++) {
                    if (machine.isRemoved() || level.getBlockState(pos) != state) {
                        break;
                    }
                    state.randomTick(level, pos, level.random);
                    accelerated = true;
                }
            }
            if (accelerated) {
                --tickingTime;
            }
        }
    }

    private void updateConnectMachines(Level level) {
        var controller = (SoulBroadcastBlockEntity) host.getBlockEntity();
        for (BlockPos pos : List.copyOf(connectMachines)) {
            if (!controller.inRange(pos) || (level.hasChunkAt(pos) && level.getBlockEntity(pos) == null)) {
                controller.tryRemove(pos);
            }
        }
    }

    private class Ticker implements IGridTickable {
        private Ticker() {
        }

        public TickingRequest getTickingRequest(IGridNode node) {
            return new TickingRequest(1,120,false);
        }

        public TickRateModulation tickingRequest(IGridNode node, int ticksSinceLastCall) {
            if (!SoulBroadcastLogic.this.mainNode.isActive()) {
                return TickRateModulation.SLEEP;
            } else {
                return SoulBroadcastLogic.this.tick() ? TickRateModulation.URGENT : TickRateModulation.SLOWER;
            }
        }
    }
}
