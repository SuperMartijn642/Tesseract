package com.supermartijn642.tesseract;

import com.supermartijn642.core.block.BaseBlockEntity;
import com.supermartijn642.tesseract.manager.Channel;
import com.supermartijn642.tesseract.manager.TesseractReference;
import com.supermartijn642.tesseract.manager.TesseractTracker;
import com.supermartijn642.tesseract.util.PerChannel;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.*;

/**
 * Created 3/19/2020 by SuperMartijn642
 */
public class TesseractBlockEntity extends BaseBlockEntity {

    private TesseractReference reference;
    private final PerChannel<TransferState> transferState = new PerChannel<>(TransferState.BOTH);
    private final PerChannel<LazyOptional<?>> capabilities = new PerChannel<>();
    private RedstoneState redstoneState = RedstoneState.DISABLED;
    private boolean redstone;

    private final Map<Direction,PerChannel<LazyOptional<?>>> surroundingCapabilities = new EnumMap<>(Direction.class);

    public TesseractBlockEntity(){
        super(Tesseract.tesseract_tile);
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
        LazyOptional<?> optional = this.capabilities.remove(type);
        if(optional != null)
            optional.invalidate();
        if(this.level.isLoaded(this.worldPosition))
            this.notifyNeighbors();
    }

    public boolean renderOn(){
        return !this.isBlockedByRedstone();
    }

    @Nonnull
    @Override
    public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> capability, @Nullable Direction side){
        if(capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY){
            Channel channel = this.getChannel(EnumChannelType.ITEMS);
            if(channel == null)
                return LazyOptional.empty();
            return this.capabilities.computeIfAbsent(EnumChannelType.ITEMS, () -> LazyOptional.of(() -> channel.getItemHandler(this))).cast();
        }
        if(capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY){
            Channel channel = this.getChannel(EnumChannelType.FLUID);
            if(channel == null)
                return LazyOptional.empty();
            return this.capabilities.computeIfAbsent(EnumChannelType.FLUID, () -> LazyOptional.of(() -> channel.getFluidHandler(this))).cast();
        }
        if(capability == CapabilityEnergy.ENERGY){
            Channel channel = this.getChannel(EnumChannelType.ENERGY);
            if(channel == null)
                return LazyOptional.empty();
            return this.capabilities.computeIfAbsent(EnumChannelType.ENERGY, () -> LazyOptional.of(() -> channel.getEnergyStorage(this))).cast();
        }
        return super.getCapability(capability, side);
    }

    public List<IItemHandler> getSurroundingItemCapabilities(){
        return this.getSurroundingCapabilities(EnumChannelType.ITEMS, CapabilityItemHandler.ITEM_HANDLER_CAPABILITY);
    }

    public List<IFluidHandler> getSurroundingFluidCapabilities(){
        return this.getSurroundingCapabilities(EnumChannelType.FLUID, CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY);
    }

    public List<IEnergyStorage> getSurroundingEnergyCapabilities(){
        return this.getSurroundingCapabilities(EnumChannelType.ENERGY, CapabilityEnergy.ENERGY);
    }

    private <T> List<T> getSurroundingCapabilities(EnumChannelType type, Capability<T> api){
        if(this.level == null)
            return Collections.emptyList();

        ArrayList<Object> capabilities = new ArrayList<>();
        for(Direction side : Direction.values()){
            BlockPos neighbor = this.worldPosition.relative(side);
            // Capabilities don't get invalidated when a chunk unloads, so capabilities from other chunks can't be cached
            boolean sameChunk = neighbor.getX() >> 4 == this.worldPosition.getX() >> 4 && neighbor.getZ() >> 4 == this.worldPosition.getZ() >> 4;
            if(!sameChunk && !this.level.isLoaded(neighbor))
                continue;
            LazyOptional<?> optional = sameChunk ? this.surroundingCapabilities.get(side).get(type) : null;
            if(optional != null && !optional.isPresent()){
                this.surroundingCapabilities.get(side).remove(type);
                optional = null;
            }
            if(optional == null){
                TileEntity entity = this.level.getBlockEntity(neighbor);
                if(entity != null && !(entity instanceof TesseractBlockEntity)){
                    optional = entity.getCapability(api, side.getOpposite());
                    if(!optional.isPresent())
                        optional = null;
                    else if(sameChunk)
                        this.surroundingCapabilities.get(side).set(type, optional);
                }
            }
            if(optional != null)
                capabilities.add(optional.orElse(null));
        }
        //noinspection unchecked
        return (List<T>)capabilities;
    }

    public boolean isInInteractionRange(PlayerEntity player){
        return player.level == this.level && player.distanceToSqr(this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.5, this.worldPosition.getZ() + 0.5) <= 16 * 16;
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

    public void onNeighborChanged(BlockPos neighbor){
        Direction facing = Direction.getNearest(neighbor.getX() - this.worldPosition.getX(), neighbor.getY() - this.worldPosition.getY(), neighbor.getZ() - this.worldPosition.getZ());
        this.surroundingCapabilities.get(facing).reset();
    }

    private void notifyNeighbors(){
        this.level.blockUpdated(this.worldPosition, this.getBlockState().getBlock());
    }

    private void updateReference(){
        TesseractReference reference = this.getReference();
        if(reference != null)
            reference.update(this);
    }

    @Override
    protected CompoundNBT writeData(){
        CompoundNBT compound = new CompoundNBT();
        for(EnumChannelType type : EnumChannelType.values())
            compound.putString("transferState" + type.name(), this.transferState.get(type).name());
        compound.putString("redstoneState", this.redstoneState.name());
        compound.putBoolean("powered", this.redstone);
        return compound;
    }

    @Override
    protected void readData(CompoundNBT compound){
        for(EnumChannelType type : EnumChannelType.values())
            if(compound.contains("transferState" + type.name()))
                this.transferState.set(type, TransferState.valueOf(compound.getString("transferState" + type.name())));
        if(compound.contains("redstoneState"))
            this.redstoneState = RedstoneState.valueOf(compound.getString("redstoneState"));
        if(compound.contains("powered"))
            this.redstone = compound.getBoolean("powered");
        if(this.level != null)
            this.updateReference();
    }

    @Override
    public void setPosition(BlockPos pos){
        super.setPosition(pos);
        // The level may be set before the position, so only replace an existing reference here
        if(this.reference != null && !this.reference.getPos().equals(this.worldPosition)){
            this.invalidateOwnCapabilities();
            this.reference = null;
            if(!this.remove)
                this.updateReference();
        }
    }

    @Override
    public void clearRemoved(){
        super.clearRemoved();
        if(this.level != null)
            this.updateReference();
    }

    public void onReplaced(){
        if(!this.level.isClientSide)
            TesseractTracker.SERVER.remove(this.level, this.worldPosition);
    }

    @Override
    public void onChunkUnloaded(){
        super.onChunkUnloaded();
        this.invalidateOwnCapabilities();
        if(this.reference != null)
            this.reference.entityUnloaded(this);
    }

    @Override
    public void setRemoved(){
        super.setRemoved();
        this.invalidateOwnCapabilities();
    }

    private void invalidateOwnCapabilities(){
        for(LazyOptional<?> capability : this.capabilities.values()){
            if(capability != null)
                capability.invalidate();
        }
        this.capabilities.reset();
    }
}
