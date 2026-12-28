package com.wzut.venue.security;

import com.wzut.venue.entity.SysRole;
import com.wzut.venue.entity.SysUser;
import com.wzut.venue.mapper.SysPermissionMapper;
import com.wzut.venue.mapper.SysRoleMapper;
import com.wzut.venue.mapper.SysUserMapper;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Objects;

/**
 * JWT 认证过滤器。每个请求执行一次：
 * 1) 解析 Authorization: Bearer xxx；
 * 2) 校验签名与过期时间；
 * 3) 校验用户是否存在、是否被禁用、令牌版本号（token_version）是否一致——退出登录后 token_version+1，旧令牌立即失效；
 * 4) 从数据库实时加载该用户的角色与权限，写入 SecurityContext 的 authorities。
 * 因为第 4 步不做缓存，管理员改完角色权限后，该角色用户的下一次请求即按新权限校验。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysPermissionMapper permissionMapper;

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (StringUtils.hasText(header) && header.startsWith("Bearer ")) {
            String token = header.substring(7).trim();
            try {
                Claims claims = jwtUtil.parseToken(token);
                Long userId = Long.valueOf(claims.getSubject());
                Integer tokenVersion = claims.get("ver", Integer.class);
                SysUser user = userMapper.selectById(userId);
                if (user != null
                        && Integer.valueOf(1).equals(user.getStatus())
                        && Objects.equals(user.getTokenVersion(), tokenVersion)) {
                    List<String> permissions = permissionMapper.selectPermCodesByUserId(userId);
                    List<String> roleCodes = roleMapper.selectRolesByUserId(userId)
                            .stream().map(SysRole::getCode).toList();
                    LoginUser loginUser = new LoginUser(userId, user.getUsername(), user.getNickname(),
                            roleCodes, permissions);
                    List<SimpleGrantedAuthority> authorities = permissions.stream()
                            .map(SimpleGrantedAuthority::new).toList();
                    UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(loginUser, null, authorities);
                    authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                }
            } catch (Exception e) {
                // 令牌非法、过期、版本号不匹配：清空上下文，后续由 EntryPoint 返回 401
                SecurityContextHolder.clearContext();
                log.debug("JWT 校验未通过: {}", e.getMessage());
            }
        }
        filterChain.doFilter(request, response);
    }
}
