package com.tshh.classCore.assessment.ai;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.http.HttpMethod.POST;

class OpenAiCompatibleQuestionAiClientTest {
    @Test
    void sendsChatCompletionRequestToConfiguredOpenAiCompatibleEndpoint() {
        RestClient.Builder builder = RestClient.builder()
                .baseUrl("https://ai.example/v1")
                .defaultHeader("Authorization", "Bearer test-key");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        QuestionAiClient client = new OpenAiCompatibleQuestionAiClient(builder.build(), "question-model");
        server.expect(requestTo("https://ai.example/v1/chat/completions"))
                .andExpect(method(POST))
                .andExpect(header("Authorization", "Bearer test-key"))
                .andExpect(content().json("{\"model\":\"question-model\",\"messages\":["
                        + "{\"role\":\"system\",\"content\":\"Use the course syllabus.\"},"
                        + "{\"role\":\"user\",\"content\":\"Suggest questions.\"}]}"))
                .andRespond(withSuccess(
                        "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":\"Question set ready.\"}}]}",
                        MediaType.APPLICATION_JSON));

        assertEquals("Question set ready.", client.complete("Use the course syllabus.", "Suggest questions."));
        server.verify();
    }
}
