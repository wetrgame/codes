package com.example.codeplugin;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Map;

public class CodeCommand implements CommandExecutor {
    private final CodePlugin plugin;
    private final CodeManager manager;
    private final CodeEditMenu editMenu;
    private final CodeAdminMenu adminMenu;

    public CodeCommand(CodePlugin plugin, CodeManager manager, CodeEditMenu editMenu, CodeAdminMenu adminMenu) {
        this.plugin = plugin;
        this.manager = manager;
        this.editMenu = editMenu;
        this.adminMenu = adminMenu;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        // /code — открыть админ-меню (для админа) или показать подсказку (для игрока)
        if (args.length == 0) {
            if (sender instanceof Player && sender.hasPermission("code.admin")) {
                adminMenu.open((Player) sender, 0);
                return true;
            }
            sender.sendMessage("§eИспользование: /code <код>");
            return true;
        }

        String sub = args[0].toLowerCase();

        if (sub.equals("list")) {
            if (!sender.hasPermission("code.admin")) { sender.sendMessage("§cНет прав"); return true; }
            Map<String, CodeData> codes = manager.getAllCodes();
            if (codes.isEmpty()) {
                sender.sendMessage("§eНа сервере нет ни одного кода");
                return true;
            }
            sender.sendMessage("§6=== Список кодов (" + codes.size() + ") ===");
            for (CodeData data : codes.values()) {
                String owner = data.getOwner() == null ? "общий" : data.getOwner();
                StringBuilder rewards = new StringBuilder();
                for (CodeData.Reward r : data.getRewards()) {
                    if (rewards.length() > 0) rewards.append("§7, ");
                    switch (r.type) {
                        case MONEY: rewards.append("§aруб:").append(r.value); break;
                        case ECO: rewards.append("§eмонет:").append(r.value); break;
                        case CASE: rewards.append("§bкейс:").append(r.value).append("x").append(r.amount); break;
                        case DONATE: rewards.append("§dдонат:").append(r.value); break;
                    }
                }
                if (rewards.length() == 0) rewards.append("§7нет наград");
                sender.sendMessage("§e" + data.getCode()
                        + " §7| владелец: §f" + owner
                        + " §7| использовали: §f" + data.getUsedBy().size()
                        + " §7| награды: " + rewards);
            }
            return true;
        }

        if (sub.equals("add")) {
            if (!sender.hasPermission("code.admin")) { sender.sendMessage("§cНет прав"); return true; }
            if (args.length < 3) { sender.sendMessage("§eИспользование: /code add <really|eco|cases|donate> <код> ..."); return true; }
            String type = args[1].toLowerCase();
            String code = args[2];
            if (!manager.exists(code)) { sender.sendMessage("§cКод не существует, сначала /code create " + code); return true; }

            switch (type) {
                case "really":
                    if (args.length < 4) { sender.sendMessage("§eИспользование: /code add really <код> <рубли>"); return true; }
                    manager.addReward(code, new CodeData.Reward(CodeData.Reward.Type.MONEY, args[3], 1));
                    sender.sendMessage("§aДобавлена награда в рублях: " + args[3]);
                    break;
                case "eco":
                    if (args.length < 4) { sender.sendMessage("§eИспользование: /code add eco <код> <монеты>"); return true; }
                    manager.addReward(code, new CodeData.Reward(CodeData.Reward.Type.ECO, args[3], 1));
                    sender.sendMessage("§aДобавлена награда монетами: " + args[3]);
                    break;
                case "cases":
                    if (args.length < 5) { sender.sendMessage("§eИспользование: /code add cases <код> <название> <кол-во>"); return true; }
                    manager.addReward(code, new CodeData.Reward(CodeData.Reward.Type.CASE, args[3], Integer.parseInt(args[4])));
                    sender.sendMessage("§aДобавлена награда кейсами: " + args[3] + " x" + args[4]);
                    break;
                case "donate":
                    if (args.length < 4) { sender.sendMessage("§eИспользование: /code add donate <код> <название доната>"); return true; }
                    manager.addReward(code, new CodeData.Reward(CodeData.Reward.Type.DONATE, args[3], 1));
                    sender.sendMessage("§aДобавлена награда донатом: " + args[3]);
                    break;
                default:
                    sender.sendMessage("§cНеизвестный тип: " + type);
            }
            return true;
        }

        if (sub.equals("setinv")) {
            if (!sender.hasPermission("code.admin")) { sender.sendMessage("§cНет прав"); return true; }
            if (!(sender instanceof Player)) { sender.sendMessage("§cТолько игрок может выполнить эту команду"); return true; }
            if (args.length < 2) { sender.sendMessage("§eИспользование: /code setinv <код>"); return true; }
            String code = args[1];
            if (!manager.exists(code)) { sender.sendMessage("§cКод не существует"); return true; }
            manager.setKit(code, (Player) sender);
            sender.sendMessage("§aТекущий инвентарь сохранён как кит для кода " + code);
            return true;
        }

        if (sub.equals("create")) {
            if (!sender.hasPermission("code.admin")) { sender.sendMessage("§cНет прав"); return true; }
            if (args.length < 2) { sender.sendMessage("§eИспользование: /code create <код> [владелец]"); return true; }
            String code = args[1];
            manager.createCode(code);
            if (args.length >= 3) {
                CodeData data = manager.getCode(code);
                if (data != null) {
                    data.setOwner(args[2]);
                    manager.save();
                    sender.sendMessage("§aКод " + code + " создан и привязан к игроку " + args[2]);
                }
            } else {
                sender.sendMessage("§aКод создан: " + code + " (общий)");
            }
            return true;
        }

        if (sub.equals("remove")) {
            if (!sender.hasPermission("code.admin")) { sender.sendMessage("§cНет прав"); return true; }
            if (args.length < 2) { sender.sendMessage("§eИспользование: /code remove <код>"); return true; }
            manager.removeCode(args[1]);
            sender.sendMessage("§aКод удалён: " + args[1]);
            return true;
        }

        if (sub.equals("reload")) {
            if (!sender.hasPermission("code.admin")) { sender.sendMessage("§cНет прав"); return true; }
            if (args.length < 2) { sender.sendMessage("§eИспользование: /code reload <код>"); return true; }
            CodeData data = manager.getCode(args[1]);
            if (data == null) { sender.sendMessage("§cКод не существует"); return true; }
            data.resetAll();
            manager.save();
            sender.sendMessage("§aСписок использовавших код " + args[1] + " очищен");
            return true;
        }

        if (sub.equals("edit")) {
            if (!sender.hasPermission("code.admin")) { sender.sendMessage("§cНет прав"); return true; }
            if (!(sender instanceof Player)) { sender.sendMessage("§cТолько игрок может открыть меню"); return true; }
            if (args.length < 2) { sender.sendMessage("§eИспользование: /code edit <код>"); return true; }
            String code = args[1];
            if (!manager.exists(code)) { sender.sendMessage("§cКод не существует"); return true; }
            editMenu.open((Player) sender, code);
            return true;
        }

        if (!(sender instanceof Player)) { sender.sendMessage("§cТолько игрок может активировать код"); return true; }
        Player player = (Player) sender;
        String code = args[0];

        CodeData data = manager.getCode(code);
        if (data == null) { player.sendMessage("§cНеверный код"); return true; }
        if (data.hasUsed(player.getName())) { player.sendMessage("§cВы уже использовали этот код"); return true; }
        if (data.getOwner() != null && !data.getOwner().equalsIgnoreCase(player.getName())) {
            player.sendMessage("§cЭтот код принадлежит другому игроку");
            return true;
        }

        if (manager.redeem(code, player)) {
            player.sendMessage("§aКод успешно активирован!");
        } else {
            player.sendMessage("§cНе удалось активировать код");
        }
        return true;
    }
}
