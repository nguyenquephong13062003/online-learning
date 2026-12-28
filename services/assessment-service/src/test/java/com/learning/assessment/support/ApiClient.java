package com.learning.assessment.support;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

import com.learning.assessment.common.security.Role;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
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
  public record User(Role role, UUID id, String name) {

    public static User random(Role role) {
      UUID id = UUID.randomUUID();
      return new User(role, id, role + " " + id);
    }
  }

  private final MockMvc mockMvc;
  private final JsonMapper jsonMapper;

  public ApiClient(MockMvc mockMvc, JsonMapper jsonMapper) {
    this.mockMvc = mockMvc;
    this.jsonMapper = jsonMapper;
  }

  public ResultActions get(User user, String uri, Object... variables) throws Exception {
    return send(user, HttpMethod.GET, HttpHeaders.EMPTY, null, uri, variables);
  }

  public ResultActions post(User user, Object body, String uri, Object... variables)
      throws Exception {
    return send(user, HttpMethod.POST, HttpHeaders.EMPTY, body, uri, variables);
  }

  /** Posts with the key that lets the service recognise a repeated request. */
  public ResultActions postWithKey(
      User user, String idempotencyKey, Object body, String uri, Object... variables)
      throws Exception {
    var headers = new HttpHeaders();
    headers.set("Idempotency-Key", idempotencyKey);
    return send(user, HttpMethod.POST, headers, body, uri, variables);
  }

  public ResultActions put(User user, Object body, String uri, Object... variables)
      throws Exception {
    return send(user, HttpMethod.PUT, HttpHeaders.EMPTY, body, uri, variables);
  }

  public ResultActions delete(User user, String uri, Object... variables) throws Exception {
    return send(user, HttpMethod.DELETE, HttpHeaders.EMPTY, null, uri, variables);
  }

  /** Reads one value, for example the ID of a record that was just created. */
  public String read(ResultActions result, String pointer) throws Exception {
    return jsonMapper
        .readTree(result.andReturn().getResponse().getContentAsByteArray())
        .at(pointer)
        .asString();
  }

  public static RequestPostProcessor tokenOf(User user) {
    return jwt()
        .jwt(token -> token.subject(user.id().toString()).claim("name", user.name()))
        .authorities(new SimpleGrantedAuthority("ROLE_" + user.role()));
  }

  private ResultActions send(
      User user,
      HttpMethod method,
      HttpHeaders headers,
      Object body,
      String uri,
      Object... variables)
      throws Exception {
    var request =
        MockMvcRequestBuilders.request(method, uri, variables).headers(headers).with(tokenOf(user));
    if (body != null) {
      request
          .contentType(MediaType.APPLICATION_JSON)
          .content(body instanceof String json ? json : jsonMapper.writeValueAsString(body));
    }
    return mockMvc.perform(request);
  }
}
