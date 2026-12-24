package io.novabank.loans.tools;

import io.novabank.loans.application.LoanApplicationService;
import io.novabank.loans.domain.LoanApplication;
import io.novabank.loans.repository.TelegramLinkRepository;
import java.util.List;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Service;

@Service
public class TelegramLoanTools {

    private final LoanApplicationService applications;
    private final TelegramLinkRepository links;

    public TelegramLoanTools(LoanApplicationService applications, TelegramLinkRepository links) {
        this.applications = applications;
        this.links = links;
    }

    @McpTool(description = "Link a Telegram user to the authenticated NovaBank client account using the short-lived, single-use code generated in the web portal. Call this before collecting a loan application.")
    String connectTelegramAccount(
            @McpToolParam(description = "One-time code from the web portal") String linkCode,
            @McpToolParam(description = "Telegram numeric user ID") long telegramUserId) {
        applications.linkTelegram(linkCode, telegramUserId, links);
        return "Compte Telegram associé à NovaBank.";
    }

    @McpTool(description = "Submit a confirmed loan application in Moroccan dirhams for a Telegram user already paired through the one-time portal code. Call only after explicit user confirmation.")
    String createTelegramLoanRequest(
            @McpToolParam(description = "Telegram numeric user ID") long telegramUserId,
            @McpToolParam(description = "Requested amount in Moroccan dirhams (MAD)") long amount,
            @McpToolParam(description = "Repayment duration in months") int durationMonths,
            @McpToolParam(description = "Must be true only after explicit confirmation") boolean confirmed) {
        if (!confirmed) {
            throw new IllegalArgumentException("Confirmation explicite requise");
        }
        var saved = applications.submitTelegram(telegramUserId, amount, durationMonths, links);
        return "Demande enregistrée : " + saved.getReference() + " (En attente).";
    }

    @McpTool(description = "List the current Telegram user's own loan applications. The account must be paired through an authenticated web portal session.")
    List<LoanApplication> listTelegramLoans(
            @McpToolParam(description = "Telegram numeric user ID") long telegramUserId) {
        return applications.telegramRequests(telegramUserId, links);
    }

    @McpTool(description = "Check whether a Telegram user is already paired with a NovaBank client account.")
    boolean hasTelegramLink(
            @McpToolParam(description = "Telegram numeric user ID") long telegramUserId) {
        return links.existsByTelegramUserId(telegramUserId);
    }
}
