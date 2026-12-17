package com.devlog.admin.controller.content;

import com.devlog.admin.service.content.dto.request.ContentReqDto;
import com.devlog.admin.service.content.dto.response.ContentResDto;
import com.devlog.admin.service.content.dto.response.ContentListResDto;
import com.devlog.admin.service.content.ContentService;
import com.devlog.core.common.enumulation.ResponseCode;
import com.devlog.core.common.dto.Response;
import com.devlog.core.common.enumulation.SearchType;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Tag(name = "컨텐츠 컨트롤러", description = "컨텐츠 컨트롤러")
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
public class ContentController {

    private final ContentService contentService;

    /**
     * 컨텐츠 목록 조회하기
     *
     * @param page    페이지 번호 (기본값 = 1)
     * @param cateNo  카테고리 번호 (하위 카테고리 글 포함, 생략하면 전체)
     * @param tagNo   태그 번호 (해당 태그가 달린 글만, 생략하면 전체)
     * @param deleted true면 휴지통(소프트 삭제된 글) 목록, 삭제일 최신순 (기본값 = false)
     * @return 컨텐츠 리스트 반환
     */
    @Operation(summary = "컨텐츠 목록 조회", description = "컨텐츠 목록 조회")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "성공", content = @Content(schema = @Schema(implementation = ResponseCode.class))),
            @ApiResponse(responseCode = "400", description = "존재하지 않는 리소스 접근", content = @Content(schema = @Schema(implementation = ResponseCode.class))),
            @ApiResponse(responseCode = "500", description = "예상치 못한 서버 에러 발생", content = @Content(schema = @Schema(implementation = ResponseCode.class)))
    })
    @GetMapping("/contents")
    public ResponseEntity<Response<ContentListResDto>> getContentList(
            @RequestParam(value = "page", defaultValue = "1") Integer page,
            @Parameter(description = "카테고리 번호 (하위 카테고리 글 포함, 생략하면 전체)") @RequestParam(value = "cateNo", required = false) Long cateNo,
            @Parameter(description = "태그 번호 (해당 태그가 달린 글만, 생략하면 전체)") @RequestParam(value = "tagNo", required = false) Long tagNo,
            @Parameter(description = "true면 휴지통(소프트 삭제된 글) 목록, 삭제일 최신순 (기본 false)") @RequestParam(value = "deleted", defaultValue = "false") boolean deleted
    ) {
        return Response.success(ResponseCode.OK_SUCCESS, contentService.getContentList(page, cateNo, tagNo, deleted));
    }

    /**
     * 컨텐츠 상세 조회하기
     *
     * @param ctntNo 컨텐츠 번호
     * @return 컨텐츠 반환
     */
    @Operation(summary = "컨텐츠 상세 조회", description = "컨텐츠 상세 조회")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "성공", content = @Content(schema = @Schema(implementation = ResponseCode.class))),
            @ApiResponse(responseCode = "400", description = "존재하지 않는 리소스 접근", content = @Content(schema = @Schema(implementation = ResponseCode.class))),
            @ApiResponse(responseCode = "500", description = "예상치 못한 서버 에러 발생", content = @Content(schema = @Schema(implementation = ResponseCode.class)))
    })
    @GetMapping("/contents/{ctntNo}")
    public ResponseEntity<Response<ContentResDto>> getContentDetail(@PathVariable Long ctntNo) {
        return Response.success(ResponseCode.OK_SUCCESS, contentService.getContentDetail(ctntNo));
    }


    /**
     * 컨텐츠 등록하기
     *
     * @param request HTTP 요청 객체
     * @param reqDto  컨텐츠 객체
     * @return 성공 응답
     */
    @Operation(summary = "컨텐츠 등록", description = "컨텐츠 등록")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "성공", content = @Content(schema = @Schema(implementation = ResponseCode.class))),
            @ApiResponse(responseCode = "400", description = "존재하지 않는 리소스 접근", content = @Content(schema = @Schema(implementation = ResponseCode.class))),
            @ApiResponse(responseCode = "500", description = "예상치 못한 서버 에러 발생", content = @Content(schema = @Schema(implementation = ResponseCode.class)))
    })
    @PostMapping("/contents")
    public ResponseEntity<Response<String>> createContentDetail(HttpServletRequest request, @RequestBody @Valid ContentReqDto.ContentReqInfoDto reqDto) {
        contentService.createContentDetail(request, reqDto);
        return Response.success(ResponseCode.CREATED_SUCCESS);
    }

    /**
     * 컨텐츠 수정하기
     *
     * @param reqDto 컨텐츠 객체
     * @return 성공 응답
     */
    @Operation(summary = "컨텐츠 수정", description = "컨텐츠 수정")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "성공", content = @Content(schema = @Schema(implementation = ResponseCode.class))),
            @ApiResponse(responseCode = "400", description = "존재하지 않는 리소스 접근", content = @Content(schema = @Schema(implementation = ResponseCode.class))),
            @ApiResponse(responseCode = "500", description = "예상치 못한 서버 에러 발생", content = @Content(schema = @Schema(implementation = ResponseCode.class)))
    })
    @PutMapping("/contents")
    public ResponseEntity<Response<String>> updateContentDetail(HttpServletRequest request, @RequestBody @Valid ContentReqDto.ContentReqInfoDto reqDto) {
        contentService.updateContentDetail(request, reqDto);
        return Response.success(ResponseCode.CREATED_SUCCESS);
    }

    /**
     * 컨텐츠 삭제하기
     *
     * @param ctntNo 컨텐츠 번호
     * @return 성공 응답
     */
    @Operation(summary = "컨텐츠 삭제", description = "컨텐츠 삭제")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "성공", content = @Content(schema = @Schema(implementation = ResponseCode.class))),
            @ApiResponse(responseCode = "400", description = "존재하지 않는 리소스 접근", content = @Content(schema = @Schema(implementation = ResponseCode.class))),
            @ApiResponse(responseCode = "500", description = "예상치 못한 서버 에러 발생", content = @Content(schema = @Schema(implementation = ResponseCode.class)))
    })
    @DeleteMapping("/contents/{ctntNo}")
    public ResponseEntity<Response<String>> deleteContentDetail(@PathVariable Long ctntNo) {
        contentService.deleteContentDetail(ctntNo);
        return Response.success(ResponseCode.OK_SUCCESS);
    }

    /**
     * 컨텐츠 복구하기 (휴지통에 있는 글만)
     *
     * @param ctntNo 컨텐츠 번호
     * @param cateNo 복구할 카테고리 번호 (선택, 기존 카테고리가 삭제됐으면 필수)
     * @return 성공 응답
     */
    @Operation(summary = "컨텐츠 복구", description = "소프트 삭제된(휴지통) 게시물을 태그와 함께 복구. 기존 카테고리가 삭제됐으면 cateNo로 새 카테고리를 지정해야 한다.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "성공", content = @Content(schema = @Schema(implementation = ResponseCode.class))),
            @ApiResponse(responseCode = "400", description = "기존 카테고리가 삭제됐는데 cateNo 미지정", content = @Content(schema = @Schema(implementation = ResponseCode.class))),
            @ApiResponse(responseCode = "404", description = "휴지통에 없는 게시물 또는 없는 카테고리", content = @Content(schema = @Schema(implementation = ResponseCode.class))),
            @ApiResponse(responseCode = "500", description = "예상치 못한 서버 에러 발생", content = @Content(schema = @Schema(implementation = ResponseCode.class)))
    })
    @PatchMapping("/contents/{ctntNo}/restore")
    public ResponseEntity<Response<String>> restoreContent(
            @PathVariable Long ctntNo,
            @Parameter(description = "복구할 카테고리 번호 (선택, 기존 카테고리가 삭제됐으면 필수)") @RequestParam(value = "cateNo", required = false) Long cateNo
    ) {
        contentService.restoreContent(ctntNo, cateNo);
        return Response.success(ResponseCode.OK_SUCCESS);
    }

    /**
     * 컨텐츠 완전 삭제하기 (휴지통에 있는 글만)
     *
     * @param ctntNo 컨텐츠 번호
     * @return 성공 응답
     */
    @Operation(summary = "컨텐츠 완전 삭제", description = "소프트 삭제된(휴지통) 게시물을 본문·태그 연결·누적 조회수·댓글 수와 함께 물리 삭제. 일별 조회수는 남긴다.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "성공", content = @Content(schema = @Schema(implementation = ResponseCode.class))),
            @ApiResponse(responseCode = "404", description = "휴지통에 없는 게시물 (없거나 삭제되지 않은 글)", content = @Content(schema = @Schema(implementation = ResponseCode.class))),
            @ApiResponse(responseCode = "500", description = "예상치 못한 서버 에러 발생", content = @Content(schema = @Schema(implementation = ResponseCode.class)))
    })
    @DeleteMapping("/contents/{ctntNo}/permanent")
    public ResponseEntity<Response<String>> deleteContentPermanently(@PathVariable Long ctntNo) {
        contentService.deleteContentPermanently(ctntNo);
        return Response.success(ResponseCode.OK_SUCCESS);
    }

    /**
     * 컨텐츠 검색하기
     *
     * @param type   검색 옵션(제목, 제목+내용, 내용, 태그)
     * @param param  검색 키워드
     * @param page   페이지 번호
     * @param cateNo 카테고리 번호 (하위 카테고리 글 포함, 생략하면 전체)
     * @param tagNo  태그 번호 (해당 태그가 달린 글만, 생략하면 전체)
     * @return 검색 결과 리스트
     */
    @Operation(summary = "컨텐츠 검색", description = "컨텐츠 검색")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "성공", content = @Content(schema = @Schema(implementation = ContentListResDto.class))),
            @ApiResponse(responseCode = "400", description = "존재하지 않는 리소스 접근", content = @Content(schema = @Schema(implementation = ResponseCode.class))),
            @ApiResponse(responseCode = "500", description = "예상치 못한 서버 에러가 발생", content = @Content(schema = @Schema(implementation = ResponseCode.class)))
    })
    @GetMapping("/contents/search")
    public ResponseEntity<Response<ContentListResDto>> searchContentList(
            @RequestParam(value = "type") SearchType type,
            @RequestParam(value = "param") String param,
            @RequestParam(value = "page", defaultValue = "1") Integer page,
            @Parameter(description = "카테고리 번호 (하위 카테고리 글 포함, 생략하면 전체)") @RequestParam(value = "cateNo", required = false) Long cateNo,
            @Parameter(description = "태그 번호 (해당 태그가 달린 글만, 생략하면 전체)") @RequestParam(value = "tagNo", required = false) Long tagNo
    ) {
        return Response.success(ResponseCode.OK_SUCCESS, contentService.searchContentList(type, param, page, cateNo, tagNo));
    }

}
