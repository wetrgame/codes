package com.example.codeplugin;

import org.bukkit.inventory.ItemStack;
import java.util.*;

public class CodeData {
    private final String code;
    private final List<Reward> rewards = new ArrayList<>();
    private ItemStack[] kitInventory;
    private boolean used = false;
    private String owner; // ник владельца (null = общий код)

    public CodeData(String code) {
        this.code = code;
    }

    public String getCode() { return code; }
    public List<Reward> getRewards() { return rewards; }
    public ItemStack[] getKitInventory() { return kitInventory; }
    public void setKitInventory(ItemStack[] inv) { this.kitInventory = inv; }
    public boolean isUsed() { return used; }
    public void setUsed(boolean used) { this.used = used; }
    public String getOwner() { return owner; }
    public void setOwner(String owner) { this.owner = owner; }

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
