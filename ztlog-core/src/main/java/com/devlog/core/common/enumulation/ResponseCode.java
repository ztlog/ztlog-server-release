package com.devlog.core.common.enumulation;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ResponseCode {

    /**
     *
     * Success Result Code
     *
     */

    // 200
    OK_SUCCESS(200, "성공입니다."),
    REFRESH_TOKEN_SUCCESS(200, "토큰 갱신 성공입니다."),

    // 201
    CREATED_SUCCESS(201, "생성 성공입니다."),


    /**
     *
     * Error Result Code
     *
     */

    // 400 Bad Request
    INVALID_DATA_ERROR(400, "유효하지 않은 정보입니다."),
    INVALID_REQUIRED_DATA(400, "필수 정보가 부족합니다."),
    INVALID_PASSWORD_LENGTH(400, "비밀번호 길이는 9 ~ 15 사이입니다."),
    INVALID_PASSWORD_CHAR(400, "비밀번호는 대문자, 소문자, 숫자, 특수문자가 포함되어야 합니다."),
    INVALID_DATE_FORMAT(400, "요청 날짜 형식이 잘못되었습니다."),
    INVALID_PAGE_NUMBER(400, "페이지 번호는 1 이상이어야 합니다."),
    INVALID_PARAMETER_TYPE(400, "요청 값의 형식이 올바르지 않습니다."),
    INVALID_SEARCH_TYPE(400, "지원하지 않는 검색 유형입니다."),
    INVALID_REQUIRED_TITLE(400, "제목은 필수입니다."),
    INVALID_REQUIRED_BODY(400, "본문은 필수입니다."),
    INVALID_REQUIRED_CATEGORY(400, "카테고리 번호는 필수입니다."),
    INVALID_REQUIRED_RESTORE_CATEGORY(400, "게시물의 카테고리가 삭제되어 복구할 카테고리를 지정해야 합니다."),
    INVALID_REQUIRED_TAGS(400, "태그 목록은 필수입니다."),
    INVALID_REQUIRED_DRAFT_NO(400, "초안 번호는 필수입니다."),
    INVALID_DUPLICATE_EDIT_DRAFT(400, "이미 수정 중인 초안이 있습니다."),
    INVALID_CURRENT_PASSWORD(400, "현재 비밀번호가 일치하지 않습니다."),
    INVALID_SAME_PASSWORD(400, "새 비밀번호가 현재 비밀번호와 같습니다."),
    INVALID_SELF_GRANT_CHANGE(400, "본인의 권한은 변경할 수 없습니다. 다른 계정에서 변경해야 합니다."),
    INVALID_EMPTY_FILE(400, "파일이 비어있습니다."),

    // 401 UnAuthorized
    UNAUTHORIZED_USER_GRANT(401, "권한이 없습니다."),
    UNAUTHORIZED_INVALID_TOKEN(401, "유효하지 않은 토큰입니다."),
    UNAUTHORIZED_EXPIRED_TOKEN(401, "토큰이 만료되었습니다. 다시 로그인 해주세요."),

    // 403 Forbidden
    FORBIDDEN(403, "접근 권한이 없습니다."),
    FORBIDDEN_FILE_TYPE(403, "허용되지 않은 파일 형식입니다."),
    FORBIDDEN_FILE_NAME(403, "허용되지 않은 파일 이름입니다."),

    // 404 Not Found
    NOT_FOUND_DATA(404, "조회된 정보가 없습니다."),
    NOT_FOUND_DELETE_DATA(404, "삭제할 정보가 없습니다."),
    NOT_FOUND_MATCH_PASSWORD(404, "비밀번호가 일치하지 않습니다."),
    NOT_FOUND_CONTENT(404, "삭제되었거나 존재하지 않는 게시물입니다."),
    NOT_FOUND_DELETED_CONTENT(404, "휴지통에 없는 게시물입니다."),
    NOT_FOUND_CATEGORY(404, "삭제되었거나 존재하지 않는 카테고리입니다."),
    NOT_FOUND_TAG(404, "삭제되었거나 존재하지 않는 태그입니다."),
    NOT_FOUND_USER(404, "사용자 정보를 찾을 수 없습니다."),
    NOT_FOUND_PENDING_USER(404, "승인 대기 중인 사용자가 아닙니다."),
    NOT_FOUND_API(404, "요청한 주소를 찾을 수 없습니다."),
    NOT_FOUND_UPPER_CATEGORY(404, "상위 카테고리를 찾을 수 없습니다."),
    NOT_FOUND_DRAFT(404, "삭제되었거나 존재하지 않는 초안입니다."),
    NOT_FOUND_COMMENT(404, "해당 게시물의 댓글 정보를 찾을 수 없습니다."),
    NOT_FOUND_STATS(404, "통계 정보가 없습니다."),
    NOT_FOUND_NOTI(404, "삭제되었거나 존재하지 않는 알림입니다."),
    NOT_FOUND_LOGIN_USER(404, "아이디 또는 비밀번호가 일치하지 않습니다."),
    NOT_FOUND_APPROVED_USER(404, "승인 대기 중인 계정입니다. 관리자에게 문의하세요."),

    // 405 Method Not Allowed
    METHOD_NOT_ALLOWED_ERROR(405, "지원하지 않는 메소드 입니다."),

    // 406 Not Acceptable
    NOT_ACCEPTABLE_ERROR(406, "Not Acceptable"),

    // 409 Conflict
    CONFLICT_DATA_ERROR(409, "중복된 정보입니다."),
    CONFLICT_USER_ERROR(409, "이미 해당 계정으로 회원가입하셨습니다."),
    CONFLICT_USERNAME(409, "이미 사용 중인 사용자명입니다."),
    CONFLICT_LOGIN_ERROR(409, "이미 로그인 중인 유저입니다."),
    CONFLICT_REQUEST_ERROR(409, "처리중인 요청입니다."),
    CONFLICT_CATEGORY_HAS_CHILDREN(409, "하위 카테고리가 존재하여 삭제할 수 없습니다."),
    CONFLICT_CATEGORY_IN_USE(409, "해당 카테고리를 사용하는 게시물이 있어 삭제할 수 없습니다."),
    CONFLICT_CATEGORY_IN_TRASH(409, "휴지통에 해당 카테고리의 게시물이 있어 삭제할 수 없습니다."),
    CONFLICT_UPPER_CATEGORY_NOT_IN_USE(409, "사용 안 함 카테고리 아래에는 사용 중인 카테고리를 둘 수 없습니다."),
    CONFLICT_TAG_NAME(409, "이미 존재하는 태그입니다."),

    // 413 Payload Too Large
    PAYLOAD_TOO_LARGE_ERROR(413, "파일 크기가 너무 큽니다. 최대 10MB까지 업로드 가능합니다."),

    // 415 Unsupported Media Type
    UNSUPPORTED_MEDIA_TYPE_ERROR(415, "지원하지 않는 파일 형식입니다."),
    UNSUPPORTED_FILE_NO_EXTENSION(415, "파일 확장자가 없습니다."),
    UNSUPPORTED_FILE_EXTENSION(415, "지원하지 않는 파일 확장자입니다."),

    // 500
    INTERNAL_SERVER_ERROR(500, "예상치 못한 서버 에러가 발생하였습니다."),
    FILE_UPLOAD_ERROR(500, "파일 업로드에 실패했습니다. 잠시 후 다시 시도해주세요."),
    FILE_READ_ERROR(500, "파일을 읽는 중 오류가 발생했습니다."),
    USER_INFO_ERROR(500, "사용자 정보 조회 중 알 수 없는 오류가 발생했습니다."),

    // 502
    BAD_GATEWAY_ERROR(502, "일시적인 에러가 발생하였습니다.\n잠시 후 다시 시도해주세요!"),

    // 503 Service UnAvailable
    SERVICE_UNAVAILABLE_EXCEPTION(503, "현재 점검 중입니다.\n잠시 후 다시 시도해주세요!"),

    // 900
    DEFAULT_ERROR(900, "일시적인 오류입니다. 잠시후 다시 이용해 주세요."),

    /**
     *
     * batch error code
     *
     */

    // 9000
    BATCH_ERROR_9001(9001, "존재하지 않는 사용자"),
    BATCH_ERROR_9003(9003, "데이터 형식 오류"),
    BATCH_ERROR_9999(9999, "정의되지 않은 오류");

    private int status;
    private String message;

    ResponseCode(int status, String message) {
        this.status = status;
        this.message = message;
    }

}