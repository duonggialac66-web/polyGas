package poly.duantn.entity.enums;

/**
 * Phase 4 - P4-1: Tình trạng vỏ bình khi thu về.
 */
public enum CylinderCondition {
    GOOD("Vỏ tốt"),
    DAMAGED("Vỏ hỏng"),
    FOREIGN("Vỏ lạ");

    private final String label;

    CylinderCondition(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean affectsDebt() {
        return this != FOREIGN;
    }
}
