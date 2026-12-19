package oit.is.team5.pokergame.controller;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import oit.is.team5.pokergame.model.UserInfoMapper;

// アプリ本体はSpring Securityを使っていないため、HomeControllerTestと同じくフィルタを外す。
@WebMvcTest(LoginController.class)
@AutoConfigureMockMvc(addFilters = false)
class LoginControllerTest {

  @Autowired
  MockMvc mockMvc;

  @MockitoBean
  UserInfoMapper userInfoMapper;

  // AC1
  @Test
  void ログイン画面を開くとユーザー名入力欄とログインボタンが表示される() throws Exception {
    mockMvc.perform(get("/login"))
        .andExpect(status().isOk())
        .andExpect(view().name("login"))
        .andExpect(content().string(containsString("name=\"username\"")))
        .andExpect(content().string(containsString("type=\"submit\"")));
  }

  // AC1
  @Test
  void テスト用の4人のユーザー名でログインすると対戦席一覧へ遷移する() throws Exception {
    for (String username : new String[] { "akari", "bob", "chris", "dana" }) {
      when(userInfoMapper.countByUsername(username)).thenReturn(1);

      mockMvc.perform(post("/login").param("username", username))
          .andExpect(status().is3xxRedirection())
          .andExpect(redirectedUrl("/tables"))
          .andExpect(request().sessionAttribute("username", username));
    }
  }

  // AC2
  @Test
  void ログアウトするとセッションを破棄してログイン画面にメッセージを表示する() throws Exception {
    MockHttpSession session = new MockHttpSession();
    session.setAttribute("username", "akari");

    mockMvc.perform(get("/logout").session(session))
        .andExpect(status().isOk())
        .andExpect(view().name("login"))
        .andExpect(content().string(containsString("ログアウトしました")));

    assertTrue(session.isInvalid());
  }

  // 既存の未登録ユーザー処理の回帰確認
  @Test
  void 未登録のユーザー名でログインするとエラーメッセージが表示される() throws Exception {
    when(userInfoMapper.countByUsername("nobody")).thenReturn(0);

    mockMvc.perform(post("/login").param("username", "nobody"))
        .andExpect(status().isOk())
        .andExpect(view().name("login"))
        .andExpect(content().string(containsString("そのユーザー名は登録されていません")))
        .andExpect(request().sessionAttributeDoesNotExist("username"));
  }

}
