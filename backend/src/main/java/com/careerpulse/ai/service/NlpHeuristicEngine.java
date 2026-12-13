package com.careerpulse.ai.service;

import com.careerpulse.ai.dto.AiDtos.*;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Deterministic Java NLP & Skill-Taxonomy engine.
 * Provides reliable resume parsing, keyword extraction, and grounded resume enhancement
 * both standalone and as an automatic fallback when external LLM APIs are unavailable.
 */
@Component
public class NlpHeuristicEngine {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}");
    private static final Pattern PHONE_PATTERN = Pattern.compile("(?:\\+?\\d{1,3}[\\s.-]?)?(?:\\(?\\d{3}\\)?[\\s.-]?)?\\d{3}[\\s.-]?\\d{4}");

    private static final Set<String> STOP_WORDS = Set.of(
            "the", "and", "for", "with", "that", "this", "from", "your", "you", "are", "was", "were", "will",
            "have", "has", "had", "our", "their", "they", "them", "about", "into", "over", "under", "using",
            "used", "use", "work", "working", "team", "teams", "role", "ability", "strong", "good", "excellent",
            "years", "year", "experience", "including", "such", "well", "must", "should", "preferred", "required",
            "plus", "etc", "who", "what", "when", "where", "which", "while", "also", "more", "most", "other",
            "join", "looking", "seeking", "candidate", "responsibilities", "requirements", "qualifications",
            "benefits", "salary", "company", "business", "solutions", "within", "across", "build", "building"
    );

    public static final Map<String, String> TECHNICAL_SKILLS = new LinkedHashMap<>();
    static {
        List<String> catalog = List.of(
                "Java", "Spring Boot", "Spring Security", "Spring Data JPA", "Spring MVC", "Hibernate",
                "Python", "Django", "FastAPI", "Flask", "Node.js", "Express.js", "NestJS",
                "C#", ".NET", "ASP.NET", "Go", "Golang", "Rust", "C++", "Kotlin", "Scala",
                "REST APIs", "RESTful", "GraphQL", "gRPC", "Microservices", "System Design",
                "SQL", "MySQL", "PostgreSQL", "Oracle", "SQL Server", "SQLite", "MongoDB", "Redis", "Elasticsearch",
                "Flyway", "Liquibase", "Kafka", "RabbitMQ",
                "React", "React.js", "Angular", "Vue.js", "Next.js", "JavaScript", "TypeScript",
                "HTML5", "CSS3", "Tailwind CSS", "Bootstrap", "Redux", "Axios", "Vite", "Webpack",
                "Docker", "Kubernetes", "Terraform", "Ansible", "AWS", "Azure", "Google Cloud", "GCP",
                "CI/CD", "Jenkins", "GitHub Actions", "GitLab CI", "Linux", "Nginx",
                "Git", "GitHub", "Maven", "Gradle", "npm",
                "JUnit", "Mockito", "Selenium", "Cypress", "Playwright", "Jest", "Postman", "Swagger", "OpenAPI",
                "Machine Learning", "Deep Learning", "NLP", "TensorFlow", "PyTorch", "Scikit-learn", "Pandas", "NumPy",
                "OpenAI", "LangChain", "LLM", "Data Structures", "Algorithms", "OOP", "JWT", "OAuth2"
        );
        for (String skill : catalog) {
            TECHNICAL_SKILLS.put(skill.toLowerCase(Locale.ROOT), skill);
        }
    }

    public static final List<String> SOFT_SKILLS = List.of(
            "Communication", "Leadership", "Problem Solving", "Teamwork", "Collaboration",
            "Agile", "Scrum", "Time Management", "Critical Thinking", "Mentoring", "Stakeholder Management"
    );

    public ParsedResumeResult parseResumeText(String rawText) {
        String text = rawText == null ? "" : rawText.replace("\r\n", "\n");
        String[] lines = text.split("\n");

        String email = findFirstMatch(EMAIL_PATTERN, text);
        String phone = findFirstMatch(PHONE_PATTERN, text);
        String candidateName = extractCandidateName(lines, email);
        String location = extractLocation(lines);

        Map<String, List<String>> sections = splitIntoSections(lines);
        String summary = String.join(" ", sections.getOrDefault("summary", List.of())).trim();
        if (summary.isBlank()) {
            summary = extractFallbackSummary(lines, candidateName);
        }

        List<String> techSkills = extractKnownSkills(text);
        List<String> softSkills = extractSoftSkills(text);
        List<ParsedEducation> education = parseEducationSection(sections.getOrDefault("education", List.of()));
        List<ParsedExperience> experience = parseExperienceSection(sections.getOrDefault("experience", List.of()));
        List<ParsedProject> projects = parseProjectSection(sections.getOrDefault("projects", List.of()));
        List<String> certifications = parseCertificationSection(sections.getOrDefault("certifications", List.of()));
        List<String> roles = inferRoles(text, techSkills);

        return new ParsedResumeResult(
                candidateName,
                email,
                phone,
                location,
                summary,
                techSkills,
                softSkills,
                education,
                experience,
                projects,
                certifications,
                roles,
                "HEURISTIC_NLP",
                calculateExtractionConfidence(candidateName, email, techSkills, experience, education)
        );
    }

    public List<String> extractKnownSkills(String text) {
        if (text == null || text.isBlank()) return List.of();
        String lower = " " + text.toLowerCase(Locale.ROOT) + " ";
        Set<String> found = new LinkedHashSet<>();

        for (Map.Entry<String, String> entry : TECHNICAL_SKILLS.entrySet()) {
            String key = entry.getKey();
            if (containsToken(lower, key)) {
                found.add(canonicalizeSkill(entry.getValue()));
            }
        }
        return new ArrayList<>(found);
    }

    public List<String> extractSoftSkills(String text) {
        if (text == null || text.isBlank()) return List.of();
        String lower = text.toLowerCase(Locale.ROOT);
        List<String> found = new ArrayList<>();
        for (String skill : SOFT_SKILLS) {
            if (lower.contains(skill.toLowerCase(Locale.ROOT))) {
                found.add(skill);
            }
        }
        return found;
    }

    public List<String> extractImportantKeywords(String text, int maxKeywords) {
        if (text == null || text.isBlank()) return List.of();
        Set<String> keywords = new LinkedHashSet<>(extractKnownSkills(text));

        String cleaned = text.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9+#.\\s-]", " ");
        String[] tokens = cleaned.split("\\s+");
        Map<String, Integer> freq = new HashMap<>();
        for (String token : tokens) {
            if (token.length() < 3 || STOP_WORDS.contains(token) || token.matches("\\d+")) continue;
            freq.merge(token, 1, Integer::sum);
        }

        freq.entrySet().stream()
                .sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))
                .limit(maxKeywords)
                .map(Map.Entry::getKey)
                .forEach(keywords::add);

        return keywords.stream().limit(maxKeywords).toList();
    }

    public ImproveResumeResponse improveGrounded(ImproveResumeRequest req) {
        String action = req.getActionType().toUpperCase(Locale.ROOT);
        String source = req.getSourceText().trim();
        List<String> jdKeywords = req.getTargetJobDescription() != null
                ? extractKnownSkills(req.getTargetJobDescription())
                : List.of();

        List<String> presentSkills = new ArrayList<>(extractKnownSkills(source));
        if (req.getCandidateSkills() != null) {
            for (String s : req.getCandidateSkills()) {
                if (s != null && !s.isBlank() && !presentSkills.contains(s)) {
                    presentSkills.add(s);
                }
            }
        }

        List<String> keywordsToWeave = jdKeywords.stream()
                .filter(k -> presentSkills.stream().anyMatch(p -> p.equalsIgnoreCase(k)))
                .toList();

        List<String> grammarNotes = auditReadability(source);
        List<String> bullets = new ArrayList<>();
        String improvedText;

        switch (action) {
            case "SUMMARY" -> {
                String roleHint = req.getTargetJobTitle() != null && !req.getTargetJobTitle().isBlank()
                        ? req.getTargetJobTitle().trim()
                        : "Software Engineering";
                String topSkills = presentSkills.isEmpty()
                        ? "modern software development"
                        : String.join(", ", presentSkills.stream().limit(6).toList());
                improvedText = "Results-oriented " + roleHint + " professional with hands-on experience in " + topSkills + ". "
                        + refineSentences(source)
                        + " Focused on delivering reliable, maintainable, and scalable solutions aligned with organizational goals.";
            }
            case "CAREER_OBJECTIVE" -> {
                String roleHint = req.getTargetJobTitle() != null && !req.getTargetJobTitle().isBlank()
                        ? req.getTargetJobTitle().trim()
                        : "Software Developer";
                String topSkills = presentSkills.isEmpty()
                        ? "software engineering and problem-solving"
                        : String.join(", ", presentSkills.stream().limit(5).toList());
                improvedText = "Seeking a challenging " + roleHint + " role where I can apply my verified strengths in "
                        + topSkills + " to build high-impact products, collaborate effectively across engineering teams, and continuously grow technical excellence.";
            }
            case "EXPERIENCE_BULLETS" -> {
                bullets = transformIntoActionBullets(source);
                improvedText = String.join("\n", bullets);
            }
            case "PROJECT_DESCRIPTION" -> {
                bullets = transformIntoActionBullets(source);
                improvedText = "Project Overview: " + refineSentences(source) + "\n\nKey Contributions:\n" + String.join("\n", bullets);
            }
            case "KEYWORD_OPTIMIZE" -> {
                improvedText = refineSentences(source);
                if (!keywordsToWeave.isEmpty()) {
                    improvedText += "\n\n[Verified Matching Technologies Highlighted]: " + String.join(", ", keywordsToWeave);
                }
            }
            case "GRAMMAR_AUDIT" -> {
                improvedText = refineSentences(source);
            }
            default -> improvedText = refineSentences(source);
        }

        return new ImproveResumeResponse(
                action,
                improvedText,
                bullets,
                keywordsToWeave,
                grammarNotes,
                "Generated using verified facts from your input only. Review all edits carefully; replace any [placeholder] metrics with your actual measured outcomes.",
                "HEURISTIC_NLP",
                true
        );
    }

    private List<String> transformIntoActionBullets(String source) {
        String[] rawLines = source.split("\\n|(?<=\\.)\\s+");
        String[] verbs = {"Engineered", "Implemented", "Optimized", "Designed", "Delivered", "Collaborated on"};
        List<String> bullets = new ArrayList<>();
        int idx = 0;
        for (String line : rawLines) {
            String clean = line.replaceAll("^[•\\-*\\d.)\\s]+", "").trim();
            if (clean.length() < 8) continue;
            String normalized = clean.substring(0, 1).toUpperCase(Locale.ROOT) + clean.substring(1);
            if (!startsWithStrongVerb(normalized)) {
                String verb = verbs[idx % verbs.length];
                normalized = verb + " " + Character.toLowerCase(normalized.charAt(0)) + normalized.substring(1);
            }
            if (!normalized.endsWith(".")) normalized += ".";
            bullets.add("• " + normalized);
            idx++;
        }
        if (bullets.isEmpty()) {
            bullets.add("• Delivered core technical contributions as described: " + source);
        }
        return bullets;
    }

    private boolean startsWithStrongVerb(String s) {
        String lower = s.toLowerCase(Locale.ROOT);
        List<String> strong = List.of("architected", "built", "created", "designed", "developed", "engineered",
                "implemented", "improved", "led", "managed", "migrated", "optimized", "reduced", "streamlined", "delivered");
        return strong.stream().anyMatch(v -> lower.startsWith(v + " "));
    }

    private List<String> auditReadability(String source) {
        List<String> notes = new ArrayList<>();
        if (source.toLowerCase(Locale.ROOT).contains("responsible for") || source.toLowerCase(Locale.ROOT).contains("worked on")) {
            notes.add("Replace passive phrases like 'responsible for' or 'worked on' with strong action verbs (e.g., 'Engineered', 'Implemented', 'Optimized').");
        }
        if (!source.matches(".*\\d+.*")) {
            notes.add("Consider adding verifiable metrics where accurate (e.g., latency reduction %, user scale, or test coverage) — never invent numbers.");
        }
        if (source.length() < 60) {
            notes.add("Text is quite brief; expanding on scope, tools used, and concrete outcomes can improve ATS keyword density.");
        }
        if (source.length() > 900) {
            notes.add("Paragraph is long; splitting into 3-5 concise bullet points improves recruiter and ATS readability.");
        }
        if (notes.isEmpty()) {
            notes.add("Clarity and sentence structure look strong and concise.");
        }
        return notes;
    }

    private String refineSentences(String input) {
        String normalized = input.replaceAll("\\s+", " ").trim();
        normalized = normalized.replaceAll("(?i)\\bresponsible for\\b", "led");
        normalized = normalized.replaceAll("(?i)\\bworked on\\b", "contributed to");
        if (!normalized.isEmpty()) {
            normalized = Character.toUpperCase(normalized.charAt(0)) + normalized.substring(1);
            if (!normalized.endsWith(".")) normalized += ".";
        }
        return normalized;
    }

    private String canonicalizeSkill(String raw) {
        return switch (raw.toLowerCase(Locale.ROOT)) {
            case "react.js" -> "React";
            case "golang" -> "Go";
            case "restful" -> "REST APIs";
            case "gcp" -> "Google Cloud";
            default -> raw;
        };
    }

    private boolean containsToken(String paddedLowerText, String token) {
        if (token.equals("c++") || token.equals("c#") || token.equals(".net") || token.equals("ci/cd")) {
            return paddedLowerText.contains(token);
        }
        String regex = "(?<![a-z0-9])" + Pattern.quote(token) + "(?![a-z0-9])";
        return Pattern.compile(regex).matcher(paddedLowerText).find();
    }

    private String findFirstMatch(Pattern pattern, String text) {
        Matcher matcher = pattern.matcher(text);
        return matcher.find() ? matcher.group().trim() : null;
    }

    private String extractCandidateName(String[] lines, String email) {
        for (int i = 0; i < Math.min(lines.length, 6); i++) {
            String line = lines[i].trim();
            if (line.isBlank()) continue;
            if (email != null && line.contains(email)) continue;
            if (line.matches(".*\\d{4,}.*") || line.toLowerCase(Locale.ROOT).contains("resume") || line.toLowerCase(Locale.ROOT).contains("curriculum")) {
                continue;
            }
            if (line.split("\\s+").length >= 2 && line.split("\\s+").length <= 4 && line.length() <= 60) {
                return line;
            }
        }
        return null;
    }

    private String extractLocation(String[] lines) {
        for (int i = 0; i < Math.min(lines.length, 10); i++) {
            String line = lines[i].trim();
            if (line.matches(".*[A-Za-z]+,\\s*[A-Z]{2}.*") || line.toLowerCase(Locale.ROOT).contains("india")
                    || line.toLowerCase(Locale.ROOT).contains("remote") || line.toLowerCase(Locale.ROOT).contains("usa")) {
                if (line.length() <= 80 && !line.contains("@")) {
                    return line;
                }
            }
        }
        return null;
    }

    private Map<String, List<String>> splitIntoSections(String[] lines) {
        Map<String, List<String>> sections = new LinkedHashMap<>();
        String current = "header";
        for (String raw : lines) {
            String line = raw.trim();
            if (line.isBlank()) continue;
            String lower = line.toLowerCase(Locale.ROOT).replaceAll("[:\\-]", "").trim();
            if (isHeader(lower, "summary", "profile", "objective", "about me")) {
                current = "summary";
                continue;
            } else if (isHeader(lower, "experience", "work experience", "employment", "professional experience")) {
                current = "experience";
                continue;
            } else if (isHeader(lower, "education", "academic background", "qualifications")) {
                current = "education";
                continue;
            } else if (isHeader(lower, "projects", "key projects", "personal projects")) {
                current = "projects";
                continue;
            } else if (isHeader(lower, "certifications", "certificates", "licenses")) {
                current = "certifications";
                continue;
            } else if (isHeader(lower, "skills", "technical skills", "core competencies")) {
                current = "skills";
                continue;
            }
            sections.computeIfAbsent(current, k -> new ArrayList<>()).add(line);
        }
        return sections;
    }

    private boolean isHeader(String normalizedLine, String... candidates) {
        if (normalizedLine.length() > 40) return false;
        for (String c : candidates) {
            if (normalizedLine.equals(c)) return true;
        }
        return false;
    }

    private String extractFallbackSummary(String[] lines, String candidateName) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(lines.length, 12); i++) {
            String l = lines[i].trim();
            if (l.isBlank() || l.equals(candidateName) || l.contains("@")) continue;
            if (l.length() > 35) {
                sb.append(l).append(" ");
                if (sb.length() > 280) break;
            }
        }
        return sb.toString().trim();
    }

    private List<ParsedEducation> parseEducationSection(List<String> lines) {
        List<ParsedEducation> list = new ArrayList<>();
        for (String line : lines) {
            if (line.toLowerCase(Locale.ROOT).matches(".*(bachelor|master|b\\.tech|m\\.tech|b\\.sc|m\\.sc|b\\.e|mba|phd|university|college|institute).*")) {
                list.add(new ParsedEducation(line, "Degree / Qualification", null, null, null));
            }
        }
        return list.stream().limit(5).toList();
    }

    private List<ParsedExperience> parseExperienceSection(List<String> lines) {
        List<ParsedExperience> list = new ArrayList<>();
        if (lines.isEmpty()) return list;
        StringBuilder currentDesc = new StringBuilder();
        String currentTitle = null;
        for (String line : lines) {
            if (!line.startsWith("•") && !line.startsWith("-") && line.length() < 90 && (line.contains("|") || line.contains(" - ") || line.matches(".*\\d{4}.*"))) {
                if (currentTitle != null) {
                    list.add(new ParsedExperience("Employer", currentTitle, "", currentDesc.toString().trim()));
                    currentDesc.setLength(0);
                }
                currentTitle = line;
            } else {
                currentDesc.append(line).append(" ");
            }
        }
        if (currentTitle != null || currentDesc.length() > 0) {
            list.add(new ParsedExperience("Employer", currentTitle != null ? currentTitle : "Experience Entry", "", currentDesc.toString().trim()));
        }
        return list.stream().limit(6).toList();
    }

    private List<ParsedProject> parseProjectSection(List<String> lines) {
        List<ParsedProject> list = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (!line.startsWith("•") && !line.startsWith("-") && line.length() < 100) {
                String desc = (i + 1 < lines.size()) ? lines.get(i + 1) : "";
                list.add(new ParsedProject(line, String.join(", ", extractKnownSkills(line + " " + desc)), desc));
            }
        }
        return list.stream().limit(5).toList();
    }

    private List<String> parseCertificationSection(List<String> lines) {
        return lines.stream().map(s -> s.replaceAll("^[•\\-*\\s]+", "").trim())
                .filter(s -> s.length() > 4).limit(8).toList();
    }

    private List<String> inferRoles(String text, List<String> skills) {
        Set<String> roles = new LinkedHashSet<>();
        String lower = text.toLowerCase(Locale.ROOT);
        if (skills.contains("Java") || skills.contains("Spring Boot") || lower.contains("java")) roles.add("Java Developer");
        if (skills.contains("Spring Boot") || skills.contains("Microservices") || skills.contains("REST APIs")) roles.add("Backend Developer");
        if (skills.contains("React") && (skills.contains("Java") || skills.contains("Node.js") || skills.contains("Spring Boot"))) roles.add("Full-Stack Developer");
        if (skills.contains("Python") || skills.contains("Django") || skills.contains("FastAPI")) roles.add("Python Developer");
        if (skills.contains("Machine Learning") || skills.contains("NLP")) roles.add("AI / ML Engineer");
        if (skills.contains("Docker") || skills.contains("Kubernetes") || skills.contains("AWS")) roles.add("Cloud / DevOps Engineer");
        if (roles.isEmpty()) roles.add("Software Engineer");
        return new ArrayList<>(roles);
    }

    private int calculateExtractionConfidence(String name, String email, List<String> skills,
                                              List<ParsedExperience> exp, List<ParsedEducation> edu) {
        int score = 45;
        if (name != null) score += 10;
        if (email != null) score += 15;
        if (!skills.isEmpty()) score += 15;
        if (!exp.isEmpty()) score += 10;
        if (!edu.isEmpty()) score += 5;
        return Math.min(95, score);
    }
}
