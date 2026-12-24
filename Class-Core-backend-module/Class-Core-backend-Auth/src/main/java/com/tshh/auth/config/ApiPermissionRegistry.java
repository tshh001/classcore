package com.tshh.auth.config;

import org.springframework.util.AntPathMatcher;

import java.util.List;

public final class ApiPermissionRegistry {
    public static final String UNMAPPED_PERMISSION = "__unmapped_api__";

    private static final AntPathMatcher PATH_MATCHER = new AntPathMatcher();
    private static final List<Rule> RULES = List.of(
            rule("GET", "/courses", "course.read"),
            rule("POST", "/courses", "course.create"),
            rule("GET", "/courses/{courseId}", "course.read"),
            rule("PUT", "/courses/{courseId}", "course.manage"),
            rule("POST", "/courses/{courseId}/submit-review", "course.review"),
            rule("POST", "/courses/{courseId}/archive", "course.archive"),
            rule("POST", "/courses/{courseId}/restore", "course.manage"),
            rule("PUT", "/courses/{courseId}/join-code", "course.manage"),
            rule("POST", "/course-join-applications", "course.join"),
            rule("GET", "/course-join-applications/mine", "course.applications.mine"),
            rule("DELETE", "/course-join-applications/{applicationId}", "course.applications.mine"),
            rule("GET", "/courses/{courseId}/join-applications", "course.applications.manage"),
            rule("POST", "/courses/{courseId}/join-applications/{applicationId}/review", "course.members.manage"),
            rule("GET", "/courses/{courseId}/members", "course.members.read"),
            rule("POST", "/courses/{courseId}/members/import", "course.members.manage"),
            rule("DELETE", "/courses/{courseId}/members/me", "course.applications.mine"),
            rule("DELETE", "/courses/{courseId}/members/{userId}", "course.members.manage"),

            rule("GET", "/courses/{courseId}/knowledge-points", "question-bank.read"),
            rule("POST", "/courses/{courseId}/knowledge-points", "question-bank.manage"),
            rule("PUT", "/knowledge-points/{pointId}", "question-bank.manage"),
            rule("DELETE", "/knowledge-points/{pointId}", "question-bank.manage"),
            rule("GET", "/questions", "question-bank.read"),
            rule("POST", "/questions", "question-bank.manage"),
            rule("GET", "/questions/{questionId}", "question-bank.read"),
            rule("PUT", "/questions/{questionId}", "question-bank.manage"),
            rule("DELETE", "/questions/{questionId}", "question-bank.manage"),
            rule("POST", "/questions/{questionId}/submit-share-review", "question-bank.manage"),
            rule("GET", "/papers", "assessment.manage"),
            rule("POST", "/papers", "assessment.manage"),
            rule("GET", "/papers/{paperId}", "assessment.manage"),
            rule("PUT", "/papers/{paperId}", "assessment.manage"),
            rule("DELETE", "/papers/{paperId}", "assessment.manage"),
            rule("GET", "/courses/{courseId}/quizzes", "assessment.read"),
            rule("POST", "/courses/{courseId}/quizzes", "assessment.manage"),
            rule("GET", "/quizzes/{quizId}", "assessment.read"),
            rule("PUT", "/quizzes/{quizId}", "assessment.manage"),
            rule("PUT", "/quizzes/{quizId}/late-submission", "assessment.manage"),
            rule("POST", "/quizzes/{quizId}/publish", "assessment.manage"),
            rule("POST", "/quizzes/{quizId}/end", "assessment.manage"),
            rule("POST", "/quizzes/{quizId}/attempts", "assessment.take"),
            rule("GET", "/quiz-attempts/{attemptId}", "assessment.take"),
            rule("PUT", "/quiz-attempts/{attemptId}/answers", "assessment.take"),
            rule("POST", "/quiz-attempts/{attemptId}/submit", "assessment.take"),
            rule("GET", "/quizzes/{quizId}/attempts", "assessment.manage"),
            rule("GET", "/teacher/quiz-attempts/{attemptId}", "assessment.manage"),
            rule("PUT", "/teacher/quiz-attempts/{attemptId}/grades", "assessment.grade"),
            rule("POST", "/admin/grade-corrections", "admin.users.manage"),
            rule("GET", "/admin/grade-corrections", "admin.users.read"),
            rule("GET", "/admin/grade-corrections/eligible-attempts", "admin.users.read"),
            rule("GET", "/teacher/grade-corrections", "assessment.grade"),
            rule("GET", "/teacher/grade-corrections/{requestId}", "assessment.grade"),
            rule("GET", "/grade-corrections/{requestId}/items", "assessment.grade"),
            rule("PUT", "/teacher/grade-corrections/{requestId}", "assessment.grade"),
            rule("POST", "/quizzes/{quizId}/publish-results", "assessment.manage"),
            rule("GET", "/quizzes/{quizId}/results/mine", "assessment.take"),
            rule("GET", "/courses/{courseId}/wrong-questions/mine", "assessment.take"),
            rule("GET", "/courses/{courseId}/wrong-questions/mine/filters", "assessment.take"),

            rule("GET", "/courses/{courseId}/discussions", "discussion.read"),
            rule("POST", "/courses/{courseId}/discussions", "discussion.manage"),
            rule("GET", "/discussions/{discussionId}", "discussion.read"),
            rule("PUT", "/discussions/{discussionId}", "discussion.manage"),
            rule("POST", "/discussions/{discussionId}/publish", "discussion.manage"),
            rule("POST", "/discussions/{discussionId}/close", "discussion.manage"),
            rule("PUT", "/discussions/{discussionId}/pin", "discussion.manage"),
            rule("DELETE", "/discussions/{discussionId}", "discussion.manage"),
            rule("GET", "/discussions/{discussionId}/posts", "discussion.read"),
            rule("POST", "/discussions/{discussionId}/posts", "discussion.participate"),
            rule("PUT", "/discussion-posts/{postId}/like", "discussion.participate"),
            rule("PUT", "/discussion-posts/{postId}/pin", "discussion.moderate"),
            rule("GET", "/discussions/{discussionId}/report", "discussion.moderate"),
            rule("POST", "/content-reports", "discussion.participate"),

            rule("GET", "/courses/{courseId}/votes", "vote.read"),
            rule("POST", "/courses/{courseId}/votes", "vote.manage"),
            rule("POST", "/votes/{voteId}/publish", "vote.manage"),
            rule("POST", "/votes/{voteId}/close", "vote.manage"),
            rule("GET", "/votes/{voteId}", "vote.read"),
            rule("GET", "/votes/{voteId}/ballots/mine", "vote.read"),
            rule("POST", "/votes/{voteId}/ballots", "vote.participate"),
            rule("GET", "/votes/{voteId}/results", "vote.read"),

            rule("GET", "/courses/{courseId}/materials", "material.read"),
            rule("POST", "/courses/{courseId}/materials", "material.manage"),
            rule("PUT", "/materials/{materialId}", "material.manage"),
            rule("PUT", "/materials/{materialId}/file", "material.manage"),
            rule("DELETE", "/materials/{materialId}", "material.manage"),
            rule("GET", "/materials/{materialId}/download", "material.download"),
            rule("GET", "/materials/{materialId}/preview", "material.preview"),

            rule("GET", "/notifications", "notification.read"),
            rule("PUT", "/notifications/{notificationId}/read", "notification.read"),
            rule("PUT", "/notifications/read-all", "notification.read"),
            rule("GET", "/heartbeat", "notification.read"),
            rule("GET", "/announcements", "notification.read"),
            rule("POST", "/courses/{courseId}/notifications", "notification.manage"),
            rule("POST", "/feedback", "feedback.submit"),
            rule("GET", "/feedback/mine", "feedback.submit"),

            rule("POST", "/ai/answer", "ai.use"),
            rule("POST", "/ai/courses/{courseId}/questions/generate", "ai.teach"),
            rule("GET", "/ai/question-generation-tasks/{taskId}", "ai.teach"),
            rule("POST", "/ai/quizzes/{quizId}/answer", "ai.use"),
            rule("POST", "/ai/courses/{courseId}/weaknesses", "ai.use"),

            rule("GET", "/quizzes/{quizId}/statistics", "statistics.read"),
            rule("GET", "/courses/{courseId}/statistics", "statistics.read"),
            rule("GET", "/courses/{courseId}/learning-records/mine", "statistics.self")
    );

