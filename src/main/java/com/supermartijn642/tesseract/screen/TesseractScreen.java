package com.supermartijn642.tesseract.screen;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.vertex.PoseStack;
import com.supermartijn642.core.ClientUtils;
import com.supermartijn642.core.TextComponents;
import com.supermartijn642.core.gui.ScreenUtils;
import com.supermartijn642.core.gui.WidgetScreen;
import com.supermartijn642.core.gui.widget.BlockEntityBaseWidget;
import com.supermartijn642.core.gui.widget.WidgetRenderContext;
import com.supermartijn642.core.gui.widget.premade.TextFieldWidget;
import com.supermartijn642.core.util.playerprofile.PlayerProfileCache;
import com.supermartijn642.tesseract.EnumChannelType;
import com.supermartijn642.tesseract.Tesseract;
import com.supermartijn642.tesseract.TesseractBlockEntity;
import com.supermartijn642.tesseract.manager.Channel;
import com.supermartijn642.tesseract.manager.TesseractChannelManager;
import com.supermartijn642.tesseract.packets.PacketScreenSetChannel;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Locale;

/**
 * Created 4/23/2020 by SuperMartijn642
 */
public class TesseractScreen extends BlockEntityBaseWidget<TesseractBlockEntity> {

    private static final int CHANNEL_LIST_TOP = 57, CHANNEL_LIST_BOTTOM = 187;
    private static final int CHANNEL_HEIGHT = 13;
    private static final int MAX_DISPLAYED_CHANNELS = (CHANNEL_LIST_BOTTOM - CHANNEL_LIST_TOP) / CHANNEL_HEIGHT;
    private static final int CHANNEL_CUTOFF_LENGTH = 130;

    private static final ResourceLocation BACKGROUND = ResourceLocation.fromNamespaceAndPath("tesseract", "textures/gui/new_gui.png");
    private static final int BACKGROUND_WIDTH = 249, BACKGROUND_HEIGHT = 211;
    private static final ResourceLocation CHANNEL_BACKGROUND = ResourceLocation.fromNamespaceAndPath("tesseract", "textures/gui/background.png");
    private static final ResourceLocation TAB_ON = ResourceLocation.fromNamespaceAndPath("tesseract", "textures/gui/tab_new.png");
    private static final ResourceLocation TAB_OFF = ResourceLocation.fromNamespaceAndPath("tesseract", "textures/gui/tab_off_new.png");
    private static final ResourceLocation ITEM_ICON = ResourceLocation.fromNamespaceAndPath("tesseract", "textures/gui/item_tab_icon.png");
    private static final ResourceLocation ENERGY_ICON = ResourceLocation.fromNamespaceAndPath("tesseract", "textures/gui/energy_tab_icon.png");
    private static final ResourceLocation FLUID_ICON = ResourceLocation.fromNamespaceAndPath("tesseract", "textures/gui/fluid_tab_icon.png");
    private static final ResourceLocation SCROLL_BUTTONS = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/gui/server_selection.png");
    public static final ResourceLocation LOCK_ON = ResourceLocation.fromNamespaceAndPath("tesseract", "textures/gui/lock_on.png");
    public static final ResourceLocation LOCK_OFF = ResourceLocation.fromNamespaceAndPath("tesseract", "textures/gui/lock_off.png");
    private static final ResourceLocation REDSTONE_TAB = ResourceLocation.fromNamespaceAndPath("tesseract", "textures/gui/redstone_tab.png");
    private static final ResourceLocation SIDE_TAB = ResourceLocation.fromNamespaceAndPath("tesseract", "textures/gui/side_tab_new.png");
    private static final ResourceLocation CHECKMARK = ResourceLocation.fromNamespaceAndPath("tesseract", "textures/gui/checkmark_icon.png");

    private static EnumChannelType type = EnumChannelType.ITEMS;

    private TesseractButton setButton;
    private TesseractButton removeButton;
    private TextFieldWidget searchField;
    private TesseractButton clearSearchButton;

    private TransferButton transferButton;
    private RedstoneButton redstoneButton;

    private int selectedChannel = -1;
    private int scrollOffset = 0;
    private double scrollProgress = 0;

    public TesseractScreen(Level level, BlockPos pos){
        super(-15, 0, BACKGROUND_WIDTH + 30, BACKGROUND_HEIGHT, level, pos);
    }

