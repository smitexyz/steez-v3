package hu.steez.module;

public enum Category {
    HUD("HUD"), ITEMS("Items"), UTILITY("Utility"), VISUAL("Visual");
    public final String label;
    Category(String label) { this.label = label; }
}
