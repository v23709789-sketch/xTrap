package me.xtrap.schematic;

import com.sk89q.worldedit.EditSession;
import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.extent.clipboard.Clipboard;
import com.sk89q.worldedit.function.operation.Operation;
import com.sk89q.worldedit.function.operation.Operations;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.session.ClipboardHolder;
import com.sk89q.worldedit.world.block.BaseBlock;
import me.xtrap.XTrap;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.HashMap;
import java.util.Map;

public class SchematicPaster {

    private final XTrap plugin;
    private final SchematicManager schematicManager;

    public SchematicPaster(XTrap plugin, SchematicManager schematicManager) {
        this.plugin = plugin;
        this.schematicManager = schematicManager;
    }

    public SnapshotResult pasteSchematic(Location location, String schematicName) {
        Clipboard clipboard = schematicManager.loadSchematic(schematicName);
        if (clipboard == null) return null;

        World world = location.getWorld();
        if (world == null) return null;

        BlockVector3 origin = clipboard.getOrigin();
        BlockVector3 regionMin = clipboard.getRegion().getMinimumPoint();
        BlockVector3 regionMax = clipboard.getRegion().getMaximumPoint();

        int offsetX = origin.getX() - regionMin.getX();
        int offsetY = origin.getY() - regionMin.getY();
        int offsetZ = origin.getZ() - regionMin.getZ();

        int minX = location.getBlockX() - offsetX;
        int minY = location.getBlockY() - offsetY;
        int minZ = location.getBlockZ() - offsetZ;

        int maxX = minX + (regionMax.getX() - regionMin.getX());
        int maxY = minY + (regionMax.getY() - regionMin.getY());
        int maxZ = minZ + (regionMax.getZ() - regionMin.getZ());

        int width = maxX - minX + 1;
        int height = maxY - minY + 1;
        int length = maxZ - minZ + 1;

        Map<BlockPos, BaseBlock> snapshot = new HashMap<>();
        Map<BlockPos, BaseBlock> placedBlocks = new HashMap<>();

        try (EditSession editSession = WorldEdit.getInstance()
                .newEditSessionBuilder()
                .world(BukkitAdapter.adapt(world))
                .build()) {

            for (int x = 0; x < width; x++) {
                for (int y = 0; y < height; y++) {
                    for (int z = 0; z < length; z++) {
                        BlockVector3 pos = BlockVector3.at(minX + x, minY + y, minZ + z);
                        snapshot.put(new BlockPos(minX + x, minY + y, minZ + z), editSession.getFullBlock(pos));
                    }
                }
            }

            BlockVector3 position = BlockVector3.at(location.getBlockX(), location.getBlockY(), location.getBlockZ());

            Operation operation = new ClipboardHolder(clipboard)
                    .createPaste(editSession)
                    .to(position)
                    .ignoreAirBlocks(false)
                    .build();

            Operations.complete(operation);
        } catch (Exception e) {
            plugin.getLogger().severe("Ошибка вставки схематики: " + e.getMessage());
            return null;
        }

        try (EditSession editSession = WorldEdit.getInstance()
                .newEditSessionBuilder()
                .world(BukkitAdapter.adapt(world))
                .build()) {

            for (int x = 0; x < width; x++) {
                for (int y = 0; y < height; y++) {
                    for (int z = 0; z < length; z++) {
                        BlockPos pos = new BlockPos(minX + x, minY + y, minZ + z);
                        BaseBlock before = snapshot.get(pos);
                        BlockVector3 wePos = BlockVector3.at(pos.x(), pos.y(), pos.z());
                        BaseBlock after = editSession.getFullBlock(wePos);

                        if (before != null && !before.equals(after)) {
                            placedBlocks.put(pos, after);
                        }
                    }
                }
            }
        } catch (Exception e) {
            plugin.getLogger().severe("Ошибка сравнения блоков: " + e.getMessage());
        }

        return new SnapshotResult(snapshot, placedBlocks, minX, minY, minZ, width, height, length);
    }

    public int[] getSchematicDimensions(String schematicName) {
        return schematicManager.getSchematicDimensions(schematicName);
    }

    public record BlockPos(int x, int y, int z) {}

    public record SnapshotResult(Map<BlockPos, BaseBlock> blocks,
                                 Map<BlockPos, BaseBlock> placedBlocks,
                                 int minX, int minY, int minZ,
                                 int width, int height, int length) {
        public boolean placedBlockAt(int x, int y, int z) {
            return placedBlocks.containsKey(new BlockPos(x, y, z));
        }
    }
}