    @Override
    protected void addWidgets(TesseractBlockEntity entity){
        // set button
        this.setButton = this.addWidget(new TesseractButton(143, 185, 61, 18, TextComponents.translation("gui.tesseract.set").get(), () -> {
            if(this.object != null && this.selectedChannel >= 0){
                if(this.object.getChannelId(type) == this.selectedChannel){
                    Tesseract.CHANNEL.sendToServer(new PacketScreenSetChannel(type, -1, this.blockEntityPos));
                    this.setButton.setText(TextComponents.translation("gui.tesseract.set").get());
                }else{
                    Tesseract.CHANNEL.sendToServer(new PacketScreenSetChannel(type, this.selectedChannel, this.blockEntityPos));
                    this.setButton.setText(TextComponents.translation("gui.tesseract.unset").get());
                }
            }
        }));
        this.setButton.setActive(false);

        // remove button
        this.removeButton = this.addWidget(new TesseractButton(210, 185, 61, 18, TextComponents.translation("gui.tesseract.remove").get(),
            () -> {
                Channel channel = TesseractChannelManager.CLIENT.getChannelById(type, this.selectedChannel);
                if(channel != null && this.canRemoveChannel(channel))
                    ClientUtils.displayScreen(WidgetScreen.of(new TesseractRemoveChannelScreen(this.blockEntityLevel, this.blockEntityPos, type, this.selectedChannel)));
            }
        ));
        this.removeButton.setRedBackground();
        this.removeButton.setActive(false);

        // Search the current category without changing the underlying channel list
        this.searchField = this.addWidget(new TextFieldWidget(34, 33, 80, 18, "", Channel.CHANNEL_MAX_CHARACTERS + 1, text -> this.resetChannelSelection()));
        this.searchField.setSuggestion(ClientUtils.translate("gui.tesseract.search"));
        this.clearSearchButton = this.addWidget(new TesseractButton(116, 33, 18, 18, Component.literal("X"), this.searchField::clear));
        this.clearSearchButton.setActive(false);

        // add button
        this.addWidget(new TesseractButton(59, 190, 50, 10, TextComponents.translation("gui.tesseract.add").get(), () -> ClientUtils.displayScreen(WidgetScreen.of(new TesseractAddChannelScreen(this.blockEntityLevel, this.blockEntityPos, type)))));

        // transfer button
        this.transferButton = this.addWidget(new TransferButton(9, 156));
        this.transferButton.update(entity, type);
        // redstone button
        this.redstoneButton = this.addWidget(new RedstoneButton(5, 37));
        this.redstoneButton.update(entity);

        super.addWidgets(entity);
    }

    @Override
    protected void update(TesseractBlockEntity entity){
        this.transferButton.update(entity, type);
        this.redstoneButton.update(entity);
        Channel channel = TesseractChannelManager.CLIENT.getChannelById(type, this.selectedChannel);
        if(channel == null && this.selectedChannel >= 0)
            this.clearChannelSelection();
        this.removeButton.setActive(channel != null && this.canRemoveChannel(channel));
        this.clearSearchButton.setActive(!this.searchField.getText().isEmpty());
        // Other players may remove channels whilst the screen is open
        this.getDisplayedChannels();

        super.update(entity);
    }

    private boolean canRemoveChannel(Channel channel){
        return channel.creator.equals(ClientUtils.getPlayer().getUUID())
            || (ClientUtils.getPlayer().hasPermissions(2) && Screen.hasShiftDown());
    }

    private List<Channel> getDisplayedChannels(){
        List<Channel> channels = TesseractChannelManager.CLIENT.getChannels(type);
        String query = this.searchField.getText().trim().toLowerCase(Locale.ROOT);
        if(!query.isEmpty())
            channels = channels.stream().filter(channel -> channel.name.toLowerCase(Locale.ROOT).contains(query)).toList();
        this.scrollOffset = Math.min(this.scrollOffset, Math.max(channels.size() - MAX_DISPLAYED_CHANNELS, 0));
        return channels;
    }

    @Override
    protected void renderBackground(WidgetRenderContext context, int mouseX, int mouseY, TesseractBlockEntity object){
        this.setFocused(true);
        super.renderBackground(context, mouseX, mouseY, object);
    }

    @Override
    public void render(WidgetRenderContext context, int mouseX, int mouseY, TesseractBlockEntity entity){
        GlStateManager._enableBlend();
        ScreenUtils.bindTexture(BACKGROUND);
        ScreenUtils.drawTexture(context.poseStack(), 30, 0, BACKGROUND_WIDTH, this.height());

        Component s = TextComponents.translation("gui.tesseract." + type.name().toLowerCase(Locale.ROOT)).get();
        ScreenUtils.drawCenteredString(context.poseStack(), s, 207, 14, 0xffffffff);

        this.drawTabs(context);
        this.drawChannels(context.poseStack(), mouseX, mouseY, entity);

        Channel channel = TesseractChannelManager.CLIENT.getChannelById(type, this.selectedChannel);
        if(channel != null)
            this.drawSelectedChannelInfo(context.poseStack(), channel);

        super.render(context, mouseX, mouseY, entity);
    }

