package model;

import java.util.List;

// Represents a study module or subject from the active curriculum.
public class ModuleInfo {

    // Variables privadas con la información de la asignatura y sus temas
    private String id;             // Código del módulo (ej. SI, BD, PR)
    private String name;           // Nombre completo del módulo (ej. Sistemas Informáticos)
    private List<UnitInfo> units;  // Lista con todas las Unidades de Trabajo que contiene

    // Constructor vacío exigido por Gson
    public ModuleInfo() {
    }

    // Constructor completo para instanciar el módulo con sus unidades
    public ModuleInfo(String id, String name, List<UnitInfo> units) {
        this.id = id;
        this.name = name;
        this.units = units;
    }

    /* Getters y Setters */

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public List<UnitInfo> getUnits() {
        return units;
    }

    public void setUnits(List<UnitInfo> units) {
        this.units = units;
    }
}