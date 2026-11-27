package src;

import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ResumeAnalyzer {
    private static final Set<String> SKILL_DICTIONARY = Set.of(
        "java", "python", "c++", "sql", "mysql", "jdbc", "multithreading",
        "collections", "oop", "html", "css", "javascript", "git", "data structures"
    );

    public Candidate parseResume(String fileName, String content) throws InvalidResumeFormatException {
        if (content == null || content.trim().isEmpty()) {
            throw new InvalidResumeFormatException("Empty or unreadable resume: " + fileName);
        }

        String lowerContent = content.toLowerCase();
        String name = extractName(content, fileName);
        String education = extractEducation(content);
        int experience = extractExperience(lowerContent);
        Set<String> skills = extractSkills(lowerContent);

        return new Candidate(name, education, experience, skills);
    }

    private String extractName(String content, String fileName) {
        String[] lines = content.split("\\R");
        for (String line : lines) {
            if (!line.trim().isEmpty()) {
                return line.trim().replaceAll("(?i)^name\\s*:\\s*", "");
            }
        }
        return fileName.replace(".txt", "");
    }

    private String extractEducation(String content) {
        String[] keywords = {"b.e.", "b.tech", "b.sc", "m.tech", "mca", "bca", "bachelor", "master", "computer science"};
        for (String line : content.split("\\R")) {
            String lower = line.toLowerCase();
            for (String kw : keywords) {
                if (lower.contains(kw)) {
                    return line.trim();
                }
            }
        }
        return "Not Mentioned";
    }

    private int extractExperience(String lowerContent) {
        Pattern p = Pattern.compile("(\\d+)\\+?\\s*(years|yrs)");
        Matcher m = p.matcher(lowerContent);
        int maxYears = 0;
        while (m.find()) {
            int years = Integer.parseInt(m.group(1));
            if (years > maxYears && years < 45) {
                maxYears = years;
            }
        }
        return maxYears;
    }

    public Set<String> extractSkills(String text) {
        String lower = text.toLowerCase();
        Set<String> found = new HashSet<>();
        for (String skill : SKILL_DICTIONARY) {
            Pattern p = Pattern.compile("\\b" + Pattern.quote(skill) + "\\b");
            if (p.matcher(lower).find()) {
                found.add(skill);
            }
        }
        return found;
    }
}