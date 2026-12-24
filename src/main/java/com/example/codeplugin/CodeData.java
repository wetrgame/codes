package com.example.codeplugin;

import org.bukkit.inventory.ItemStack;
import java.util.*;

public class CodeData {
    private final String code;
    private final List<Reward> rewards = new ArrayList<>();
    private ItemStack[] kitInventory;
    private String owner;
    private final Set<String> usedBy = new HashSet<>();

    public CodeData(String code) {
        this.code = code;
    }

    public String getCode() { return code; }
    public List<Reward> getRewards() { return rewards; }
    public ItemStack[] getKitInventory() { return kitInventory; }
    public void setKitInventory(ItemStack[] inv) { this.kitInventory = inv; }
    public String getOwner() { return owner; }
    public void setOwner(String owner) { this.owner = owner; }

    public Set<String> getUsedBy() { return usedBy; }
    public boolean hasUsed(String playerName) {
        return usedBy.contains(playerName.toLowerCase());
    }
    public void markUsed(String playerName) {
        usedBy.add(playerName.toLowerCase());
    }
    public void resetAll() {
        usedBy.clear();
    }
    public boolean isUsed() { return !usedBy.isEmpty(); }

    public static class Reward {
        public enum Type { MONEY, ECO, CASE, DONATE }
        public Type type;
        public String value;
        public int amount;

        public Reward(Type type, String value, int amount) {
            this.type = type;
            this.value = value;
            this.amount = amount;
        }
    }
}
