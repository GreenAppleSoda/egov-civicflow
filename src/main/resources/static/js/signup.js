/*
 * 회원가입 화면 (아이디 중복 확인, 비밀번호 규칙 안내, 제출 전 확인).
 * 여기의 규칙은 입력하는 동안 빨리 알려 주기 위한 것이고, 최종 확인은 서버(PasswordPolicy, 중복 확인)가 한다.
 * 비밀번호 규칙은 서버의 PasswordPolicy와 같은 내용이다. (둘 중 하나를 바꾸면 다른 쪽도 같이 바꾼다.)
 * 사용자가 입력한 값은 textContent로만 화면에 넣는다. (HTML로 해석되지 않는다.)
 */
(function () {
	'use strict';

	var LOGIN_ID = /^[a-z][a-z0-9_]{3,19}$/;
	var LOGIN_ID_MESSAGE = '아이디는 영문 소문자로 시작하고, 영문 소문자·숫자·밑줄(_)로 4~20자여야 합니다.';

	/** 규칙별 충족 여부. 서버 PasswordPolicy와 같은 기준이다. */
	function checkPassword(password, loginId, userName) {
		var allowed = true, lower = false, upper = false, digit = false, special = false, repeat = true;
		for (var i = 0; i < password.length; i++) {
			var code = password.charCodeAt(i);
			if (code < 0x21 || code > 0x7E) { allowed = false; continue; }
			if (code >= 97 && code <= 122) { lower = true; }
			else if (code >= 65 && code <= 90) { upper = true; }
			else if (code >= 48 && code <= 57) { digit = true; }
			else { special = true; }
			if (i >= 2 && password.charAt(i) === password.charAt(i - 1) && password.charAt(i) === password.charAt(i - 2)) { repeat = false; }
		}
		var kinds = (lower ? 1 : 0) + (upper ? 1 : 0) + (digit ? 1 : 0) + (special ? 1 : 0);
		var lowered = password.toLowerCase();
		var id = (loginId || '').toLowerCase();
		var name = (userName || '').replace(/ /g, '').toLowerCase();
		var personal = !((id.length >= 3 && lowered.indexOf(id) >= 0) || (name.length >= 3 && lowered.indexOf(name) >= 0));
		return {
			allowed: allowed,
			length: password.length >= 8 && password.length <= 20,
			kinds: kinds >= (password.length >= 10 ? 2 : 3),
			repeat: repeat,
			personal: personal
		};
	}

	function isPasswordValid(password, loginId, userName) {
		if (!password) { return false; }
		var r = checkPassword(password, loginId, userName);
		return r.allowed && r.length && r.kinds && r.repeat && r.personal;
	}

	window.SignupRules = { checkPassword: checkPassword, isPasswordValid: isPasswordValid, LOGIN_ID: LOGIN_ID };

	function init() {
		var form = document.getElementById('signupForm');
		var loginId = document.getElementById('loginId');
		var checkBtn = document.getElementById('checkIdBtn');
		var idMessage = document.getElementById('idMessage');
		var password = document.getElementById('password');
		var confirm = document.getElementById('passwordConfirm');
		var confirmMessage = document.getElementById('confirmMessage');
		var userName = document.getElementById('userName');
		var email = document.getElementById('email');
		var rulesBox = document.getElementById('passwordRules');
		if (!form || !loginId || !checkBtn || !password || !confirm) { return; }

		var verifiedId = null;      // 중복 확인에서 '사용 가능'으로 확인된 아이디
		var submitted = false;
		// 중복 확인 주소: 폼의 data-check-url(관리자 계정 생성 화면)을 우선 쓰고, 없으면 가입 주소에서 만든다.
		var checkUrl = form.getAttribute('data-check-url') || (form.getAttribute('action') || '/signup.do').replace(/signup\.do$/, 'signup/check-id.do');
		var role = document.getElementById('userRole');   // 관리자 계정 생성 화면에만 있다.

		function setNote(element, text, state) {
			if (!element) { return; }
			element.textContent = text;
			element.className = 'field-note' + (state ? ' ' + state : '');
		}

		function renderRules() {
			if (!rulesBox) { return; }
			var items = rulesBox.querySelectorAll('li');
			var result = checkPassword(password.value, loginId.value.trim(), userName ? userName.value : '');
			for (var i = 0; i < items.length; i++) {
				var rule = items[i].getAttribute('data-rule');
				items[i].className = password.value === '' ? '' : (result[rule] ? 'ok' : 'bad');
			}
		}

		function renderConfirm() {
			if (confirm.value === '') { setNote(confirmMessage, '', ''); return; }
			if (confirm.value === password.value) { setNote(confirmMessage, '비밀번호가 일치합니다.', 'ok'); }
			else { setNote(confirmMessage, '비밀번호가 서로 다릅니다.', 'bad'); }
		}

		// 아이디를 고치면 이전 확인 결과는 무효이다.
		loginId.addEventListener('input', function () {
			if (verifiedId !== null && loginId.value.trim() !== verifiedId) {
				verifiedId = null;
				setNote(idMessage, '', '');
			}
			renderRules();
		});
		password.addEventListener('input', function () { renderRules(); renderConfirm(); });
		confirm.addEventListener('input', renderConfirm);
		if (userName) { userName.addEventListener('input', renderRules); }

		checkBtn.addEventListener('click', function () {
			var value = loginId.value.trim();
			if (!LOGIN_ID.test(value)) {
				verifiedId = null;
				setNote(idMessage, LOGIN_ID_MESSAGE, 'bad');
				return;
			}
			checkBtn.disabled = true;
			setNote(idMessage, '확인하는 중입니다...', '');
			fetch(checkUrl + '?loginId=' + encodeURIComponent(value), { credentials: 'same-origin', headers: { 'Accept': 'application/json' } })
				.then(function (response) { return response.json(); })
				.then(function (data) {
					checkBtn.disabled = false;
					if (loginId.value.trim() !== value) { return; }   // 확인하는 사이에 아이디를 고쳤으면 이 결과는 버린다.
					verifiedId = data.available ? value : null;
					setNote(idMessage, data.message, data.available ? 'ok' : 'bad');
				})
				.catch(function () {
					checkBtn.disabled = false;
					verifiedId = null;
					setNote(idMessage, '확인하지 못했습니다. 잠시 후 다시 시도해 주세요.', 'bad');
				});
		});

		// 제출 전에 빠르게 알려 준다. (서버가 다시 확인한다.)
		function firstProblem() {
			var id = loginId.value.trim();
			if (!LOGIN_ID.test(id)) { return { field: loginId, message: LOGIN_ID_MESSAGE }; }
			if (verifiedId !== id) { return { field: checkBtn, message: '아이디 중복 확인을 해 주세요.' }; }
			if (!isPasswordValid(password.value, id, userName ? userName.value : '')) { return { field: password, message: '비밀번호가 규칙에 맞지 않습니다. 아래 규칙을 확인해 주세요.' }; }
			if (confirm.value !== password.value) { return { field: confirm, message: '비밀번호가 서로 다릅니다.' }; }
			if (userName && userName.value.trim() === '') { return { field: userName, message: '이름을 입력해 주세요.' }; }
			if (email && email.value.trim() === '') { return { field: email, message: '이메일을 입력해 주세요.' }; }
			if (role && role.value === '') { return { field: role, message: '역할을 선택해 주세요.' }; }
			return null;
		}

		form.addEventListener('submit', function (event) {
			var problem = firstProblem();
			if (problem) {
				event.preventDefault();
				alert(problem.message);
				if (problem.field && problem.field.focus) { problem.field.focus(); }
				return;
			}
			if (submitted) { event.preventDefault(); return; }   // 중복 제출 방지
			submitted = true;
		});

		renderRules();
		renderConfirm();
	}

	if (document.readyState === 'loading') {
		document.addEventListener('DOMContentLoaded', init);
	} else {
		init();
	}
})();
