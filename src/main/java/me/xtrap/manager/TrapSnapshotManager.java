package me.xtrap.manager;

import me.xtrap.XTrap;
import me.xtrap.model.TrapData;
import me.xtrap.schematic.SchematicPaster;
import com.sk89q.worldedit.EditSession;
import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.world.block.BaseBlock;
import org.bukkit.World;
import java.util.Map;

public class TrapSnapshotManager {

    private final XTrap plugin;

    public TrapSnapshotManager(XTrap plugin) {
        this.plugin = plugin;
    }

    public void updateOtherTrapSnapshots(TrapData removedTrap, Map<String, TrapData> activeTraps) {
        SchematicPaster.SnapshotResult removedSnap = removedTrap.getSnapshot();
        if (removedSnap == null) return;

        for (TrapData other : activeTraps.values()) {
            SchematicPaster.SnapshotResult otherSnap = other.getSnapshot();
            if (otherSnap == null) continue;

            for (Map.Entry<SchematicPaster.BlockPos, BaseBlock> entry : removedSnap.placedBlocks().entrySet()) {
                SchematicPaster.BlockPos pos = entry.getKey();
                BaseBlock originalBlock = removedSnap.blocks().get(pos);

                if (originalBlock == null) continue;

                if (otherSnap.placedBlockAt(pos.x(), pos.y(), pos.z())) {
                    otherSnap.blocks().put(pos, originalBlock);
                }
            }
        }
    }

    public void restoreSnapshot(TrapData trapData) {
        SchematicPaster.SnapshotResult snapshot = trapData.getSnapshot();
        if (snapshot == null) return;

        World world = trapData.getCenterLocation().getWorld();
        if (world == null) return;

        try (EditSession editSession = WorldEdit.getInstance()
                .newEditSessionBuilder()
                .world(BukkitAdapter.adapt(world))
                .build()) {

            for (Map.Entry<SchematicPaster.BlockPos, BaseBlock> entry : snapshot.placedBlocks().entrySet()) {
                SchematicPaster.BlockPos pos = entry.getKey();
                BaseBlock originalBlock = snapshot.blocks().get(pos);

                if (originalBlock == null) continue;

                editSession.setBlock(BlockVector3.at(pos.x(), pos.y(), pos.z()), originalBlock);
            }

        } catch (Exception e) {
            plugin.getLogger().severe("Ошибка восстановления блоков: " + e.getMessage());
        }
    }
}