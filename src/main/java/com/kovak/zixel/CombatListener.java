package com.kovak.zixel;

import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class CombatListener implements Listener {

    private final ZixelCombat plugin;
    private final Map<UUID, Integer> combos = new HashMap<>();
    private final Map<UUID, Long> lastHitTime = new HashMap<>();

    public CombatListener(ZixelCombat plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = false)
    public void onHit(EntityDamageByEntityEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK) return;
        if (!(event.getDamager() instanceof Player)) return;
        if (!(event.getEntity() instanceof Player)) return;

        Player attacker = (Player) event.getDamager();
        Player victim = (Player) event.getEntity();

        // 1. فحص المسافة
        double distance = attacker.getLocation().distance(victim.getLocation());
        if (distance > plugin.getConfig().getDouble("settings.max-hit-distance")) {
            return;
        }

        // 2. فحص خط الرؤية (إذا ما كان معطل)
        if (!plugin.getConfig().getBoolean("settings.ignore-line-of-sight")) {
            if (!attacker.hasLineOfSight(victim)) {
                return;
            }
        }

        // 3. نظام Air Hits وتسجيل الضربات المتتالية
        if (plugin.getConfig().getBoolean("settings.force-hit-registration")) {
            // تصفير وقت المناعة عشان الضربة اللي بعدها تنحسب فوراً
            victim.setNoDamageTicks(0);
        }

        // 4. نظام الكومبو
        if (plugin.getConfig().getBoolean("combo.enabled")) {
            handleCombo(attacker, victim);
        }

        // 5. نظام الدفع (Knockback)
        if (plugin.getConfig().getBoolean("knockback.custom-knockback")) {
            applyCustomKnockback(attacker, victim);
        }
    }

    private void handleCombo(Player attacker, Player victim) {
        UUID uuid = attacker.getUniqueId();
        long currentTime = System.currentTimeMillis();
        
        long resetTime = plugin.getConfig().getLong("combo.reset-time-ms");

        if (lastHitTime.containsKey(uuid) && (currentTime - lastHitTime.get(uuid)) > resetTime) {
            combos.put(uuid, 0); // تصفير الكومبو إذا مر وقت طويل
        }

        int currentCombo = combos.getOrDefault(uuid, 0) + 1;
        combos.put(uuid, currentCombo);
        lastHitTime.put(uuid, currentTime);

        if (plugin.getConfig().getBoolean("combo.show-action-bar")) {
            attacker.sendActionBar(ChatColor.RED + "" + ChatColor.BOLD + "Combo: " + currentCombo);
        }
    }

    private void applyCustomKnockback(Player attacker, Player victim) {
        double horizontal = plugin.getConfig().getDouble("knockback.horizontal-multiplier");
        double vertical = plugin.getConfig().getDouble("knockback.vertical-multiplier");

        // حساب اتجاه الدفع بناءً على مكان الضارب
        Vector direction = victim.getLocation().toVector().subtract(attacker.getLocation().toVector()).normalize();
        direction.multiply(horizontal).setY(vertical);

        // تأخير بسيط عشان ما يتعارض مع دفع السيرفر الأساسي
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (victim.isOnline()) {
                victim.setVelocity(direction);
            }
        }, 1L);
    }
}
