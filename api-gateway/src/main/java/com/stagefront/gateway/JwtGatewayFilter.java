package com.stagefront.gateway;
import com.stagefront.security.JwtUtil;import org.springframework.cloud.gateway.filter.GatewayFilter;import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;import org.springframework.http.HttpStatus;import org.springframework.stereotype.Component;
@Component public class JwtGatewayFilter extends AbstractGatewayFilterFactory<JwtGatewayFilter.Config>{
 public static class Config{}
 public JwtGatewayFilter(){super(Config.class);}
 @Override public GatewayFilter apply(Config config){return (exchange,chain)->{String path=exchange.getRequest().getURI().getPath();String method=exchange.getRequest().getMethod().name();
  boolean publicRoute=path.equals("/api/users/register")||path.equals("/api/users/login")||path.equals("/api/users/health")||path.equals("/api/events")&&method.equals("GET")||path.matches("/api/events/\\d+")&&method.equals("GET");
  if(publicRoute)return chain.filter(exchange);
  String auth=exchange.getRequest().getHeaders().getFirst("Authorization");String subject=auth!=null&&auth.startsWith("Bearer ")?JwtUtil.validateAndGetSubject(auth.substring(7)):null;
  if(subject==null){exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);return exchange.getResponse().setComplete();}
  return chain.filter(exchange);};}
}