    @Override
    protected void renderTooltips(WidgetRenderContext context, int mouseX, int mouseY, TesseractBlockEntity entity){
        List<Channel> channels = this.getDisplayedChannels();
        for(int i = 0; i < MAX_DISPLAYED_CHANNELS && i + this.scrollOffset < channels.size(); i++){
            Channel channel = channels.get(i + this.scrollOffset);
            int x = entity.getChannelId(type) == channel.id ? 47 : 35, y = CHANNEL_LIST_TOP + i * CHANNEL_HEIGHT;
            if(mouseX >= x && mouseX < x + 9 && mouseY >= y + 2 && mouseY < y + 11){
                String creatorName = this.getCreatorName(channel);
                ScreenUtils.drawTooltip(context.poseStack(), creatorName, mouseX, mouseY);
            }
        }

        Channel channel = TesseractChannelManager.CLIENT.getChannelById(type, this.selectedChannel);
        if(this.removeButton.isFocused() && channel != null && !channel.creator.equals(ClientUtils.getPlayer().getUUID()) && ClientUtils.getPlayer().hasPermissions(2))
            ScreenUtils.drawTooltip(context.poseStack(), TextComponents.translation("gui.tesseract.remove.shift").get(), mouseX, mouseY);
        if(mouseX >= 116 && mouseX < 134 && mouseY >= 33 && mouseY < 51)
            ScreenUtils.drawTooltip(context.poseStack(), TextComponents.translation("gui.tesseract.search.clear").get(), mouseX, mouseY);

        if(mouseX >= 39 && mouseX < 61 && mouseY >= (type == EnumChannelType.ITEMS ? 2 : 4) && mouseY < 28)
            ScreenUtils.drawTooltip(context.poseStack(), EnumChannelType.ITEMS.getTranslation(), mouseX, mouseY);
        else if(mouseX >= 68 && mouseX < 90 && mouseY >= (type == EnumChannelType.ENERGY ? 2 : 4) && mouseY < 28)
            ScreenUtils.drawTooltip(context.poseStack(), EnumChannelType.ENERGY.getTranslation(), mouseX, mouseY);
        else if(mouseX >= 97 && mouseX < 119 && mouseY >= (type == EnumChannelType.FLUID ? 2 : 4) && mouseY < 28)
            ScreenUtils.drawTooltip(context.poseStack(), EnumChannelType.FLUID.getTranslation(), mouseX, mouseY);

        super.renderTooltips(context, mouseX, mouseY, entity);
    }

    private void drawTabs(WidgetRenderContext context){
        // items
        this.drawTab(context, EnumChannelType.ITEMS, 36, ITEM_ICON);

        // energy
        this.drawTab(context, EnumChannelType.ENERGY, 65, ENERGY_ICON);

        // fluid
        this.drawTab(context, EnumChannelType.FLUID, 94, FLUID_ICON);

        // transfer
        ScreenUtils.bindTexture(SIDE_TAB);
        ScreenUtils.drawTexture(context.poseStack(), 3, 150, 30, 32);

        // info and redstone
        ScreenUtils.bindTexture(REDSTONE_TAB);
        ScreenUtils.drawTexture(context.poseStack(), 0, 32, 30, 30);
    }

    private void drawTab(WidgetRenderContext context, EnumChannelType type, int x, ResourceLocation icon){
        ScreenUtils.bindTexture(type == TesseractScreen.type ? TAB_ON : TAB_OFF);
        ScreenUtils.drawTexture(context.poseStack(), x, type == TesseractScreen.type ? 0 : 2, 28, type == TesseractScreen.type ? 31 : 26);

        float width = 16, height = 16;
        float iconX = x + (28 - width) / 2f, iconY = (TesseractScreen.type == type ? 0 : 2) + (29 - height) / 2f;

        ScreenUtils.drawItem(context.poseStack(), new ItemStack(type.item.get()), null, (int)iconX, (int)iconY);
    }

