package com.learning.user.support;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

import com.learning.user.common.security.Role;
import java.util.UUID;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tools.jackson.databind.json.JsonMapper;

/** Sends requests as a given person. */
public class ApiClient {

  /** Somebody with one role, the way Keycloak describes them in a token. */
  public record User(Role role, UUID id, String name, String email) {

    public static User random(Role role) {
      UUID id = UUID.randomUUID();
      return new User(role, id, role + " " + id, id + "@example.com");
    }
  }

  private final MockMvc mockMvc;
  private final JsonMapper jsonMapper;

  public ApiClient(MockMvc mockMvc, JsonMapper jsonMapper) {
    this.mockMvc = mockMvc;
    this.jsonMapper = jsonMapper;
  }

  public ResultActions get(User user, String uri, Object... variables) throws Exception {
    return send(user, HttpMethod.GET, null, uri, variables);
  }

  public ResultActions post(User user, Object body, String uri, Object... variables)
      throws Exception {
    return send(user, HttpMethod.POST, body, uri, variables);
  }

  public ResultActions put(User user, Object body, String uri, Object... variables)
      throws Exception {
    return send(user, HttpMethod.PUT, body, uri, variables);
  }

  public ResultActions delete(User user, String uri, Object... variables) throws Exception {
    return send(user, HttpMethod.DELETE, null, uri, variables);
  }

  /** Reads one value, for example the ID of a record that was just created. */
  public String read(ResultActions result, String pointer) throws Exception {
    return jsonMapper
        .readTree(result.andReturn().getResponse().getContentAsByteArray())
        .at(pointer)
        .asString();
  }

  /** Calls the API with a real access token instead of a simulated one. */
  public ResultActions getWithToken(String accessToken, String uri) throws Exception {
    return mockMvc.perform(
        MockMvcRequestBuilders.get(uri).header("Authorization", "Bearer " + accessToken));
  }

  public static RequestPostProcessor tokenOf(User user) {
    return jwt()
        .jwt(token ->
            token
                .subject(user.id().toString())
                .claim("name", user.name())
                .claim("email", user.email()))
        .authorities(new SimpleGrantedAuthority("ROLE_" + user.role()));
  }

  private ResultActions send(
      User user, HttpMethod method, Object body, String uri, Object... variables) throws Exception {
    var request = MockMvcRequestBuilders.request(method, uri, variables).with(tokenOf(user));
    if (body != null) {
      request
          .contentType(MediaType.APPLICATION_JSON)
          .content(body instanceof String json ? json : jsonMapper.writeValueAsString(body));
    }
    return mockMvc.perform(request);
  }
}
