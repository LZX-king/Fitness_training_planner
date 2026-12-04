package com.fitnessplanner.model;

/** Optional post-exercise feeling recorded once per completed exercise. */
public enum ExerciseFeeling {
    EASY("Easy to finish", "1f60c.png"),
    CHALLENGING("Challenging but manageable", "1f605.png"),
    VERY_HARD("Very hard", "1f62b.png"),
    DISCOMFORT("Pain or discomfort", "1f915.png");

    private final String label;
    private final String imageFile;

    ExerciseFeeling(String label, String imageFile) {
        this.label = label;
        this.imageFile = imageFile;
    }

    public String label() { return label; }
    public String imageFile() { return imageFile; }
}
