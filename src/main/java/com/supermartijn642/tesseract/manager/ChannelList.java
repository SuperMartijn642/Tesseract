package com.supermartijn642.tesseract.manager;

import com.supermartijn642.tesseract.EnumChannelType;
import com.supermartijn642.tesseract.Tesseract;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.*;
import java.util.stream.Stream;

/**
 * Created 4/22/2020 by SuperMartijn642
 */
public class ChannelList {

    private int channelId = 0;

    public final EnumChannelType type;
    private final List<Channel> channels = new ArrayList<>();
    private final List<Channel> publicChannels = new ArrayList<>();
    private final Int2ObjectMap<Channel> channelsById = new Int2ObjectOpenHashMap<>();
    private final Map<UUID,List<Channel>> channelsByCreator = new Object2ObjectOpenHashMap<>();
    private final List<Integer> removedIds = new ArrayList<>();
    private final Set<Integer> unreadableIds = new HashSet<>();

    public ChannelList(EnumChannelType type){
        this.type = type;
    }

    public Channel add(UUID creator, boolean isPrivate, String name){
        Channel channel = new Channel(this.channelId++, this.type, creator, isPrivate, name);
        this.add(channel);
        return channel;
    }

    void add(Channel channel){
        this.channels.add(channel);
        if(!channel.isPrivate)
            this.publicChannels.add(channel);
        this.channelsById.put(channel.id, channel);
        this.channelsByCreator.putIfAbsent(channel.creator, new ArrayList<>());
        this.channelsByCreator.get(channel.creator).add(channel);
    }

    public void remove(int id){
        this.remove(this.getById(id));
    }

    public void remove(Channel channel){
        if(channel == null)
            return;

        this.channels.remove(channel);
        this.publicChannels.remove(channel);
        this.channelsById.remove(channel.id);
        this.channelsByCreator.get(channel.creator).remove(channel);
        channel.delete();
        this.removedIds.add(channel.id);
    }

    public List<Channel> sortForPlayer(EntityPlayer player){
        final UUID uuid = player.getUniqueID();
        this.channels.sort((a, b) -> {
            boolean aUuid = a.creator.equals(uuid);
            boolean bUuid = b.creator.equals(uuid);
            if(aUuid ^ bUuid)
                return aUuid ? -1 : 1;
            return a.name.compareTo(b.name);
        });
        return this.channels;
    }

    public Channel getById(int id){
        return this.channelsById.get(id);
    }

    boolean isUnreadable(int id){
        return this.unreadableIds.contains(id);
    }

    public List<Channel> getChannels(){
        return Collections.unmodifiableList(this.channels);
    }

    public List<Channel> getPublicChannels(){
        return Collections.unmodifiableList(this.publicChannels);
    }

    public List<Channel> getChannelsCreatedBy(UUID creator){
        return this.channelsByCreator.getOrDefault(creator, Collections.emptyList());
    }

    public void write(Path folder){
        for(Channel channel : this.channels){
            if(!channel.dirty)
                continue;
            Path file = folder.resolve("channel" + channel.id + ".nbt");
            try{
                TesseractSaveHandler.writeFile(file, channel.write());
                channel.dirty = false;
            }catch(Exception e){
                Tesseract.LOGGER.error("Failed to save channel file '" + file + "'!", e);
            }
        }
        for(int id : this.removedIds){
            Path file = folder.resolve("channel" + id + ".nbt");
            try{
                Files.deleteIfExists(file);
            }catch(Exception e){e.printStackTrace();}
        }
        this.removedIds.clear();
    }

    public void read(Path folder){
        this.channelId = 0;

        if(!Files.exists(folder))
            return;

        try(Stream<Path> files = Files.list(folder)){
            files.forEach(file -> {
                String name = file.getFileName().toString();
                boolean isCorrupt = name.endsWith(".nbt.corrupt");
                if(name.startsWith("channel") && (isCorrupt || name.endsWith(".nbt"))){
                    try{
                        int id = Integer.parseInt(name.substring("channel".length(), name.lastIndexOf(".nbt")));
                        // Never reuse the id of an unreadable channel, as there may still be tesseracts linked to it
                        if(id >= this.channelId)
                            this.channelId = id + 1;
                        if(isCorrupt)
                            this.unreadableIds.add(id);
                        else
                            this.readChannel(file, id);
                    }catch(NumberFormatException e){
                        Tesseract.LOGGER.error("Failed to read channel id from file name '" + file + "'!", e);
                    }
                }
            });
        }catch(IOException e){
            Tesseract.LOGGER.error("Failed to list files from '" + folder + "'!", e);
        }
    }

    private void readChannel(Path file, int id){
        byte[] bytes;
        try{
            bytes = Files.readAllBytes(file);
        }catch(IOException e){
            // The file itself may be fine, so leave it in place
            Tesseract.LOGGER.error("Failed to read channel file '" + file + "'!", e);
            this.unreadableIds.add(id);
            return;
        }

        try{
            NBTTagCompound compound = CompressedStreamTools.read(new DataInputStream(new ByteArrayInputStream(bytes)));
            this.add(new Channel(id, this.type, compound));
        }catch(Exception e){
            Tesseract.LOGGER.error("Failed to read channel from file '" + file + "'!", e);
            this.unreadableIds.add(id);
            try{
                Files.move(file, file.resolveSibling(file.getFileName() + ".corrupt"), StandardCopyOption.REPLACE_EXISTING);
            }catch(IOException e2){
                Tesseract.LOGGER.error("Failed to rename corrupt channel file '" + file + "'!", e2);
            }
        }
    }

    public void clear(){
        this.channels.clear();
        this.publicChannels.clear();
        this.channelsById.clear();
        this.channelsByCreator.clear();
        this.unreadableIds.clear();
    }
}
