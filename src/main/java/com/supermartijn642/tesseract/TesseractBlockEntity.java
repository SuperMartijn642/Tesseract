package com.supermartijn642.tesseract;

import com.supermartijn642.core.block.BaseBlockEntity;
import com.supermartijn642.tesseract.manager.Channel;
import com.supermartijn642.tesseract.manager.TesseractReference;
import com.supermartijn642.tesseract.manager.TesseractTracker;
import com.supermartijn642.tesseract.util.PerChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;

import java.util.*;

/**
 * Created 3/19/2020 by SuperMartijn642
 */
public class TesseractBlockEntity extends BaseBlockEntity {

    private TesseractReference reference;
    private final PerChannel<TransferState> transferState = new PerChannel<>(TransferState.BOTH);
    private final PerChannel<Object> capabilities = new PerChannel<>();
    private RedstoneState redstoneState = RedstoneState.DISABLED;
    private boolean redstone;

    private final Map<Direction,PerChannel<BlockCapabilityCache<?,Direction>>> surroundingCapabilities = new EnumMap<>(Direction.class);

    public TesseractBlockEntity(BlockPos pos, BlockState state){
        super(Tesseract.tesseract_tile, pos, state);
        for(Direction facing : Direction.values())
            this.surroundingCapabilities.put(facing, new PerChannel<>());
    }

    public TesseractReference getReference(){
        if(this.reference == null){
            this.reference = TesseractTracker.getInstance(this.level).add(this);
            this.reference.update(this);
        }
        return this.reference;
    }

    public void invalidateReference(){
        this.reference = null;
    }

    public void channelChanged(EnumChannelType type){
        // Clear old capabilities
        this.capabilities.remove(type);
        this.invalidateCapabilities();
        this.notifyNeighbors();
    }

    public boolean renderOn(){
        return !this.isBlockedByRedstone();
    }

    public ResourceHandler<ItemResource> getItemCapability(){
        //noinspection unchecked
        return (ResourceHandler<ItemResource>)this.capabilities.computeIfAbsent(EnumChannelType.ITEMS, () -> {
            Channel channel = this.getChannel(EnumChannelType.ITEMS);
            return channel == null ? null : channel.getItemHandler(this);
        });
    }

    public ResourceHandler<FluidResource> getFluidCapability(){
        //noinspection unchecked
        return (ResourceHandler<FluidResource>)this.capabilities.computeIfAbsent(EnumChannelType.FLUID, () -> {
            Channel channel = this.getChannel(EnumChannelType.FLUID);
            return channel == null ? null : channel.getFluidHandler(this);
        });
    }

    public EnergyHandler getEnergyCapability(){
        return (EnergyHandler)this.capabilities.computeIfAbsent(EnumChannelType.ENERGY, () -> {
            Channel channel = this.getChannel(EnumChannelType.ENERGY);
            return channel == null ? null : channel.getEnergyStorage(this);
        });
    }

    public List<ResourceHandler<ItemResource>> getSurroundingItemCapabilities(){
        return this.getSurroundingCapabilities(EnumChannelType.ITEMS, Capabilities.Item.BLOCK);
    }

    public List<ResourceHandler<FluidResource>> getSurroundingFluidCapabilities(){
        return this.getSurroundingCapabilities(EnumChannelType.FLUID, Capabilities.Fluid.BLOCK);
    }

    public List<EnergyHandler> getSurroundingEnergyCapabilities(){
        return this.getSurroundingCapabilities(EnumChannelType.ENERGY, Capabilities.Energy.BLOCK);
    }

    private <T> List<T> getSurroundingCapabilities(EnumChannelType type, BlockCapability<T,Direction> api){
        if(!(this.level instanceof ServerLevel))
            return Collections.emptyList();

        ArrayList<Object> capabilities = new ArrayList<>(6);
        for(Direction side : Direction.values()){
            BlockCapabilityCache<?,Direction> cache = this.surroundingCapabilities.get(side)
                .computeIfAbsent(type, () -> BlockCapabilityCache.create(api, (ServerLevel)this.level, this.worldPosition.relative(side), side.getOpposite(), () -> !this.remove, () -> {}));
            // Skip neighboring tesseracts
            if(this.level.isLoaded(cache.pos()) && this.level.getBlockState(cache.pos()).getBlock() instanceof TesseractBlock)
                continue;
            Object capability = cache.getCapability();
            if(capability != null)
                capabilities.add(capability);
        }
        //noinspection unchecked
        return (List<T>)capabilities;
    }