    private static final List<String> PROTECTED_ROOTS = List.of(
            "/courses", "/course-join-applications", "/knowledge-points", "/questions", "/papers",
            "/quizzes", "/quiz-attempts", "/teacher/quiz-attempts", "/discussions", "/discussion-posts",
            "/content-reports", "/votes", "/materials", "/notifications", "/heartbeat", "/announcements",
            "/feedback", "/ai", "/admin/grade-corrections", "/teacher/grade-corrections",
            "/grade-corrections"
    );

    private ApiPermissionRegistry() {
    }

    public static String permissionFor(String method, String path) {
        String normalizedPath = path != null && path.length() > 1 && path.endsWith("/")
                ? path.substring(0, path.length() - 1) : path;
        if (method == null || normalizedPath == null || "OPTIONS".equalsIgnoreCase(method)) {
            return null;
        }
        for (Rule rule : RULES) {
            if (rule.method().equalsIgnoreCase(method)
                    && PATH_MATCHER.match(rule.path(), normalizedPath)) {
                return rule.permission();
            }
        }
        return PROTECTED_ROOTS.stream().anyMatch(root ->
                normalizedPath.equals(root) || normalizedPath.startsWith(root + "/"))
                ? UNMAPPED_PERMISSION : null;
    }

    private static Rule rule(String method, String path, String permission) {
        return new Rule(method, path, permission);
    }

    private record Rule(String method, String path, String permission) {
    }
}
