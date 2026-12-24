package com.example.codeplugin;

import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import java.io.File;
import java.io.IOException;
import java.util.*;

public class CodeManager {
    private final CodePlugin plugin;
    private final Map<String, CodeData> codes = new HashMap<>();
    private final File file;
    private YamlConfiguration config;

    @SuppressWarnings("unchecked")
    public CodeManager(CodePlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "codes.yml");
        load();
    }

    @SuppressWarnings("unchecked")
    public void load() {
        if (!file.exists()) {
            plugin.getDataFolder().mkdirs();
            try { file.createNewFile(); } catch (IOException e) { e.printStackTrace(); }
        }
        config = YamlConfiguration.loadConfiguration(file);
        codes.clear();

        for (String key : config.getKeys(false)) {
            CodeData data = new CodeData(key);
            data.setUsed(config.getBoolean(key + ".used", false));
            data.setOwner(config.getString(key + ".owner", null));

            List<Map<?, ?>> rewardList = config.getMapList(key + ".rewards");
            for (Map<?, ?> map : rewardList) {
                String type = String.valueOf(map.get("type"));
                String value = String.valueOf(map.get("value"));
                Object amountObj = map.get("amount");
                int amount = (amountObj instanceof Number) ? ((Number) amountObj).intValue() : 1;
                data.getRewards().add(new CodeData.Reward(
                        CodeData.Reward.Type.valueOf(type), value, amount));
            }

            if (config.contains(key + ".kit")) {
                List<ItemStack> items = (List<ItemStack>) config.getList(key + ".kit");
                if (items != null) {
                    data.setKitInventory(items.toArray(new ItemStack[0]));
                }
            }

            codes.put(key.toLowerCase(), data);
        }
    }

    public void save() {
        for (Map.Entry<String, CodeData> entry : codes.entrySet()) {
            String key = entry.getKey();
            CodeData data = entry.getValue();
            config.set(key + ".used", data.isUsed());
            config.set(key + ".owner", data.getOwner());

            List<Map<String, Object>> rewardList = new ArrayList<>();
            for (CodeData.Reward r : data.getRewards()) {
                Map<String, Object> map = new HashMap<>();
                map.put("type", r.type.name());
                map.put("value", r.value);
                map.put("amount", r.amount);
                rewardList.add(map);
            }
            config.set(key + ".rewards", rewardList);

            if (data.getKitInventory() != null) {
                config.set(key + ".kit", Arrays.asList(data.getKitInventory()));
            }
        }
        try { config.save(file); } catch (IOException e) { e.printStackTrace(); }
    }

    public CodeData getCode(String code) { return codes.get(code.toLowerCase()); }
    public boolean exists(String code) { return codes.containsKey(code.toLowerCase()); }

    public void createCode(String code) {
        codes.put(code.toLowerCase(), new CodeData(code));
        save();
    }

    public void removeCode(String code) {
        codes.remove(code.toLowerCase());
        config.set(code.toLowerCase(), null);
        save();
    }

    public void addReward(String code, CodeData.Reward reward) {
        CodeData data = getCode(code);
        if (data != null) {
            data.getRewards().add(reward);
            save();
        }
    }

    public void setKit(String code, Player player) {
        CodeData data = getCode(code);
        if (data != null) {
            data.setKitInventory(player.getInventory().getContents().clone());
            save();
        }
    }

    public void resetUsed(String code) {
        CodeData data = getCode(code);
        if (data != null) {
            data.setUsed(false);
            save();
        }
    }

    public boolean redeem(String code, Player player) {
        CodeData data = getCode(code);
        if (data == null || data.isUsed()) return false;
        if (data.getOwner() != null && !data.getOwner().equalsIgnoreCase(player.getName())) return false;

        for (CodeData.Reward r : data.getRewards()) {
            switch (r.type) {
                case MONEY:
                    if (plugin.getEconomy() != null) {
                        plugin.getEconomy().depositPlayer(player, Double.parseDouble(r.value));
                    }
                    break;
                case ECO:
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(),
                            "eco give " + player.getName() + " " + r.value);
                    break;
                case CASE:
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(),
                            "case give " + player.getName() + " " + r.value + " " + r.amount);
                    break;
                case DONATE:
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(),
                            "lp user " + player.getName() + " parent add " + r.value);
                    break;
            }
        }

        if (data.getKitInventory() != null) {
            for (ItemStack item : data.getKitInventory()) {
                if (item != null) player.getInventory().addItem(item.clone());
            }
        }

        data.setUsed(true);
        save();
        return true;
    }
}
