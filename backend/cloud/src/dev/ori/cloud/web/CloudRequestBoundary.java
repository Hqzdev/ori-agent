// Применяет общие проверки входящего HTTP-запроса облака. Используется контроллерами, которым
// требуется дополнительная проверка границы запроса.

package dev.ori.cloud.web;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.*;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** No request bodies or credentials are logged. Bound even chunked JSON before deserialization. */
@Component
public final class CloudRequestBoundary extends OncePerRequestFilter {
  // Обрабатывает `doFilterInternal` с данными `request`, `response`.
  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain chain)
      throws ServletException, IOException {
    response.setHeader("Cache-Control", "no-store");
    response.setHeader("X-Content-Type-Options", "nosniff");
    final int limit = 1_048_576;
    if (request.getContentLengthLong() > limit) {
      tooLarge(response);
      return;
    }
    byte[] body = request.getInputStream().readNBytes(limit + 1);
    if (body.length > limit) {
      tooLarge(response);
      return;
    }
    chain.doFilter(
        new HttpServletRequestWrapper(request) {
          // Возвращает результат операции `getInputStream`.
          @Override
          public ServletInputStream getInputStream() {
            var input = new ByteArrayInputStream(body);
            return new ServletInputStream() {
              // Читает результат операции `read`.
              public int read() {
                return input.read();
              }

              // Читает байты.
              public int read(byte[] bytes, int offset, int length) {
                return input.read(bytes, offset, length);
              }

              // Проверяет условие `isFinished`.
              public boolean isFinished() {
                return input.available() == 0;
              }

              // Проверяет условие `isReady`.
              public boolean isReady() {
                return true;
              }

              // Задаёт данные для `setReadListener` с учётом `listener`.
              public void setReadListener(ReadListener listener) {
                throw new IllegalStateException("Asynchronous request body reading is not enabled");
              }
            };
          }

          // Возвращает результат операции `getReader`.
          @Override
          public BufferedReader getReader() {
            return new BufferedReader(
                new InputStreamReader(getInputStream(), java.nio.charset.StandardCharsets.UTF_8));
          }

          // Возвращает результат операции `getContentLength`.
          @Override
          public int getContentLength() {
            return body.length;
          }

          // Возвращает результат операции `getContentLengthLong`.
          @Override
          public long getContentLengthLong() {
            return body.length;
          }
        },
        response);
  }

  // Обрабатывает `tooLarge` с данными `response`.
  private void tooLarge(HttpServletResponse response) throws IOException {
    response.setStatus(413);
    response.setContentType("application/json");
    response.getWriter().write("{\"code\":\"request_too_large\"}");
  }
}
