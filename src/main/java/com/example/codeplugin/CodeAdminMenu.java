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

public class CodeAdminMenu implements Listener {
    private final CodePlugin plugin;
    private final CodeManager manager;
    private final CodeEditMenu editMenu;

    private static final int CODES_PER_PAGE = 36;

    private final Map<UUID, PendingAction> pendingActions = new HashMap<>();

    public CodeAdminMenu(CodePlugin plugin, CodeManager manager, CodeEditMenu editMenu) {
        this.plugin = plugin;
        this.manager = manager;
        this.editMenu = editMenu;
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    public static class AdminHolder implements InventoryHolder {
        public final int page;
        public final Map<Integer, String> slotToCode = new HashMap<>();
        public AdminHolder(int page) { this.page = page; }
        @Override public Inventory getInventory() { return null; }
    }

    private static class PendingAction {
        Action action;
        PendingAction(Action action) { this.action = action; }
    }

    private enum Action { CREATE_CODE }

    // ==================== ОТКРЫТИЕ МЕНЮ ====================

    public void open(Player player, int page) {
        List<CodeData> list = new ArrayList<>(manager.getAllCodes().values());

        int totalPages = Math.max(1, (list.size() + CODES_PER_PAGE - 1) / CODES_PER_PAGE);
        if (page < 0) page = 0;
        if (page >= totalPages) page = totalPages - 1;

        AdminHolder holder = new AdminHolder(page);
        Inventory inv = Bukkit.createInventory(holder, 54, "§8Коды сервера");

        // Информация сверху
        inv.setItem(4, makeItem(Material.BOOK,
                "§eВсего кодов: §f" + list.size(),
                "§7Страница: §f" + (page + 1) + " §7/ §f" + totalPages,
                "§7Клиент: §f" + player.getName()));

        // Коды
        int start = page * CODES_PER_PAGE;
        int slot = 9;
        for (int i = start; i < list.size() && slot < 45; i++, slot++) {
            CodeData data = list.get(i);
            inv.setItem(slot, makeCodeItem(data));
            holder.slotToCode.put(slot, data.getCode());
        }

        // Навигация
        if (page > 0) {
            inv.setItem(0, makeItem(Material.ARROW, "§e← Предыдущая страница"));
        }
        if (page < totalPages - 1) {
            inv.setItem(8, makeItem(Material.ARROW, "§eСледующая страница →"));
        }

        // Кнопки действий
        inv.setItem(45, makeItem(Material.EMERALD, "§aСоздать новый код",
                "§7Нажмите, чтобы создать новый промокод"));
        inv.setItem(46, makeItem(Material.BOOK, "§eСтатистика",
                "§7Показать общую статистику по кодам"));
        inv.setItem(47, makeItem(Material.CLOCK, "§eСбросить перезарядку всех кодов",
                "§7Очистить список использовавших у ВСЕХ кодов"));
        inv.setItem(53, makeItem(Material.BARRIER, "§cЗакрыть"));

        player.openInventory(inv);
    }

    // ==================== ПОСТРОЕНИЕ ПРЕДМЕТОВ ====================

    private ItemStack makeItem(Material mat, String name, String... lore) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        meta.setLore(Arrays.asList(lore));
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack makeCodeItem(CodeData data) {
        Material mat = data.getOwner() == null ? Material.PAPER : Material.NAME_TAG;
        List<String> lore = new ArrayList<>();
        lore.add("§7Владелец: §f" + (data.getOwner() == null ? "общий" : data.getOwner()));
        lore.add("§7Использовали: §f" + data.getUsedBy().size());
        lore.add("§7Наград: §f" + data.getRewards().size());

        if (!data.getRewards().isEmpty()) {
            lore.add("§7Награды:");
            int shown = 0;
            for (CodeData.Reward r : data.getRewards()) {
                if (shown++ >= 5) {
                    lore.add("§7  ... и ещё " + (data.getRewards().size() - 5));
                    break;
                }
                switch (r.type) {
                    case MONEY:
                        lore.add("§a  • рубли: §f" + r.value);
                        break;
                    case ECO:
                        lore.add("§e  • монеты: §f" + r.value);
                        break;
                    case CASE:
                        lore.add("§b  • кейс: §f" + r.value + " §7x" + r.amount);
                        break;
                    case DONATE:
                        lore.add("§d  • донат: §f" + r.value);
                        break;
                }
            }
        }

        lore.add("");
        lore.add("§eЛКМ — редактировать");
        lore.add("§cПКМ — удалить код");

        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§6" + data.getCode());
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    // ==================== ОБРАБОТКА КЛИКОВ ====================

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof AdminHolder)) return;
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player)) return;
        Player player = (Player) event.getWhoClicked();
        AdminHolder holder = (AdminHolder) event.getInventory().getHolder();
        int page = holder.page;

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR) return;
        int slot = event.getRawSlot();

        // Клик по коду
        if (slot >= 9 && slot < 45) {
            String code = holder.slotToCode.get(slot);
            if (code == null) return;

            CodeData data = manager.getCode(code);
            if (data == null) return;

            if (event.isRightClick()) {
                // Удалить
                manager.removeCode(code);
                player.sendMessage("§cКод " + code + " удалён");
                open(player, page);
            } else {
                // Редактировать
                editMenu.open(player, code);
            }
            return;
        }

        // Навигация
        if (slot == 0 && clicked.getType() == Material.ARROW) {
            open(player, page - 1);
            return;
        }
        if (slot == 8 && clicked.getType() == Material.ARROW) {
            open(player, page + 1);
            return;
        }

        // Кнопки действий
        switch (slot) {
            case 45: // Создать код
                pendingActions.put(player.getUniqueId(), new PendingAction(Action.CREATE_CODE));
                player.sendMessage("§eВведите название нового кода в чат (или 'cancel'):");
                player.closeInventory();
                break;

            case 46: // Статистика
                showStats(player);
                break;

            case 47: // Сбросить все
                int count = 0;
                for (CodeData d : manager.getAllCodes().values()) {
                    if (!d.getUsedBy().isEmpty()) {
                        d.resetAll();
                        count++;
                    }
                }
                manager.save();
                player.sendMessage("§aПерезарядка сброшена у " + count + " код(ов)");
                open(player, page);
                break;

            case 53: // Закрыть
                player.closeInventory();
                break;
        }
    }

    // ==================== СТАТИСТИКА ====================

    private void showStats(Player player) {
        Map<String, CodeData> all = manager.getAllCodes();
        int totalCodes = all.size();
        int totalActivations = 0;
        int totalRewards = 0;
        int totalKits = 0;

        for (CodeData d : all.values()) {
            totalActivations += d.getUsedBy().size();
            totalRewards += d.getRewards().size();
            if (d.getKitInventory() != null) totalKits++;
        }

        player.sendMessage("§6=== Статистика промокодов ===");
        player.sendMessage("§7Всего кодов: §f" + totalCodes);
        player.sendMessage("§7Всего активаций: §f" + totalActivations);
        player.sendMessage("§7Всего наград: §f" + totalRewards);
        player.sendMessage("§7Кодов с китом: §f" + totalKits);
    }

    // ==================== ВВОД В ЧАТ ====================

    @EventHandler
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        PendingAction action = pendingActions.get(player.getUniqueId());
        if (action == null) return;

        event.setCancelled(true);
        String message = event.getMessage().trim();
        pendingActions.remove(player.getUniqueId());

        Bukkit.getScheduler().runTask(plugin, () -> handleInput(player, action, message));
    }

    private void handleInput(Player player, PendingAction action, String message) {
        if (message.equalsIgnoreCase("cancel")) {
            player.sendMessage("§cОтменено");
            open(player, 0);
            return;
        }

        switch (action.action) {
            case CREATE_CODE:
                if (message.contains(" ")) {
                    player.sendMessage("§cНазвание кода не должно содержать пробелы");
                    return;
                }
                if (manager.exists(message)) {
                    player.sendMessage("§cКод с таким названием уже существует");
                    return;
                }
                manager.createCode(message);
                player.sendMessage("§aКод " + message + " создан");
                // Сразу открываем меню редактирования
                editMenu.open(player, message);
                break;
        }
    }
}
