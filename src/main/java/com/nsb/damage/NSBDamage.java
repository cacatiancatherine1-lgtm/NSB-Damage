
package com.nsb.damage;

import org.bukkit.Material;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.EnderCrystal;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.TNTMinecart;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class NSBDamage extends JavaPlugin implements Listener {

    private final Map<Location, Long> anchorExplosions = new HashMap<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("NSB-Damage enabled!");
    }

    @Override
    public void onDisable() {
        getLogger().info("NSB-Damage disabled!");
    }

    @EventHandler
    public void onProjectileLaunch(ProjectileLaunchEvent event) {
        Projectile projectile = event.getEntity();

        if (!(projectile instanceof AbstractArrow)) return;
        if (!(projectile.getShooter() instanceof Player)) return;

        Player player = (Player) projectile.getShooter();
        ItemStack hand = player.getInventory().getItemInMainHand();

        if (hand.getType() != Material.BOW) {
            hand = player.getInventory().getItemInOffHand();
        }

        String type = hand.getType() == Material.BOW ? "bow" : "arrow";

        projectile.setMetadata(
            "nsb-damage-type",
            new FixedMetadataValue(this, type)
        );
    }

    @EventHandler
    public void onAnchorExplode(BlockExplodeEvent event) {
        Block block = event.getBlock();

        if (block.getType() == Material.RESPAWN_ANCHOR) {
            anchorExplosions.put(
                block.getLocation(),
                System.currentTimeMillis()
            );
        }
    }

    @EventHandler
    public void onDamage(EntityDamageEvent event) {
        Entity victim = event.getEntity();
        String type = null;

        if (event instanceof EntityDamageByEntityEvent) {
            Entity damager =
                ((EntityDamageByEntityEvent) event).getDamager();

            if (damager instanceof EnderCrystal) {
                type = "crystal";
            } else if (damager instanceof TNTMinecart) {
                type = "carttnt";
            } else if (damager instanceof Projectile) {
                Projectile projectile = (Projectile) damager;

                if (projectile.hasMetadata("nsb-damage-type")) {
                    type = projectile.getMetadata("nsb-damage-type")
                        .get(0).asString();
                }
            }
        }

        if (type == null &&
            event.getCause() == EntityDamageEvent.DamageCause.BLOCK_EXPLOSION) {

            long now = System.currentTimeMillis();

            for (Map.Entry<Location, Long> entry :
                    anchorExplosions.entrySet()) {

                Location location = entry.getKey();

                if (now - entry.getValue() <= 5000
                    && location.getWorld() == victim.getWorld()
                    && location.distanceSquared(victim.getLocation()) <= 144) {
                    type = "anchor";
                    break;
                }
            }

            anchorExplosions.entrySet().removeIf(
                entry -> now - entry.getValue() > 5000
            );
        }

        if (type != null) {
            double damage = getConfig().getDouble(
                "damage." + type,
                event.getDamage()
            );

            event.setDamage(damage);
        }
    }

    @Override
    public boolean onCommand(
        CommandSender sender,
        Command command,
        String label,
        String[] args
    ) {
        if (!command.getName().equalsIgnoreCase("nsbdamage")) {
            return false;
        }

        if (!sender.hasPermission("nsbdamage.admin")) {
            sender.sendMessage("§cYou don't have permission!");
            return true;
        }

        if (args.length == 1 &&
            args[0].equalsIgnoreCase("reload")) {
            reloadConfig();
            sender.sendMessage("§aNSB-Damage config reloaded!");
            return true;
        }

        if (args.length == 3 &&
            args[0].equalsIgnoreCase("set")) {

            String type = args[1].toLowerCase();

            if (type.equals("tnt-minecart")) type = "carttnt";

            if (!getConfig().contains("damage." + type)) {
                sender.sendMessage("§cInvalid damage type!");
                return true;
            }

            try {
                double amount = Double.parseDouble(args[2]);

                if (!Double.isFinite(amount) || amount < 0) {
                    sender.sendMessage("§cDamage must be 0 or higher!");
                    return true;
                }

                getConfig().set("damage." + type, amount);
                saveConfig();

                sender.sendMessage(
                    "§a" + type + " damage set to " + amount
                );
            } catch (NumberFormatException exception) {
                sender.sendMessage("§cInvalid number!");
            }

            return true;
        }

        sender.sendMessage("§e/nsbdamage reload");
        sender.sendMessage("§e/nsbdamage set <type> <amount>");
        return true;
    }
}
