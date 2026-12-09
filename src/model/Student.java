package model;

import service.BadgeManager.GenderProfile;
import service.BadgeManager.ModuleProgress;
import service.ModuleCatalog;

import java.util.*;

/**
 * Student.java — Modelo de datos del estudiante.
 * Ubicación en proyecto: src/model/Student.java
 */
public class Student {

    private String id;
    private String name;
    private String email;
    private GenderProfile genderProfile;
    private final Map<String, ModuleProgress> moduleProgressMap = new LinkedHashMap<>();
    private final Map<String, UserAnswer> userAnswers = new LinkedHashMap<>();
    private BehavioralProgress behavioralProgress = new BehavioralProgress();

    public Student() {
        this("STU-001", "Estudiante", "", GenderProfile.NEUTRO);
    }

    public Student(String id, String name, String email, GenderProfile genderProfile) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.genderProfile = (genderProfile != null) ? genderProfile : GenderProfile.NEUTRO;
        initModulesFromManifest();
    }

    private void initModulesFromManifest() {
        for (model.ModuleInfo module : ModuleCatalog.getModules()) {
            moduleProgressMap.put(module.getId(), new ModuleProgress(module.getId()));
        }
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public GenderProfile getGenderProfile() { return genderProfile; }
    public void setGenderProfile(GenderProfile genderProfile) {
        this.genderProfile = (genderProfile != null) ? genderProfile : GenderProfile.NEUTRO;
    }

    public Map<String, ModuleProgress> getModuleProgressMap() {
        return Collections.unmodifiableMap(moduleProgressMap);
    }

    public ModuleProgress getModuleProgress(String moduleCode) {
        ModuleProgress existing = findModuleProgress(moduleCode);
        if (existing != null) return existing;
        return moduleProgressMap.computeIfAbsent(moduleCode, ModuleProgress::new);
    }

    public ModuleProgress findModuleProgress(String moduleCode) {
        if (moduleCode == null || moduleCode.isBlank()) return null;
        String normalizedCode = service.AssetLoader.normalizeModuleCode(moduleCode);
        for (ModuleProgress progress : moduleProgressMap.values()) {
            if (normalizedCode.equals(service.AssetLoader.normalizeModuleCode(progress.getModuleCode()))) {
                return progress;
            }
        }
        return null;
    }

    public Map<String, UserAnswer> getUserAnswers() {
        return userAnswers;
    }

    public Map<String, UserAnswer> getAnswers() {
        return userAnswers;
    }

    public BehavioralProgress getBehavioralProgress() {
        return behavioralProgress;
    }

    public void setBehavioralProgress(BehavioralProgress behavioralProgress) {
        if (behavioralProgress == null) {
            throw new IllegalArgumentException("El progreso conductual no puede ser null.");
        }
        this.behavioralProgress = behavioralProgress;
    }

    public double getModuleAverage(String moduleCode) {
        ModuleProgress mp = findModuleProgress(moduleCode);
        return (mp != null) ? mp.getMaturityScore() : 0.0;
    }

    public QuestionProgress getProgressForQuestion(String questionId) {
        UserAnswer ua = userAnswers.get(questionId);
        if (ua != null) {
            return new QuestionProgress(ua.getQuestionId(), ua.getTimesExposed(), ua.getTimesCorrect(), ua.getTimesIncorrect(), ua.getLastCbmLevel());
        }
        return new QuestionProgress(questionId, 0, 0, 0, "C1");
    }

    public void addUserAnswer(UserAnswer answer) {
        if (answer != null && answer.getQuestionId() != null) {
            userAnswers.put(answer.getQuestionId(), answer);
        }
    }

    public void clearAllAnswersAndStats() {
        userAnswers.clear();
        for (ModuleProgress mp : moduleProgressMap.values()) {
            mp.updateScore(0, 0.0);
        }
    }

    public boolean hasReachedGlobalBadge() {
        if (ModuleCatalog.getModules().isEmpty()) return false;
        for (model.ModuleInfo module : ModuleCatalog.getModules()) {
            ModuleProgress progress = findModuleProgress(module.getId());
            if (progress == null || progress.getCurrentLevel() != 6) {
                return false;
            }
        }
        return true;
    }
}
