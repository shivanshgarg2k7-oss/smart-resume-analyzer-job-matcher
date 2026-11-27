package src;

import java.util.HashSet;
import java.util.Set;

public class Candidate implements Comparable<Candidate> {
    private String name;
    private String education;
    private int experienceYears;
    private Set<String> skills;
    private double matchScore;
    private Set<String> missingSkills;

    public Candidate(String name, String education, int experienceYears, Set<String> skills) {
        this.name = name;
        this.education = education;
        this.experienceYears = experienceYears;
        this.skills = new HashSet<>(skills);
        this.missingSkills = new HashSet<>();
    }

    public String getName() { return name; }
    public String getEducation() { return education; }
    public int getExperienceYears() { return experienceYears; }
    public Set<String> getSkills() { return skills; }
    public double getMatchScore() { return matchScore; }
    public void setMatchScore(double matchScore) { this.matchScore = matchScore; }
    public Set<String> getMissingSkills() { return missingSkills; }
    public void setMissingSkills(Set<String> missingSkills) { this.missingSkills = missingSkills; }

    @Override
    public int compareTo(Candidate other) {
        return Double.compare(other.matchScore, this.matchScore);
    }

    @Override
    public String toString() {
        return String.format("%s | Edu: %s | Exp: %d yrs | Score: %.2f%% | Missing: %s",
                name, education, experienceYears, matchScore, missingSkills);
    }
}