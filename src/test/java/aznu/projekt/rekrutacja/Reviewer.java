package aznu.projekt.rekrutacja;

public enum Reviewer {
    HR("Decyzja HR"),
    IT("Decyzja IT"),
    HR_APPEAL("Decyzja w sprawie odwołania HR"),
    IT_APPEAL("Decyzja w sprawie odwołania IT"),
    ;

    private final String taskName;

    Reviewer(String taskName) {
        this.taskName = taskName;
    }

    @Override
    public String toString() {
        return taskName;
    }

    public Reviewer opposite() {
        if (this == HR_APPEAL || this == IT_APPEAL) {
            return this == HR_APPEAL ? IT_APPEAL : HR_APPEAL;
        }
        return this == HR ? IT : HR;
    }
}
