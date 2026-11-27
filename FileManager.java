package src;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.FilenameFilter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class FileManager {
    private final ResumeAnalyzer analyzer = new ResumeAnalyzer();

    // Standard FileReader + BufferedReader with try-with-resources (CLO04)
    public String readFile(File file) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append("\n");
            }
        }
        return sb.toString();
    }

    // Multithreaded resume parsing using ExecutorService & Callable (CLO03)
    public List<Candidate> readAndParseAllResumes(File folder) {
        List<Candidate> candidates = new ArrayList<>();
        if (folder == null || !folder.exists() || !folder.isDirectory()) {
            return candidates;
        }

        File[] files = folder.listFiles(new FilenameFilter() {
            @Override
            public boolean accept(File dir, String name) {
                return name != null
                        && name.toLowerCase().endsWith(".txt")
                        && !name.equalsIgnoreCase("job_description.txt");
            }
        });

        if (files == null || files.length == 0) {
            return candidates;
        }

        ExecutorService executor = Executors.newFixedThreadPool(3);
        List<Future<Candidate>> futures = new ArrayList<>();

        try {
            for (final File file : files) {
                Callable<Candidate> task = new Callable<Candidate>() {
                    @Override
                    public Candidate call() throws Exception {
                        String content = readFile(file);
                        return analyzer.parseResume(file.getName(), content);
                    }
                };
                futures.add(executor.submit(task));
            }

            for (Future<Candidate> f : futures) {
                try {
                    Candidate parsed = f.get();
                    if (parsed != null) {
                        candidates.add(parsed);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    System.err.println("Resume parsing interrupted: " + e.getMessage());
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause();
                    String msg = (cause != null && cause.getMessage() != null)
                            ? cause.getMessage()
                            : e.getMessage();
                    System.err.println("Skipping invalid file: " + msg);
                }
            }
        } finally {
            executor.shutdown();
        }

        return candidates;
    }

    // Exports ranked candidates to CSV (CLO04) and frontend/results.js (No API needed)
    public void exportResults(List<Candidate> ranked, Set<String> requiredSkills, String csvPath, String jsPath) throws IOException {
        // 1. Write CSV report
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(csvPath))) {
            bw.write("Rank,Name,Education,Experience,MatchScore,ExtractedSkills,MissingSkills\n");
            int rank = 1;
            for (Candidate c : ranked) {
                String skills = joinWithPipe(c.getSkills());
                String missing = joinWithPipe(c.getMissingSkills());
                bw.write(String.format("%d,\"%s\",\"%s\",%d,%.2f,\"%s\",\"%s\"\n",
                        rank++,
                        escape(c.getName()),
                        escape(c.getEducation()),
                        c.getExperienceYears(),
                        c.getMatchScore(),
                        skills,
                        missing));
            }
        }

        // 2. Write JS data file so frontend/index.html displays results directly
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(jsPath))) {
            bw.write("const ANALYSIS_DATA = {\n");
            bw.write("  requiredSkills: [" + formatStringSet(requiredSkills) + "],\n");
            bw.write("  candidates: [\n");
            for (int i = 0; i < ranked.size(); i++) {
                Candidate c = ranked.get(i);
                bw.write("    {\n");
                bw.write("      rank: " + (i + 1) + ",\n");
                bw.write("      name: \"" + escape(c.getName()) + "\",\n");
                bw.write("      education: \"" + escape(c.getEducation()) + "\",\n");
                bw.write("      experience: " + c.getExperienceYears() + ",\n");
                bw.write("      score: " + c.getMatchScore() + ",\n");
                bw.write("      skills: [" + formatStringSet(c.getSkills()) + "],\n");
                bw.write("      missingSkills: [" + formatStringSet(c.getMissingSkills()) + "]\n");
                bw.write("    }" + (i < ranked.size() - 1 ? "," : "") + "\n");
            }
            bw.write("  ]\n};\n");
        }
    }

    private String joinWithPipe(Set<String> items) {
        if (items == null || items.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        boolean first = true;
        for (String item : items) {
            if (item != null) {
                if (!first) {
                    sb.append(" | ");
                }
                sb.append(item);
                first = false;
            }
        }
        return sb.toString();
    }

    private String formatStringSet(Set<String> set) {
        if (set == null || set.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        boolean first = true;
        for (String s : set) {
            if (s != null) {
                if (!first) {
                    sb.append(", ");
                }
                sb.append("\"").append(escape(s)).append("\"");
                first = false;
            }
        }
        return sb.toString();
    }

    private String escape(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}