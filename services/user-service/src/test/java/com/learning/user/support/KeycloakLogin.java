package com.learning.user.support;

import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;

/** Logs in the way Postman does and returns what Keycloak answers. */
public class KeycloakLogin {

  public record Answer(HttpStatusCode status, Map<String, Object> body) {

    public String accessToken() {
      return (String) body.get("access_token");
    }

    public String error() {
      return (String) body.get("error_description");
    }
  }

  private final RestClient restClient;

  public KeycloakLogin(
      @Value("${spring.security.oauth2.client.provider.keycloak.token-uri}") String tokenUri) {
    restClient = RestClient.create(tokenUri);
  }

  public Answer asDemoUser(String email) {
    return as(email, TestcontainersConfig.DEMO_PASSWORD);
  }

  public Answer as(String email, String password) {
    var form = new LinkedMultiValueMap<String, String>();
    form.add("grant_type", "password");
    form.add("client_id", "learning-postman");
    form.add("scope", "openid");
    form.add("username", email);
    form.add("password", password);
    return restClient
        .post()
        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
        .body(form)
        .exchange((request, response) ->
            new Answer(response.getStatusCode(), response.bodyTo(Map.class)));
  }
}
