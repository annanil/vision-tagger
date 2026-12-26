package com.cs5004.visiontagger.controller;

import com.cs5004.visiontagger.model.ImageRecord;
import com.cs5004.visiontagger.repository.ImageRepository;
import com.cs5004.visiontagger.repository.ShareLinkRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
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

    @Test
    void shareWithWrongTypesIsABadRequest() throws Exception {
        ImageRepository images = mock(ImageRepository.class);
        ShareLinkRepository links = mock(ShareLinkRepository.class);
        when(images.findById("img")).thenReturn(Optional.of(new ImageRecord("alice", "key", "hash", null)));
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new ShareController(links, images, null, null)).build();

        for (String body : new String[]{"{\"expiresInHours\":\"5\"}", "{\"accessCode\":1234}"}) {
            mvc.perform(post("/api/images/img/share")
                            .principal(new UsernamePasswordAuthenticationToken("alice", null, List.of()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(links);
    }
}
