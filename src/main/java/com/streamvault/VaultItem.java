package com.streamvault;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** One thing you can auction: a normal item, or a named spawner (all spawners share one item). */
public final class VaultItem {
    public final Item item;
    public final String label;
    public final int dot;        // colored corner dot for spawners, 0 for none
    public final String search;

    private static List<VaultItem> ALL;

    private VaultItem(Item item, String label, int dot) {
        this.item = item;
        this.label = label;
        this.dot = dot;
        this.search = (label + " " + Registries.ITEM.getId(item).getPath()).toLowerCase();
    }

    public static List<VaultItem> all() {
        if (ALL == null) {
            List<VaultItem> out = new ArrayList<>();
            Object[][] spawners = {
                    {"Skeleton Spawner", 0xFFC1C1C1}, {"Iron Golem Spawner", 0xFFD8AF93},
                    {"Blaze Spawner", 0xFFF6B201}, {"Cow Spawner", 0xFF8B5A2B},
                    {"Pig Spawner", 0xFFF0A5A2}, {"Creeper Spawner", 0xFF0DA70B},
                    {"Zombie Spawner", 0xFF00AFAF}, {"Spider Spawner", 0xFF6B4F3A},
                    {"Cave Spider Spawner", 0xFF0C6E8A}, {"Enderman Spawner", 0xFFA040C0},
                    {"Slime Spawner", 0xFF51A03E}, {"Wither Skeleton Spawner", 0xFF6A6A6A}
            };
            for (Object[] s : spawners) out.add(new VaultItem(Items.SPAWNER, (String) s[0], (Integer) s[1]));
            Registries.ITEM.stream()
                    .filter(i -> i != Items.AIR)
                    .sorted(Comparator.comparing(i -> Registries.ITEM.getId(i).getPath()))
                    .forEach(i -> out.add(new VaultItem(i, new ItemStack(i).getName().getString(), 0)));
            ALL = out;
        }
        return ALL;
    }

    public static VaultItem defaultItem() {
        for (VaultItem v : all()) if (v.item == Items.DIAMOND && v.dot == 0) return v;
        return all().get(0);
    }
}
