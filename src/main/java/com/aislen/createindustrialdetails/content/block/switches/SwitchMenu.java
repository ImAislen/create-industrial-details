package com.aislen.createindustrialdetails.content.block.switches;

import com.aislen.createindustrialdetails.content.block.cable.ControlChannel;
import com.aislen.createindustrialdetails.registry.ModMenus;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class SwitchMenu extends AbstractContainerMenu {
    public static final int FREQUENCY_X = 61;
    public static final int FREQUENCY_SPACING = 38;
    public static final int FREQUENCY_Y = 40;
    public static final int INVENTORY_Y = 93;
    public static final int FIRST_FREQUENCY_SLOT = 36;

    private final SimpleContainer ghosts = new SimpleContainer(2);
    @Nullable private final SwitchContainerBlockEntity container;
    @Nullable private final SwitchInstance openedSwitch;
    private final int switchSlot;
    private static final ControlChannel[] CHANNELS = ControlChannel.values();
    private final DataSlot channelSelection = DataSlot.standalone();

    public SwitchMenu(int id, Inventory inventory) {
        this(id, inventory, null, -1);
    }

    SwitchMenu(int id, Inventory inventory, @Nullable SwitchContainerBlockEntity container, int switchSlot) {
        super(ModMenus.SWITCH_CONFIGURATION.get(), id);
        this.container = container;
        this.switchSlot = switchSlot;
        openedSwitch = container == null ? null : container.instance(switchSlot);
        channelSelection.set(-1);
        addDataSlot(channelSelection);
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, 9 + row * 9 + column, 8 + column * 18, INVENTORY_Y + 18 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 8 + column * 18, INVENTORY_Y + 76));
        }
        for (int index = 0; index < 2; index++) {
            addSlot(new Slot(ghosts, index, FREQUENCY_X + FREQUENCY_SPACING * index, FREQUENCY_Y) {
                @Override public boolean mayPlace(ItemStack stack) { return false; }
                @Override public boolean mayPickup(Player player) { return false; }
            });
        }
        copyFrequencies();
    }

    public int channelSelection() {
        return channelSelection.get();
    }

    @Override
    public boolean clickMenuButton(Player player, int selection) {
        if (container == null || !container.isConsoleMounted() || !stillValid(player)
                || selection < 0 || selection > CHANNELS.length) return false;
        container.setChannel(switchSlot, selection == 0 ? null : CHANNELS[selection - 1]);
        broadcastChanges();
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        if (player.level().isClientSide) return true;
        return container != null && openedSwitch != null && !container.isRemoved()
                && container.getLevel() == player.level() && player.mayBuild()
                && player.canInteractWithBlock(container.getBlockPos(), 4)
                && player.level().getBlockEntity(container.getBlockPos()) == container
                && container.instance(switchSlot) == openedSwitch;
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (slotId < FIRST_FREQUENCY_SLOT) {
            super.clicked(slotId, button, clickType, player);
            return;
        }
        int frequency = slotId - FIRST_FREQUENCY_SLOT;
        if (frequency < ghosts.getContainerSize() && clickType == ClickType.PICKUP && (button == 0 || button == 1)
                && container != null && stillValid(player)) {
            // Read the server's cursor stack. Slot synchronization supplies the resulting ghost item.
            container.setFrequency(switchSlot, frequency, getCarried());
            broadcastChanges();
        }
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.container != ghosts;
    }

    @Override
    public boolean canDragTo(Slot slot) {
        return slot.container != ghosts;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public void broadcastChanges() {
        copyFrequencies();
        super.broadcastChanges();
    }

    private void copyFrequencies() {
        if (openedSwitch == null) return;
        if (container.isConsoleMounted()) {
            ControlChannel channel = openedSwitch.configuration.channel();
            channelSelection.set(channel == null ? 0 : channel.ordinal() + 1);
        }
        for (int index = 0; index < ghosts.getContainerSize(); index++) {
            ItemStack frequency = openedSwitch.configuration.frequency(index);
            if (!ItemStack.matches(ghosts.getItem(index), frequency)) ghosts.setItem(index, frequency.copy());
        }
    }
}
