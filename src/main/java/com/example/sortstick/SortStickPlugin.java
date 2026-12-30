package com.example.sortstick;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class SortStickPlugin extends JavaPlugin implements Listener {

    @Override
    public void onEnable() {
        saveDefaultConfig();
        getServer().getPluginManager().registerEvents(this, this);
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = false)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;

        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_BLOCK && action != Action.RIGHT_CLICK_AIR) return;

        ItemStack item = event.getItem();
        if (!isSortStick(item)) return;

        Player player = event.getPlayer();

        if (action == Action.RIGHT_CLICK_BLOCK) {
            Block clicked = event.getClickedBlock();
            if (clicked != null && clicked.getState() instanceof Container container) {
                if (getConfig().getBoolean("cancel-chest-open", true)) {
                    event.setCancelled(true);
                }
                sortInventory(container.getInventory());
                player.sendMessage(Component.text("Container sorted.", NamedTextColor.GREEN));
                return;
            }
        }

        sortPlayerMainInventory(player);
        player.sendMessage(Component.text("Inventory sorted (hotbar kept untouched).", NamedTextColor.AQUA));
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) return true;

        Block target = player.getTargetBlockExact(5);
        if (target != null && target.getState() instanceof Container container) {
            sortInventory(container.getInventory());
            player.sendMessage(Component.text("Container sorted.", NamedTextColor.GREEN));
        } else {
            sortPlayerMainInventory(player);
            player.sendMessage(Component.text("Inventory sorted (hotbar kept untouched).", NamedTextColor.AQUA));
        }
        return true;
    }

    private boolean isSortStick(ItemStack item) {
        if (item == null || item.getType() != Material.STICK) return false;
        if (!item.hasItemMeta()) return false;
        Component name = item.getItemMeta().displayName();
        if (name == null) return false;
        return "SORT".equals(PlainTextComponentSerializer.plainText().serialize(name));
    }

    private void sortPlayerMainInventory(Player player) {
        PlayerInventory inv = player.getInventory();
        ItemStack[] contents = inv.getContents();

        List<ItemStack> mainSlots = new ArrayList<>(27);
        for (int i = 9; i <= 35; i++) {
            mainSlots.add(contents[i]);
        }

        List<ItemStack> sorted = mergeAndSort(mainSlots, 27);
        for (int i = 0; i < 27; i++) {
            inv.setItem(9 + i, sorted.get(i));
        }
    }

    private void sortInventory(Inventory inv) {
        int size = inv.getSize();
        List<ItemStack> current = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            current.add(inv.getItem(i));
        }

        List<ItemStack> sorted = mergeAndSort(current, size);
        for (int i = 0; i < size; i++) {
            inv.setItem(i, sorted.get(i));
        }
    }

    private List<ItemStack> mergeAndSort(List<ItemStack> input, int targetSize) {
        List<ItemStack> merged = new ArrayList<>();

        for (ItemStack stack : input) {
            if (stack == null || stack.getType().isAir()) continue;
            ItemStack clone = stack.clone();

            for (ItemStack existing : merged) {
                if (existing.isSimilar(clone) && existing.getAmount() < existing.getMaxStackSize()) {
                    int space = existing.getMaxStackSize() - existing.getAmount();
                    int move = Math.min(space, clone.getAmount());
                    existing.setAmount(existing.getAmount() + move);
                    clone.setAmount(clone.getAmount() - move);
                    if (clone.getAmount() <= 0) break;
                }
            }

            if (clone.getAmount() > 0) {
                merged.add(clone);
            }
        }

        merged.sort(Comparator
                .comparing((ItemStack s) -> s.getType().name())
                .thenComparingInt(ItemStack::getAmount).reversed());

        List<ItemStack> result = new ArrayList<>(targetSize);
        for (int i = 0; i < targetSize; i++) {
            result.add(i < merged.size() ? merged.get(i) : null);
        }
        return result;
    }
}
