package com.krikbuzz;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ContractTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;

    @Test
    void fanJourney() throws Exception {
        mvc.perform(get("/api/health")).andExpect(jsonPath("$.status").value("ok"));
        String body = mvc.perform(post("/api/auth/signup").contentType("application/json")
                        .content("{\"email\":\"a@b.com\",\"password\":\"secret123\",\"name\":\"A\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String bearer = "Bearer " + mapper.readTree(body).get("token").asText();

        String prediction = "{\"innings\":1,\"over\":1,\"bucket\":\"6-10\"}";
        mvc.perform(post("/api/matches/demo/predictions").header("Authorization", bearer)
                .contentType("application/json").content(prediction)).andExpect(status().isCreated());
        mvc.perform(post("/api/matches/demo/predictions").header("Authorization", bearer)
                .contentType("application/json").content(prediction)).andExpect(status().isConflict());
        mvc.perform(post("/api/matches/demo/simulate").header("Authorization", bearer))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/matches/demo/chat").header("Authorization", bearer)
                .contentType("application/json").content("{\"text\":\"you idiot\"}"))
                .andExpect(status().isUnprocessableEntity());
        mvc.perform(get("/api/matches/demo/balls?since=0")).andExpect(jsonPath("$.balls").isArray());
    }
}
