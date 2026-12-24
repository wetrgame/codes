package com.example.codeplugin;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

public class CodeEditMenu implements Listener {
    private final CodePlugin plugin;
    private final CodeManager manager;

    // Хранилище: кто сейчас вводит значение
    private final Map<UUID, PendingInput> pendingInputs = new HashMap<>();

    public CodeEditMenu(CodePlugin plugin, CodeManager manager) {
        this.plugin = plugin;
        this.manager = manager;
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    public static class MenuHolder implements InventoryHolder {
        public final String code;
        public MenuHolder(String code) { this.code = code; }
        @Override public Inventory getInventory() { return null; }
    }

    private static class PendingInput {
        String code;
        Action action;
        PendingInput(String code, Action action) {
            this.code = code;
            this.action = action;
        }
    }

    private enum Action { MONEY, ECO, DONATE, CASE_NAME, CASE_AMOUNT, OWNER }

    // Открыть меню
    public void open(Player player, String code) {
        CodeData data = manager.getCode(code);
        if (data == null) {
            player.sendMessage("§cКод не существует");
            return;
        }

        Inventory inv = Bukkit.createInventory(new MenuHolder(code), 45,
                "§8Редактирование кода: §e" + code);

        // Заголовок — информация о коде
        inv.setItem(4, makeItem(Material.PAPER,
                "§eКод: §f" + data.getCode(),
                "§7Владелец: §f" + (data.getOwner() == null ? "общий" : data.getOwner()),
                "§7Использован: §f" + (data.isUsed() ? "да" : "нет"),
                "§7Наград: §f" + data.getRewards().size()));

        // Слоты для отображения существующих наград
        List<CodeData.Reward> rewards = data.getRewards();
        int slot = 9;
        for (int i = 0; i < rewards.size() && slot < 36; i++, slot++) {
            CodeData.Reward r = rewards.get(i);
            inv.setItem(slot, makeRewardItem(r, i));
        }

        // Кнопки действий
        inv.setItem(36, makeItem(Material.EMERALD, "§aДобавить рубли",
                "§7Нажмите, чтобы ввести сумму"));
        inv.setItem(37, makeItem(Material.GOLD_INGOT, "§aДобавить монеты",
                "§7Нажмите, чтобы ввести количество"));
        inv.setItem(38, makeItem(Material.NETHER_STAR, "§aДобавить донат",
                "§7Нажмите, чтобы ввести название доната"));
        inv.setItem(39, makeItem(Material.CHEST, "§aДобавить кейс",
                "§7Нажмите, чтобы ввести название кейса"));
        inv.setItem(40, makeItem(Material.ARROW, "§eСбросить перезарядку",
                "§7Код снова можно активировать"));
        inv.setItem(41, makeItem(Material.CHEST_MINECART, "§bСохранить инвентарь как кит",
                "§7Текущий инвентарь станет наградой"));
        inv.setItem(42, makeItem(Material.NAME_TAG, "§eСменить владельца",
                "§7Нажмите, чтобы ввести ник"));
        inv.setItem(43, makeItem(Material.BARRIER, "§cУдалить код",
                "§7Удалить код навсегда"));

        player.openInventory(inv);
    }

    private ItemStack makeItem(Material mat, String name, String... lore) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        meta.setLore(Arrays.asList(lore));
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack makeRewardItem(CodeData.Reward r, int index) {
        Material mat;
        String name;
        switch (r.type) {
            case MONEY:
                mat = Material.EMERALD;
                name = "§aРубли: §f" + r.value;
                break;
            case ECO:
                mat = Material.GOLD_INGOT;
                name = "§aМонеты: §f" + r.value;
                break;
            case CASE:
                mat = Material.CHEST;
                name = "§aКейс: §f" + r.value + " §7x" + r.amount;
                break;
            case DONATE:
                mat = Material.NETHER_STAR;
                name = "§aДонат: §f" + r.value;
                break;
            default:
                mat = Material.STONE;
                name = "§7Награда";
        }
        return makeItem(mat, name,
                "§7ЛКМ — изменить значение",
                "§7ПКМ — удалить награду",
                "§8#" + (index + 1));
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof MenuHolder)) return;
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player)) return;
        Player player = (Player) event.getWhoClicked();
        MenuHolder holder = (MenuHolder) event.getInventory().getHolder();
        String code = holder.code;
        CodeData data = manager.getCode(code);
        if (data == null) { player.closeInventory(); return; }

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR) return;
        int slot = event.getRawSlot();

        // Клик по существующей награде (слоты 9..35)
        if (slot >= 9 && slot < 36) {
            int index = slot - 9;
            if (index >= data.getRewards().size()) return;
            CodeData.Reward reward = data.getRewards().get(index);

            if (event.isRightClick()) {
                // Удалить награду
                data.getRewards().remove(index);
                manager.save();
                player.sendMessage("§aНаграда удалена");
                open(player, code);
            } else if (event.isLeftClick()) {
                // Изменить значение
                switch (reward.type) {
                    case MONEY:
                        pendingInputs.put(player.getUniqueId(),
                                new PendingInput(code, Action.MONEY));
                        player.sendMessage("§eВведите новую сумму рублей в чат (или 'cancel'):");
                        break;
                    case ECO:
                        pendingInputs.put(player.getUniqueId(),
                                new PendingInput(code, Action.ECO));
                        player.sendMessage("§eВведите новое количество монет в чат (или 'cancel'):");
                        break;
                    case DONATE:
                        pendingInputs.put(player.getUniqueId(),
                                new PendingInput(code, Action.DONATE));
                        player.sendMessage("§eВведите новое название доната в чат (или 'cancel'):");
                        break;
                    case CASE:
                        pendingInputs.put(player.getUniqueId(),
                                new PendingInput(code, Action.CASE_NAME));
                        player.sendMessage("§eВведите новое название кейса в чат (или 'cancel'):");
                        break;
                }
                player.closeInventory();
            }
            return;
        }

        // Кнопки действий
        switch (slot) {
            case 36:
                pendingInputs.put(player.getUniqueId(), new PendingInput(code, Action.MONEY));
                player.sendMessage("§eВведите сумму рублей в чат (или 'cancel'):");
                player.closeInventory();
                break;
            case 37:
                pendingInputs.put(player.getUniqueId(), new PendingInput(code, Action.ECO));
                player.sendMessage("§eВведите количество монет в чат (или 'cancel'):");
                player.closeInventory();
                break;
            case 38:
                pendingInputs.put(player.getUniqueId(), new PendingInput(code, Action.DONATE));
                player.sendMessage("§eВведите название доната в чат (или 'cancel'):");
                player.closeInventory();
                break;
            case 39:
                pendingInputs.put(player.getUniqueId(), new PendingInput(code, Action.CASE_NAME));
                player.sendMessage("§eВведите название кейса в чат (или 'cancel'):");
                player.closeInventory();
                break;
            case 40:
                manager.resetUsed(code);
                player.sendMessage("§aПерезарядка кода сброшена");
                open(player, code);
                break;
            case 41:
                manager.setKit(code, player);
                player.sendMessage("§aИнвентарь сохранён как кит");
                open(player, code);
                break;
            case 42:
                pendingInputs.put(player.getUniqueId(), new PendingInput(code, Action.OWNER));
                player.sendMessage("§eВведите ник нового владельца (или 'cancel'):");
                player.closeInventory();
                break;
            case 43:
                manager.removeCode(code);
                player.sendMessage("§cКод удалён");
                player.closeInventory();
                break;
        }
    }

    @EventHandler
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        PendingInput input = pendingInputs.get(player.getUniqueId());
        if (input == null) return;

        event.setCancelled(true);
        String message = event.getMessage().trim();

        if (message.equalsIgnoreCase("cancel")) {
            pendingInputs.remove(player.getUniqueId());
            player.sendMessage("§cОтменено");
            Bukkit.getScheduler().runTask(plugin, () -> open(player, input.code));
            return;
        }

        CodeData data = manager.getCode(input.code);
        if (data == null) {
            pendingInputs.remove(player.getUniqueId());
            player.sendMessage("§cКод не существует");
            return;
        }

        // Ищем существующую награду того же типа (для изменения)
        CodeData.Reward existing = null;
        if (input.action != Action.OWNER && input.action != Action.CASE_AMOUNT) {
            for (CodeData.Reward r : data.getRewards()) {
                switch (input.action) {
                    case MONEY: if (r.type == CodeData.Reward.Type.MONEY) existing = r; break;
                    case ECO: if (r.type == CodeData.Reward.Type.ECO) existing = r; break;
                    case DONATE: if (r.type == CodeData.Reward.Type.DONATE) existing = r; break;
                    case CASE_NAME: if (r.type == CodeData.Reward.Type.CASE) existing = r; break;
                }
                if (existing != null) break;
            }
        }

        switch (input.action) {
            case MONEY:
                try { Double.parseDouble(message); } catch (NumberFormatException e) {
                    player.sendMessage("§cВведите число");
                    return;
                }
                if (existing != null) {
                    existing.value = message;
                } else {
                    data.getRewards().add(new CodeData.Reward(
                            CodeData.Reward.Type.MONEY, message, 1));
                }
                player.sendMessage("§aРубли обновлены: " + message);
                break;

            case ECO:
                try { Integer.parseInt(message); } catch (NumberFormatException e) {
                    player.sendMessage("§cВведите целое число");
                    return;
                }
                if (existing != null) {
                    existing.value = message;
                } else {
                    data.getRewards().add(new CodeData.Reward(
                            CodeData.Reward.Type.ECO, message, 1));
                }
                player.sendMessage("§aМонеты обновлены: " + message);
                break;

            case DONATE:
                if (existing != null) {
                    existing.value = message;
                } else {
                    data.getRewards().add(new CodeData.Reward(
                            CodeData.Reward.Type.DONATE, message, 1));
                }
                player.sendMessage("§aДонат обновлён: " + message);
                break;

            case CASE_NAME:
                if (existing != null) {
                    existing.value = message;
                    pendingInputs.put(player.getUniqueId(),
                            new PendingInput(input.code, Action.CASE_AMOUNT));
                    player.sendMessage("§eТеперь введите количество кейсов (или 'cancel'):");
                    return;
                } else {
                    data.getRewards().add(new CodeData.Reward(
                            CodeData.Reward.Type.CASE, message, 1));
                    player.sendMessage("§aКейс добавлен: " + message + " x1");
                }
                break;

            case CASE_AMOUNT:
                int amount;
                try { amount = Integer.parseInt(message); } catch (NumberFormatException e) {
                    player.sendMessage("§cВведите целое число");
                    return;
                }
                for (CodeData.Reward r : data.getRewards()) {
                    if (r.type == CodeData.Reward.Type.CASE) {
                        r.amount = amount;
                        break;
                    }
                }
                player.sendMessage("§aКоличество кейсов: " + amount);
                break;

            case OWNER:
                data.setOwner(message.equalsIgnoreCase("общий") ? null : message);
                player.sendMessage("§aВладелец изменён: " + message);
                break;
        }

        manager.save();
        pendingInputs.remove(player.getUniqueId());
        Bukkit.getScheduler().runTask(plugin, () -> open(player, input.code));
    }
}
