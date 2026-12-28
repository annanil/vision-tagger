package com.cs5004.visiontagger.controller;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class BadInputTest {

    @Test
    void loginWithoutPasswordIsABadRequest() throws Exception {
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new AuthController(null, null, null)).build();

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"alice\"}"))
                .andExpect(status().isBadRequest());
    }
}
