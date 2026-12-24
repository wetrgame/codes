package com.example.codeplugin;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class CodeCommand implements CommandExecutor {
    private final CodePlugin plugin;
    private final CodeManager manager;

    public CodeCommand(CodePlugin plugin, CodeManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage("§e用法: /code <код>");
            return true;
        }

        String sub = args[0].toLowerCase();

        if (sub.equals("add")) {
            if (!sender.hasPermission("code.admin")) {
                sender.sendMessage("§c无权限");
                return true;
            }
            if (args.length < 3) {
                sender.sendMessage("§e用法: /code add <really|eco|cases> <код> ...");
                return true;
            }
            String type = args[1].toLowerCase();
            String code = args[2];

            if (!manager.exists(code)) {
                sender.sendMessage("§c代码不存在, 请先 /code create " + code);
                return true;
            }

            switch (type) {
                case "really":
                    if (args.length < 4) {
                        sender.sendMessage("§e用法: /code add really <код> <рубли>");
                        return true;
                    }
                    manager.addReward(code, new CodeData.Reward(
                            CodeData.Reward.Type.MONEY, args[3], 1));
                    sender.sendMessage("§a已添加卢布奖励: " + args[3]);
                    break;

                case "eco":
                    if (args.length < 4) {
                        sender.sendMessage("§e用法: /code add eco <код> <монеты>");
                        return true;
                    }
                    manager.addReward(code, new CodeData.Reward(
                            CodeData.Reward.Type.ECO, args[3], 1));
                    sender.sendMessage("§a已添加硬币奖励: " + args[3]);
                    break;

                case "cases":
                    if (args.length < 5) {
                        sender.sendMessage("§e用法: /code add cases <код> <название> <кол-во>");
                        return true;
                    }
                    manager.addReward(code, new CodeData.Reward(
                            CodeData.Reward.Type.CASE, args[3], Integer.parseInt(args[4])));
                    sender.sendMessage("§a已添加案例奖励: " + args[3] + " x" + args[4]);
                    break;

                default:
                    sender.sendMessage("§c未知类型: " + type);
            }
            return true;
        }

        if (sub.equals("setinv")) {
            if (!sender.hasPermission("code.admin")) {
                sender.sendMessage("§c无权限");
                return true;
            }
            if (!(sender instanceof Player)) {
                sender.sendMessage("§c只有玩家可以执行此命令");
                return true;
            }
            if (args.length < 2) {
                sender.sendMessage("§e用法: /code setinv <код>");
                return true;
            }
            String code = args[1];
            if (!manager.exists(code)) {
                sender.sendMessage("§c代码不存在");
                return true;
            }
            manager.setKit(code, (Player) sender);
            sender.sendMessage("§a已保存当前背包为代码 " + code + " 的奖励套装");
            return true;
        }

        if (sub.equals("create")) {
            if (!sender.hasPermission("code.admin")) {
                sender.sendMessage("§c无权限");
                return true;
            }
            if (args.length < 2) {
                sender.sendMessage("§e用法: /code create <код>");
                return true;
            }
            manager.createCode(args[1]);
            sender.sendMessage("§a已创建代码: " + args[1]);
            return true;
        }

        if (sub.equals("remove")) {
            if (!sender.hasPermission("code.admin")) {
                sender.sendMessage("§c无权限");
                return true;
            }
            if (args.length < 2) {
                sender.sendMessage("§e用法: /code remove <код>");
                return true;
            }
            manager.removeCode(args[1]);
            sender.sendMessage("§a已删除代码: " + args[1]);
            return true;
        }

        if (sub.equals("edit")) {
            if (!sender.hasPermission("code.admin")) {
                sender.sendMessage("§c无权限");
                return true;
            }
            if (args.length < 2) {
                sender.sendMessage("§e用法: /code edit <код>");
                return true;
            }
            CodeData data = manager.getCode(args[1]);
            if (data == null) {
                sender.sendMessage("§c代码不存在");
                return true;
            }
            data.setUsed(false);
            manager.save();
            sender.sendMessage("§a已重置代码 " + args[1] + " 的使用状态");
            return true;
        }

        if (!(sender instanceof Player)) {
            sender.sendMessage("§c只有玩家可以兑换代码");
            return true;
        }
        Player player = (Player) sender;
        String code = args[0];

        if (manager.redeem(code, player)) {
            player.sendMessage("§a兑换成功!");
        } else {
            player.sendMessage("§c代码无效或已被使用");
        }
        return true;
    }
}
