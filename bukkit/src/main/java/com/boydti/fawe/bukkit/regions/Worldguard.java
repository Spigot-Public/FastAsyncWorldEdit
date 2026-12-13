package com.boydti.fawe.bukkit.regions;

import com.boydti.fawe.bukkit.FaweBukkit;
import com.boydti.fawe.bukkit.filter.WorldGuardFilter;
import com.boydti.fawe.object.FawePlayer;
import com.boydti.fawe.regions.FaweMask;
import com.boydti.fawe.regions.general.RegionFilter;
import com.sk89q.worldedit.Vector;
import com.sk89q.worldedit.regions.AbstractRegion;
import com.sk89q.worldguard.LocalPlayer;
import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
import com.sk89q.worldguard.protection.ApplicableRegionSet;
import com.sk89q.worldguard.protection.flags.DefaultFlag;
import com.sk89q.worldguard.protection.managers.RegionManager;
import com.sk89q.worldguard.protection.regions.GlobalProtectedRegion;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

public class Worldguard extends BukkitMaskManager implements Listener {
    WorldGuardPlugin worldguard;
    FaweBukkit plugin;

    private WorldGuardPlugin getWorldGuard() {
        final Plugin plugin = Bukkit.getPluginManager().getPlugin("WorldGuard");

        // WorldGuard may not be loaded
        if ((plugin == null) || !(plugin instanceof WorldGuardPlugin)) {
            return null; // Maybe you want throw an exception instead
        }

        return (WorldGuardPlugin) plugin;
    }

    public Worldguard(final Plugin p2, final FaweBukkit p3) {
        super(p2.getName());
        this.worldguard = this.getWorldGuard();
        this.plugin = p3;

    }

    public ProtectedRegion getRegion(final com.sk89q.worldguard.LocalPlayer player, final Location loc) {
        RegionManager manager = this.worldguard.getRegionManager(loc.getWorld());
        if (manager == null) {
            if (this.worldguard.getGlobalStateManager().get(loc.getWorld()).useRegions) {
                System.out.println("Region capability is not enabled for WorldGuard.");
            } else {
                System.out.println("WorldGuard is not enabled for that world.");
            }
            return null;
        }
        final ProtectedRegion global = manager.getRegion("__global__");
        if (global != null && isAllowed(player, global)) {
            return global;
        }
        final ApplicableRegionSet regions = manager.getApplicableRegions(loc);
        for (final ProtectedRegion region : regions) {
            if (isAllowed(player, region)) {
                return region;
            }
        }
        return null;
    }

    public boolean isAllowed(LocalPlayer localplayer, ProtectedRegion region) {
        if (region.isOwner(localplayer) || region.isOwner(localplayer.getName())) {
            return true;
        } else if (region.getId().toLowerCase().equals(localplayer.getName().toLowerCase())) {
            return true;
        } else if (region.getId().toLowerCase().contains(localplayer.getName().toLowerCase() + "//")) {
            return true;
        } else if (region.isOwner("*")) {
            return true;
        }
        if (localplayer.hasPermission("fawe.worldguard.member")) {
            if (region.isMember(localplayer) || region.isMember(localplayer.getName())) {
                return true;
            } else if (region.isMember("*")) {
                return true;
            }
        }
        return false;
    }

    @Override
    public FaweMask getMask(FawePlayer<Player> fp, MaskType type) {
        final Player player = fp.parent;
        final com.sk89q.worldguard.LocalPlayer localplayer = this.worldguard.wrapPlayer(player);
        final Location location = player.getLocation();
        final World world = location.getWorld();
        final RegionManager manager = worldguard.getRegionManager(world);
        final ProtectedRegion myregion = getRegion(localplayer, location);
        if (manager == null || myregion == null || manager.getRegion(myregion.getId()) != myregion) {
            return null;
        }

        return new FaweMask(new GuardedEditRegion(world, manager, myregion, localplayer), myregion.getId()) {
            @Override
            public boolean isValid(FawePlayer player, MaskType type) {
                return worldguard.getRegionManager(world) == manager
                        && manager.getRegion(myregion.getId()) == myregion
                        && isAllowed(worldguard.wrapPlayer((Player) player.parent), myregion);
            }
        };
    }

    private final class GuardedEditRegion extends AbstractRegion {
        private final World editWorld;
        private final RegionManager manager;
        private final ProtectedRegion claim;
        private final LocalPlayer player;
        private final boolean globalClaim;
        private final int maxY;

        GuardedEditRegion(World editWorld, RegionManager manager, ProtectedRegion claim, LocalPlayer player) {
            super(null);
            this.editWorld = editWorld;
            this.manager = manager;
            this.claim = claim;
            this.player = player;
            this.globalClaim = claim instanceof GlobalProtectedRegion;
            this.maxY = editWorld.getMaxHeight() - 1;
        }

        @Override
        public Vector getMinimumPoint() {
            return globalClaim ? new Vector(Integer.MIN_VALUE, 0, Integer.MIN_VALUE) : claim.getMinimumPoint();
        }

        @Override
        public Vector getMaximumPoint() {
            return globalClaim ? new Vector(Integer.MAX_VALUE, maxY, Integer.MAX_VALUE) : claim.getMaximumPoint();
        }

        @Override
        public void expand(Vector... changes) {
            throw new UnsupportedOperationException("Region is immutable");
        }

        @Override
        public void contract(Vector... changes) {
            throw new UnsupportedOperationException("Region is immutable");
        }

        @Override
        public boolean isGlobal() {
            // A global claim may still be restricted by physical regions and the effective build flag.
            return false;
        }

        private boolean isActive() {
            return worldguard.getRegionManager(editWorld) == manager && manager.getRegion(claim.getId()) == claim;
        }

        private boolean allows(Vector position) {
            // Check the true claim shape before asking WorldGuard to resolve overlaps and priorities.
            return (globalClaim || claim.contains(position))
                    && manager.getApplicableRegions(position).testState(player, DefaultFlag.BUILD);
        }

        @Override
        public boolean contains(Vector position) {
            int y = position.getBlockY();
            return y >= 0 && y <= maxY && isActive() && allows(position);
        }

        @Override
        public boolean contains(int x, int z) {
            // A biome write affects the whole column in Minecraft 1.8.8.
            if ((!globalClaim && (claim.getMinimumPoint().getBlockY() > 0
                    || claim.getMaximumPoint().getBlockY() < maxY)) || !isActive()) {
                return false;
            }
            for (int y = 0; y <= maxY; y++) {
                if (!allows(new Vector(x, y, z))) {
                    return false;
                }
            }
            return true;
        }
    }

    @Override
    public RegionFilter getFilter(String world) {
        return new WorldGuardFilter(Bukkit.getWorld(world));
    }

}
