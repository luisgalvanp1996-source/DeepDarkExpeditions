
package dev.server404.deepdarkexpeditions.maps;

import dev.server404.deepdarkexpeditions.DeepDarkExpeditions;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public final class MapSelectionManager {

    private final DeepDarkExpeditions plugin;
    private final MapManager mapManager;

    // Último mapa cuya activación fue confirmada.
    private String previousMapId;

    // Mapa seleccionado para la siguiente preparación.
    private MapManager.MapDefinition selectedMap;

    public MapSelectionManager(
            DeepDarkExpeditions plugin,
            MapManager mapManager
    ) {
        this.plugin = plugin;
        this.mapManager = mapManager;
    }

    /**
     * Seleccionar aleatoriamente el siguiente mapa.
     *
     * Si ya existe una selección pendiente, se conserva.
     */
    public MapManager.MapDefinition selectNextMap() {

        // No reemplazar una selección que ya está pendiente.
        if (selectedMap != null) {
            return selectedMap;
        }

        List<String> availableMaps =
                new ArrayList<>(mapManager.getMapIds());

        if (availableMaps.isEmpty()) {
            plugin.getLogger().severe(
                    "[MAPAS] No existen mapas válidos para seleccionar."
            );
            return null;
        }

        boolean preventRepeat = plugin.getConfigManager()
                .getBoolean("expedition.prevent-map-repeat");

        // Evitar repetir el mapa anterior si hay alternativas.
        if (preventRepeat
                && previousMapId != null
                && availableMaps.size() > 1) {

            availableMaps.remove(previousMapId);
        }

        if (availableMaps.isEmpty()) {
            plugin.getLogger().severe(
                    "[MAPAS] No hay mapas disponibles para seleccionar."
            );
            return null;
        }

        int randomIndex = ThreadLocalRandom.current()
                .nextInt(availableMaps.size());

        String selectedId = availableMaps.get(randomIndex);

        selectedMap = mapManager.getMap(selectedId);

        if (selectedMap == null) {
            plugin.getLogger().severe(
                    "[MAPAS] No se pudo recuperar el mapa: " + selectedId
            );
            return null;
        }

        plugin.getLogger().info(
                "[MAPAS] Mapa seleccionado: "
                        + selectedMap.id()
                        + " - " + selectedMap.displayName()
        );

        return selectedMap;
    }

    /**
     * Confirmar que el mapa seleccionado fue activado.
     * Solo entonces pasa a ser el mapa anterior.
     */
    public boolean confirmActivation() {

        if (selectedMap == null) {
            plugin.getLogger().warning(
                    "[MAPAS] No hay ningún mapa seleccionado para activar."
            );
            return false;
        }

        previousMapId = selectedMap.id();

        plugin.getLogger().info(
                "[MAPAS] Mapa activado: " + previousMapId
        );

        selectedMap = null;

        return true;
    }

    /**
     * Cancelar una selección pendiente sin modificar
     * el último mapa activado.
     */
    public void cancelSelection() {

        if (selectedMap == null) {
            return;
        }

        plugin.getLogger().info(
                "[MAPAS] Selección cancelada: " + selectedMap.id()
        );

        selectedMap = null;
    }

    public MapManager.MapDefinition getSelectedMap() {
        return selectedMap;
    }

    public String getPreviousMapId() {
        return previousMapId;
    }

    public boolean hasSelectedMap() {
        return selectedMap != null;
    }
}
