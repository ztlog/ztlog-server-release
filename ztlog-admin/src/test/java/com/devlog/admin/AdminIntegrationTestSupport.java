package com.devlog.admin;

import com.devlog.core.common.enumulation.UserRole;
import com.devlog.core.common.enumulation.UserStatus;
import com.devlog.core.common.utils.TokenUtils;
import com.devlog.core.entity.user.User;
import com.devlog.core.repository.user.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * admin 서비스 통합 테스트 공통 설정.
 * <p>
 * local DB(localhost:3306/ztlog)에 붙어서 실행하며, 각 테스트는 {@link Transactional}로 롤백되므로 데이터가 남지 않는다.
 * <p>
 * 같은 트랜잭션 안에서 MyBatis는 같은 쿼리·파라미터 결과를 로컬 캐시에서 돌려주므로,
 * 한 테스트에서 같은 매퍼 조회를 두 번 호출해 변화를 비교하지 않는다.
 */
// S3Client 빈 생성에 키가 필요하므로, 환경변수(AWS_ACCESS_KEY/AWS_SECRET_KEY) 없이도 뜨도록 더미값 지정
@SpringBootTest(properties = {
        "aws.credentials.access-key=test-access-key",
        "aws.credentials.secret-key=test-secret-key"
})
@ActiveProfiles("local")
@Transactional
public abstract class AdminIntegrationTestSupport {

    @Autowired
    protected TokenUtils tokenUtils;

    @Autowired
    protected UserRepository userRepository;

    @Autowired
    protected PasswordEncoder passwordEncoder;

    @Autowired
    protected ObjectMapper objectMapper;

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    @Autowired
    protected EntityManager em;

    protected String uid;

    @BeforeEach
    void setUpUid() {
        // 기존 데이터와 겹치지 않도록 테스트마다 고유 접미사 사용
        uid = UUID.randomUUID().toString().substring(0, 8);
    }

    protected void flushAndClear() {
        em.flush();
        em.clear();
    }

    protected User saveUser(String userId, String rawPassword, UserStatus status) {
        User user = userRepository.save(User.created(userId, "name-" + uid, passwordEncoder.encode(rawPassword), UserRole.ADMIN.value(), status));
        flushAndClear();
        return user;
    }

    /** 해당 사용자로 로그인한 요청 (액세스 토큰을 Authorization 헤더에 넣음) */
    protected MockHttpServletRequest requestAs(String userId) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + tokenUtils.generateToken(userId).getAccessToken());
        return request;
    }
}
