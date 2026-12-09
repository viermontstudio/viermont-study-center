package service;

import model.Manifest;
import model.ModuleInfo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class ModuleCatalog {

    private static final List<ModuleInfo> MODULES = loadModules();

    private ModuleCatalog() {
    }

    public static List<ModuleInfo> getModules() {
        return MODULES;
    }

    public static ModuleInfo findByCode(String code) {
        if (code == null || code.isBlank()) return null;
        String normalized = AssetLoader.normalizeModuleCode(code);
        for (ModuleInfo module : MODULES) {
            if (normalized.equals(AssetLoader.normalizeModuleCode(module.getId()))) {
                return module;
            }
        }
        return null;
    }

    public static boolean containsCode(String code) {
        return findByCode(code) != null;
    }

    private static List<ModuleInfo> loadModules() {
        Manifest manifest = AssetLoader.loadManifestFromJson("manifest.json");
        if (manifest == null || manifest.getModules() == null) {
            throw new IllegalStateException("No se pudo cargar el catálogo de módulos desde manifest.json.");
        }

        List<ModuleInfo> modules = new ArrayList<>();
        Set<String> codes = new HashSet<>();
        for (ModuleInfo module : manifest.getModules()) {
            if (module == null || module.getId() == null || module.getId().isBlank()
                || module.getName() == null || module.getName().isBlank()) {
                throw new IllegalStateException("Cada módulo del manifiesto debe tener código y nombre.");
            }
            String code = module.getId().trim();
            if (!codes.add(AssetLoader.normalizeModuleCode(code))) {
                throw new IllegalStateException("Código de módulo duplicado en el manifiesto: " + code);
            }
            modules.add(new ModuleInfo(code, module.getName().trim(), module.getUnits()));
        }
        return Collections.unmodifiableList(modules);
    }
}
