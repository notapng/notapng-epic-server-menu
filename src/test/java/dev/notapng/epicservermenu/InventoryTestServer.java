package dev.notapng.epicservermenu;

import net.kyori.adventure.text.Component;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.InventoryHolder;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.inventory.InventoryMock;

final class InventoryTestServer extends ServerMock {

    int shutdowns;

    @Override
    public InventoryMock createInventory(InventoryHolder owner, int size, Component title) {
        // MockBukkit does not yet implement getHolder(false); custom inventories have no snapshots.
        InventoryMock inventory = new InventoryMock(owner, size, InventoryType.CHEST) {
            @Override
            public InventoryHolder getHolder(boolean useSnapshot) {
                return getHolder();
            }
        };
        inventory.setCustomTitle(title);
        return inventory;
    }

    @Override
    public void shutdown() {
        shutdowns++;
    }
}
