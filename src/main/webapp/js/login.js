(function () {
    'use strict';

    var form = document.getElementById('login-form');
    var studentIdInput = document.getElementById('studentId');
    var passwordInput = document.getElementById('password');
    var errorBox = document.getElementById('error');
    var submitButton = document.getElementById('submit');

    function showError(message) {
        errorBox.textContent = message;
        errorBox.hidden = false;
    }

    function hideError() {
        errorBox.textContent = '';
        errorBox.hidden = true;
    }

    function resolveErrorMessage(status, payload) {
        if (status === 401) {
            return '学号或密码错误';
        }
        if (status === 400) {
            return '学号和密码不能为空';
        }
        if (status === 500) {
            return '服务器内部错误，请稍后重试';
        }
        if (payload && typeof payload.message === 'string') {
            return payload.message;
        }
        return '登录失败，请重试';
    }

    form.addEventListener('submit', async function (event) {
        event.preventDefault();
        hideError();

        var studentId = studentIdInput.value;
        var password = passwordInput.value;
        if (studentId.trim() === '' || password.trim() === '') {
            showError('学号和密码不能为空');
            return;
        }

        submitButton.disabled = true;
        submitButton.textContent = '登录中…';

        try {
            var response = await fetch('./api/login', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/x-www-form-urlencoded; charset=UTF-8'
                },
                body: new URLSearchParams({studentId: studentId, password: password}),
                credentials: 'same-origin'
            });

            var payload = null;
            try {
                payload = await response.json();
            } catch (parseError) {
                payload = null;
            }

            if (response.status === 200 && payload && payload.code === 'SUCCESS') {
                window.location.href = './courses.html';
                return;
            }
            showError(resolveErrorMessage(response.status, payload));

        } catch (networkError) {
            showError('网络异常，请确认服务已启动后重试');
        } finally {
            submitButton.disabled = false;
            submitButton.textContent = '登录';
        }
    });
})();
