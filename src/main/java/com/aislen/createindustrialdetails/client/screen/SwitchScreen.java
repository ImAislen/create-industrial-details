package com.aislen.createindustrialdetails.client.screen;

import com.aislen.createindustrialdetails.content.block.cable.ControlChannel;
import com.aislen.createindustrialdetails.content.block.switches.SwitchMenu;
import com.simibubi.create.foundation.gui.menu.AbstractSimiContainerScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class SwitchScreen extends AbstractSimiContainerScreen<SwitchMenu> {
    private static final String PREFIX = "gui.create_industrial_details.switch_configuration.";
    private static final ControlChannel[] CHANNELS = ControlChannel.values();
    private final ChannelSquare[] channels = new ChannelSquare[CHANNELS.length];

    public SwitchScreen(SwitchMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        setWindowSize(176, SwitchMenu.INVENTORY_Y + 100);
    }

    @Override
    protected void init() {
        super.init();
        int cellWidth = (imageWidth - 16) / channels.length;
        for (ControlChannel channel : CHANNELS) {
            int index = channel.ordinal();
            int x = leftPos + 8 + cellWidth * index + (cellWidth - ChannelSquare.SIZE) / 2;
            channels[index] = addRenderableWidget(new ChannelSquare(x, topPos + 66, channel));
            channels[index].visible = menu.channelSelection() >= 0;
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        for (var square : channels) square.visible = menu.channelSelection() >= 0;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int panelHeight = menu.channelSelection() >= 0 ? 89 : 65;
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + panelHeight, 0xff37332e);
        graphics.fill(leftPos + 1, topPos + 1, leftPos + imageWidth - 1, topPos + panelHeight - 1, 0xffded6c5);
        graphics.drawString(font, title, leftPos + 8, topPos + 7, 0x403b34, false);
        graphics.drawString(font, Component.translatable(PREFIX + "frequencies"),
                leftPos + 8, topPos + 23, 0x403b34, false);
        int y = topPos + SwitchMenu.FREQUENCY_Y - 1;
        int first = leftPos + SwitchMenu.FREQUENCY_X - 1;
        int second = first + SwitchMenu.FREQUENCY_SPACING;
        graphics.fill(first + 18, y + 8, second, y + 10, 0xff776b5c);
        drawSocket(graphics, first, y);
        drawSocket(graphics, second, y);
        renderPlayerInventory(graphics, leftPos, topPos + SwitchMenu.INVENTORY_Y);
    }

    private static void drawSocket(GuiGraphics graphics, int x, int y) {
        graphics.fill(x, y, x + 18, y + 18, 0xff776b5c);
        graphics.fill(x + 1, y + 1, x + 17, y + 17, 0xffbaaf9b);
    }

    @Override
    protected void renderForeground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderForeground(graphics, mouseX, mouseY, partialTick);
        if (hoveredSlot != null && hoveredSlot.index >= SwitchMenu.FIRST_FREQUENCY_SLOT && !hoveredSlot.hasItem()) {
            graphics.renderTooltip(font, Component.translatable(PREFIX + "ghost_slot"), mouseX, mouseY);
        }
    }

    private final class ChannelSquare extends AbstractButton {
        private static final int SIZE = 18;
        private final int selection;
        private final int idleColor;
        private final int litColor;

        ChannelSquare(int x, int y, ControlChannel channel) {
            super(x, y, SIZE, SIZE, Component.translatable(channel.translationKey()));
            selection = channel.ordinal() + 1;
            idleColor = switch (channel) {
                case RED -> 0xff9d3534;
                case YELLOW -> 0xffae8a36;
                case GREEN -> 0xff407749;
                case BLUE -> 0xff3d6f9e;
            };
            litColor = switch (channel) {
                case RED -> 0xffd0534a;
                case YELLOW -> 0xffdcb34c;
                case GREEN -> 0xff5b9d5d;
                case BLUE -> 0xff578fc8;
            };
            setTooltip(Tooltip.create(getMessage()));
        }

        @Override
        public void onPress() {
            int action = menu.channelSelection() == selection ? 0 : selection;
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, action);
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            int x = getX(), y = getY();
            boolean selected = menu.channelSelection() == selection;
            graphics.fill(x, y, x + SIZE, y + SIZE, isHoveredOrFocused() ? 0xfff6e8cc : 0xff51473c);
            graphics.fill(x + 1, y + 1, x + SIZE - 1, y + SIZE - 1, 0xff2f2a25);
            graphics.fill(x + 2, y + 2, x + SIZE - 2, y + SIZE - 2, selected ? litColor : idleColor);
            if (selected) graphics.fill(x + 3, y + 3, x + SIZE - 3, y + 4, 0x40ffffff);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }
}
