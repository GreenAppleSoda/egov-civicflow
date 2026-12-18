package egovframework.civicflow.attach.service.impl;

import java.util.List;

import org.apache.ibatis.annotations.Param;
import org.egovframe.rte.psl.dataaccess.mapper.EgovMapper;

import egovframework.civicflow.attach.service.AttachFileVO;

/** 첨부파일 데이터 처리 매퍼. SQL은 Attach_SQL.xml에 있다. */
@EgovMapper("attachMapper")
public interface AttachMapper {

	/** 첨부파일 정보를 저장하고 생성된 ID를 vo.fileId에 채운다. */
	int insertAttach(AttachFileVO vo) throws Exception;

	List<AttachFileVO> selectAttachList(@Param("complaintId") Long complaintId) throws Exception;

	/** 이 민원의 첨부파일 중 fileIds에 든 것만 지운다. 지운 행 수를 돌려준다. */
	int deleteAttachByIds(@Param("complaintId") Long complaintId, @Param("fileIds") List<Long> fileIds) throws Exception;

	/** 저장 이름으로 등록된 첨부파일 수 (0이면 DB에 없는 파일) */
	int countByStoredName(@Param("storedName") String storedName) throws Exception;

	/** requesterId, officerId가 null이 아니면 그 범위 안의 민원에 속한 파일만 조회한다. */
	AttachFileVO selectAttach(@Param("fileId") Long fileId, @Param("requesterId") Long requesterId,
			@Param("officerId") Long officerId) throws Exception;

}
