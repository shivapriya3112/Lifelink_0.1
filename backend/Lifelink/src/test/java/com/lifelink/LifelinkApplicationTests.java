package com.lifelink;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:lifelinktest;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "lifelink.admin.email=admin@test.local",
        "lifelink.admin.password=AdminPass123"})
class LifelinkApplicationTests {

    @Autowired MockMvc mvc;

    private void register(String email, String extra) throws Exception {
        mvc.perform(post("/api/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"fullName\":\"Test User\",\"email\":\"" + email + "\",\"password\":\"Password123\",\"consent\":true" + extra + "}"))
                .andExpect(status().isCreated());
    }

    private MockHttpSession login(String email, String password) throws Exception {
        MvcResult r = mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk()).andReturn();
        return (MockHttpSession) r.getRequest().getSession(false);
    }

    @Test
    void duplicateEmailAndWeakPasswordAreRejected() throws Exception {
        register("dup@test.local", "");
        mvc.perform(post("/api/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"fullName\":\"X\",\"email\":\"dup@test.local\",\"password\":\"Password123\",\"consent\":true}"))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"fullName\":\"X\",\"email\":\"weak@test.local\",\"password\":\"short\",\"consent\":true}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void clientCannotChooseAdminRole() throws Exception {
        register("sneaky@test.local", ",\"role\":\"ADMIN\"");
        MockHttpSession s = login("sneaky@test.local", "Password123");
        mvc.perform(get("/api/auth/me").session(s)).andExpect(status().isOk()).andExpect(jsonPath("$.role").value("MEMBER"));
        mvc.perform(get("/api/admin/stats").session(s)).andExpect(status().isForbidden());
    }

    @Test
    void protectedEndpointsNeedLogin() throws Exception {
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/requests/my")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/donors/search")).andExpect(status().isOk());
    }

    @Test
    void requestApprovalFlowNotifiesRequester() throws Exception {
        register("flow@test.local", "");
        MockHttpSession member = login("flow@test.local", "Password123");
        MvcResult created = mvc.perform(post("/api/requests").session(member).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"bloodGroup\":\"O+\",\"unitsRequired\":2,\"urgency\":\"URGENT\",\"hospitalName\":\"City Hospital\","
                        + "\"hospitalCity\":\"Hyderabad\",\"contactNumber\":\"9876543210\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("PENDING")).andReturn();
        Number id = JsonPath.read(created.getResponse().getContentAsString(), "$.id");

        MockHttpSession admin = login("admin@test.local", "AdminPass123");
        mvc.perform(put("/api/admin/requests/" + id + "/reject").session(admin).with(csrf()))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/admin/requests/" + id + "/approve").session(admin).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"remark\":\"Verified\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("APPROVED"));
        mvc.perform(put("/api/admin/requests/" + id + "/approve").session(admin).with(csrf()))
                .andExpect(status().isConflict());

        mvc.perform(get("/api/notifications/me").session(member))
                .andExpect(status().isOk()).andExpect(content().string(containsString("APPROVED")));
    }
}
