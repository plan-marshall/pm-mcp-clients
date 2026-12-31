/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator;

import java.util.List;
import java.util.Objects;
import lombok.experimental.UtilityClass;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.decision.DecisionOption;
import de.planmarshall.api.decision.DecisionPart;
import de.planmarshall.api.decision.QuorumBand;
import de.planmarshall.api.decision.QuorumSupport;
import de.planmarshall.api.decision.QuorumVote;

/**
 * What the votes of a decision's part say: whether they are divided, and who speaks against the
 * recommendation ({@code 14-transcripts-decisions.adoc}).
 */
@UtilityClass
class DecisionVotes {

    /**
     * A voice against the recommendation.
     *
     * @param role   the role that voted
     * @param reason its reason
     */
    record Dissent(String role, String reason) {
    }

    /**
     * @param part the part the votes are about
     * @return whether the votes are split or reached no consensus
     */
    static boolean areDivided(DecisionPart part) {
        return dividedBand(part) != null;
    }

    /**
     * @param part the part the votes are about
     * @return whether the runtime names the votes as without a consensus
     */
    static boolean reachedNoConsensus(DecisionPart part) {
        return dividedBand(part) == QuorumBand.NO_CONSENSUS;
    }

    /**
     * @param option an option, or {@code null} where none is meant
     * @return whether more than half of the votes are for the option
     */
    static boolean hasMajority(@Nullable DecisionOption option) {
        var support = option == null ? null : option.quorumSupport();
        return support != null && support.votesCount() * 2 > support.totalVotes();
    }

    /**
     * @return the band of votes that are split or reached no consensus, as the runtime names it, or
     *         {@code null} for any other
     */
    private static @Nullable QuorumBand dividedBand(DecisionPart part) {
        // The band is the runtime's word for the whole part. Where an option has more than half of the
        // votes, its own band says it, whatever the others carry.
        var majority = part.options().stream().filter(DecisionVotes::hasMajority).toList();
        return (majority.isEmpty() ? part.options() : majority).stream()
                            .map(DecisionOption::quorumSupport)
                            .filter(Objects::nonNull)
                            .map(QuorumSupport::band)
                            .filter(band -> band == QuorumBand.SPLIT || band == QuorumBand.NO_CONSENSUS)
                            .findFirst().orElse(null);
    }

    /**
     * @param part           the part the votes are about
     * @param recommendedOpt its recommended option, or {@code null} where it has none
     * @return the voice against the recommendation, or {@code null} where there is none
     */
    static @Nullable Dissent dissentOf(DecisionPart part, @Nullable DecisionOption recommendedOpt) {
        if (recommendedOpt == null) {
            return null;
        }
        // The runtime's own dissent summary wins, whichever option carries it; the role is a vote
        // that disagrees with the recommendation, never an invented placeholder role.
        var summary = recommendedOpt.quorumSupport() != null
                            ? recommendedOpt.quorumSupport().dissentSummary() : null;
        var matched = summary != null ? dissentForSummary(part, recommendedOpt, summary) : null;
        var carried = matched != null ? matched : dissentFromAnotherOption(part, recommendedOpt);
        return carried != null ? carried : dissentFromVoteReason(part, recommendedOpt);
    }

    /**
     * The voter of a dissent summary: the disagreeing vote whose reason is the summary names it; only
     * when no disagreeing reason matches does the first disagreeing vote with a reason stand in. A
     * vote for the recommended option is never the voter, even when it carries the same reason.
     */
    private static @Nullable Dissent dissentForSummary(DecisionPart part, DecisionOption recommendedOpt,
                        String summary) {
        var matched = disagreeingVotes(part, recommendedOpt).stream()
                            .filter(vote -> vote.reason() != null && vote.reason().trim().equalsIgnoreCase(summary.trim()))
                            .map(vote -> new Dissent(vote.role(), summary))
                            .findFirst();
        if (matched.isPresent()) {
            return matched.get();
        }
        var fallback = dissentFromVoteReason(part, recommendedOpt);
        return fallback == null ? null : new Dissent(fallback.role(), summary);
    }

    private static @Nullable Dissent dissentFromAnotherOption(DecisionPart part, DecisionOption recommendedOpt) {
        return part.options().stream()
                            .filter(opt -> !opt.key().equalsIgnoreCase(recommendedOpt.key()))
                            .map(DecisionVotes::dissentFromOption)
                            .filter(Objects::nonNull)
                            .findFirst().orElse(null);
    }

    private static @Nullable Dissent dissentFromOption(DecisionOption option) {
        var support = option.quorumSupport();
        if (support == null) {
            return null;
        }
        var summary = support.dissentSummary();
        if (summary == null) {
            return null;
        }
        var role = firstVoteRole(support);
        return role == null ? null : new Dissent(role, summary);
    }

    private static @Nullable Dissent dissentFromVoteReason(DecisionPart part, DecisionOption recommendedOpt) {
        return disagreeingVotes(part, recommendedOpt).stream()
                            .filter(vote -> vote.reason() != null && !vote.reason().isBlank())
                            .findFirst()
                            .map(vote -> new Dissent(vote.role(), vote.reason()))
                            .orElse(null);
    }

    private static @Nullable String firstVoteRole(QuorumSupport support) {
        return support.votes().stream()
                            .filter(vote -> vote.reason() != null && !vote.reason().isBlank())
                            .map(QuorumVote::role)
                            .findFirst().orElse(null);
    }

    /** The votes attached to every option other than the recommended one: the votes against it. */
    private static List<QuorumVote> disagreeingVotes(DecisionPart part, DecisionOption recommendedOpt) {
        return part.options().stream()
                            .filter(opt -> !opt.key().equalsIgnoreCase(recommendedOpt.key()))
                            .map(DecisionOption::quorumSupport)
                            .filter(Objects::nonNull)
                            .flatMap(support -> support.votes().stream())
                            .toList();
    }
}
