package com.supermartijn642.tesseract;

import com.supermartijn642.core.block.BaseBlockEntity;
import com.supermartijn642.tesseract.manager.Channel;
import com.supermartijn642.tesseract.manager.TesseractReference;
import com.supermartijn642.tesseract.manager.TesseractTracker;
import com.supermartijn642.tesseract.util.PerChannel;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;

import javax.annotation.Nullable;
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

    private final Map<EnumFacing,PerChannel<Object>> surroundingCapabilities = new EnumMap<>(EnumFacing.class);
    private final Map<EnumFacing,TileEntity> surroundingEntities = new EnumMap<>(EnumFacing.class);

    public TesseractBlockEntity(){
        super(Tesseract.tesseract_tile);
        for(EnumFacing facing : EnumFacing.values())
            this.surroundingCapabilities.put(facing, new PerChannel<>());
    }

    public TesseractReference getReference(){
        if(this.reference == null){
            this.reference = TesseractTracker.getInstance(this.world).add(this);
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
        this.notifyNeighbors();
    }

    public boolean renderOn(){
        return !this.isBlockedByRedstone();
    }

    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing facing){
        return (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY && this.getChannel(EnumChannelType.ITEMS) != null) ||
            (capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY && this.getChannel(EnumChannelType.FLUID) != null) ||
            (capability == CapabilityEnergy.ENERGY && this.getChannel(EnumChannelType.ENERGY) != null) ||
            super.hasCapability(capability, facing);
    }

    @SuppressWarnings("unchecked")
    @Nullable
    @Override
    public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing side){
        if(capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY){
            Channel channel = this.getChannel(EnumChannelType.ITEMS);
            if(channel == null)
                return null;
            return (T)this.capabilities.computeIfAbsent(EnumChannelType.ITEMS, () -> channel.getItemHandler(this));
        }
        if(capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY){
            Channel channel = this.getChannel(EnumChannelType.FLUID);
            if(channel == null)
                return null;
            return (T)this.capabilities.computeIfAbsent(EnumChannelType.FLUID, () -> channel.getFluidHandler(this));
        }
        if(capability == CapabilityEnergy.ENERGY){
            Channel channel = this.getChannel(EnumChannelType.ENERGY);
            if(channel == null)
                return null;
            return (T)this.capabilities.computeIfAbsent(EnumChannelType.ENERGY, () -> channel.getEnergyStorage(this));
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
        if(this.world == null)
            return Collections.emptyList();

        ArrayList<Object> capabilities = new ArrayList<>();
        for(EnumFacing side : EnumFacing.values()){
            BlockPos neighbor = this.pos.offset(side);
            // Block entities are not invalidated when their chunk unloads, so check whether the neighboring block entity is still the same
            TileEntity entity = this.world.isBlockLoaded(neighbor) ? this.world.getTileEntity(neighbor) : null;
            if(entity != this.surroundingEntities.get(side)){
                this.surroundingEntities.put(side, entity);
                this.surroundingCapabilities.get(side).reset();
            }
            if(entity == null || entity instanceof TesseractBlockEntity)
                continue;
            Object capability = this.surroundingCapabilities.get(side).computeIfAbsent(type, () -> entity.getCapability(api, side.getOpposite()));
            if(capability != null)
                capabilities.add(capability);
        }
        //noinspection unchecked
        return (List<T>)capabilities;
    }

    public boolean isInInteractionRange(EntityPlayer player){
        return player.world == this.world && player.getDistanceSq(this.pos.getX() + 0.5, this.pos.getY() + 0.5, this.pos.getZ() + 0.5) <= 16 * 16;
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
        boolean powered = this.world.isBlockPowered(this.pos) || this.world.isBlockPowered(this.pos.up());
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
        EnumFacing facing = EnumFacing.getFacingFromVector(neighbor.getX() - this.pos.getX(), neighbor.getY() - this.pos.getY(), neighbor.getZ() - this.pos.getZ());
        this.surroundingCapabilities.get(facing).reset();
    }

    private void notifyNeighbors(){
        this.world.notifyNeighborsOfStateChange(this.pos, this.getBlockState().getBlock(), false);
    }

    private void updateReference(){
        TesseractReference reference = this.getReference();
        if(reference != null)
            reference.update(this);
    }

    @Override
    protected NBTTagCompound writeData(){
        NBTTagCompound compound = new NBTTagCompound();
        for(EnumChannelType type : EnumChannelType.values())
            compound.setString("transferState" + type.name(), this.transferState.get(type).name());
        compound.setString("redstoneState", this.redstoneState.name());
        compound.setBoolean("powered", this.redstone);
        return compound;
    }

    @Override
    protected void readData(NBTTagCompound compound){
        for(EnumChannelType type : EnumChannelType.values())
            if(compound.hasKey("transferState" + type.name()))
                this.transferState.set(type, TransferState.valueOf(compound.getString("transferState" + type.name())));
        if(compound.hasKey("redstoneState"))
            this.redstoneState = RedstoneState.valueOf(compound.getString("redstoneState"));
        if(compound.hasKey("powered"))
            this.redstone = compound.getBoolean("powered");
        if(this.world != null)
            this.updateReference();
    }

    @Override
    public void setPos(BlockPos pos){
        super.setPos(pos);
        // The level may be set before the position, so only replace an existing reference here
        if(this.reference != null && !this.reference.getPos().equals(this.pos)){
            this.capabilities.reset();
            this.reference = null;
            if(!this.tileEntityInvalid)
                this.updateReference();
        }
    }

    @Override
    public void validate(){
        super.validate();
        if(this.world != null)
            this.updateReference();
    }

    public void onReplaced(){
        if(!this.world.isRemote)
            TesseractTracker.SERVER.remove(this.world, this.pos);
    }
}
