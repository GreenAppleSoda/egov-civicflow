-- 로그인 시도 제한(SR-07)을 위한 컬럼 추가. 이미 만들어 둔 DB에 한 번 실행한다. (여러 번 실행해도 안전하다.)
-- HeidiSQL에서 civil 데이터베이스를 선택하고 실행하면 된다. 새로 만드는 DB는 schema.sql에 이미 포함되어 있다.
ALTER TABLE users
  ADD COLUMN IF NOT EXISTS login_fail_count INT      NOT NULL DEFAULT 0 COMMENT '연속 로그인 실패 횟수 (SR-07)' AFTER use_yn,
  ADD COLUMN IF NOT EXISTS locked_until     DATETIME NULL               COMMENT '계정 잠금 해제 시각 (SR-07). NULL이면 잠겨 있지 않음' AFTER login_fail_count;

-- 확인: 두 컬럼이 보여야 한다.
SHOW COLUMNS FROM users LIKE 'login_fail_count';
SHOW COLUMNS FROM users LIKE 'locked_until';

-- 시험 중 잠긴 계정을 바로 풀고 싶을 때:
-- UPDATE users SET login_fail_count = 0, locked_until = NULL WHERE login_id = 'citizen1';