    public boolean isInInteractionRange(Player player){
        return player.level() == this.level && player.distanceToSqr(this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.5, this.worldPosition.getZ() + 0.5) <= 16 * 16;
    }

    public boolean canSend(EnumChannelType type){
        return this.transferState.get(type).canSend() && !this.isBlockedByRedstone();
    }

    public boolean canReceive(EnumChannelType type){
        return this.transferState.get(type).canReceive() && !this.isBlockedByRedstone();
    }

    public boolean isBlockedByRedstone(){
        return this.redstoneState != RedstoneState.DISABLED && this.redstoneState == (this.redstone ? RedstoneState.LOW : RedstoneState.HIGH);
    }

    public int getChannelId(EnumChannelType type){
        return this.getReference().getChannelId(type);
    }

    public TransferState getTransferState(EnumChannelType type){
        return this.transferState.get(type);
    }

    public void cycleTransferState(EnumChannelType type){
        TransferState transferState = this.transferState.get(type);
        this.transferState.set(type, transferState == TransferState.BOTH ? TransferState.SEND : transferState == TransferState.SEND ? TransferState.RECEIVE : TransferState.BOTH);
        this.updateReference();
        this.dataChanged();
    }

    public RedstoneState getRedstoneState(){
        return this.redstoneState;
    }

    public void cycleRedstoneState(){
        this.updatePowered();
        this.redstoneState = this.redstoneState == RedstoneState.DISABLED ? RedstoneState.HIGH : this.redstoneState == RedstoneState.HIGH ? RedstoneState.LOW : RedstoneState.DISABLED;
        this.updateReference();
        this.dataChanged();
    }

    public void updatePowered(){
        boolean powered = this.level.hasNeighborSignal(this.worldPosition) || this.level.hasNeighborSignal(this.worldPosition.above());
        if(this.redstone != powered){
            this.redstone = powered;
            this.updateReference();
            this.dataChanged();
        }
    }

    private Channel getChannel(EnumChannelType type){
        return this.getReference().getChannel(type);
    }

    public void onNeighborChanged(BlockPos neighbor, Direction side){
        this.surroundingCapabilities.get(side).reset();
    }

    private void notifyNeighbors(){
        this.level.updateNeighborsAt(this.worldPosition, this.getBlockState().getBlock());
    }

    private void updateReference(){
        TesseractReference reference = this.getReference();
        if(reference != null)
            reference.update(this);
    }

    @Override
    protected void writeData(ValueOutput output){
        for(EnumChannelType type : EnumChannelType.values())
            output.putString("transferState" + type.name(), this.transferState.get(type).name());
        output.putString("redstoneState", this.redstoneState.name());
        output.putBoolean("powered", this.redstone);
    }

    @Override
    protected void readData(ValueInput input){
        for(EnumChannelType type : EnumChannelType.values())
            this.transferState.set(type, input.getString("transferState" + type.name()).map(TransferState::valueOf).orElse(TransferState.BOTH));
        this.redstoneState = input.getString("redstoneState").map(RedstoneState::valueOf).orElse(RedstoneState.DISABLED);
        this.redstone = input.getBooleanOr("powered", false);
        if(this.level != null)
            this.updateReference();
    }

    @Override
    public void setLevel(Level level){
        super.setLevel(level);
        if(!this.remove)
            this.updateReference();
    }

    @Override
    public void clearRemoved(){
        super.clearRemoved();
        if(this.level != null)
            this.updateReference();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state){
        super.preRemoveSideEffects(pos, state);
        if(!this.level.isClientSide())
            TesseractTracker.SERVER.remove(this.level, this.worldPosition);
    }
}
