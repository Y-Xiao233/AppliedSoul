package net.yxiao233.appliedsoul.common.block.entity;

import appeng.api.inventories.InternalInventory;
import appeng.api.networking.GridHelper;
import appeng.api.networking.IGridNode;
import appeng.api.networking.IGridNodeListener;
import appeng.api.networking.IManagedGridNode;
import appeng.api.util.AECableType;
import appeng.blockentity.grid.AENetworkedBlockEntity;
import appeng.me.helpers.BlockEntityNodeListener;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.yxiao233.appliedsoul.common.me.logic.BroadcastOwners;
import net.yxiao233.appliedsoul.common.me.logic.SoulBroadcastHost;
import net.yxiao233.appliedsoul.common.me.logic.SoulBroadcastLogic;
import net.yxiao233.appliedsoul.common.registry.SoulItems;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

public class SoulBroadcastBlockEntity extends AENetworkedBlockEntity implements SoulBroadcastHost {
    private static final IGridNodeListener<SoulBroadcastBlockEntity> NODE_LISTENER = new BlockEntityNodeListener<>() {
        public void onGridChanged(SoulBroadcastBlockEntity nodeOwner, IGridNode node) {
            nodeOwner.logic.gridChanged();
        }
    };
    private static final Set<SoulBroadcastBlockEntity> clientControllers =
            Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    private volatile List<BlockPos> clientConnections = List.of();

    public static List<SoulBroadcastBlockEntity> clientControllers() {
        synchronized (clientControllers) {
            return List.copyOf(clientControllers);
        }
    }

    public List<BlockPos> clientConnections() {
        return clientConnections;
    }

    @Override
    public void setRemoved() {
        if (level != null && level.isClientSide()) clientControllers.remove(this);
        super.setRemoved();
    }

    private final SoulBroadcastLogic logic = this.createLogic();
    public SoulBroadcastBlockEntity(BlockEntityType<?> blockEntityType, BlockPos pos, BlockState blockState) {
        super(blockEntityType, pos, blockState);
    }
    protected SoulBroadcastLogic createLogic() {
        return new SoulBroadcastLogic(this.getMainNode(),this, this.getItemFromBlockEntity().asItem());
    }
    public void clearContent() {
        super.clearContent();
        this.logic.clearContent();
    }
    @Override
    protected IManagedGridNode createMainNode() {
        return GridHelper.createManagedNode(this, NODE_LISTENER);
    }

    @Override
    public AECableType getCableConnectionType(Direction dir) {
        return this.logic.getCableConnectionType(dir);
    }

    public void onMainNodeStateChanged(IGridNodeListener.State reason) {
        if (this.getMainNode().hasGridBooted()) {
            this.logic.notifyNeighbors();
        }
    }

    @Override
    public void addAdditionalDrops(Level level, BlockPos pos, List<ItemStack> drops) {
        super.addAdditionalDrops(level, pos, drops);
        this.logic.addDrops(drops);
    }

    @Override
    public @Nullable InternalInventory getSubInventory(Identifier id) {
        return id.equals(UPGRADES) ? this.logic.getUpgrades() : super.getSubInventory(id);
    }

    @Override
    public void saveAdditional(ValueOutput data) {
        super.saveAdditional(data);
        this.logic.writeToNBT(data);
    }

    @Override
    public void loadTag(ValueInput data) {
        super.loadTag(data);
        this.logic.readFromNBT(data);
    }

    @Override
    protected void writeToStream(RegistryFriendlyByteBuf data) {
        super.writeToStream(data);
        data.writeCollection(getConnectMachines(), (buf, pos) -> buf.writeBlockPos(pos));
    }

    @Override
    protected boolean readFromStream(RegistryFriendlyByteBuf data) {
        boolean changed = super.readFromStream(data);
        clientConnections = List.copyOf(data.readList(buf -> buf.readBlockPos()));
        return changed;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && level.isClientSide()) clientControllers.add(this);
        if (level instanceof ServerLevel server) {
            var owners = BroadcastOwners.get(server);
            if (getConnectMachines().removeIf(pos -> !owners.claim(pos, worldPosition))) setChanged();
        }
    }

    @Override
    public SoulBroadcastLogic getSoulBroadcastLogic() {
        return this.logic;
    }

    public ArrayList<BlockPos> getConnectMachines(){
        return this.logic.getConnectMachines();
    }

    public int range() {
        return getUpgrades().getInstalledUpgrades(SoulItems.RANGE_CARD) * 16 + 8;
    }

    public boolean inRange(BlockPos pos) {
        int radius = range();
        return Math.abs(worldPosition.getX() - pos.getX()) <= radius
                && Math.abs(worldPosition.getZ() - pos.getZ()) <= radius;
    }

    public int tryConnect(BlockPos pos) {
        if (!(level instanceof ServerLevel server) || isRemoved()) return -1;
        if (getConnectMachines().contains(pos)) return 0;
        var owners = BroadcastOwners.get(server);
        if (owners.contains(pos)) return -1;
        if (!inRange(pos)) return 2;
        owners.claim(pos, worldPosition);
        getConnectMachines().add(pos);
        setChanged();
        markForUpdate();
        return 1;
    }

    public void tryRemove(BlockPos pos) {
        if (level instanceof ServerLevel server && getConnectMachines().remove(pos)) {
            BroadcastOwners.get(server).release(pos, worldPosition);
            setChanged();
            markForUpdate();
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level instanceof ServerLevel server) {
            var owners = BroadcastOwners.get(server);
            getConnectMachines().forEach(machine -> owners.release(machine, worldPosition));
        }
        getConnectMachines().clear();
    }
}
