package com.javaboard.security;

import com.javaboard.domain.member.MemberStatus;
import com.javaboard.domain.security.AdminUser;
import com.javaboard.repository.member.UserRepository;
import com.javaboard.repository.security.AdminUserRepository;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class DatabaseUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;
    private final AdminUserRepository adminUserRepository;

    public DatabaseUserDetailsService(UserRepository userRepository, AdminUserRepository adminUserRepository) {
        this.userRepository = userRepository;
        this.adminUserRepository = adminUserRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) {
        var user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        boolean enabled = MemberStatus.ACTIVE.name().equals(user.getStatus());
        List<GrantedAuthority> authorities = new ArrayList<>();
        authorities.add(new SimpleGrantedAuthority("ROLE_USER"));
        AdminUser admin = enabled ? adminUserRepository.findByUser_Id(user.getId())
                .filter(candidate -> Boolean.TRUE.equals(candidate.getIsActive()))
                .orElse(null) : null;
        if (admin != null && !"USER".equals(admin.getAdminRole())) {
            authorities.add(new SimpleGrantedAuthority("ROLE_" + admin.getAdminRole()));
        }
        return new DatabaseUserPrincipal(user.getId(), admin != null ? admin.getId() : null,
                user.getUsername(), user.getPasswordHash(), enabled, authorities);
    }
}
