package model;

import java.util.ArrayList;
import java.util.List;

public class Manifest {
    private List<ModuleInfo> modules;

    public Manifest() {
        this.modules = new ArrayList<>();
    }

    public Manifest(List<ModuleInfo> modules) {
        this.modules = modules;
    }

    public List<ModuleInfo> getModules() {
        return modules;
    }

    public void setModules(List<ModuleInfo> modules) {
        this.modules = modules;
    }

}