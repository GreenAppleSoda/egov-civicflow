package egovframework.civicflow.user.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import egovframework.civicflow.user.service.SignupResult;
import egovframework.civicflow.user.service.UserActionResult;
import egovframework.civicflow.user.service.UserCreateVO;
import egovframework.civicflow.user.service.UserManageService;
import egovframework.civicflow.user.service.UserSearchVO;
import egovframework.civicflow.user.service.UserService;
import egovframework.civicflow.user.service.UserVO;
import jakarta.annotation.Resource;

@Service("userManageService")
public class UserManageServiceImpl implements UserManageService {

	@Resource(name = "userMapper")
	private UserMapper userMapper;

	@Resource(name = "userService")
	private UserService userService;

	@Override
	public int selectUserListTotCnt(UserSearchVO searchVO) throws Exception {
		return userMapper.selectUserListTotCnt(searchVO);
	}

	@Override
	public List<UserVO> selectUserList(UserSearchVO searchVO) throws Exception {
		return userMapper.selectUserList(searchVO);
	}

	@Override
	public UserVO selectUserDetail(Long userId) throws Exception {
		return userMapper.selectUserDetail(userId);
	}

	@Override
	public SignupResult createUser(UserCreateVO vo) throws Exception {
		String role = vo.getUserRole();
		if (!"OFFICER".equals(role) && !"ADMIN".equals(role)) {
			throw new IllegalArgumentException("담당자 또는 관리자 계정만 만들 수 있습니다.");
		}
		return userService.createAccount(vo, role);
	}

	/**
	 * 활성/비활성 변경. 비활성화에만 제한이 있고, 다시 사용하게 하는 것은 항상 할 수 있다.
	 * 관리자를 비활성화할 때는 사용 중인 관리자 행을 먼저 잠그고(FOR UPDATE) 남는 사람이 있는지 센다.
	 * 잠그지 않으면 관리자 두 명이 동시에 서로를 비활성화해 관리자가 한 명도 남지 않을 수 있다.
	 * 한 명이 끝나기를 기다린 뒤에는 남은 관리자가 1명뿐으로 보이므로 두 번째 요청은 LAST_ADMIN으로 거절된다.
	 */
	@Override
	@Transactional(rollbackFor = Exception.class)
	public UserActionResult changeUseYn(Long targetId, String useYn, Long actorId) throws Exception {
		if (!"Y".equals(useYn) && !"N".equals(useYn)) {
			throw new IllegalArgumentException("사용 여부는 Y 또는 N이어야 합니다.");
		}

		UserVO target = userMapper.selectUserDetail(targetId);
		if (target == null) {
			return UserActionResult.NOT_FOUND;
		}

		if ("N".equals(useYn)) {
			if (targetId.equals(actorId)) {
				return UserActionResult.SELF;
			}
			if ("ADMIN".equals(target.getUserRole())) {
				List<Long> activeAdmins = userMapper.selectActiveAdminIdsForUpdate();
				if (activeAdmins.contains(targetId) && activeAdmins.size() <= 1) {
					return UserActionResult.LAST_ADMIN;
				}
			}
			if ("OFFICER".equals(target.getUserRole()) && target.getInProgressCount() > 0) {
				return UserActionResult.HAS_IN_PROGRESS;
			}
		}

		if (useYn.equals(target.getUseYn())) {
			return UserActionResult.NO_CHANGE;
		}
		return (userMapper.updateUseYn(targetId, useYn) == 1) ? UserActionResult.DONE : UserActionResult.NOT_FOUND;
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public UserActionResult unlock(Long targetId) throws Exception {
		if (userMapper.selectUserDetail(targetId) == null) {
			return UserActionResult.NOT_FOUND;
		}
		return (userMapper.unlockUser(targetId) == 1) ? UserActionResult.DONE : UserActionResult.NO_CHANGE;
	}

}
