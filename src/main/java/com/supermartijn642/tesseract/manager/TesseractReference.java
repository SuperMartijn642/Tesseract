package com.supermartijn642.tesseract.manager;

import com.supermartijn642.tesseract.EnumChannelType;
import com.supermartijn642.tesseract.TesseractBlockEntity;
import com.supermartijn642.tesseract.util.PerChannel;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

import java.lang.ref.WeakReference;

/**
 * Created 3/22/2020 by SuperMartijn642
 */
public final class TesseractReference {

    /**
     * Encoding of tesseract reference for server->client networking.
     */
    public static void encode(TesseractReference reference, PacketBuffer buffer){
        buffer.writeResourceLocation(reference.dimension);
        buffer.writeBlockPos(reference.pos);
        for(EnumChannelType type : EnumChannelType.BY_INDEX){
            buffer.writeVarInt(reference.channels.get(type));
            buffer.writeBoolean(reference.canSend.get(type));
            buffer.writeBoolean(reference.canReceive.get(type));
        }
    }

    public static TesseractReference decode(PacketBuffer buffer){
        TesseractReference reference = new TesseractReference(
            0,
            buffer.readResourceLocation(),
            buffer.readBlockPos(),
            true
        );
        for(EnumChannelType type : EnumChannelType.BY_INDEX){
            reference.channels.set(type, buffer.readVarInt());
            reference.canSend.set(type, buffer.readBoolean());
            reference.canReceive.set(type, buffer.readBoolean());
        }
        return reference;
    }

    private final long index;
    private final ResourceLocation dimension;
    private final BlockPos pos;
    private final boolean isClientSide;
    private final PerChannel<Integer> channels = new PerChannel<>(-1);
    private final PerChannel<Boolean> canSend = new PerChannel<>(true);
    private final PerChannel<Boolean> canReceive = new PerChannel<>(true);
    private @Nullable WeakReference<TesseractBlockEntity> entity;

    private TesseractReference(long index, ResourceLocation dimension, BlockPos pos, boolean isClientSide){
        this.index = index;
        this.dimension = dimension;
        this.pos = pos;
        this.isClientSide = isClientSide;
    }

    TesseractReference(long index, TesseractBlockEntity entity){
        this(index, entity.getLevel().dimension().location(), entity.getBlockPos(), entity.getLevel().isClientSide());
        for(EnumChannelType type : EnumChannelType.values()){
            this.canSend.set(type, entity.canSend(type));
            this.canReceive.set(type, entity.canReceive(type));
        }
        this.entity = new WeakReference<>(entity);
    }

    public TesseractReference(long index, CompoundNBT tag, boolean isClientSide){
        this(
            index,
            new ResourceLocation(tag.getString("dim")),
            new BlockPos(tag.getInt("posx"), tag.getInt("posy"), tag.getInt("posz")),
            isClientSide
        );
        for(EnumChannelType type : EnumChannelType.values()){
            this.channels.set(type, tag.getInt(type + "_channel"));
            this.canSend.set(type, tag.getBoolean(type + "_canSend"));
            this.canReceive.set(type, tag.getBoolean(type + "_canReceive"));
        }
    }

    public long getSaveIndex(){
        return this.index;
    }

    public ResourceLocation getDimension(){
        return this.dimension;
    }

    public BlockPos getPos(){
        return this.pos;
    }

    /**
     * Checks whether the tesseract is loaded and valid
     */
    public boolean canBeAccessed(){
        return this.getTesseract() != null;
    }

    @Nullable
    public TesseractBlockEntity getTesseract(){
        TesseractBlockEntity entity = this.getEntity();
        // Keep the entity, since the chunk may become accessible again without the entity being reloaded
        if(entity != null && !entity.getLevel().isLoaded(this.pos))
            return null;
        return entity;
    }

    @Nullable
    private TesseractBlockEntity getEntity(){
        TesseractBlockEntity entity = this.entity == null ? null : this.entity.get();
        if(entity != null && (entity.isRemoved() || !entity.getBlockPos().equals(this.pos))){
            this.entity = null;
            return null;
        }
        return entity;
    }

    private void notifyChannelChanged(EnumChannelType type){
        // Also notify entities in inaccessible chunks, since their capabilities may still be cached by neighbors
        TesseractBlockEntity entity = this.getEntity();
        if(entity != null)
            entity.channelChanged(type);
    }

    public void entityUnloaded(TesseractBlockEntity entity){
        // The chunk may already have been reloaded with a new entity
        if(this.entity != null && this.entity.get() == entity)
            this.entity = null;
    }

    public CompoundNBT write(){
        CompoundNBT compound = new CompoundNBT();
        compound.putString("dim", this.dimension.toString());
        compound.putInt("posx", this.pos.getX());
        compound.putInt("posy", this.pos.getY());
        compound.putInt("posz", this.pos.getZ());
        for(EnumChannelType type : EnumChannelType.values()){
            compound.putInt(type + "_channel", this.channels.get(type));
            compound.putBoolean(type + "_canSend", this.canSend.get(type));
            compound.putBoolean(type + "_canReceive", this.canReceive(type));
        }
        return compound;
    }

    /**
     * Used when loading legacy tesseract data.
     */
    void setChannelWhileLoading(EnumChannelType type, int channel){
        this.channels.set(type, channel);
        this.markDirty();
    }

    public boolean canSend(EnumChannelType type){
        return this.canSend.get(type);
    }

    public boolean canReceive(EnumChannelType type){
        return this.canReceive.get(type);
    }

    public int getChannelId(EnumChannelType type){
        return this.channels.get(type);
    }

    public Channel getChannel(EnumChannelType type){
        if(this.channels.get(type) < 0)
            return null;
        Channel channel = TesseractChannelManager.getInstance(this.isClientSide).getChannelById(type, this.channels.get(type));
        // Keep the link if the channel's file couldn't be read, so it works again once the file is restored
        if(channel == null && !this.isClientSide && !TesseractChannelManager.SERVER.isChannelUnreadable(type, this.channels.get(type))){
            this.channels.set(type, -1);
            this.markDirty();
            this.notifyChannelChanged(type);
        }
        return channel;
    }

    public void setChannel(EnumChannelType type, int channel){
        if(channel == this.channels.get(type))
            return;
        Channel oldChannel = this.getChannel(type);
        this.channels.set(type, channel);
        if(oldChannel != null)
            oldChannel.removeTesseract(this);
        Channel newChannel = this.getChannel(type);
        if(newChannel != null)
            newChannel.addTesseract(this);
        this.markDirty();
        this.notifyChannelChanged(type);
    }

    public void update(TesseractBlockEntity entity){
        this.entity = new WeakReference<>(entity);
        for(EnumChannelType type : EnumChannelType.values()){
            boolean changed = false;
            boolean canSend = entity.canSend(type);
            if(canSend != this.canSend.set(type, canSend))
                changed = true;
            boolean canReceive = entity.canReceive(type);
            if(canReceive != this.canReceive.set(type, canReceive))
                changed = true;
            if(changed){
                Channel channel = this.getChannel(type);
                if(channel != null)
                    channel.updateTesseract(this);
                this.markDirty();
            }
        }
    }

    private void markDirty(){
        if(!this.isClientSide)
            TesseractTracker.SERVER.markDirty(this);
    }

    void delete(){
        for(EnumChannelType type : EnumChannelType.values()){
            Channel channel = this.getChannel(type);
            if(channel != null)
                channel.removeTesseract(this);
        }
    }
}
