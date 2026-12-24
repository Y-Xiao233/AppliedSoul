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
import com.buuz135.industrialforegoingsouls.IndustrialForegoingSouls;
import com.buuz135.industrialforegoingsouls.block.tile.SoulLaserBaseBlockEntity;
import com.buuz135.industrialforegoingsouls.capabilities.ISoulHandler;
import com.buuz135.industrialforegoingsouls.capabilities.SoulCapabilities;
import com.buuz135.soulplied_energistics.applied.SoulKey;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.yxiao233.appliedsoul.common.registry.SoulItems;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class SoulCollectorLogic {
    protected final SoulCollectorHost host;
    protected final IManagedGridNode mainNode;
    private @Nullable MEStorage networkStorage;
    private final IUpgradeInventory upgrades;
    public SoulCollectorLogic(IManagedGridNode gridNode, SoulCollectorHost host, Item is) {
        this.host = host;
        this.mainNode = gridNode.setFlags(new GridFlags[]{GridFlags.REQUIRE_CHANNEL}).addService(IGridTickable.class, new SoulCollectorLogic.Ticker());
        this.upgrades = UpgradeInventories.forMachine(is, 2, this::onUpgradesChanged);
    }

    private void onUpgradesChanged() {
        this.host.saveChanges();
    }

    public void writeToNBT(ValueOutput tag) {
        this.upgrades.writeToNBT(tag, "upgrades");
    }

    public void readFromNBT(ValueInput tag) {
        this.upgrades.readFromNBT(tag, "upgrades");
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
        IGrid grid = mainNode.getGrid();
        networkStorage = grid == null ? null : grid.getStorageService().getInventory();
        this.notifyNeighbors();
    }

    public IUpgradeInventory getUpgrades() {
        return this.upgrades;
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
            if (!(level instanceof ServerLevel server)) {
                return false;
            }
            int radius = this.getUpgrades().getInstalledUpgrades(SoulItems.RANGE_CARD);
            List<BlockEntity> blockEntities = getBlockEntities(level,getChunksInRadius(server,radius), IndustrialForegoingSouls.SOUL_LASER_BLOCK.type().get());
            blockEntities.forEach(entity ->{
                if(entity instanceof SoulLaserBaseBlockEntity soulLaserBaseBlockEntity){
                    ISoulHandler capability = level.getCapability(SoulCapabilities.BLOCK, soulLaserBaseBlockEntity.getBlockPos(), Direction.UP);
                    if (capability != null && capability.getSoulTanks() > 0) {
                        int amount = capability.getSoulInTank(0);
                        if (amount <= 0) return;
                        long inserted = networkInv.insert(SoulKey.INSTANCE, amount, Actionable.MODULATE, IActionSource.empty());
                        if (inserted > 0) capability.drain((int) inserted, ISoulHandler.Action.EXECUTE);
                    }
                }
            });
            return true;
        }
    }

    private List<BlockEntity> getBlockEntities(Level level, List<LevelChunk> chunks, BlockEntityType<?> type){
        if(type == null){
            return List.of();
        }else{
            List<BlockPos> posList = new ArrayList<>();
            List<BlockEntity> entities = new ArrayList<>();
            chunks.forEach(chunk -> posList.addAll(chunk.getBlockEntities().keySet()));
            posList.forEach(pos -> level.getBlockEntity(pos,type).ifPresent(entities::add));
            return entities;
        }
    }

    private List<LevelChunk> getChunksInRadius(ServerLevel level, int radius){
        List<LevelChunk> chunks = new ArrayList<>();
        ChunkPos centerPos = level.getChunkAt(host.getBlockEntity().getBlockPos()).getPos();
        for (int x = centerPos.x() - radius; x <= centerPos.x() + radius; x++) {
            for (int z = centerPos.z() - radius; z <= centerPos.z() + radius; z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk != null) chunks.add(chunk);
            }
        }
        return chunks;
    }

    private class Ticker implements IGridTickable {
        private Ticker() {
        }

        public TickingRequest getTickingRequest(IGridNode node) {
            return new TickingRequest(5,120,false);
        }

        public TickRateModulation tickingRequest(IGridNode node, int ticksSinceLastCall) {
            if (!SoulCollectorLogic.this.mainNode.isActive()) {
                return TickRateModulation.SLEEP;
            } else {
                return SoulCollectorLogic.this.tick() ? TickRateModulation.URGENT : TickRateModulation.SLEEP;
            }
        }
    }
}
