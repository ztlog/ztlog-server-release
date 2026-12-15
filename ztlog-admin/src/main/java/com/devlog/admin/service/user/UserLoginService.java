package com.devlog.admin.service.user;

import com.devlog.admin.service.user.dto.response.UserDetailDto;
import com.devlog.core.common.enumulation.ResponseCode;
import com.devlog.core.config.exception.DataNotFoundException;
import com.devlog.core.repository.user.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Collections;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserLoginService implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String userId) throws UsernameNotFoundException {
        return userRepository.findOptionalByUserId(userId)
                .map(user -> new UserDetailDto(user, Collections.singleton(new SimpleGrantedAuthority(user.getGrant()))))
                .orElseThrow(() -> new DataNotFoundException(ResponseCode.NOT_FOUND_USER));
    }
}
