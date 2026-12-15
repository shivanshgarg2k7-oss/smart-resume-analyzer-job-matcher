package src;

import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class JobMatcher {

    public void evaluate(Candidate candidate, Set<String> requiredSkills, int minExperience) {
        Set<String> candidateSkills = (candidate.getSkills() != null)
                ? candidate.getSkills()
                : Collections.emptySet();

        if (requiredSkills == null || requiredSkills.isEmpty()) {
            candidate.setMatchScore(0.0);
            candidate.setMissingSkills(new HashSet<>());
            return;
        }

        long matched = 0;
        Set<String> missing = new HashSet<>();

        for (String reqSkill : requiredSkills) {
            if (reqSkill == null) {
                continue;
            }
            boolean found = false;
            for (String candSkill : candidateSkills) {
                if (candSkill != null && candSkill.equalsIgnoreCase(reqSkill)) {
                    found = true;
                    break;
                }
            }
            if (found) {
                matched++;
            } else {
                missing.add(reqSkill);
            }
        }

        double skillWeight = ((double) matched / requiredSkills.size()) * 80.0;
        double expWeight = (minExperience <= 0)
                ? 20.0
                : Math.min(20.0, ((double) candidate.getExperienceYears() / minExperience) * 20.0);

        double total = Math.round((skillWeight + expWeight) * 100.0) / 100.0;
        candidate.setMatchScore(total);
        candidate.setMissingSkills(missing);
    }

    public List<Candidate> rankCandidates(List<Candidate> candidates, Set<String> requiredSkills, int minExperience) {
        if (candidates == null) {
            return Collections.emptyList();
        }
        for (Candidate c : candidates) {
            if (c != null) {
                evaluate(c, requiredSkills, minExperience);
            }
        }
        candidates.sort(Comparator.nullsLast(Comparator.naturalOrder()));
        return candidates;
    }
}



// singh is king