    private void drawChannels(PoseStack matrixStack, int mouseX, int mouseY, TesseractBlockEntity entity){
        ScreenUtils.bindTexture(CHANNEL_BACKGROUND);
        ScreenUtils.drawTexture(matrixStack, 33, 31, 102, 156, 0, 0, 102 / 256f, 157 / 256f);
        ScreenUtils.drawTexture(matrixStack, 56, 187, 56, 16, 0, 0, 56 / 256f, 16 / 256f);

        List<Channel> channels = this.getDisplayedChannels();
        int channelHeight = CHANNEL_HEIGHT;

        if(channels.isEmpty() && !this.searchField.getText().trim().isEmpty())
            ScreenUtils.drawCenteredString(matrixStack, TextComponents.translation("gui.tesseract.search.empty").get(), 84, CHANNEL_LIST_TOP + 4, 0xffaaaaaa);

        for(int i = 0; i < MAX_DISPLAYED_CHANNELS && i + this.scrollOffset < channels.size(); i++){
            int x = 33, y = CHANNEL_LIST_TOP + i * channelHeight;
            Channel channel = channels.get(i + this.scrollOffset);

            // background
            if(entity.getChannelId(type) == channel.id)
                ScreenUtils.fillRect(matrixStack, x, y, 102, channelHeight, 0x69007050);
            if(this.selectedChannel == channel.id){
                ScreenUtils.fillRect(matrixStack, x, y, 102, 1, 0xffffffff);
                ScreenUtils.fillRect(matrixStack, x, y + 12, 102, 1, 0xffffffff);
                ScreenUtils.fillRect(matrixStack, x, y, 1, channelHeight, 0xffffffff);
                ScreenUtils.fillRect(matrixStack, x + 101, y, 1, channelHeight, 0xffffffff);
            }else if(mouseX >= x && mouseX < x + 102 && mouseY >= y && mouseY < y + channelHeight){
                ScreenUtils.fillRect(matrixStack, x, y, 102, 1, 0xff666666);
                ScreenUtils.fillRect(matrixStack, x, y + 12, 102, 1, 0xff666666);
                ScreenUtils.fillRect(matrixStack, x, y, 1, channelHeight, 0xff666666);
                ScreenUtils.fillRect(matrixStack, x + 101, y, 1, channelHeight, 0xff666666);
            }

            // channel name and icons
            x += 2;
            if(entity.getChannelId(type) == channel.id){
                ScreenUtils.bindTexture(CHECKMARK);
                ScreenUtils.drawTexture(matrixStack, x, y + 2, 9, 9);
                x += 12;
            }
            ScreenUtils.drawPlayerHead(channel.creator, matrixStack, x, y + 2, 9, 9, true);
            x += 12;
            boolean isOwnedChannel = channel.creator.equals(ClientUtils.getPlayer().getUUID());
            // trim the channel name to fit
            int availableWidth = CHANNEL_CUTOFF_LENGTH - x - (isOwnedChannel ? 9 : 0);
            String name = channel.name;
            if(ClientUtils.getFontRenderer().width(name) > availableWidth)
                name = ClientUtils.getFontRenderer().getSplitter().plainHeadByWidth(name, availableWidth - ClientUtils.getFontRenderer().width("..."), Style.EMPTY) + "...";
            ScreenUtils.drawString(matrixStack, name, x, y + 3, 0xffffffff);
            x += ClientUtils.getFontRenderer().width(name) + 3;
            if(isOwnedChannel){
                ScreenUtils.bindTexture(channel.isPrivate ? LOCK_ON : LOCK_OFF);
                ScreenUtils.drawTexture(matrixStack, x, y + 2, 9, 9);
            }
        }
    }

    private void drawSelectedChannelInfo(PoseStack matrixStack, Channel channel){
        // channel name
        matrixStack.pushPose();
        matrixStack.translate(207, 35, 0);
        matrixStack.scale(1.2f, 1.2f, 1);
        ScreenUtils.drawCenteredString(matrixStack, channel.name, 0, 0, ScreenUtils.ACTIVE_TEXT_COLOR);
        matrixStack.popPose();
        // creator
        ScreenUtils.drawString(matrixStack, TextComponents.translation("gui.tesseract.channel.creator").italic().get(), 147, 55, 0xff666666);
        ScreenUtils.drawPlayerHead(channel.creator, matrixStack, 147, 65, 9, 9, true);
        String creatorName = this.getCreatorName(channel);
        ScreenUtils.drawString(matrixStack, creatorName, 159, 66, ScreenUtils.ACTIVE_TEXT_COLOR);
        // category
        ScreenUtils.drawString(matrixStack, TextComponents.translation("gui.tesseract.channel.category").italic().get(), 147, 80, 0xff666666);
        matrixStack.pushPose();
        matrixStack.translate(145, 88, 0);
        matrixStack.scale(0.8f, 0.8f, 1);
        ScreenUtils.drawItem(matrixStack, new ItemStack(type.item.get()), null, 0, 0);
        matrixStack.popPose();
        ScreenUtils.drawString(matrixStack, channel.type.getTranslation(), 159, 91, ScreenUtils.ACTIVE_TEXT_COLOR);
        // accessibility
        ScreenUtils.drawString(matrixStack, TextComponents.translation("gui.tesseract.channel.accessibility").italic().get(), 147, 105, 0xff666666);
        ScreenUtils.bindTexture(channel.isPrivate ? LOCK_ON : LOCK_OFF);
        ScreenUtils.drawTexture(matrixStack, 146, 114, 11, 11);
        ScreenUtils.drawString(matrixStack, TextComponents.translation("gui.tesseract.channel." + (channel.isPrivate ? "private" : "public")).get(), 159, 116, ScreenUtils.ACTIVE_TEXT_COLOR);
    }

