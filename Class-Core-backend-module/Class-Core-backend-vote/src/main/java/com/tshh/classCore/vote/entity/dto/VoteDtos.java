package com.tshh.classCore.vote.entity.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class VoteDtos {
    private VoteDtos() {}

    public record Id(String id) {}
    public record Option(String id, String content) {}
    public record VoteInput(String title,
                            String selectionMode,
                            List<Option> options,
                            LocalDateTime startsAt,
                            LocalDateTime endsAt) {}
    public record Vote(String id,
                       String courseId,
                       String title,
                       String selectionMode,
                       List<Option> options,
                       LocalDateTime startsAt,
                       LocalDateTime endsAt,
                       String status) {}
    public record Ballot(List<String> optionIds) {}
    public record OptionResult(String optionId, Long count, BigDecimal percentage) {}
    public record VoteResult(Long totalVoters, List<OptionResult> options, List<String> myOptionIds) {}

}
