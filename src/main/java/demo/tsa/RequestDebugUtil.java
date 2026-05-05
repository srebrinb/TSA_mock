/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package demo.tsa;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Collections;

public class RequestDebugUtil {

    public static String dump(HttpServletRequest request) {
        StringBuilder sb = new StringBuilder();

        sb.append("=== HttpServletRequest ===\n");
        sb.append("Method          : ").append(request.getMethod()).append("\n");
        sb.append("RequestURI      : ").append(request.getRequestURI()).append("\n");
        sb.append("RequestURL      : ").append(request.getRequestURL()).append("\n");
        sb.append("ContextPath     : ").append(request.getContextPath()).append("\n");
        sb.append("ServletPath     : ").append(request.getServletPath()).append("\n");
        sb.append("PathInfo        : ").append(request.getPathInfo()).append("\n");
        sb.append("QueryString     : ").append(request.getQueryString()).append("\n");
        sb.append("Protocol        : ").append(request.getProtocol()).append("\n");
        sb.append("Scheme          : ").append(request.getScheme()).append("\n");
        sb.append("ServerName      : ").append(request.getServerName()).append("\n");
        sb.append("ServerPort      : ").append(request.getServerPort()).append("\n");
        sb.append("RemoteAddr      : ").append(request.getRemoteAddr()).append("\n");
        sb.append("RemoteHost      : ").append(request.getRemoteHost()).append("\n");
        sb.append("RemotePort      : ").append(request.getRemotePort()).append("\n");
        sb.append("RemoteUser      : ").append(request.getRemoteUser()).append("\n");
        sb.append("AuthType        : ").append(request.getAuthType()).append("\n");
        sb.append("ContentType     : ").append(request.getContentType()).append("\n");
        sb.append("ContentLength   : ").append(request.getContentLengthLong()).append("\n");
        sb.append("CharacterEncoding: ").append(request.getCharacterEncoding()).append("\n");
        sb.append("Locale          : ").append(request.getLocale()).append("\n");
        sb.append("\n");

        sb.append("--- Headers ---\n");
        for (String headerName : Collections.list(request.getHeaderNames())) {
            for (String value : Collections.list(request.getHeaders(headerName))) {
                sb.append(headerName).append(": ").append(value).append("\n");
            }
        }

        sb.append("\n--- Parameters ---\n");
        request.getParameterMap().forEach((key, values) -> {
            sb.append(key).append(" = ");
            if (values == null) {
                sb.append("null");
            } else {
                sb.append(String.join(", ", values));
            }
            sb.append("\n");
        });

        sb.append("==========================\n");
        return sb.toString();
    }
}