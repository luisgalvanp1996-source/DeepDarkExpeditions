package dev.server404.deepdarkexpeditions.worlds;

import dev.server404.deepdarkexpeditions.DeepDarkExpeditions;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

public final class WorldManager {

    private final DeepDarkExpeditions plugin;

    public WorldManager(DeepDarkExpeditions plugin) {
        this.plugin = plugin;
    }

    public enum WorldStatus {
        LOADED,
        AVAILABLE,
        NOT_FOUND,
        INVALID_NAME,
        NOT_MANAGED,
        INVALID_DATA
    }

    public List<String> getConfiguredWorlds() {
        return new ArrayList<>(
                plugin.getConfigManager()
                        .getConfig()
                        .getStringList("worlds.available")
        );
    }

    public boolean isManagedWorld(String name) {
        return isValidWorldName(name)
                && getConfiguredWorlds().contains(name);
    }

    private boolean isValidWorldName(String name) {
        return name != null
                && name.matches("[a-z0-9_-]+");
    }

    private NamespacedKey getWorldKey(String name) {
        return NamespacedKey.minecraft(name);
    }

    /**
     * Obtener un mundo cargado por su clave de dimensión.
     */
    public World getLoadedWorld(String name) {

        if (!isValidWorldName(name)) {
            return null;
        }

        return Bukkit.getWorld(getWorldKey(name));
    }

    public String getActiveWorldName() {

        String name = plugin.getConfigManager()
                .getConfig()
                .getString("worlds.active", "");

        if (name == null || name.isBlank()) {
            return null;
        }

        return isManagedWorld(name) ? name : null;
    }

    public String getStandbyWorldName() {

        String name = plugin.getConfigManager()
                .getConfig()
                .getString("worlds.standby", "");

        if (name == null || name.isBlank()) {
            return null;
        }

        return isManagedWorld(name) ? name : null;
    }

    public World getActiveWorld() {
        String name = getActiveWorldName();
        return name == null ? null : getLoadedWorld(name);
    }

    public World getStandbyWorld() {
        String name = getStandbyWorldName();
        return name == null ? null : getLoadedWorld(name);
    }

    /**
     * Obtener la carpeta de una dimensión.
     *
     * Paper 26.2:
     * world/dimensions/minecraft/<nombre>
     */
 private File getWorldFolder(String name) {

    World loaded = getLoadedWorld(name);

    if (loaded != null) {
        return loaded.getWorldFolder();
    }

    File worldContainer = Bukkit.getWorldContainer();

    return new File(
            new File(
                    new File(
                            new File(worldContainer, "world"),
                            "dimensions"
                    ),
                    "minecraft"
            ),
            name
    );
}
    /**
     * Detectar mundos administrados.
     */
    public void detectWorlds() {

        plugin.getLogger().info(
                "Comprobando dimensiones de expedición..."
        );

        for (String name : getConfiguredWorlds()) {

            WorldStatus status = getWorldStatus(name);

            switch (status) {

                case LOADED -> plugin.getLogger().info(
                        "[CARGADO] " + name
                );

                case AVAILABLE -> plugin.getLogger().info(
                        "[DISPONIBLE] " + name
                );

                case NOT_FOUND -> plugin.getLogger().warning(
                        "[NO EXISTE] " + name
                );

                case INVALID_DATA -> plugin.getLogger().warning(
                        "[DATOS INVALIDOS] " + name
                );

                case INVALID_NAME -> plugin.getLogger().warning(
                        "[NOMBRE INVALIDO] " + name
                );

                case NOT_MANAGED -> plugin.getLogger().warning(
                        "[NO ADMINISTRADO] " + name
                );
            }
        }
    }

