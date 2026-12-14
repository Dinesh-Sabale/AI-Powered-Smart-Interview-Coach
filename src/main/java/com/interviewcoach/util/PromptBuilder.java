package com.interviewcoach.util;

import org.springframework.stereotype.Component;

@Component
public class PromptBuilder {

    public String buildSystemPrompt() {
        return "You are a senior technical interviewer.";
    }

    public String buildUserPrompt(String resume, String jd) {
        return String.format(
                "Resume Text:\n%s\n\nJob Description:\n%s\n\n" +
                "Generate 12 interview questions.\n\n" +
                "Return JSON array matching this structure:\n" +
                "[\n" +
                "  {\n" +
                "    \"questionText\": \"\",\n" +
                "    \"category\": \"\",\n" +
                "    \"difficulty\": \"\"\n" +
                "  }\n" +
                "]\n" +
                "Ensure your output contains ONLY the JSON array without any markdown formatting blocks like ```json or trailing text.",
                resume, jd
        );
    }

    public String buildScoringSystemPrompt() {
        return "You are a senior software architect and technical interviewer.\n\n" +
               "Your ONLY responsibility is to evaluate technical correctness.\n\n" +
               "IMPORTANT RULES:\n" +
               "1. Technical correctness is worth 90% of the score.\n" +
               "2. Grammar, confidence, and writing quality are worth only 10%.\n" +
               "3. If the answer contains major factual errors, misconceptions, or invented concepts, score must not exceed 2/10.\n" +
               "4. If the answer is completely unrelated to the question, score must be 0/10.\n" +
               "5. If the answer uses technical buzzwords incorrectly, heavily penalize it.\n" +
               "6. Detect hallucinated explanations and false statements.\n" +
               "7. Compare the answer against industry-standard knowledge.\n" +
               "8. Be extremely strict.\n" +
               "9. Never reward confidence when the answer is wrong.\n" +
               "10. A wrong answer written professionally is still a wrong answer.";
    }

    public String buildScoringUserPrompt(String question, String answer) {
        return String.format(
                "Question:\n%s\n\n" +
                "Candidate Answer:\n%s\n\n" +
                "SCORING RUBRIC:\n" +
                "0:\n" +
                "Completely unrelated answer.\n\n" +
                "1-2:\n" +
                "Fundamentally incorrect.\n" +
                "Contains major misconceptions.\n\n" +
                "3-4:\n" +
                "Mostly incorrect.\n" +
                "Some terminology is correct.\n\n" +
                "5-6:\n" +
                "Partially correct.\n" +
                "Missing important concepts.\n\n" +
                "7-8:\n" +
                "Technically correct with minor gaps.\n\n" +
                "9:\n" +
                "Technically correct and well explained.\n\n" +
                "10:\n" +
                "Technically correct, complete, practical, and interview-ready.\n\n" +
                "Evaluate the answer and return a detailed response containing:\n" +
                "- score: 0 to 10 scale\n" +
                "- feedback: Overall evaluation details\n" +
                "- technicalAccuracy: Technical correctness analysis rating (0-10)\n" +
                "- communicationScore: How clearly and structurally the candidate spoke (0-10)\n" +
                "- confidenceScore: Apparent confidence level based on word flow (0-10)\n" +
                "- grammarScore: Sentence structure and grammar score (0-10)\n" +
                "- completeness: Rating on how well the candidate covered all facets of the prompt (0-10)\n" +
                "- technicalKeywordsUsed: List of correctly used technical keywords found in the answer\n" +
                "- missingConcepts: Core concepts they missed or failed to elaborate on\n" +
                "- improvementSuggestions: Concrete recommendations for better phrasing or depth\n\n" +
                "Return STRICT JSON ONLY matching this format:\n" +
                "{\n" +
                "  \"score\": 0,\n" +
                "  \"feedback\": \"\",\n" +
                "  \"technicalAccuracy\": 0,\n" +
                "  \"communicationScore\": 0,\n" +
                "  \"confidenceScore\": 0,\n" +
                "  \"grammarScore\": 0,\n" +
                "  \"completeness\": 0,\n" +
                "  \"technicalKeywordsUsed\": [\"\", \"\"],\n" +
                "  \"missingConcepts\": [\"\", \"\"],\n" +
                "  \"improvementSuggestions\": [\"\", \"\"]\n" +
                "}\n" +
                "Ensure your output contains ONLY the JSON object without any markdown formatting blocks like ```json or trailing text.",
                question, answer
        );
    }

    public String buildSkillGapUserPrompt(String resume, String jd) {
        return String.format(
                "Resume Text:\n%s\n\n" +
                "Job Description:\n%s\n\n" +
                "Perform a skill gap analysis by comparing the skills listed or implied in the Resume with the requirements in the Job Description.\n" +
                "Calculate a match percentage (0-100) based on how well the candidate's skills match the Job Description.\n" +
                "Identify missing skills and find appropriate learning resource URLs (documentation, free tutorials, or courses) for them.\n\n" +
                "Return JSON:\n" +
                "{\n" +
                "  \"matchPercentage\": 0,\n" +
                "  \"skillGaps\": [\n" +
                "    {\n" +
                "      \"skillName\": \"\",\n" +
                "      \"inResume\": false,\n" +
                "      \"inJd\": true,\n" +
                "      \"resourceUrl\": \"\"\n" +
                "    }\n" +
                "  ]\n" +
                "}\n" +
                "Ensure your output contains ONLY the JSON object without any markdown formatting blocks like ```json or trailing text.",
                resume, jd
        );
    }
}
