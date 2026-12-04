package com.javaboard.support;

import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * The pages of an interactive {@link FakeSocialServer} (dev only): the provider's "who signs in" form, and for Apple
 * the page that posts the answer back to the site (as Apple's form_post does). Every value is HTML-escaped.
 */
final class InteractivePage {

    private static final Map<String, String> LABELS = Map.of("naver", "네이버", "kakao", "카카오", "google", "구글", "apple", "애플");

    private InteractivePage() {
    }

    static String signIn(String provider, Map<String, String> request) {
        var label = LABELS.getOrDefault(provider, provider);
        // Kakao's user ids are numbers; the others are strings.
        var id = (provider.equals("kakao") ? "" : provider + "-dev-") + ThreadLocalRandom.current().nextInt(100000, 1000000);
        var hidden = new StringBuilder();
        for (var name : new String[] {"state", "redirect_uri", "nonce", "response_mode"}) {
            if (request.get(name) != null) {
                hidden.append(hidden(name, request.get(name)));
            }
        }
        return page("개발용 가짜 " + label + " 로그인", """
                <p class="warn">개발 서버 전용 가짜 SNS입니다. 실제 %s 계정이 아니며, 입력한 사람으로 그대로 로그인됩니다.</p>
                <form method="post">
                  %s
                  <label>SNS 사용자 ID <input name="id" value="%s" required></label>
                  <label>이메일 (비우면 이메일 없이) <input name="email" type="email" value="%s"></label>
                  <label>닉네임 (비우면 닉네임 없이) <input name="nickname" value="%s"></label>
                  <button type="submit">동의하고 계속</button>
                </form>
                <form method="post">%s<input type="hidden" name="id" value=""><button type="submit" class="cancel">취소</button></form>
                """.formatted(escape(label), hidden, escape(id), escape(id.replace("-dev-", ".") + "@example.com"),
                escape(label + "회원" + id.substring(id.length() - 3)), hidden));
    }

    /** Apple's answer: a form posting code (or error) and state back to the site's callback. */
    static String formPost(String redirectUri, Map<String, String> answer) {
        var fields = new StringBuilder();
        answer.forEach((name, value) -> fields.append(hidden(name, value)));
        return page("애플 응답 보내기", """
                <p>애플은 결과를 사이트로 POST합니다. 아래 버튼으로 보냅니다.</p>
                <form method="post" action="%s">%s<button type="submit">사이트로 돌아가기</button></form>
                """.formatted(escape(redirectUri), fields));
    }

    private static String page(String title, String body) {
        return """
                <!doctype html>
                <html lang="ko"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
                <title>%s</title>
                <style>
                  body{font-family:system-ui,sans-serif;max-width:26rem;margin:2rem auto;padding:0 1rem;color:#0f172a}
                  .warn{background:#fef3c7;color:#92400e;padding:.75rem;border-radius:.5rem;font-size:.875rem}
                  label{display:block;margin:.75rem 0;font-size:.875rem}
                  input{display:block;width:100%%;box-sizing:border-box;padding:.5rem;margin-top:.25rem;border:1px solid #cbd5e1;border-radius:.375rem}
                  button{width:100%%;padding:.75rem;margin-top:.5rem;border:0;border-radius:.375rem;background:#4f46e5;color:#fff;font-size:1rem}
                  button.cancel{background:#e2e8f0;color:#334155}
                </style></head>
                <body><h1>%s</h1>%s</body></html>
                """.formatted(escape(title), escape(title), body);
    }

    private static String hidden(String name, String value) {
        return "<input type=\"hidden\" name=\"" + escape(name) + "\" value=\"" + escape(value) + "\">";
    }

    private static String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