    /**
     * Consultar el estado de una dimensión.
     */
    public WorldStatus getWorldStatus(String name) {

        if (!isValidWorldName(name)) {
            return WorldStatus.INVALID_NAME;
        }

        if (!isManagedWorld(name)) {
            return WorldStatus.NOT_MANAGED;
        }

        if (getLoadedWorld(name) != null) {
            return WorldStatus.LOADED;
        }

        File folder = getWorldFolder(name);

        Bukkit.getLogger().info("[DDE DEBUG] Mundo: " + name);
Bukkit.getLogger().info("[DDE DEBUG] Carpeta calculada: "
        + folder.getAbsolutePath());
Bukkit.getLogger().info("[DDE DEBUG] Existe: "
        + folder.exists());

World mainWorld = Bukkit.getWorld("world");

Bukkit.getLogger().info("[DDE DEBUG] Mundo principal: "
        + (mainWorld == null ? "NULL" : mainWorld.getName()));

if (mainWorld != null) {
    Bukkit.getLogger().info("[DDE DEBUG] Carpeta principal: "
            + mainWorld.getWorldFolder().getAbsolutePath());
}

        if (!folder.exists()) {
            return WorldStatus.NOT_FOUND;
        }

        if (!folder.isDirectory()) {
            return WorldStatus.INVALID_DATA;
        }

        File region = new File(folder, "region");
        File data = new File(folder, "data");
        File paperConfig = new File(folder, "paper-world.yml");

        if (!region.isDirectory()
                && !data.isDirectory()
                && !paperConfig.isFile()) {
            return WorldStatus.INVALID_DATA;
        }

        return WorldStatus.AVAILABLE;
    }

    /**
     * Crear una dimensión nueva.
     *
     * Nunca sobrescribe dimensiones existentes.
     */
    public World createWorld(String name) {

        if (!isValidWorldName(name)
                || !isManagedWorld(name)) {
            plugin.getLogger().warning(
                    "Nombre inválido o mundo no administrado: " + name
            );
            return null;
        }

        if (getLoadedWorld(name) != null) {
            plugin.getLogger().warning(
                    "La dimensión ya está cargada: " + name
            );
            return null;
        }

        File folder = getWorldFolder(name);

        

        if (folder.exists()) {
            plugin.getLogger().warning(
                    "La dimensión ya existe en disco: " + folder
            );
            return null;
        }

        plugin.getLogger().info(
                "Creando dimensión Deep Dark: minecraft:" + name
        );

        WorldCreator creator = WorldCreator
                .ofKey(getWorldKey(name))
                .environment(World.Environment.NORMAL)
                .generator(new EmptyChunkGenerator())
                .biomeProvider(new DeepDarkBiomeProvider())
                .generateStructures(false)
                .bonusChest(false);

        World world = Bukkit.createWorld(creator);

        if (world == null) {
            plugin.getLogger().severe(
                    "No se pudo crear la dimensión: " + name
            );
            return null;
        }

        plugin.getLogger().info(
                "Dimensión creada correctamente: " + name
        );

        plugin.getLogger().info(
                "Ubicación: " + world.getWorldFolder()
        );

        return world;
    }

    /**
     * Cargar una dimensión existente.
     * No crea dimensiones nuevas.
     */
    public World loadExistingWorld(String name) {

        if (!isValidWorldName(name)
                || !isManagedWorld(name)) {
            return null;
        }

        World existing = getLoadedWorld(name);

        if (existing != null) {
            return existing;
        }

        WorldStatus status = getWorldStatus(name);

        if (status != WorldStatus.AVAILABLE) {
            plugin.getLogger().warning(
                    "No se puede cargar " + name
                            + ". Estado: " + status
            );
            return null;
        }

        plugin.getLogger().info(
                "Cargando dimensión existente: minecraft:" + name
        );

        WorldCreator creator = WorldCreator
                .ofKey(getWorldKey(name))
                .environment(World.Environment.NORMAL)
                .generator(new EmptyChunkGenerator())
                .biomeProvider(new DeepDarkBiomeProvider())
                .generateStructures(false)
                .bonusChest(false);

        World world = Bukkit.createWorld(creator);

        if (world == null) {
            plugin.getLogger().severe(
                    "Error al cargar la dimensión: " + name
            );
            return null;
        }

        plugin.getLogger().info(
                "Dimensión cargada: " + world.getWorldFolder()
        );

        return world;
    }

