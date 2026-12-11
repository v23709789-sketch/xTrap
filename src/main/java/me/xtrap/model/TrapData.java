package me.xtrap.model;

import me.xtrap.schematic.SchematicPaster;
import org.bukkit.Location;

public class TrapData {

    public final String trapId;
    private final String trapType;
    private final Location centerLocation;
    private String regionId;
    private SchematicPaster.SnapshotResult snapshot;

    public TrapData(String trapId, String trapType, Location centerLocation) {
        this.trapId = trapId;
        this.trapType = trapType;
        this.centerLocation = centerLocation;
    }

    public String getTrapType() {
        return trapType;
    }

    public Location getCenterLocation() {
        return centerLocation;
    }

    public String getRegionId() {
        return regionId;
    }

    public void setRegionId(String regionId) {
        this.regionId = regionId;
    }

    public SchematicPaster.SnapshotResult getSnapshot() {
        return snapshot;
    }

    public void setSnapshot(SchematicPaster.SnapshotResult snapshot) {
        this.snapshot = snapshot;
    }
}