    private String getCreatorName(Channel channel){
        String username = PlayerProfileCache.get(true).getUsernameOr(channel.creator, null);
        return username == null ? TextComponents.translation("gui.tesseract.channel.unknown").format() : username;
    }

    private void setChannelType(EnumChannelType type){
        TesseractScreen.type = type;
        this.resetChannelSelection();
    }

    private void resetChannelSelection(){
        this.scrollOffset = 0;
        this.scrollProgress = 0;
        this.clearChannelSelection();
    }

    private void clearChannelSelection(){
        this.selectedChannel = -1;
        this.setButton.setActive(false);
        this.setButton.setText(TextComponents.translation("gui.tesseract.set").get());
        this.removeButton.setActive(false);
    }

    @Override
    protected boolean mousePressed(int mouseX, int mouseY, int button, boolean hasBeenHandled, TesseractBlockEntity entity){
        if(!hasBeenHandled && button == 0){
            if(mouseY >= 2 && mouseY < 2 + 26){ // tabs
                if(mouseX >= 36 && mouseX < 36 + 28 && type != EnumChannelType.ITEMS){
                    this.setChannelType(EnumChannelType.ITEMS);
                    hasBeenHandled = true;
                }else if(mouseX >= 65 && mouseX < 65 + 28 && type != EnumChannelType.ENERGY){
                    this.setChannelType(EnumChannelType.ENERGY);
                    hasBeenHandled = true;
                }else if(mouseX >= 94 && mouseX < 94 + 28 && type != EnumChannelType.FLUID){
                    this.setChannelType(EnumChannelType.FLUID);
                    hasBeenHandled = true;
                }
            }else if(mouseX >= 33 && mouseX < 135 && mouseY >= CHANNEL_LIST_TOP && mouseY < CHANNEL_LIST_BOTTOM){ // channels
                List<Channel> channels = this.getDisplayedChannels();
                int index = (mouseY - CHANNEL_LIST_TOP) / CHANNEL_HEIGHT + this.scrollOffset;
                if(index < channels.size()){
                    this.selectedChannel = channels.get(index).id;
                    this.setButton.setText(TextComponents.translation("gui.tesseract." + (entity.getChannelId(type) == this.selectedChannel ? "unset" : "set")).get());
                    this.setButton.setActive(true);
                    this.removeButton.setActive(this.canRemoveChannel(channels.get(index)));
                }else{
                    this.clearChannelSelection();
                }
                hasBeenHandled = true;
            }
        }

        return super.mousePressed(mouseX, mouseY, button, hasBeenHandled, entity);
    }

    @Override
    protected boolean mouseScrolled(int mouseX, int mouseY, double scrollAmount, boolean hasBeenHandled, TesseractBlockEntity entity){
        if(!hasBeenHandled){
            int channelCount = this.getDisplayedChannels().size();
            if(channelCount > MAX_DISPLAYED_CHANNELS){
                this.scrollProgress += scrollAmount;
                int scrolled = (int)this.scrollProgress;
                this.scrollProgress -= scrolled;
                this.scrollOffset = Math.max(this.scrollOffset - scrolled, 0);
                this.scrollOffset = Math.min(this.scrollOffset, channelCount - MAX_DISPLAYED_CHANNELS);
            }else
                this.scrollOffset = 0;
        }

        return super.mouseScrolled(mouseX, mouseY, scrollAmount, hasBeenHandled, entity);
    }

    @Override
    protected Component getNarrationMessage(TesseractBlockEntity entity){
        return TextComponents.translation("gui.tesseract.title").get();
    }
}
