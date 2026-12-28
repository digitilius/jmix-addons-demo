// Copyright 2026 Digitilius and contributors
// SPDX-License-Identifier: Apache-2.0

package io.jmix.petclinic.addons;

import io.jmix.petclinic.entity.visit.Visit;
import java.time.format.DateTimeFormatter;
import online.digitilius.llmconnection.LlmConnectionException;
import online.digitilius.llmconnection.runtime.LlmChatResult;
import online.digitilius.llmconnection.service.LlmConnectionService;
import org.springframework.stereotype.Service;

/**
 * Generates concise veterinary visit summaries and owner follow-up notes using {@code digitilius-llm-connection}.
 */
@Service("petclinic_VisitSummaryLlmService")
public class VisitSummaryLlmService {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private static final String SYSTEM_PROMPT = """
            You are a helpful veterinary clinic assistant in Jmix Petclinic.
            Write a concise, clear, friendly 3-4 sentence visit summary and care reminder
            suitable for sending as a notification to the assigned nurse or pet owner.
            Keep it plain text without markdown headings.
            """;

    private final LlmConnectionService llmConnectionService;

    public VisitSummaryLlmService(LlmConnectionService llmConnectionService) {
        this.llmConnectionService = llmConnectionService;
    }

    public SummaryResult generateSummary(Visit visit) {
        String prompt = buildPrompt(visit);
        try {
            LlmChatResult result = llmConnectionService.chatWithResult(SYSTEM_PROMPT, prompt);
            return SummaryResult.success(result.content(), result.model(), result.connectionCode());
        } catch (LlmConnectionException ex) {
            return SummaryResult.unavailable(
                    "No active default CHAT LLM connection is configured yet (or the provider call failed: "
                            + ex.getMessage() + "). Configure one under Digitilius Add-ons -> LLM Connections.");
        }
    }

    public String buildPrompt(Visit visit) {
        String petName = visit.getPet() != null && visit.getPet().getName() != null
                ? visit.getPet().getName() : "Unknown pet";
        String petType = visit.getPet() != null && visit.getPet().getType() != null
                ? visit.getPet().getType().getName() : "Pet";
        String owner = visit.getPet() != null && visit.getPet().getOwner() != null
                ? visit.getPet().getOwner().getFullName() : "N/A";
        String nurse = visit.getAssignedNurse() != null
                ? visit.getAssignedNurse().getDisplayName() : "Unassigned";
        String start = visit.getVisitStart() != null ? FORMATTER.format(visit.getVisitStart()) : "TBD";
        String type = visit.getType() != null ? visit.getType().name() : "REGULAR_CHECKUP";
        String status = visit.getTreatmentStatus() != null ? visit.getTreatmentStatus().name() : "UPCOMING";
        String notes = visit.getDescription() != null && !visit.getDescription().isBlank()
                ? visit.getDescription() : "Routine clinic visit";

        return "Summarize this Petclinic visit:\n"
                + "- Pet: " + petName + " (" + petType + ")\n"
                + "- Owner: " + owner + "\n"
                + "- Assigned nurse: " + nurse + "\n"
                + "- Visit time: " + start + "\n"
                + "- Type: " + type + ", Status: " + status + "\n"
                + "- Notes: " + notes;
    }

    public record SummaryResult(boolean ok, String text, String model, String connectionCode, String errorMessage) {

        public static SummaryResult success(String text, String model, String connectionCode) {
            return new SummaryResult(true, text, model, connectionCode, null);
        }

        public static SummaryResult unavailable(String errorMessage) {
            return new SummaryResult(false, null, null, null, errorMessage);
        }
    }
}
