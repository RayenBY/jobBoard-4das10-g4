package com.esprit.awd.gamification.config;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Communication synchrone securisee : quand MS5 appelle un autre service avec OpenFeign (ex. MS2),
 * il transmet le jeton recu avec la requete d'origine (en-tete Authorization).
 */
@Component
public class FeignAuthInterceptor implements RequestInterceptor {

    static final String AUTHORIZATION = "Authorization";

    @Override
    public void apply(RequestTemplate template) {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (attributes instanceof ServletRequestAttributes servletAttributes) {
            HttpServletRequest request = servletAttributes.getRequest();
            String token = request.getHeader(AUTHORIZATION);
            if (token != null && !token.isBlank()) {
                template.header(AUTHORIZATION, token);
            }
        }
    }
}
