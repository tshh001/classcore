package com.tshh.classCore;

import cn.dev33.satoken.util.SaResult;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tshh.auth.entity.dto.UserDto;
import com.tshh.auth.entity.vo.CaptchaVO;
import com.tshh.classCore.assessment.entity.dto.AssessmentDtos.QuestionInput;
import com.tshh.classCore.course.controller.CourseController;
import com.tshh.classCore.course.entity.Course;
import com.tshh.classCore.course.entity.dto.CourseDtos.Id;
import com.tshh.classCore.course.service.CourseService;
import com.tshh.classCore.notification.entity.dto.NotificationDtos.Notification;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class RecordDtoTest {
    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    @Test
    void courseRequestBindsAndReturnsExistingJsonFields() throws Exception {
        CourseService service = mock(CourseService.class);
        when(service.create(any(Course.class))).thenReturn(SaResult.data(new Id("c1")));
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new CourseController(service)).build();
        Course request = new Course();
        request.setName("Java");
        request.setSemester("2026");
        request.setDepartmentId("d1");
        request.setCategoryId("c2");
        request.setAssessmentMethod("exam");

        mvc.perform(post("/courses").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Java\",\"semester\":\"2026\",\"departmentId\":\"d1\","
                                + "\"categoryId\":\"c2\",\"assessmentMethod\":\"exam\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value("c1"));

        verify(service).create(request);
    }

    @Test
    void nestedRequestAndLoginDtosDeserialize() throws Exception {
        QuestionInput question = objectMapper.readValue(
                "{\"courseId\":\"c1\",\"type\":\"single\",\"stem\":\"Q\","
                        + "\"options\":[{\"id\":\"a\",\"content\":\"A\"}],"
                        + "\"answer\":[\"a\"],\"analysis\":\"why\",\"knowledgePointIds\":[\"k1\"]}",
                QuestionInput.class);
        UserDto user = objectMapper.readValue(
                "{\"account\":\"student\",\"password\":\"secret\",\"captchaKey\":\"k\",\"captchaCode\":\"1\"}",
                UserDto.class);

        assertEquals("a", question.options().get(0).id());
        assertEquals("k1", question.knowledgePointIds().get(0));
        assertEquals("student", user.account());
        assertEquals("k", user.captchaKey());
    }

    @Test
    void responseRecordsRetainBooleanAndCaptchaFieldNames() {
        Notification notification = new Notification(
                "n1", "INFO", "title", "content", "/target", true, LocalDateTime.of(2026, 1, 2, 3, 4));
        JsonNode json = objectMapper.valueToTree(notification);
        JsonNode captcha = objectMapper.valueToTree(new CaptchaVO("image", "key"));

        assertTrue(json.get("read").asBoolean());
        assertEquals("n1", json.get("id").asText());
        assertEquals("image", captcha.get("captchaImg").asText());
        assertEquals("key", captcha.get("captchaKey").asText());
    }
}
