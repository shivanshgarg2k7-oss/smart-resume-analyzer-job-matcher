package src;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public class Main {
    public static void main(String[] args) {
        FileManager fileManager = new FileManager();
        ResumeAnalyzer analyzer = new ResumeAnalyzer();
        JobMatcher matcher = new JobMatcher();
        Scanner scanner = new Scanner(System.in);

        String dataDir = "data";
        String jdFile = dataDir + "/job_description.txt";
        String reportFile = dataDir + "/ranked_report.csv";

        System.out.println("=== SMART RESUME ANALYZER & JOB MATCHER ===");

        try {
         
            System.out.print("Enter Required Skills (comma-separated, e.g., Java, SQL, HTML, CSS): ");
            String skillsInput = scanner.nextLine().trim();

            Set<String> requiredSkills = new HashSet<>();
            if (!skillsInput.isEmpty()) {
                for (String skill : skillsInput.split(",")) {
                    if (!skill.trim().isEmpty()) {
                        requiredSkills.add(skill.trim().toUpperCase());
                    }
                }
            } else if (Files.exists(Path.of(jdFile))) {
              
                String jdText = Files.readString(Path.of(jdFile));
                for (String line : jdText.split("\\R")) {
                    if (line.toLowerCase().startsWith("skills:")) {
                        for (String skill : line.substring(7).split(",")) {
                            if (!skill.trim().isEmpty()) {
                                requiredSkills.add(skill.trim().toUpperCase());
                            }
                        }
                    }
                }
            }
            System.out.print("Enter Minimum Years of Experience (e.g., 2): ");
            String expInput = scanner.nextLine().trim();
            int minExp = expInput.isEmpty() ? 0 : Integer.parseInt(expInput);

            System.out.println("\nTarget Skills: " + requiredSkills);
            System.out.println("Minimum Experience: " + minExp + " years\n");

            List<Candidate> candidates = fileManager.readAndParseAllResumes(new File(dataDir));

            List<Candidate> ranked = matcher.rankCandidates(candidates, requiredSkills, minExp);

            System.out.println("--- RANKED CANDIDATES ---");
            int rank = 1;
            for (Candidate c : ranked) {
                System.out.printf("#%d | %-15s | Exp: %d yrs | Match: %.2f%% | Missing: %s%n",
                        rank++,
                        c.getName(),
                        c.getExperienceYears(),
                        c.getMatchScore(),
                        c.getMissingSkills());
            }

            // 6. Export to data/ranked_report.csv for Frontend
            exportToCSV(ranked, requiredSkills, reportFile);
            System.out.println("\nReport saved to " + reportFile);

        } catch (Exception e) {
            System.err.println("Error processing resumes: " + e.getMessage());
            e.printStackTrace();
        } finally {
            scanner.close();
        }
    }

    private static void exportToCSV(List<Candidate> ranked, Set<String> requiredSkills, String filePath) throws IOException {
        try (PrintWriter pw = new PrintWriter(new FileWriter(filePath))) {
            pw.println("Rank,Name,Education,Experience,MatchScore,MatchedSkills,MissingSkills");
            int rank = 1;
            for (Candidate c : ranked) {
                List<String> matchedList = new ArrayList<>();
                if (c.getSkills() != null) {
                    for (String req : requiredSkills) {
                        for (String candSkill : c.getSkills()) {
                            if (candSkill.equalsIgnoreCase(req)) {
                                matchedList.add(req);
                            }
                        }
                    }
                }
                String matched = String.join(" | ", matchedList);
                String missing = c.getMissingSkills() != null ? String.join(" | ", c.getMissingSkills()) : "";
                pw.printf("%d,\"%s\",\"%s\",%d,%.2f,\"%s\",\"%s\"%n",
                        rank++,
                        c.getName(),
                        c.getEducation(),
                        c.getExperienceYears(),
                        c.getMatchScore(),
                        matched,
                        missing);
            }
        }
    }
}



// hi there suryasnh
