package com.devlog.admin.service.content;

import com.devlog.admin.service.content.dto.request.ContentReqDto;
import com.devlog.admin.mapper.content.ContentMapper;
import com.devlog.admin.service.content.dto.response.ContentResDto;
import com.devlog.admin.service.content.dto.response.ContentListResDto;
import com.devlog.core.common.enumulation.ResponseCode;
import com.devlog.core.common.enumulation.SearchType;
import com.devlog.core.common.utils.PageUtils;
import com.devlog.core.common.utils.TokenUtils;
import com.devlog.core.config.exception.DataNotFoundException;
import com.devlog.core.config.exception.ValidationException;
import com.devlog.core.entity.category.Category;
import com.devlog.core.entity.content.Content;
import com.devlog.core.entity.content.ContentTag;
import com.devlog.core.entity.tag.Tag;
import com.devlog.core.repository.category.CategoryRepository;
import com.devlog.core.repository.content.ContentRepository;
import com.devlog.core.repository.content.ContentTagRepository;
import com.devlog.core.repository.tag.TagRepository;
import jakarta.persistence.EntityManager;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.session.RowBounds;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;


@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class ContentService {

    private static final int TRASH_RETENTION_DAYS = 30;

    private final EntityManager entityManager;

    // repository
    private final ContentRepository contentRepository;
    private final CategoryRepository categoryRepository;
    private final ContentTagRepository contentTagRepository;
    private final TagRepository tagRepository;

    // service
    private final ContentDraftService contentDraftService;

    // mapper
    private final ContentMapper contentMapper;

    // utils
    private final TokenUtils tokenUtils;
    private final PageUtils pageUtils;

    /**
     * 컨텐츠 리스트 조회하기
     *
     * @param page 페이지 번호
     * @return 컨텐츠 리스트
     */
    public ContentListResDto getContentList(Integer page) {
        return getContentList(page, null);
    }

    /**
     * 카테고리별 컨텐츠 리스트 조회하기
     *
     * @param page   페이지 번호
     * @param cateNo 카테고리 번호 (하위 카테고리 글 포함, null이면 전체)
     * @return 컨텐츠 리스트
     */
    public ContentListResDto getContentList(Integer page, Long cateNo) {
        return getContentList(page, cateNo, null);
    }

    /**
     * 카테고리·태그별 컨텐츠 리스트 조회하기
     *
     * @param page   페이지 번호
     * @param cateNo 카테고리 번호 (하위 카테고리 글 포함, null이면 전체)
     * @param tagNo  태그 번호 (해당 태그가 달린 글만, null이면 전체)
     * @return 컨텐츠 리스트
     */
    public ContentListResDto getContentList(Integer page, Long cateNo, Long tagNo) {
        return getContentList(page, cateNo, tagNo, false);
    }

    /**
     * 카테고리·태그별 컨텐츠 리스트 조회하기 (deleted가 true면 휴지통 글만)
     *
     * @param page    페이지 번호
     * @param cateNo  카테고리 번호 (하위 카테고리 글 포함, null이면 전체)
     * @param tagNo   태그 번호 (해당 태그가 달린 글만, null이면 전체)
     * @param deleted true면 휴지통(소프트 삭제된 글) 목록, 삭제일 최신순
     * @return 컨텐츠 리스트
     */
    public ContentListResDto getContentList(Integer page, Long cateNo, Long tagNo, boolean deleted) {
        RowBounds rowBounds = pageUtils.getRowBounds(page);
        List<Long> cateNos = findCateNosWithDescendants(cateNo);
        validateTagExists(tagNo);
        Integer totalCount = contentMapper.selectCountContentList(cateNos, tagNo, deleted);
        List<ContentResDto> contentList = contentMapper.selectContentList(cateNos, tagNo, deleted, rowBounds.getOffset(), rowBounds.getLimit());
        return ContentListResDto.of(contentList, page, totalCount);
    }

    /**
     * 컨텐츠 상세 조회하기
     *
     * @param ctntNo 컨텐츠 번호
     * @return 컨텐츠 객체
     */
    public ContentResDto getContentDetail(Long ctntNo) {
        return contentMapper.selectContent(ctntNo)
                .orElseThrow(() -> new DataNotFoundException(ResponseCode.NOT_FOUND_CONTENT));
    }

    /**
     * 컨텐츠 등록하기
     *
     * @param request http 요청 객체
     * @param reqDto  컨텐츠 요청 객체
     */
    public void createContentDetail(HttpServletRequest request, ContentReqDto.ContentReqInfoDto reqDto) {
        if (Objects.isNull(reqDto.getCateNo())) {
            throw new ValidationException(ResponseCode.INVALID_REQUIRED_CATEGORY);
        }
        if (Objects.isNull(reqDto.getTags())) {
            throw new ValidationException(ResponseCode.INVALID_REQUIRED_TAGS);
        }
        // 카테고리 조회
        Category category = categoryRepository.findById(reqDto.getCateNo())
                .orElseThrow(() -> new DataNotFoundException(ResponseCode.NOT_FOUND_CATEGORY));
        // 컨텐츠 생성
        Content content = Content.created(reqDto.getTitle(), reqDto.getSubTitle(), reqDto.getBody(), category, tokenUtils.getUserIdFromHeader(request));
        content.getContentDetail().updateFile(reqDto.getPath(), reqDto.getName(), reqDto.getExt());

        // 컨텐츠 태그 no로 조회, 없을 경우 새로 생성
        List<ContentTag> contentTags = new ArrayList<>();
        reqDto.getTags().forEach(tagReqDto -> {
            final var tag = tagRepository.findById(tagReqDto.getTagNo()).orElseGet(() -> tagRepository.save(Tag.created(tagReqDto.getTagName())));
            contentTags.add(ContentTag.created(tag, tagReqDto.getSort(), content));
        });
        contentRepository.save(content);
        contentTagRepository.saveAll(contentTags);
    }

    /**
     * 컨텐츠 수정하기
     *
     * @param request http 요청 객체
     * @param reqDto  컨텐츠 요청 객체
     */
    public void updateContentDetail(HttpServletRequest request, ContentReqDto.ContentReqInfoDto reqDto) {
        if (Objects.isNull(reqDto.getCateNo())) {
            throw new ValidationException(ResponseCode.INVALID_REQUIRED_CATEGORY);
        }
        if (Objects.isNull(reqDto.getTags())) {
            throw new ValidationException(ResponseCode.INVALID_REQUIRED_TAGS);
        }

        String userId = tokenUtils.getUserIdFromHeader(request);

        // 컨텐츠 null check
        Content content = contentRepository.findById(reqDto.getCtntNo())
                .orElseThrow(() -> new DataNotFoundException(ResponseCode.NOT_FOUND_CONTENT));

        // 카테고리 번호가 바뀐 경우에만 조회
        Category category = null;
        if (!reqDto.getCateNo().equals(content.getCategory().getCateNo())) {
            category = categoryRepository.findById(reqDto.getCateNo())
                    .orElseThrow(() -> new DataNotFoundException(ResponseCode.NOT_FOUND_CATEGORY));
        }

        // 기존 태그 리스트 Map으로 변환
        Map<Long, ContentTag> exTagMap = content.getContentTags().stream()
                .collect(Collectors.toMap(tag -> tag.getTags().getTagNo(), tag -> tag));

        // 새 태그 리스트 변경사항 체크
        List<ContentTag> newTagsList = new ArrayList<>();
        reqDto.getTags().forEach(tagReqDto -> {
            ContentTag existing = exTagMap.remove(tagReqDto.getTagNo());
            if (!Objects.isNull(existing)) {
                // 이미 존재하는 태그는 유지 -> 정렬 순서만 업데이트
                existing.updated(existing.getTags(), tagReqDto.getSort());
                newTagsList.add(existing);
            } else {
                // 기존에 없을 경우 -> 새로 생성
                Tag tag = tagRepository.findById(tagReqDto.getTagNo()).orElseGet(() -> tagRepository.save(Tag.created(tagReqDto.getTagName())));
                newTagsList.add(ContentTag.created(tag, tagReqDto.getSort(), content));
            }
        });

        // 요청에 없는 기존 태그 삭제
        if (!exTagMap.isEmpty()) {
            contentTagRepository.deleteAllInBatch(exTagMap.values());
        }

        // 컨텐츠 수정 - 새로 추가되거나 수정된 리스트 반영
        content.updated(reqDto.getTitle(), reqDto.getSubTitle(), category, userId);
        content.getContentDetail().updated(reqDto.getTitle(), reqDto.getBody(), content, userId);
        content.getContentDetail().updateFile(reqDto.getPath(), reqDto.getName(), reqDto.getExt());
        contentTagRepository.saveAll(newTagsList);

    }

    /**
     * 컨텐츠 삭제하기
     *
     * @param ctntNo 컨텐츠 번호
     */
    public void deleteContentDetail(Long ctntNo) {
        final var content = contentRepository.findById(ctntNo)
                .orElseThrow(() -> new DataNotFoundException(ResponseCode.NOT_FOUND_CONTENT));
        // 이 글의 수정 초안도 함께 삭제
        contentDraftService.deleteEditDrafts(ctntNo);
        // soft delete 적용: delete() 대신 DELETED_YN·UPD_DTTM을 직접 갱신
        contentRepository.softDeleteByCtntNo(content.getCtntNo());
    }

    /**
     * 컨텐츠 복구하기
     *
     * @param ctntNo 컨텐츠 번호
     * @param cateNo 복구할 카테고리 번호 (선택, 기존 카테고리가 없으면 필수)
     */
    public void restoreContent(Long ctntNo, Long cateNo) {
        if (!contentMapper.existsDeletedContent(ctntNo))
            throw new DataNotFoundException(ResponseCode.NOT_FOUND_DELETED_CONTENT);

        if (cateNo != null && !categoryRepository.existsById(cateNo))
            throw new DataNotFoundException(ResponseCode.NOT_FOUND_CATEGORY);
        Long targetCateNo = Optional.ofNullable(cateNo)
                .or(() -> contentMapper.selectCateNoOfContent(ctntNo).filter(categoryRepository::existsById))
                .orElseThrow(() -> new ValidationException(ResponseCode.INVALID_REQUIRED_RESTORE_CATEGORY));

        contentMapper.restoreDeletedContent(ctntNo, targetCateNo);
    }

    /**
     * 컨텐츠 완전 삭제하기
     *
     * @param ctntNo 컨텐츠 번호
     */
    public void deleteContentPermanently(Long ctntNo) {
        if (!contentMapper.existsDeletedContent(ctntNo))
            throw new DataNotFoundException(ResponseCode.NOT_FOUND_DELETED_CONTENT);
        contentDraftService.deleteEditDrafts(ctntNo);
        contentMapper.deleteContentTagsByCtntNo(ctntNo);
        contentMapper.deleteContentViewStatsByCtntNo(ctntNo);
        contentMapper.deleteContentCmmtStatsByCtntNo(ctntNo);
        contentMapper.deleteContentDtlByCtntNo(ctntNo);
        contentMapper.deleteDeletedContentMst(ctntNo);
    }

    /**
     * 보관 기간이 지난 휴지통 컨텐츠 완전 삭제하기
     *
     * @return 삭제한 컨텐츠 수
     */
    public int deleteExpiredContents() {
        List<Long> ctntNos = contentMapper.selectExpiredDeletedCtntNos(LocalDateTime.now().minusDays(TRASH_RETENTION_DAYS));
        ctntNos.forEach(this::deleteContentPermanently);
        return ctntNos.size();
    }

    /**
     * 컨텐츠 검색하기
     *
     * @param type  검색 옵션
     * @param param 검색 키워드
     * @param page  페이지 번호 (기본값 = 1)
     * @return 검색한 키워드 관련 리스트 반환
     */
    public ContentListResDto searchContentList(SearchType type, String param, Integer page) {
        return searchContentList(type, param, page, null);
    }

    /**
     * 카테고리 안에서 컨텐츠 검색하기
     *
     * @param type   검색 옵션
     * @param param  검색 키워드
     * @param page   페이지 번호 (기본값 = 1)
     * @param cateNo 카테고리 번호 (하위 카테고리 글 포함, null이면 전체)
     * @return 검색한 키워드 관련 리스트 반환
     */
    public ContentListResDto searchContentList(SearchType type, String param, Integer page, Long cateNo) {
        return searchContentList(type, param, page, cateNo, null);
    }

    /**
     * 카테고리·태그 안에서 컨텐츠 검색하기
     *
     * @param type   검색 옵션
     * @param param  검색 키워드
     * @param page   페이지 번호 (기본값 = 1)
     * @param cateNo 카테고리 번호 (하위 카테고리 글 포함, null이면 전체)
     * @param tagNo  태그 번호 (해당 태그가 달린 글만, null이면 전체)
     * @return 검색한 키워드 관련 리스트 반환
     */
    public ContentListResDto searchContentList(SearchType type, String param, Integer page, Long cateNo, Long tagNo) {
        RowBounds rowBounds = pageUtils.getRowBounds(page);
        List<Long> cateNos = findCateNosWithDescendants(cateNo);
        validateTagExists(tagNo);
        Integer totalCount = contentMapper.selectCountSearchContentList(type, param, cateNos, tagNo);
        List<ContentResDto> list = contentMapper.selectSearchContentList(type, param, cateNos, tagNo, rowBounds.getOffset(), rowBounds.getLimit());
        return ContentListResDto.of(list, page, totalCount);
    }

    /**
     * 태그 필터 번호 확인하기 (null이면 태그 조건 없음)
     *
     * @param tagNo 태그 번호
     */
    private void validateTagExists(Long tagNo) {
        if (!Objects.isNull(tagNo) && !tagRepository.existsById(tagNo)) {
            throw new DataNotFoundException(ResponseCode.NOT_FOUND_TAG);
        }
    }

    /**
     * 카테고리와 그 하위 카테고리 번호 전체 조회하기
     *
     * @param cateNo 카테고리 번호
     * @return 자신을 포함한 하위 카테고리 번호 목록 (cateNo가 null이면 null = 카테고리 조건 없음)
     */
    private List<Long> findCateNosWithDescendants(Long cateNo) {
        if (Objects.isNull(cateNo)) {
            return null;
        }
        Category root = categoryRepository.findById(cateNo)
                .orElseThrow(() -> new DataNotFoundException(ResponseCode.NOT_FOUND_CATEGORY));

        // 자기참조 트리를 너비 우선으로 내려가며 수집
        Set<Long> cateNos = new LinkedHashSet<>();
        Deque<Category> queue = new ArrayDeque<>(List.of(root));
        while (!queue.isEmpty()) {
            Category category = queue.poll();
            if (cateNos.add(category.getCateNo())) {
                queue.addAll(category.getCategories());
            }
        }
        return new ArrayList<>(cateNos);
    }
}
