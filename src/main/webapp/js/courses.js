(function () {
    'use strict';

    var table = document.getElementById('course-table');
    var tbody = document.getElementById('course-body');
    var statusBox = document.getElementById('status');
    var refreshButton = document.getElementById('refresh');

    function showStatus(message, isError) {
        statusBox.textContent = message;
        statusBox.hidden = false;
        if (isError) {
            statusBox.classList.add('is-error');
        } else {
            statusBox.classList.remove('is-error');
        }
        table.hidden = message !== '';
    }

    function hideStatus() {
        statusBox.textContent = '';
        statusBox.hidden = true;
        statusBox.classList.remove('is-error');
        table.hidden = false;
    }

    function renderRows(courses) {
        tbody.replaceChildren();

        if (!Array.isArray(courses) || courses.length === 0) {
            showStatus('暂无可选课程', false);
            return;
        }

        hideStatus();
        courses.forEach(function (course) {
            var row = document.createElement('tr');

            var idCell = document.createElement('td');
            idCell.className = 'id';
            idCell.textContent = course.courseId;
            row.appendChild(idCell);

            var nameCell = document.createElement('td');
            nameCell.textContent = course.courseName;
            row.appendChild(nameCell);

            var teacherCell = document.createElement('td');
            teacherCell.textContent = course.teacherName;
            row.appendChild(teacherCell);

            var creditsCell = document.createElement('td');
            creditsCell.className = 'num';
            creditsCell.textContent = course.credits;
            row.appendChild(creditsCell);

            var capacityCell = document.createElement('td');
            capacityCell.className = 'num';
            capacityCell.textContent = course.capacity;
            row.appendChild(capacityCell);

            var remainingCell = document.createElement('td');
            remainingCell.className = 'num';
            remainingCell.textContent = course.remaining;
            row.appendChild(remainingCell);

            tbody.appendChild(row);
        });
    }

    function redirectToLogin() {
        showStatus('登录状态已失效，正在返回登录页…', true);
        window.setTimeout(function () {
            window.location.href = './index.html';
        }, 1200);
    }

    async function loadCourses() {
        refreshButton.disabled = true;
        try {
            var response = await fetch('./api/courses', {
                method: 'GET',
                headers: {'Accept': 'application/json'},
                credentials: 'same-origin'
            });

            if (response.status === 401) {
                redirectToLogin();
                return;
            }

            var payload = null;
            try {
                payload = await response.json();
            } catch (parseError) {
                payload = null;
            }

            if (response.status === 200 && payload && payload.code === 'SUCCESS') {
                renderRows(payload.data);
                return;
            }

            if (response.status === 500) {
                showStatus('服务器内部错误，课程数据暂时无法获取', true);
                return;
            }
            showStatus('课程加载失败（HTTP ' + response.status + '）', true);

        } catch (networkError) {
            showStatus('网络异常，请确认服务已启动后重试', true);
        } finally {
            refreshButton.disabled = false;
        }
    }

    refreshButton.addEventListener('click', loadCourses);
    loadCourses();
})();
