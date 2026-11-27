document.getElementById("analyzeBtn").addEventListener("click", analyzeUploadedResumes);
document.getElementById("loadCsvBtn").addEventListener("click", loadJavaCsvReport);

async function analyzeUploadedResumes() {
    const rawSkills = document.getElementById("requiredSkills").value;
    const minExp = parseInt(document.getElementById("minExperience").value, 10) || 0;
    const files = document.getElementById("resumeFiles").files;

    const requiredSkills = rawSkills
        .split(",")
        .map(s => s.trim().toUpperCase())
        .filter(s => s.length > 0);

    if (requiredSkills.length === 0) {
        alert("Please enter at least one required skill.");
        return;
    }

    if (files.length === 0) {
        alert("Please select one or more .txt resume files (or click 'Load Java Report').");
        return;
    }

    const candidates = [];

    for (const file of files) {
        const text = await file.text();
        const parsed = parseResumeText(text, file.name);
        const evaluation = evaluateCandidate(parsed, requiredSkills, minExp);
        candidates.push(evaluation);
    }

    // Sort highest score first
    candidates.sort((a, b) => b.matchScore - a.matchScore);
    renderTable(candidates);
}

function parseResumeText(text, fallbackName) {
    const nameMatch = text.match(/Name:\s*(.+)/i);
    const eduMatch = text.match(/Education:\s*(.+)/i);
    const expMatch = text.match(/Experience:\s*(\d+)/i);
    const skillsMatch = text.match(/Skills:\s*(.+)/i);

    const extractedSkills = new Set();
    if (skillsMatch) {
        skillsMatch[1].split(",").forEach(s => {
            if (s.trim()) extractedSkills.add(s.trim().toUpperCase());
        });
    } else {
        // Fallback word scan across entire resume text
        const words = text.toUpperCase().match(/\b[A-Z0-9+#.]+\b/g) || [];
        words.forEach(w => extractedSkills.add(w));
    }

    return {
        name: nameMatch ? nameMatch[1].trim() : fallbackName.replace(".txt", ""),
        education: eduMatch ? eduMatch[1].trim() : "Not Specified",
        experience: expMatch ? parseInt(expMatch[1], 10) : 0,
        skills: extractedSkills
    };
}

function evaluateCandidate(candidate, requiredSkills, minExp) {
    const matchedSkills = requiredSkills.filter(skill => candidate.skills.has(skill));
    const missingSkills = requiredSkills.filter(skill => !candidate.skills.has(skill));

    // 70% weight for skills, 30% weight for experience
    const skillScore = (matchedSkills.length / requiredSkills.length) * 70;
    const expRatio = minExp <= 0 ? 1 : Math.min(1, candidate.experience / minExp);
    const expScore = expRatio * 30;
    const matchScore = Math.round((skillScore + expScore) * 100) / 100;

    return {
        name: candidate.name,
        education: candidate.education,
        experience: candidate.experience,
        matchScore,
        matchedSkills,
        missingSkills
    };
}

async function loadJavaCsvReport() {
    try {
        const response = await fetch("../data/ranked_report.csv");
        if (!response.ok) throw new Error("Could not load ../data/ranked_report.csv");
        const csvText = await response.text();
        const lines = csvText.trim().split("\n").slice(1); // Skip header

        const candidates = lines.map(line => {
            const cols = line.split(/,(?=(?:(?:[^"]*"){2})*[^"]*$)/).map(c => c.replace(/^"|"$/g, "").trim());
            return {
                name: cols[1],
                education: cols[2],
                experience: parseInt(cols[3], 10) || 0,
                matchScore: parseFloat(cols[4]) || 0,
                matchedSkills: cols[5] ? cols[5].split("|").map(s => s.trim()).filter(Boolean) : [],
                missingSkills: cols[6] ? cols[6].split("|").map(s => s.trim()).filter(Boolean) : []
            };
        });

        renderTable(candidates);
    } catch (err) {
        alert("Run Main.java first or open via a local server to load ranked_report.csv.\n" + err.message);
    }
}

function renderTable(candidates) {
    const tbody = document.getElementById("resultsBody");
    tbody.innerHTML = "";

    if (candidates.length === 0) {
        tbody.innerHTML = `<tr><td colspan="7" class="empty-msg">No candidates matched.</td></tr>`;
        return;
    }

    candidates.forEach((c, index) => {
        const matchedHtml = c.matchedSkills.length
            ? c.matchedSkills.map(s => `<span class="badge matched">${s}</span>`).join(" ")
            : `<span style="color:#94a3b8;">None</span>`;

        const missingHtml = c.missingSkills.length
            ? c.missingSkills.map(s => `<span class="badge missing">${s}</span>`).join(" ")
            : `<span class="badge matched">All Matched!</span>`;

        const row = `
            <tr>
                <td><strong>#${index + 1}</strong></td>
                <td>${c.name}</td>
                <td>${c.education}</td>
                <td>${c.experience} yrs</td>
                <td><span class="score-pill">${c.matchScore.toFixed(1)}%</span></td>
                <td>${matchedHtml}</td>
                <td>${missingHtml}</td>
            </tr>
        `;
        tbody.insertAdjacentHTML("beforeend", row);
    });
}