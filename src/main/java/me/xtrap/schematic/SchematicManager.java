package me.xtrap.schematic;

import com.sk89q.worldedit.extent.clipboard.Clipboard;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardFormat;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardFormats;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardReader;

import java.io.File;
import java.nio.file.Files;

public class SchematicManager {

    private final File schematicsFolder;

    public SchematicManager(File dataFolder) {
        this.schematicsFolder = new File(dataFolder, "schematics");
        if (!schematicsFolder.exists()) {
            schematicsFolder.mkdirs();
        }
    }

    public Clipboard loadSchematic(String fileName) {
        if (fileName == null || fileName.isEmpty()) {
            return null;
        }

        File file = new File(schematicsFolder, fileName);
        if (!file.exists()) {
            file = new File(schematicsFolder, fileName + ".schem");
            if (!file.exists()) {
                file = new File(schematicsFolder, fileName + ".schematic");
                if (!file.exists()) {
                    return null;
                }
            }
        }

        ClipboardFormat format = ClipboardFormats.findByFile(file);
        if (format == null) {
            return null;
        }

        try (ClipboardReader reader = format.getReader(Files.newInputStream(file.toPath()))) {
            return reader.read();
        } catch (Exception e) {
            return null;
        }
    }

    public int[] getSchematicDimensions(String fileName) {
        Clipboard clipboard = loadSchematic(fileName);
        if (clipboard == null) {
            return null;
        }

        return new int[]{
                clipboard.getRegion().getWidth(),
                clipboard.getRegion().getHeight(),
                clipboard.getRegion().getLength()
        };
    }
}