    /**
     * Descargar una dimensión.
     */

public boolean unloadWorld(String name, boolean save) {

    if (!isManagedWorld(name)) {
        return false;
    }

    World world = getLoadedWorld(name);

    if (world == null) {
        return false;
    }

    int playerCount = world.getPlayers().size();

    if (playerCount > 0) {
        plugin.getLogger().warning(
                "No se puede descargar " + name
                        + ": tiene " + playerCount
                        + " jugador(es) dentro."
        );
        return false;
    }

    boolean result = Bukkit.unloadWorld(world, save);

    if (result) {
        plugin.getLogger().info(
                "Dimensión descargada: " + name
        );
    }

    return result;
}


    /**
     * Ubicación segura para administradores.
     */
    public org.bukkit.Location getOrCreateSafeAdminSpawn(World world) {

        if (world == null) {
            return null;
        }

        org.bukkit.Location spawn = world.getSpawnLocation();

        int centerX = spawn.getBlockX();
        int centerZ = spawn.getBlockZ();

        for (int radius = 0; radius <= 8; radius++) {

            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {

                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) {
                        continue;
                    }

                    int x = centerX + dx;
                    int z = centerZ + dz;

                    var floor = world.getHighestBlockAt(x, z);
                    var feet = world.getBlockAt(x, floor.getY() + 1, z);
                    var head = world.getBlockAt(x, floor.getY() + 2, z);

                    if (floor.getType().isSolid()
                            && !floor.isLiquid()
                            && feet.isPassable()
                            && head.isPassable()) {

                        return new org.bukkit.Location(
                                world,
                                x + 0.5,
                                floor.getY() + 1,
                                z + 0.5,
                                spawn.getYaw(),
                                spawn.getPitch()
                        );
                    }
                }
            }
        }

        int baseY = Math.max(
                world.getMinHeight() + 1,
                Math.min(
                        spawn.getBlockY() - 1,
                        world.getMaxHeight() - 3
                )
        );

        for (int radius = 0; radius <= 8; radius++) {

            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {

                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) {
                        continue;
                    }

                    int x = centerX + dx;
                    int z = centerZ + dz;

                    boolean clear = true;

                    for (int px = -1; px <= 1 && clear; px++) {
                        for (int pz = -1; pz <= 1; pz++) {

                            var floor = world.getBlockAt(
                                    x + px, baseY, z + pz
                            );

                            var feet = world.getBlockAt(
                                    x + px, baseY + 1, z + pz
                            );

                            var head = world.getBlockAt(
                                    x + px, baseY + 2, z + pz
                            );

                            if (!floor.getType().isAir()
                                    || !feet.getType().isAir()
                                    || !head.getType().isAir()) {
                                clear = false;
                                break;
                            }
                        }
                    }

                    if (!clear) {
                        continue;
                    }

                    for (int px = -1; px <= 1; px++) {
                        for (int pz = -1; pz <= 1; pz++) {

                            world.getBlockAt(
                                    x + px, baseY, z + pz
                            ).setType(
                                    org.bukkit.Material.DEEPSLATE_BRICKS
                            );
                        }
                    }

                    plugin.getLogger().info(
                            "Plataforma administrativa creada en "
                                    + world.getName()
                    );

                    return new org.bukkit.Location(
                            world,
                            x + 0.5,
                            baseY + 1,
                            z + 0.5,
                            spawn.getYaw(),
                            spawn.getPitch()
                    );
                }
            }
        }

        return null;
    }

    public List<String> getLoadedWorlds() {

        List<String> loaded = new ArrayList<>();

        for (World world : Bukkit.getWorlds()) {
            loaded.add(world.getName());
        }

        return loaded;
    }

    public List<String> getManagedLoadedWorlds() {

        List<String> loaded = new ArrayList<>();

        for (String name : getConfiguredWorlds()) {
            if (getLoadedWorld(name) != null) {
                loaded.add(name);
            }
        }

        return loaded;
    }
}
